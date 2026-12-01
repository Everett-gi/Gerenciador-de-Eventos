package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.controller.UsuarioController;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * Revisão final (achado Important 2), com os dados de demonstração e banco real:
 * autor1 tem 3 eventos e visu1 recebeu 3 compartilhamentos.
 */
class TrocaDePerfilIT
{
   @TempDir
   Path pasta;

   @Test
   void autorComEventosNaoViraVisualizadorEOsEventosContinuamDele()
   {
      ContextoAplicacao contexto = contextoComAdmin();
      UsuarioController usuarios = contexto.getUsuarioController();
      Usuario autor1 = porLogin(usuarios, "autor1");

      assertThatThrownBy(() -> usuarios.atualizar(autor1.getId(), autor1.getNome(), "autor1", Perfil.VISUALIZADOR))
         .isInstanceOf(RegraNegocioException.class)
         .hasMessage(UsuarioService.AUTOR_COM_EVENTOS_PERFIL);
      assertThat(porLogin(usuarios, "autor1").getPerfil()).isEqualTo(Perfil.AUTOR);
   }

   @Test
   void visualizadorQueViraAutorPerdeOsAcessosMesmoVoltandoAoPerfil()
   {
      ContextoAplicacao contexto = contextoComAdmin();
      UsuarioController usuarios = contexto.getUsuarioController();
      Usuario visu1 = porLogin(usuarios, "visu1");

      usuarios.atualizar(visu1.getId(), visu1.getNome(), "visu1", Perfil.AUTOR);
      usuarios.atualizar(visu1.getId(), visu1.getNome(), "visu1", Perfil.VISUALIZADOR);
      contexto.getLoginController().sair();

      contexto.getLoginController().entrar("visu1", DadosDemo.SENHA_DEMO.toCharArray());
      assertThat(contexto.getEventoController().listarCompartilhados("", "", "", "", "")).isEmpty();
   }

   private ContextoAplicacao contextoComAdmin()
   {
      ContextoAplicacao contexto = BancoTeste.criarContexto(pasta);
      contexto.getLoginController().entrar("visu1", DadosDemo.SENHA_DEMO.toCharArray());
      assertThat(contexto.getEventoController().listarCompartilhados("", "", "", "", "")).hasSize(3);
      contexto.getLoginController().sair();
      contexto.getLoginController().entrar("admin", DadosDemo.SENHA_DEMO.toCharArray());
      return contexto;
   }

   private static Usuario porLogin(UsuarioController usuarios, String login)
   {
      List<Usuario> encontrados = usuarios.listar("", login, null);
      return encontrados.stream().filter(u -> u.getLogin().equals(login)).findFirst().orElseThrow();
   }
}
