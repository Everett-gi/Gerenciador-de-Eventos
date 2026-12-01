package br.edu.faeterj.eventos.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.service.RelatorioImportacao;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * Pilha completa sem a tela (controller → service → repository → SQLite):
 * o mesmo roteiro do E2E, útil como plano B e como teste de integração das camadas.
 */
class ControllersIT
{
   @TempDir
   Path pasta;

   private ContextoAplicacao contexto;

   @BeforeEach
   void preparar()
   {
      contexto = BancoTeste.criarContexto(pasta);
   }

   @Test
   void fluxoCompletoDeCompartilhamentoERevogacao() throws Exception
   {
      entrar("autor1");
      Evento novo = contexto.getEventoController().criar("Churrasco da turma", "20/12/2026", "Niterói", "Traga bebida");
      Path imagem = pasta.resolve("churrasco.png");
      ImageIO.write(new BufferedImage(64, 48, BufferedImage.TYPE_INT_RGB), "png", imagem.toFile());
      contexto.getMidiaController().adicionar(novo.getId(), imagem);
      int visu1 = idDoVisualizador(novo, "visu1");
      contexto.getCompartilhamentoController().compartilhar(novo.getId(), visu1);
      sair();

      entrar("visu1");
      assertThat(nomesCompartilhados()).contains("Churrasco da turma");
      assertThat(contexto.getEventoController().buscarParaVisualizacao(novo.getId()).getLocal()).isEqualTo("Niterói");
      assertThat(contexto.getMidiaController().listar(novo.getId())).hasSize(1);
      sair();

      entrar("visu2");
      assertThat(nomesCompartilhados()).doesNotContain("Churrasco da turma");
      assertThatThrownBy(() -> contexto.getEventoController().buscarParaVisualizacao(novo.getId()))
         .isInstanceOf(NaoEncontradoException.class);
      sair();

      entrar("autor1");
      contexto.getCompartilhamentoController().revogar(novo.getId(), visu1);
      sair();

      entrar("visu1");
      assertThat(nomesCompartilhados()).doesNotContain("Churrasco da turma");
      assertThatThrownBy(() -> contexto.getMidiaController().listar(novo.getId()))
         .isInstanceOf(NaoEncontradoException.class);
   }

   @Test
   void contaDesativadaPorOutraInstanciaPerdeOAcessoNaHora()
   {
      // duas instâncias da aplicação abertas sobre o mesmo banco
      ContextoAplicacao outraInstancia = new ContextoAplicacao(contexto.getConfiguracao());
      entrar("autor1");
      int idAutor1 = contexto.getLoginController().getUsuarioLogado().getId();

      outraInstancia.getLoginController().entrar("admin", DadosDemo.SENHA_DEMO.toCharArray());
      outraInstancia.getUsuarioController().alterarSituacao(idAutor1, false);

      assertThatThrownBy(() -> contexto.getEventoController().listarMeusEventos(null, null, null, null))
         .isInstanceOf(AcessoNegadoException.class)
         .hasMessage("Sua conta foi desativada ou removida. Entre novamente.");
      assertThat(contexto.getLoginController().isAutenticado()).isFalse();
   }

   @Test
   void semLoginNenhumControllerFunciona()
   {
      assertThatThrownBy(() -> contexto.getEventoController().listarMeusEventos(null, null, null, null))
         .isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> contexto.getUsuarioController().listar(null, null, null))
         .isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> contexto.getMidiaController().listar(1))
         .isInstanceOf(AcessoNegadoException.class);
   }

   @Test
   void administradorGerenciaUsuariosPeloController()
   {
      entrar("admin");
      Usuario novo = contexto.getUsuarioController().criar("Eva Nunes", "visu3", Perfil.VISUALIZADOR, "Senha@123".toCharArray());

      assertThat(contexto.getUsuarioController().listar("eva", null, null)).extracting(Usuario::getLogin).containsExactly("visu3");
      assertThat(contexto.getUsuarioController().listar(null, null, Perfil.AUTOR)).hasSize(2);

      contexto.getUsuarioController().alterarSituacao(novo.getId(), false);
      sair();
      assertThatThrownBy(() -> contexto.getLoginController().entrar("visu3", "Senha@123".toCharArray()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Login ou senha inválidos.");
   }

   @Test
   void filtrosComDatasEmTexto()
   {
      entrar("autor1");

      List<Evento> deDezembro = contexto.getEventoController().listarMeusEventos(null, "01/12/2026", "31/12/2026", null);

      assertThat(deDezembro).isNotEmpty().allSatisfy(evento -> assertThat(evento.getData().getMonthValue()).isEqualTo(12));
      assertThatThrownBy(() -> contexto.getEventoController().listarMeusEventos(null, "31/02/2026", null, null))
         .isInstanceOf(ValidacaoException.class);
      assertThat(contexto.getEventoController().listarMeusEventos(null, "  /  /    ", "", null)).hasSize(3);
   }

   @Test
   void exportarEImportarPeloControllerEscolheOFormatoPelaExtensao() throws Exception
   {
      entrar("autor1");
      Path json = pasta.resolve("meus-eventos.json");
      Path binario = pasta.resolve("meus-eventos.gevt");
      contexto.getExportacaoController().exportar(List.of(), json);
      contexto.getExportacaoController().exportar(List.of(), binario);
      sair();

      assertThat(Files.readString(json)).startsWith("{");
      assertThat(new String(Files.readAllBytes(binario), 0, 4, "US-ASCII")).isEqualTo("GEVT");

      entrar("autor2");
      RelatorioImportacao relatorio = contexto.getExportacaoController().importar(binario);
      assertThat(relatorio.getEventos()).isEqualTo(3);
      assertThat(relatorio.getMidias()).isEqualTo(5);

      assertThatThrownBy(() -> contexto.getExportacaoController().importar(pasta.resolve("dados.txt")))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Escolha um arquivo .json ou .gevt.");
   }

   @Test
   void minhaContaTrocaSenhaENome()
   {
      entrar("visu2");
      contexto.getUsuarioController().alterarPropriaSenha(DadosDemo.SENHA_DEMO.toCharArray(), "NovaSenha#1".toCharArray());
      contexto.getUsuarioController().alterarProprioNome("Diego R.");
      assertThat(contexto.getLoginController().getUsuarioLogado().getNome()).isEqualTo("Diego R.");
      sair();

      assertThat(contexto.getLoginController().entrar("visu2", "NovaSenha#1".toCharArray()).getNome()).isEqualTo("Diego R.");
   }

   private int idDoVisualizador(Evento evento, String login)
   {
      return contexto.getCompartilhamentoController().listarDisponiveis(evento.getId()).stream()
         .filter(usuario -> usuario.getLogin().equals(login)).findFirst().orElseThrow().getId();
   }

   /**
    * Revisão final: a pessoa confirmou substituir um arquivo; se a exportação falhar, o arquivo
    * antigo continua lá (a gravação vai para um temporário e só no fim toma o lugar dele).
    */
   @Test
   void exportacaoQueFalhaNaoApagaOArquivoQueSeriaSubstituido() throws Exception
   {
      entrar("autor1");
      Path destino = pasta.resolve("backup.json");
      Files.writeString(destino, "backup anterior");

      assertThatThrownBy(() -> contexto.getExportacaoController().exportar(List.of(999999), destino))
         .isInstanceOf(NaoEncontradoException.class);

      assertThat(Files.readString(destino)).isEqualTo("backup anterior");
      try (java.util.stream.Stream<Path> arquivos = Files.list(pasta))
      {
         assertThat(arquivos.map(arquivo -> arquivo.getFileName().toString()))
            .noneMatch(nome -> nome.endsWith(".tmp"));
      }
   }

   private List<String> nomesCompartilhados()
   {
      return contexto.getEventoController().listarCompartilhados(null, null, null, null, null).stream()
         .map(Evento::getNome).toList();
   }

   private void entrar(String login)
   {
      contexto.getLoginController().entrar(login, DadosDemo.SENHA_DEMO.toCharArray());
   }

   private void sair()
   {
      contexto.getLoginController().sair();
   }
}
