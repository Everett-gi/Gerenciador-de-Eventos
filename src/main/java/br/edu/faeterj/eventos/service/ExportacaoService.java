package br.edu.faeterj.eventos.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.MidiaRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.service.exportacao.EventoExportado;
import br.edu.faeterj.eventos.service.exportacao.Exportador;
import br.edu.faeterj.eventos.service.exportacao.MidiaExportada;

/**
 * Exportação e importação de eventos (guia 11). O autor exporta os próprios
 * eventos, com mídias e a lista de visualizadores por login. A importação valida
 * tudo com as mesmas regras do cadastro e roda numa única transação: um erro em
 * qualquer registro desfaz a importação inteira.
 */
public class ExportacaoService
{
   static final String EXPORTACAO_GRANDE = "Os eventos escolhidos somam %d MB de mídias, e um arquivo de exportação "
      + "aceita até 512 MB (o mesmo limite da importação). Selecione menos eventos e exporte em partes.";
   private EventoRepository eventos;
   private MidiaRepository midias;
   private CompartilhamentoRepository compartilhamentos;
   private UsuarioRepository usuarios;
   private EventoService eventoService;
   private MidiaService midiaService;
   private AutorizacaoService autorizacao;
   private Conexao conexao;

   public ExportacaoService(EventoRepository eventos, MidiaRepository midias, CompartilhamentoRepository compartilhamentos,
                            UsuarioRepository usuarios, EventoService eventoService, MidiaService midiaService,
                            AutorizacaoService autorizacao, Conexao conexao)
   {
      this.eventos = eventos;
      this.midias = midias;
      this.compartilhamentos = compartilhamentos;
      this.usuarios = usuarios;
      this.eventoService = eventoService;
      this.midiaService = midiaService;
      this.autorizacao = autorizacao;
      this.conexao = conexao;
   }

   /** Exporta os eventos indicados (lista vazia = todos os eventos do autor). */
   public void exportar(Usuario atual, List<Integer> eventoIds, Exportador exportador, OutputStream saida) throws IOException
   {
      autorizacao.exigirPerfil(atual, Perfil.AUTOR);
      List<Evento> selecionados = new ArrayList<>();
      if (eventoIds == null || eventoIds.isEmpty())
         selecionados.addAll(eventos.listarDoAutor(atual.getId(), new FiltroEvento()));
      else
      {
         for (int id : eventoIds)
         {
            Evento evento = eventos.buscarPorId(id).orElse(null);
            if (!autorizacao.podeAlterarEvento(atual, evento))
               throw new NaoEncontradoException(EventoService.NAO_ENCONTRADO);
            selecionados.add(evento);
         }
      }

      List<EventoExportado> dados = new ArrayList<>();
      long bytesMidias = 0;
      for (Evento evento : selecionados)
      {
         List<Midia> doEvento = midias.listarDoEvento(evento.getId());
         for (Midia midia : doEvento)
            bytesMidias += midia.getTamanho();
         dados.add(paraExportacao(evento, doEvento));
      }
      // o arquivo precisa voltar pela importação, que tem esse teto: recusar antes de gravar qualquer byte
      if (bytesMidias > Exportador.MAXIMO_BYTES_MIDIAS)
         throw new ValidacaoException(String.format(EXPORTACAO_GRANDE, bytesMidias / (1024 * 1024)));
      exportador.exportar(dados, saida);
   }

   private EventoExportado paraExportacao(Evento evento, List<Midia> doEvento)
   {
      EventoExportado exportado = new EventoExportado(evento.getNome(), evento.getData().toString(), evento.getLocal(),
         evento.getDescricao());
      for (Midia midia : doEvento)
      {
         int id = midia.getId();
         // o conteúdo só é lido do banco quando o exportador for gravá-lo (uma mídia por vez na memória)
         exportado.getMidias().add(new MidiaExportada(midia.getTipo(), midia.getNomeOriginal(), midia.getTipoMime(),
            () -> midias.buscarConteudo(id)
               .orElseThrow(() -> new NaoEncontradoException(MidiaService.MIDIA_NAO_ENCONTRADA))));
      }
      for (Compartilhamento compartilhamento : compartilhamentos.listarDoEvento(evento.getId()))
         exportado.getLoginsCompartilhados().add(compartilhamento.getVisualizadorLogin());
      return exportado;
   }

   /**
    * Importa os eventos do arquivo para o autor autenticado, com novos
    * identificadores. Compartilhamentos são religados pelo login; logins que não
    * são de visualizadores ativos viram avisos no relatório.
    */
   public RelatorioImportacao importar(Usuario atual, Exportador exportador, InputStream entrada) throws IOException
   {
      autorizacao.exigirCriarEvento(atual);
      List<EventoExportado> lidos = exportador.importar(entrada);

      return conexao.emTransacao(() ->
      {
         // a leitura do arquivo pode demorar: a conta é relida e conferida de novo já dentro da transação
         Usuario autor = usuarios.buscarPorId(atual.getId()).orElse(null);
         autorizacao.exigirCriarEvento(autor);
         RelatorioImportacao relatorio = new RelatorioImportacao();
         int numero = 0;
         for (EventoExportado lido : lidos)
         {
            numero++;
            importarEvento(autor, lido, numero, relatorio);
         }
         return relatorio;
      });
   }

   private void importarEvento(Usuario atual, EventoExportado lido, int numero, RelatorioImportacao relatorio)
   {
      String identificacao = "Evento " + numero + " (" + abreviar(lido.getNome()) + "): ";
      LocalDate data;
      try
      {
         data = LocalDate.parse(lido.getData());
      }
      catch (DateTimeParseException e)
      {
         throw new ValidacaoException(identificacao + "data inválida no arquivo.");
      }

      Evento novo;
      try
      {
         eventoService.validar(lido.getNome(), data, lido.getLocal(), lido.getDescricao());
         String descricao = lido.getDescricao() == null || lido.getDescricao().isBlank() ? null : lido.getDescricao().trim();
         novo = eventos.inserir(new Evento(lido.getNome().trim(), data, lido.getLocal().trim(), descricao, atual.getId()));
         relatorio.contarEvento();

         for (MidiaExportada midiaLida : lido.getMidias())
         {
            Midia midia = midiaService.preparar(midiaLida.getNomeOriginal(), midiaLida.getConteudo());
            if (midia.getTipo() != midiaLida.getTipo())
               throw new ValidacaoException("o tipo declarado da mídia não confere com o arquivo.");
            midia.setEventoId(novo.getId());
            midias.inserir(midia, midiaLida.getConteudo());
            relatorio.contarMidia();
         }
      }
      catch (ValidacaoException e)
      {
         throw new ValidacaoException(identificacao + e.getMessage());
      }

      for (String login : lido.getLoginsCompartilhados())
         religar(novo, login, relatorio);
   }

   private void religar(Evento evento, String login, RelatorioImportacao relatorio)
   {
      Optional<Usuario> destino = login == null ? Optional.empty() : usuarios.buscarPorLogin(login.trim());
      if (destino.isPresent() && destino.get().getPerfil() == Perfil.VISUALIZADOR && destino.get().isAtivo())
      {
         if (!compartilhamentos.existe(evento.getId(), destino.get().getId()))
            compartilhamentos.inserir(evento.getId(), destino.get().getId());
         relatorio.contarCompartilhamento();
      }
      else
      {
         relatorio.avisar("Login '" + abreviar(login) + "' ignorado: não é um visualizador ativo.");
      }
   }

   /** Texto vindo do arquivo, limpo para aparecer em mensagens. */
   private static String abreviar(String texto)
   {
      if (texto == null)
         return "";
      String limpo = texto.replaceAll("\\p{Cntrl}", " ").trim();
      return limpo.length() > 40 ? limpo.substring(0, 40) + "…" : limpo;
   }
}
