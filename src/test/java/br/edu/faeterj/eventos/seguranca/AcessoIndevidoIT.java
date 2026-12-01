package br.edu.faeterj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.service.exportacao.ExportadorJson;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * SEG-03 e SEG-04: permissões conferidas no service, com chamadas DIRETAS aos
 * services (sem tela e sem controller), como faria um código que tentasse
 * contornar a interface. Inclui o acesso logo após a revogação.
 */
class AcessoIndevidoIT
{
   @TempDir
   Path pasta;

   private ContextoAplicacao app;
   private Usuario admin;
   private Usuario autor1;
   private Usuario autor2;
   private Usuario visu1;
   private Usuario visu2;
   private Evento principal;
   private Midia video;

   @BeforeEach
   void preparar()
   {
      app = BancoTeste.criarContexto(pasta);
      admin = usuario("admin");
      autor1 = usuario("autor1");
      autor2 = usuario("autor2");
      visu1 = usuario("visu1");
      visu2 = usuario("visu2");
      principal = app.getEventoService().listarDoAutor(autor1, new FiltroEvento(DadosDemo.EVENTO_PRINCIPAL, null, null, null, null)).get(0);
      video = app.getMidiaService().listar(autor1, principal.getId()).stream()
         .filter(midia -> midia.getNomeOriginal().endsWith(".mp4")).findFirst().orElseThrow();
   }

   @Test
   void administradorNaoAcessaConteudoDeEventos()
   {
      negadoComoNaoEncontrado(() -> app.getEventoService().buscarParaVisualizacao(admin, principal.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().listar(admin, principal.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().obterConteudo(admin, video.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().extrairParaArquivoTemporario(admin, video.getId()));
      assertThatThrownBy(() -> app.getEventoService().listarDoAutor(admin, new FiltroEvento())).isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> app.getEventoService().listarCompartilhados(admin, new FiltroEvento())).isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> app.getExportacaoService().exportar(admin, List.of(), new ExportadorJson(), OutputStream.nullOutputStream()))
         .isInstanceOf(AcessoNegadoException.class);
   }

   @Test
   void visualizadorSemCompartilhamentoNaoVeEventoNemMidias()
   {
      negadoComoNaoEncontrado(() -> app.getEventoService().buscarParaVisualizacao(visu2, principal.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().listar(visu2, principal.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().obterConteudo(visu2, video.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().extrairParaArquivoTemporario(visu2, video.getId()));
      assertThat(app.getEventoService().listarCompartilhados(visu2, new FiltroEvento())).extracting(Evento::getNome)
         .doesNotContain(DadosDemo.EVENTO_PRINCIPAL);
   }

   @Test
   void revogacaoValeNaConsultaSeguinteSemReiniciar()
   {
      assertThat(app.getMidiaService().obterConteudo(visu1, video.getId())).isNotEmpty();

      app.getCompartilhamentoService().revogar(autor1, principal.getId(), visu1.getId());

      negadoComoNaoEncontrado(() -> app.getEventoService().buscarParaVisualizacao(visu1, principal.getId()));
      negadoComoNaoEncontrado(() -> app.getMidiaService().obterConteudo(visu1, video.getId()));
      assertThat(app.getEventoService().listarCompartilhados(visu1, new FiltroEvento())).extracting(Evento::getNome)
         .doesNotContain(DadosDemo.EVENTO_PRINCIPAL);
   }

   @Test
   void autorNaoMexeNoEventoDeOutroAutor()
   {
      negadoComoNaoEncontrado(() -> app.getEventoService().atualizar(autor2, principal.getId(), "Invadido", "01/01/2027", "X", null));
      negadoComoNaoEncontrado(() -> app.getEventoService().excluir(autor2, principal.getId()));
      negadoComoNaoEncontrado(() -> app.getCompartilhamentoService().compartilhar(autor2, principal.getId(), visu2.getId()));
      negadoComoNaoEncontrado(() -> app.getCompartilhamentoService().revogar(autor2, principal.getId(), visu1.getId()));
      negadoComoNaoEncontrado(() -> app.getCompartilhamentoService().listar(autor2, principal.getId()));
      assertThatThrownBy(() -> app.getMidiaService().remover(autor2, video.getId())).isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> app.getMidiaService().adicionar(autor2, principal.getId(), "x.mp4", new byte[] { 0, 0, 0, 0x18, 'f', 't', 'y', 'p' }))
         .isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> app.getExportacaoService().exportar(autor2, List.of(principal.getId()), new ExportadorJson(), OutputStream.nullOutputStream()))
         .isInstanceOf(NaoEncontradoException.class);

      assertThat(app.getEventoService().buscarParaVisualizacao(autor1, principal.getId()).getNome()).isEqualTo(DadosDemo.EVENTO_PRINCIPAL);
      assertThat(app.getMidiaService().listar(autor1, principal.getId())).hasSize(3);
   }

   @Test
   void visualizadorEAutorNaoGerenciamUsuarios()
   {
      for (Usuario semPermissao : new Usuario[] { autor1, visu1 })
      {
         assertThatThrownBy(() -> app.getUsuarioService().listar(semPermissao, new FiltroUsuario())).isInstanceOf(AcessoNegadoException.class);
         assertThatThrownBy(() -> app.getUsuarioService().criar(semPermissao, "X", "xxx", Perfil.ADMINISTRADOR, "12345678".toCharArray()))
            .isInstanceOf(AcessoNegadoException.class);
         assertThatThrownBy(() -> app.getUsuarioService().alterarSituacao(semPermissao, admin.getId(), false))
            .isInstanceOf(AcessoNegadoException.class);
         assertThatThrownBy(() -> app.getUsuarioService().redefinirSenha(semPermissao, admin.getId(), "12345678".toCharArray()))
            .isInstanceOf(AcessoNegadoException.class);
      }
      assertThatThrownBy(() -> app.getEventoService().criar(visu1, "Intruso", "01/01/2027", "Rio", null))
         .isInstanceOf(AcessoNegadoException.class);
   }

   @Test
   void respostaParaEventoProibidoIgualAEventoInexistente()
   {
      String proibido = mensagem(() -> app.getEventoService().buscarParaVisualizacao(visu2, principal.getId()));
      String inexistente = mensagem(() -> app.getEventoService().buscarParaVisualizacao(visu2, 999999));

      assertThat(proibido).isEqualTo(inexistente).isEqualTo("Evento não encontrado.");
   }

   private Usuario usuario(String login)
   {
      return app.getUsuarioRepository().buscarPorLogin(login).orElseThrow();
   }

   private static void negadoComoNaoEncontrado(org.assertj.core.api.ThrowableAssert.ThrowingCallable chamada)
   {
      assertThatThrownBy(chamada).isInstanceOf(NaoEncontradoException.class);
   }

   private static String mensagem(org.assertj.core.api.ThrowableAssert.ThrowingCallable chamada)
   {
      try
      {
         chamada.call();
         return null;
      }
      catch (Throwable erro)
      {
         return erro.getMessage();
      }
   }
}
