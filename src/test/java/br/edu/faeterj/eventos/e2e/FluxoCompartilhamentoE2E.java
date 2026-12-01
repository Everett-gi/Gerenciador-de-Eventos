package br.edu.faeterj.eventos.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.edt.GuiActionRunner;
import org.assertj.swing.finder.JFileChooserFinder;
import org.assertj.swing.finder.JOptionPaneFinder;
import org.assertj.swing.finder.WindowFinder;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.assertj.swing.fixture.JFileChooserFixture;
import org.assertj.swing.fixture.JTableFixture;
import org.assertj.swing.timing.Condition;
import org.assertj.swing.timing.Pause;
import org.assertj.swing.timing.Timeout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.view.TelaLogin;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Teste de ponta a ponta pela interface gráfica (guia 13.4), com AssertJ Swing:
 * o robô clica e digita nas telas de verdade, num banco temporário.
 *
 * 1. autor1 cria um evento e anexa uma imagem; 2. compartilha com visu1;
 * 3. visu1 vê o evento e abre os detalhes; 4. visu2 não vê;
 * 5. autor1 revoga e visu1 deixa de ver.
 *
 * Executar com: mvn verify -Pe2e (precisa de tela; o mouse é usado pelo teste).
 */
class FluxoCompartilhamentoE2E
{
   private static final String EVENTO = "Churrasco da turma E2E";
   private static final Timeout ESPERA = Timeout.timeout(20000);

   @TempDir
   Path pasta;

   private Robot robo;
   private ContextoAplicacao contexto;

   @BeforeEach
   void abrirAplicacao()
   {
      contexto = BancoTeste.criarContexto(pasta.resolve("dados"));
      robo = BasicRobot.robotWithNewAwtHierarchy();
      robo.settings().delayBetweenEvents(40);
      TelaLogin login = GuiActionRunner.execute(() ->
      {
         Tema.aplicar();
         return new TelaLogin(contexto);
      });
      new FrameFixture(robo, login).show();
   }

   @AfterEach
   void fechar()
   {
      robo.cleanUp();
   }

   @Test
   void compartilharVerERevogarPelaInterface() throws Exception
   {
      File imagem = criarImagem();

      // 1. autor1 cria o evento e anexa uma imagem
      FrameFixture principal = entrar("autor1");
      principal.button("botaoNovoEvento").click();
      DialogFixture dialogoEvento = WindowFinder.findDialog("dialogoEvento").withTimeout(10000).using(robo);
      dialogoEvento.textBox("campoNomeEvento").setText(EVENTO);
      definirTexto(dialogoEvento, "campoDataEvento", "20/12/2026");
      dialogoEvento.textBox("campoLocalEvento").setText("Niterói");
      dialogoEvento.textBox("campoDescricaoEvento").setText("Criado pelo teste de interface.");
      dialogoEvento.button("botaoSalvarEvento").click();
      esperarTarefas();
      assertThat(nomes(principal.table("tabelaEventos"))).contains(EVENTO);

      selecionar(principal.table("tabelaEventos"), EVENTO);
      principal.button("botaoMidias").click();
      DialogFixture midias = WindowFinder.findDialog("dialogoMidias").withTimeout(10000).using(robo);
      midias.button("botaoAdicionarMidia").click();
      JFileChooserFixture seletor = JFileChooserFinder.findFileChooser().withTimeout(10000).using(robo);
      seletor.setCurrentDirectory(imagem.getParentFile());
      seletor.selectFile(imagem);
      seletor.approve();
      esperarTarefas();
      JOptionPaneFinder.findOptionPane().withTimeout(15000).using(robo).okButton().click();
      assertThat(midias.list("listaMiniaturas").contents()).hasSize(1);
      midias.button("botaoFecharMidias").click();

      // 2. compartilha com visu1
      selecionar(principal.table("tabelaEventos"), EVENTO);
      principal.button("botaoCompartilhar").click();
      DialogFixture compartilhar = WindowFinder.findDialog("dialogoCompartilhamento").withTimeout(10000).using(robo);
      compartilhar.comboBox("comboDisponiveis").selectItem(Pattern.compile(".*visu1.*"));
      compartilhar.button("botaoConceder").click();
      esperarTarefas();
      assertThat(compartilhar.table("tabelaComAcesso").contents()).hasNumberOfRows(1);
      compartilhar.button("botaoFecharCompartilhamento").click();
      sair(principal);

      // 3. visu1 vê o evento e abre os detalhes, com a imagem
      principal = entrar("visu1");
      assertThat(nomes(principal.table("tabelaCompartilhados"))).contains(EVENTO);
      selecionar(principal.table("tabelaCompartilhados"), EVENTO);
      principal.button("botaoDetalhesCompartilhado").click();
      DialogFixture detalhes = WindowFinder.findDialog("dialogoDetalhes").withTimeout(10000).using(robo);
      detalhes.label("rotuloNomeDetalhes").requireText(EVENTO);
      assertThat(detalhes.list("listaMiniaturas").contents()).hasSize(1);
      detalhes.button("botaoFecharDetalhes").click();
      sair(principal);

      // 4. visu2 não vê
      principal = entrar("visu2");
      assertThat(nomes(principal.table("tabelaCompartilhados"))).doesNotContain(EVENTO);
      sair(principal);

      // 5. autor1 revoga; visu1 deixa de ver
      principal = entrar("autor1");
      selecionar(principal.table("tabelaEventos"), EVENTO);
      principal.button("botaoCompartilhar").click();
      compartilhar = WindowFinder.findDialog("dialogoCompartilhamento").withTimeout(10000).using(robo);
      compartilhar.table("tabelaComAcesso").selectRows(0);
      compartilhar.button("botaoRevogar").click();
      JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo).buttonWithText("Sim").click();
      esperarTarefas();
      // sem ninguém com acesso, o diálogo troca a tabela pelo aviso de lista vazia
      compartilhar.label("rotuloSemAcessos").requireVisible();
      compartilhar.button("botaoFecharCompartilhamento").click();
      sair(principal);

      principal = entrar("visu1");
      assertThat(nomes(principal.table("tabelaCompartilhados"))).doesNotContain(EVENTO);
      sair(principal);
   }

   private FrameFixture entrar(String login)
   {
      FrameFixture tela = WindowFinder.findFrame("telaLogin").withTimeout(15000).using(robo);
      tela.textBox("campoLogin").setText(login);
      tela.textBox("campoSenha").setText(DadosDemo.SENHA_DEMO);
      tela.button("botaoEntrar").click();
      FrameFixture principal = WindowFinder.findFrame("telaPrincipal").withTimeout(15000).using(robo);
      esperarTarefas();
      return principal;
   }

   private void sair(FrameFixture principal)
   {
      principal.button("botaoSair").click();
      esperarTarefas();
   }

   /** Espera as operações em segundo plano (SwingWorker) terminarem e a tela se acalmar. */
   private void esperarTarefas()
   {
      Pause.pause(new Condition("tarefas em segundo plano terminarem")
      {
         @Override
         public boolean test()
         {
            return Tarefa.emAndamento() == 0;
         }
      }, ESPERA);
      robo.waitForIdle();
   }

   private void definirTexto(DialogFixture dialogo, String campo, String texto)
   {
      javax.swing.JFormattedTextField alvo = (javax.swing.JFormattedTextField) dialogo.textBox(campo).target();
      GuiActionRunner.execute(() -> alvo.setText(texto));
   }

   private static java.util.List<String> nomes(JTableFixture tabela)
   {
      java.util.List<String> nomes = new java.util.ArrayList<>();
      for (String linha[] : tabela.contents())
         nomes.add(linha[0]);
      return nomes;
   }

   private static void selecionar(JTableFixture tabela, String nome)
   {
      String linhas[][] = tabela.contents();
      for (int i = 0; i < linhas.length; i++)
      {
         if (linhas[i][0].equals(nome))
         {
            tabela.selectRows(i);
            return;
         }
      }
      throw new AssertionError("Linha não encontrada: " + nome);
   }

   private File criarImagem() throws Exception
   {
      File arquivo = pasta.resolve("churrasco.png").toFile();
      BufferedImage imagem = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
      java.awt.Graphics2D g = imagem.createGraphics();
      g.setPaint(new java.awt.GradientPaint(0, 0, java.awt.Color.ORANGE, 320, 200, java.awt.Color.RED));
      g.fillRect(0, 0, 320, 200);
      g.dispose();
      ImageIO.write(imagem, "png", arquivo);
      return arquivo;
   }
}
