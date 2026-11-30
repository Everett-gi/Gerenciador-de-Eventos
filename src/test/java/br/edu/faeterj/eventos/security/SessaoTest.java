package br.edu.faeterj.eventos.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.repository.UsuarioRepository;

class SessaoTest
{
   private UsuarioRepository usuarios;
   private Sessao sessao;
   private Usuario autor;

   @BeforeEach
   void preparar()
   {
      usuarios = mock(UsuarioRepository.class);
      sessao = new Sessao(usuarios);
      autor = usuario(Perfil.AUTOR, true);
      when(usuarios.buscarPorId(2)).thenReturn(Optional.of(usuario(Perfil.AUTOR, true)));
   }

   @Test
   void semUsuarioLancaAcessoNegado()
   {
      assertThat(sessao.isAutenticado()).isFalse();
      assertThatThrownBy(sessao::getUsuario)
         .isInstanceOf(AcessoNegadoException.class)
         .hasMessage("Sessão encerrada. Entre novamente.");
   }

   @Test
   void iniciarEEncerrar()
   {
      sessao.iniciar(autor);
      assertThat(sessao.isAutenticado()).isTrue();
      assertThat(sessao.getUsuario().getLogin()).isEqualTo("autor1");

      sessao.encerrar();
      assertThat(sessao.isAutenticado()).isFalse();
   }

   @Test
   void contaDesativadaDuranteASessaoPerdeOAcesso()
   {
      sessao.iniciar(autor);
      when(usuarios.buscarPorId(2)).thenReturn(Optional.of(usuario(Perfil.AUTOR, false)));

      assertThatThrownBy(sessao::getUsuario)
         .isInstanceOf(AcessoNegadoException.class)
         .hasMessage("Sua conta foi desativada ou removida. Entre novamente.");
      assertThat(sessao.isAutenticado()).isFalse();
   }

   @Test
   void contaRemovidaDuranteASessaoPerdeOAcesso()
   {
      sessao.iniciar(autor);
      when(usuarios.buscarPorId(2)).thenReturn(Optional.empty());

      assertThatThrownBy(sessao::getUsuario).isInstanceOf(AcessoNegadoException.class);
      assertThat(sessao.isAutenticado()).isFalse();
   }

   @Test
   void perfilAlteradoValeNaHora()
   {
      sessao.iniciar(autor);
      when(usuarios.buscarPorId(2)).thenReturn(Optional.of(usuario(Perfil.VISUALIZADOR, true)));

      assertThat(sessao.getUsuario().getPerfil()).isEqualTo(Perfil.VISUALIZADOR);
   }

   private static Usuario usuario(Perfil perfil, boolean ativo)
   {
      Usuario usuario = new Usuario("Ana", "autor1", perfil);
      usuario.setId(2);
      usuario.setAtivo(ativo);
      return usuario;
   }
}
