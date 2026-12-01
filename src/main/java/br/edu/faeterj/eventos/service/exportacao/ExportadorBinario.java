package br.edu.faeterj.eventos.service.exportacao;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UTFDataFormatException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.ValidacaoException;

/**
 * Exportação em binário próprio (.gevt), escrito com DataOutputStream.
 * Não usa a serialização nativa do Java (ObjectInputStream), que é uma
 * vulnerabilidade conhecida de desserialização (CWE-502).
 *
 * <pre>
 * cabeçalho:  "GEVT" (4 bytes) | versão (int) | quantidade de eventos (int)
 * por evento: nome (UTF) | data ISO (UTF) | local (UTF) | descrição (UTF, vazia = sem) |
 *             qtd mídias (int) | [tipo (UTF) | nome (UTF) | mime (UTF) | tamanho (long) | bytes]
 *             qtd compartilhamentos (int) | [login (UTF)]
 * </pre>
 *
 * Na leitura: confere assinatura e versão, rejeita quantidades e tamanhos
 * negativos ou acima dos limites (inclusive a soma das mídias, conferida antes de
 * alocar cada uma), fim de arquivo antecipado e bytes sobrando.
 */
public class ExportadorBinario implements Exportador
{
   public static final String ASSINATURA = "GEVT";
   public static final int VERSAO = 1;

   private long maximoBytesMidias;

   public ExportadorBinario()
   {
      this(MAXIMO_BYTES_MIDIAS);
   }

   /** Teto da soma das mídias ajustável (usado nos testes). */
   ExportadorBinario(long maximoBytesMidias)
   {
      this.maximoBytesMidias = maximoBytesMidias;
   }

   @Override
   public String getExtensao()
   {
      return "gevt";
   }

   @Override
   public String getDescricao()
   {
      return "Binário do Gerenciador de Eventos (*.gevt)";
   }

   @Override
   public void exportar(List<EventoExportado> eventos, OutputStream saida) throws IOException
   {
      DataOutputStream dados = new DataOutputStream(new BufferedOutputStream(saida));
      dados.write(ASSINATURA.getBytes(StandardCharsets.US_ASCII));
      dados.writeInt(VERSAO);
      dados.writeInt(eventos.size());
      for (EventoExportado evento : eventos)
      {
         dados.writeUTF(evento.getNome());
         dados.writeUTF(evento.getData());
         dados.writeUTF(evento.getLocal());
         dados.writeUTF(evento.getDescricao() == null ? "" : evento.getDescricao());

         dados.writeInt(evento.getMidias().size());
         for (MidiaExportada midia : evento.getMidias())
         {
            dados.writeUTF(midia.getTipo().name());
            dados.writeUTF(midia.getNomeOriginal());
            dados.writeUTF(midia.getTipoMime());
            byte conteudo[] = midia.getConteudo();
            dados.writeLong(conteudo.length);
            dados.write(conteudo);
         }

         dados.writeInt(evento.getLoginsCompartilhados().size());
         for (String login : evento.getLoginsCompartilhados())
            dados.writeUTF(login);
      }
      dados.flush();
   }

   @Override
   public List<EventoExportado> importar(InputStream entrada) throws IOException
   {
      DataInputStream dados = new DataInputStream(new BufferedInputStream(new EntradaLimitada(entrada, TAMANHO_MAXIMO_ARQUIVO)));
      try
      {
         byte assinatura[] = new byte[ASSINATURA.length()];
         dados.readFully(assinatura);
         if (!ASSINATURA.equals(new String(assinatura, StandardCharsets.US_ASCII)) || dados.readInt() != VERSAO)
            throw invalido();

         int quantidadeEventos = lerQuantidade(dados, MAXIMO_EVENTOS);
         List<EventoExportado> eventos = new ArrayList<>();
         LimitesImportacao limites = new LimitesImportacao(maximoBytesMidias);
         for (int i = 0; i < quantidadeEventos; i++)
            eventos.add(lerEvento(dados, limites));

         if (dados.read() != -1)
            throw invalido();
         return eventos;
      }
      catch (EntradaLimitada.LimiteExcedidoException e)
      {
         throw new ValidacaoException(ARQUIVO_GRANDE);
      }
      catch (EOFException | UTFDataFormatException | IllegalArgumentException e)
      {
         // fim antecipado, texto corrompido ou tipo de mídia desconhecido
         throw invalido();
      }
   }

   private EventoExportado lerEvento(DataInputStream dados, LimitesImportacao limites) throws IOException
   {
      String nome = LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO);
      String data = LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO);
      String local = LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO);
      String descricao = LimitesImportacao.texto(dados.readUTF(), MAXIMO_DESCRICAO);
      EventoExportado evento = new EventoExportado(nome, data, local, descricao.isEmpty() ? null : descricao);

      int quantidadeMidias = lerQuantidade(dados, MAXIMO_MIDIAS_POR_EVENTO);
      for (int i = 0; i < quantidadeMidias; i++)
      {
         TipoMidia tipo = TipoMidia.valueOf(LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO));
         String nomeOriginal = LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO);
         String mime = LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO);
         long tamanho = dados.readLong();
         if (tamanho <= 0 || tamanho > Video.TAMANHO_MAXIMO)
            throw invalido();
         limites.somarMidia(tamanho);
         byte conteudo[] = new byte[(int) tamanho];
         dados.readFully(conteudo);
         evento.getMidias().add(new MidiaExportada(tipo, nomeOriginal, mime, conteudo));
      }

      int quantidadeLogins = lerQuantidade(dados, MAXIMO_COMPARTILHAMENTOS);
      for (int i = 0; i < quantidadeLogins; i++)
      {
         limites.somarCompartilhamento();
         evento.getLoginsCompartilhados().add(LimitesImportacao.texto(dados.readUTF(), MAXIMO_TEXTO));
      }
      return evento;
   }

   private static int lerQuantidade(DataInputStream dados, int maximo) throws IOException
   {
      int quantidade = dados.readInt();
      if (quantidade < 0 || quantidade > maximo)
         throw invalido();
      return quantidade;
   }

   private static ValidacaoException invalido()
   {
      return new ValidacaoException(ARQUIVO_INVALIDO);
   }
}
