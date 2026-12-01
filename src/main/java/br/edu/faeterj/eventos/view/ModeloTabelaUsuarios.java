package br.edu.faeterj.eventos.view;

import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.ModeloTabela;

/** Modelo da tabela de usuários: Nome, Login, Perfil, Situação e Criado em. */
public class ModeloTabelaUsuarios extends ModeloTabela<Usuario>
{
   private static final long serialVersionUID = 1L;

   public static final int COLUNA_SITUACAO = 3;

   public ModeloTabelaUsuarios()
   {
      super("Nome", "Login", "Perfil", "Situação", "Criado em");
   }

   @Override
   protected Object valor(Usuario usuario, int coluna)
   {
      switch (coluna)
      {
         case 0:
            return usuario.getNome();
         case 1:
            return usuario.getLogin();
         case 2:
            return usuario.getPerfil().getDescricao();
         case COLUNA_SITUACAO:
            return usuario.isAtivo() ? "Ativo" : "Inativo";
         default:
            return Formatos.dataHora(usuario.getCriadoEm());
      }
   }
}
