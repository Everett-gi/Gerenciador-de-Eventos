package br.edu.faeterj.eventos.service;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;

/**
 * Regras centrais de permissão (matriz do PDF 2.4). Todos os services chamam
 * estas regras antes de acessar dados; esconder botões na tela é só conforto.
 * Usuário nulo ou inativo não tem permissão nenhuma.
 */
public class AutorizacaoService
{
   public static final String MENSAGEM_NEGADO = "Operação não permitida para o seu perfil.";

   private CompartilhamentoRepository compartilhamentos;

   public AutorizacaoService(CompartilhamentoRepository compartilhamentos)
   {
      this.compartilhamentos = compartilhamentos;
   }

   public boolean podeGerenciarUsuarios(Usuario usuario)
   {
      return temPerfil(usuario, Perfil.ADMINISTRADOR);
   }

   public boolean podeCriarEvento(Usuario usuario)
   {
      return temPerfil(usuario, Perfil.AUTOR);
   }

   /** Editar, excluir, gerenciar mídias e compartilhar: só o autor dono do evento. */
   public boolean podeAlterarEvento(Usuario usuario, Evento evento)
   {
      return evento != null && temPerfil(usuario, Perfil.AUTOR) && evento.getAutorId() == usuario.getId();
   }

   /**
    * Autor vê os próprios eventos; visualizador vê os compartilhados com ele
    * (consultado no banco a cada chamada, sem cache, para a revogação valer na hora).
    * Administrador não acessa conteúdo de eventos.
    */
   public boolean podeVerEvento(Usuario usuario, Evento evento)
   {
      if (evento == null || !ativo(usuario))
         return false;
      if (usuario.getPerfil() == Perfil.AUTOR)
         return evento.getAutorId() == usuario.getId();
      if (usuario.getPerfil() == Perfil.VISUALIZADOR)
         return compartilhamentos.existe(evento.getId(), usuario.getId());
      return false;
   }

   /** Qualquer usuário ativo pode trocar a própria senha. */
   public boolean podeAlterarPropriaSenha(Usuario usuario)
   {
      return ativo(usuario);
   }

   public void exigirGerenciarUsuarios(Usuario usuario)
   {
      if (!podeGerenciarUsuarios(usuario))
         throw new AcessoNegadoException(MENSAGEM_NEGADO);
   }

   public void exigirCriarEvento(Usuario usuario)
   {
      if (!podeCriarEvento(usuario))
         throw new AcessoNegadoException(MENSAGEM_NEGADO);
   }

   public void exigirPerfil(Usuario usuario, Perfil perfil)
   {
      if (!temPerfil(usuario, perfil))
         throw new AcessoNegadoException(MENSAGEM_NEGADO);
   }

   private static boolean temPerfil(Usuario usuario, Perfil perfil)
   {
      return ativo(usuario) && usuario.getPerfil() == perfil;
   }

   private static boolean ativo(Usuario usuario)
   {
      return usuario != null && usuario.isAtivo();
   }
}
