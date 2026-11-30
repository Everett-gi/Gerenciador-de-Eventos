package br.edu.faeterj.eventos.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;

class SessaoTest
{
   @Test
   void semUsuarioLancaAcessoNegado()
   {
      Sessao sessao = new Sessao();

      assertThat(sessao.isAutenticado()).isFalse();
      assertThatThrownBy(sessao::getUsuario)
         .isInstanceOf(AcessoNegadoException.class)
         .hasMessage("Sessão encerrada. Entre novamente.");
   }

   @Test
   void iniciarEEncerrar()
   {
      Sessao sessao = new Sessao();
      Usuario autor = new Usuario("Ana", "autor1", Perfil.AUTOR);

      sessao.iniciar(autor);
      assertThat(sessao.isAutenticado()).isTrue();
      assertThat(sessao.getUsuario()).isSameAs(autor);

      sessao.encerrar();
      assertThat(sessao.isAutenticado()).isFalse();
   }
}
