package br.edu.faeterj.eventos.security;

import java.util.Optional;

import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.repository.UsuarioRepository;

/**
 * Usuário autenticado na instalação. Os controllers leem o usuário daqui e o
 * repassam aos services, que decidem as permissões. "Sair" encerra a sessão e
 * permite entrar com outra conta na mesma instalação (PDF 3.5).
 *
 * A cada leitura o usuário é recarregado do banco: se a conta foi desativada ou
 * removida (por exemplo, por um administrador em outra instância do programa), a
 * sessão cai na hora; mudança de perfil também vale imediatamente. Nada de
 * permissão fica em cache.
 */
public class Sessao
{
   public static final String MENSAGEM_ENCERRADA = "Sessão encerrada. Entre novamente.";
   public static final String MENSAGEM_CONTA_INVALIDA = "Sua conta foi desativada ou removida. Entre novamente.";

   private UsuarioRepository usuarios;
   private Usuario usuario;

   public Sessao(UsuarioRepository usuarios)
   {
      this.usuarios = usuarios;
   }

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

   /** Usuário autenticado, com os dados atuais do banco. */
   public synchronized Usuario getUsuario()
   {
      if (usuario == null)
         throw new AcessoNegadoException(MENSAGEM_ENCERRADA);

      Optional<Usuario> atual = usuarios.buscarPorId(usuario.getId());
      if (atual.isEmpty() || !atual.get().isAtivo())
      {
         usuario = null;
         throw new AcessoNegadoException(MENSAGEM_CONTA_INVALIDA);
      }
      usuario = atual.get();
      return usuario;
   }
}
