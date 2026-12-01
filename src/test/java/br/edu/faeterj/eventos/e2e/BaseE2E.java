package br.edu.faeterj.eventos.e2e;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.text.JTextComponent;

import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.edt.GuiActionRunner;
import org.assertj.swing.finder.WindowFinder;
import org.assertj.swing.fixture.FrameFixture;
import org.assertj.swing.fixture.JTableFixture;
import org.assertj.swing.timing.Condition;
import org.assertj.swing.timing.Pause;
import org.assertj.swing.timing.Timeout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.view.TelaLogin;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Base dos testes de ponta a ponta pela interface (AssertJ Swing): abre a tela de
 * login sobre um banco temporário com os dados de demonstração e oferece as ações
 * comuns (entrar, sair, esperar tarefas em segundo plano, ler e selecionar linhas).
 */
abstract class BaseE2E
{
   protected static final Timeout ESPERA = Timeout.timeout(20000);

   @TempDir
   protected Path pasta;

   protected Robot robo;
   protected ContextoAplicacao contexto;

   /**
    * Toda janela aberta durante o teste fica por cima das outras do sistema: se outro
    * programa estiver em primeiro plano (ex.: a janela do assistente), os cliques do
    * robô cairiam nele em vez de na tela testada.
    */
   private final AWTEventListener janelasPorCima = evento ->
   {
      if (evento.getID() == WindowEvent.WINDOW_OPENED && evento.getSource() instanceof Window janela)
         janela.setAlwaysOnTop(true);
   };

   @BeforeEach
   void abrirAplicacao()
   {
      contexto = BancoTeste.criarContexto(pasta.resolve("dados"));
      robo = BasicRobot.robotWithNewAwtHierarchy();
      robo.settings().delayBetweenEvents(40);
      Toolkit.getDefaultToolkit().addAWTEventListener(janelasPorCima, AWTEvent.WINDOW_EVENT_MASK);
      TelaLogin login = GuiActionRunner.execute(() ->
      {
         Tema.aplicar();
         return new TelaLogin(contexto);
      });
      new FrameFixture(robo, login).show();
      GuiActionRunner.execute(() -> login.setAlwaysOnTop(true));
   }

   @AfterEach
   void fechar()
   {
      Toolkit.getDefaultToolkit().removeAWTEventListener(janelasPorCima);
      if (robo != null)
         robo.cleanUp();
   }

   protected FrameFixture entrar(String login)
   {
      FrameFixture tela = WindowFinder.findFrame("telaLogin").withTimeout(15000).using(robo);
      tela.textBox("campoLogin").setText(login);
      tela.textBox("campoSenha").setText(DadosDemo.SENHA_DEMO);
      tela.button("botaoEntrar").click();
      FrameFixture principal = WindowFinder.findFrame("telaPrincipal").withTimeout(15000).using(robo);
      esperarTarefas();
      return principal;
   }

   protected void sair(FrameFixture principal)
   {
      principal.button("botaoSair").click();
      esperarTarefas();
   }

   /** Espera as operações em segundo plano (SwingWorker) terminarem e a tela se acalmar. */
   protected void esperarTarefas()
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

   /** Preenche um campo de texto encontrado pelo nome em qualquer janela aberta (inclusive JOptionPane). */
   protected void preencher(String nome, String texto)
   {
      JTextComponent campo = robo.finder().findByName(nome, JTextComponent.class, true);
      GuiActionRunner.execute(() -> campo.setText(texto));
   }

   protected static List<String> coluna(JTableFixture tabela, int coluna)
   {
      List<String> valores = new ArrayList<>();
      for (String linha[] : tabela.contents())
         valores.add(linha[coluna]);
      return valores;
   }

   protected static int linhaCom(JTableFixture tabela, int coluna, String valor)
   {
      String linhas[][] = tabela.contents();
      for (int i = 0; i < linhas.length; i++)
      {
         if (linhas[i][coluna].equals(valor))
            return i;
      }
      throw new AssertionError("Linha não encontrada: " + valor);
   }
}
