package br.edu.faeterj.eventos.controller;

import java.util.List;

import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.UsuarioService;

/**
 * Ações das telas de usuários e de "Minha conta". Repassa o usuário da sessão
 * ao service, que decide as permissões.
 */
public class UsuarioController
{
   private UsuarioService servico;
   private Sessao sessao;

   public UsuarioController(UsuarioService servico, Sessao sessao)
   {
      this.servico = servico;
      this.sessao = sessao;
   }

   public List<Usuario> listar(String nome, String login, Perfil perfil)
   {
      return servico.listar(sessao.getUsuario(), new FiltroUsuario(nome, login, perfil));
   }

   public Usuario buscar(int id)
   {
      return servico.buscar(sessao.getUsuario(), id);
   }

   public Usuario criar(String nome, String login, Perfil perfil, char senha[])
   {
      return servico.criar(sessao.getUsuario(), nome, login, perfil, senha);
   }

   public Usuario atualizar(int id, String nome, String login, Perfil perfil)
   {
      return servico.atualizar(sessao.getUsuario(), id, nome, login, perfil);
   }

   public void excluir(int id)
   {
      servico.excluir(sessao.getUsuario(), id);
   }

   public void alterarSituacao(int id, boolean ativo)
   {
      servico.alterarSituacao(sessao.getUsuario(), id, ativo);
   }

   public void redefinirSenha(int id, char novaSenha[])
   {
      servico.redefinirSenha(sessao.getUsuario(), id, novaSenha);
   }

   public void alterarPropriaSenha(char senhaAtual[], char novaSenha[])
   {
      servico.alterarPropriaSenha(sessao.getUsuario(), senhaAtual, novaSenha);
   }

   public Usuario alterarProprioNome(String nome)
   {
      return servico.alterarProprioNome(sessao.getUsuario(), nome);
   }
}
