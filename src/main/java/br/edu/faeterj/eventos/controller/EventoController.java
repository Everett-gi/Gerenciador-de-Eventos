package br.edu.faeterj.eventos.controller;

import java.util.List;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.EventoService;

/**
 * Ações das telas de eventos. Converte os campos de filtro digitados (datas em
 * dd/mm/aaaa) e chama o service com o usuário da sessão.
 */
public class EventoController
{
   private EventoService servico;
   private Sessao sessao;

   public EventoController(EventoService servico, Sessao sessao)
   {
      this.servico = servico;
      this.sessao = sessao;
   }

   public List<Evento> listarMeusEventos(String nome, String dataInicio, String dataFim, String local)
   {
      FiltroEvento filtro = new FiltroEvento(nome, EventoService.converterDataOpcional(dataInicio),
         EventoService.converterDataOpcional(dataFim), local, null);
      return servico.listarDoAutor(sessao.getUsuario(), filtro);
   }

   public List<Evento> listarCompartilhados(String nome, String dataInicio, String dataFim, String local, String autor)
   {
      FiltroEvento filtro = new FiltroEvento(nome, EventoService.converterDataOpcional(dataInicio),
         EventoService.converterDataOpcional(dataFim), local, autor);
      return servico.listarCompartilhados(sessao.getUsuario(), filtro);
   }

   public Evento criar(String nome, String data, String local, String descricao)
   {
      return servico.criar(sessao.getUsuario(), nome, data, local, descricao);
   }

   public Evento atualizar(int id, String nome, String data, String local, String descricao)
   {
      return servico.atualizar(sessao.getUsuario(), id, nome, data, local, descricao);
   }

   public void excluir(int id)
   {
      servico.excluir(sessao.getUsuario(), id);
   }

   public Evento buscarParaVisualizacao(int id)
   {
      return servico.buscarParaVisualizacao(sessao.getUsuario(), id);
   }

   public Evento buscarParaAlteracao(int id)
   {
      return servico.buscarParaAlteracao(sessao.getUsuario(), id);
   }
}
