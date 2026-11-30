package br.edu.faeterj.eventos.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.EventoRepository;

/**
 * Regras de eventos (guia 7.4). O autor vem sempre da sessão. Quem não pode ver
 * ou alterar um evento recebe "Evento não encontrado.", para não confirmar que
 * um evento privado existe.
 */
public class EventoService
{
   public static final String FORMATO_DATA = "dd/MM/uuuu";
   public static final int TAMANHO_MAXIMO_NOME = 120;
   public static final int TAMANHO_MAXIMO_LOCAL = 120;
   public static final int TAMANHO_MAXIMO_DESCRICAO = 2000;
   public static final int ANO_MINIMO = 1900;
   public static final int ANO_MAXIMO = 2100;
   public static final String NAO_ENCONTRADO = "Evento não encontrado.";

   /** STRICT rejeita datas impossíveis como 31/02 (o modo padrão ajustaria para 28/02). */
   private static final DateTimeFormatter FORMATADOR =
      DateTimeFormatter.ofPattern(FORMATO_DATA).withResolverStyle(ResolverStyle.STRICT);

   private EventoRepository eventos;
   private AutorizacaoService autorizacao;

   public EventoService(EventoRepository eventos, AutorizacaoService autorizacao)
   {
      this.eventos = eventos;
      this.autorizacao = autorizacao;
   }

   /** Converte dd/mm/aaaa, rejeitando datas inexistentes e fora de 1900–2100. */
   public static LocalDate converterData(String texto)
   {
      String limpo = texto == null ? "" : texto.trim();
      if (limpo.isEmpty())
         throw new ValidacaoException("Informe a data do evento.");
      LocalDate data;
      try
      {
         data = LocalDate.parse(limpo, FORMATADOR);
      }
      catch (DateTimeException e)
      {
         throw new ValidacaoException("Data inválida. Use o formato dd/mm/aaaa.");
      }
      validarAno(data);
      return data;
   }

   /** Para filtros: campo vazio (ou só a máscara "__/__/____") significa "sem data". */
   public static LocalDate converterDataOpcional(String texto)
   {
      if (texto == null || texto.replaceAll("[\\s/_]", "").isEmpty())
         return null;
      return converterData(texto);
   }

   public static String formatarData(LocalDate data)
   {
      return data == null ? "" : data.format(FORMATADOR);
   }

   /** Valida os campos de um evento (também usado na importação). */
   public void validar(String nome, LocalDate data, String local, String descricao)
   {
      exigirTexto(nome, "Informe o nome do evento.");
      if (nome.trim().length() > TAMANHO_MAXIMO_NOME)
         throw new ValidacaoException("O nome do evento deve ter no máximo " + TAMANHO_MAXIMO_NOME + " caracteres.");
      if (data == null)
         throw new ValidacaoException("Informe a data do evento.");
      validarAno(data);
      exigirTexto(local, "Informe o local do evento.");
      if (local.trim().length() > TAMANHO_MAXIMO_LOCAL)
         throw new ValidacaoException("O local do evento deve ter no máximo " + TAMANHO_MAXIMO_LOCAL + " caracteres.");
      if (descricao != null && descricao.trim().length() > TAMANHO_MAXIMO_DESCRICAO)
         throw new ValidacaoException("A descrição deve ter no máximo " + TAMANHO_MAXIMO_DESCRICAO + " caracteres.");
   }

   public Evento criar(Usuario atual, String nome, String data, String local, String descricao)
   {
      autorizacao.exigirCriarEvento(atual);
      exigirTexto(nome, "Informe o nome do evento.");
      LocalDate dataValida = converterData(data);
      validar(nome, dataValida, local, descricao);
      Evento evento = new Evento(nome.trim(), dataValida, local.trim(), normalizarDescricao(descricao), atual.getId());
      return eventos.inserir(evento);
   }

   public Evento atualizar(Usuario atual, int eventoId, String nome, String data, String local, String descricao)
   {
      Evento evento = buscarParaAlteracao(atual, eventoId);
      exigirTexto(nome, "Informe o nome do evento.");
      LocalDate dataValida = converterData(data);
      validar(nome, dataValida, local, descricao);
      evento.setNome(nome.trim());
      evento.setData(dataValida);
      evento.setLocal(local.trim());
      evento.setDescricao(normalizarDescricao(descricao));
      eventos.atualizar(evento);
      return evento;
   }

   /** Exclui o evento; mídias e compartilhamentos saem em cascata no banco. */
   public void excluir(Usuario atual, int eventoId)
   {
      buscarParaAlteracao(atual, eventoId);
      eventos.excluir(eventoId);
   }

   public List<Evento> listarDoAutor(Usuario atual, FiltroEvento filtro)
   {
      autorizacao.exigirPerfil(atual, Perfil.AUTOR);
      FiltroEvento valido = validarFiltro(filtro);
      return eventos.listarDoAutor(atual.getId(), valido);
   }

   public List<Evento> listarCompartilhados(Usuario atual, FiltroEvento filtro)
   {
      autorizacao.exigirPerfil(atual, Perfil.VISUALIZADOR);
      FiltroEvento valido = validarFiltro(filtro);
      return eventos.listarCompartilhadosCom(atual.getId(), valido);
   }

   public Evento buscarParaVisualizacao(Usuario atual, int eventoId)
   {
      Evento evento = eventos.buscarPorId(eventoId).orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));
      if (!autorizacao.podeVerEvento(atual, evento))
         throw new NaoEncontradoException(NAO_ENCONTRADO);
      return evento;
   }

   public Evento buscarParaAlteracao(Usuario atual, int eventoId)
   {
      Evento evento = eventos.buscarPorId(eventoId).orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));
      if (!autorizacao.podeAlterarEvento(atual, evento))
         throw new NaoEncontradoException(NAO_ENCONTRADO);
      return evento;
   }

   private static FiltroEvento validarFiltro(FiltroEvento filtro)
   {
      if (filtro == null)
         return new FiltroEvento();
      if (filtro.getDataInicio() != null && filtro.getDataFim() != null
         && filtro.getDataInicio().isAfter(filtro.getDataFim()))
         throw new ValidacaoException("A data inicial não pode ser posterior à data final.");
      return filtro;
   }

   private static void validarAno(LocalDate data)
   {
      if (data.getYear() < ANO_MINIMO || data.getYear() > ANO_MAXIMO)
         throw new ValidacaoException("A data deve estar entre os anos " + ANO_MINIMO + " e " + ANO_MAXIMO + ".");
   }

   private static void exigirTexto(String texto, String mensagem)
   {
      if (texto == null || texto.isBlank())
         throw new ValidacaoException(mensagem);
   }

   private static String normalizarDescricao(String descricao)
   {
      if (descricao == null || descricao.isBlank())
         return null;
      return descricao.trim();
   }
}
