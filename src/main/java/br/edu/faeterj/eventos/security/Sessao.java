package br.edu.faeterj.eventos.security;

import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;

/**
 * Usuário autenticado na instalação. Os controllers leem o usuário daqui e o
 * repassam aos services, que decidem as permissões. "Sair" encerra a sessão e
 * permite entrar com outra conta na mesma instalação (PDF 3.5).
 */
public class Sessao
{
   private Usuario usuario;

   public synchronized void iniciar(Usuario usuario)
   {
      this.usuario = usuario;
   }

   public synchronized void encerrar()
   {
      this.usuario = null;
   }

   public synchronized boolean isAutenticado()
   {
      return usuario != null;
   }

   public synchronized Usuario getUsuario()
   {
      if (usuario == null)
         throw new AcessoNegadoException("Sessão encerrada. Entre novamente.");
      return usuario;
   }
}
