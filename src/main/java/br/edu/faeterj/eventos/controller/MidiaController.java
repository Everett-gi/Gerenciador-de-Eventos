package br.edu.faeterj.eventos.controller;

import java.nio.file.Path;
import java.util.List;

import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.MidiaService;

/**
 * Ações das telas de mídias e de detalhes do evento.
 */
public class MidiaController
{
   private MidiaService servico;
   private Sessao sessao;

   public MidiaController(MidiaService servico, Sessao sessao)
   {
      this.servico = servico;
      this.sessao = sessao;
   }

   public List<Midia> listar(int eventoId)
   {
      return servico.listar(sessao.getUsuario(), eventoId);
   }

   public Midia adicionar(int eventoId, Path arquivo)
   {
      return servico.adicionar(sessao.getUsuario(), eventoId, arquivo);
   }

   public void remover(int midiaId)
   {
      servico.remover(sessao.getUsuario(), midiaId);
   }

   public byte[] obterConteudo(int midiaId)
   {
      return servico.obterConteudo(sessao.getUsuario(), midiaId);
   }

   /** Extrai a mídia para um arquivo temporário, para abrir no player do sistema. */
   public Path prepararReproducao(int midiaId)
   {
      return servico.extrairParaArquivoTemporario(sessao.getUsuario(), midiaId);
   }
}
