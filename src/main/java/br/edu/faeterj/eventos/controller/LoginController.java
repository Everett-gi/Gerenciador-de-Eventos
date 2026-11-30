package br.edu.faeterj.eventos.controller;

import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.AutenticacaoService;

/**
 * Entrada e saída do sistema. Guarda o usuário autenticado na sessão, de onde
 * os demais controllers o leem.
 */
public class LoginController
{
   private AutenticacaoService autenticacao;
   private Sessao sessao;

   public LoginController(AutenticacaoService autenticacao, Sessao sessao)
   {
      this.autenticacao = autenticacao;
      this.sessao = sessao;
   }

   public Usuario entrar(String login, char senha[])
   {
      Usuario usuario = autenticacao.autenticar(login, senha);
      sessao.iniciar(usuario);
      return usuario;
   }

   public void sair()
   {
      sessao.encerrar();
   }

   public boolean isAutenticado()
   {
      return sessao.isAutenticado();
   }

   public Usuario getUsuarioLogado()
   {
      return sessao.getUsuario();
   }
}
