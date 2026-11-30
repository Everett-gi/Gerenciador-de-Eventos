package br.edu.faeterj.eventos.controller;

import java.util.List;

import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.CompartilhamentoService;

/**
 * Ações da tela de compartilhamento de um evento.
 */
public class CompartilhamentoController
{
   private CompartilhamentoService servico;
   private Sessao sessao;

   public CompartilhamentoController(CompartilhamentoService servico, Sessao sessao)
   {
      this.servico = servico;
      this.sessao = sessao;
   }

   public List<Compartilhamento> listar(int eventoId)
   {
      return servico.listar(sessao.getUsuario(), eventoId);
   }

   public List<Usuario> listarDisponiveis(int eventoId)
   {
      return servico.listarDisponiveis(sessao.getUsuario(), eventoId);
   }

   public void compartilhar(int eventoId, int visualizadorId)
   {
      servico.compartilhar(sessao.getUsuario(), eventoId, visualizadorId);
   }

   public void revogar(int eventoId, int visualizadorId)
   {
      servico.revogar(sessao.getUsuario(), eventoId, visualizadorId);
   }
}
