package br.edu.faeterj.eventos.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.text.Collator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.assertj.swing.finder.JFileChooserFinder;
import org.assertj.swing.finder.JOptionPaneFinder;
import org.assertj.swing.finder.WindowFinder;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.assertj.swing.fixture.JFileChooserFixture;
import org.junit.jupiter.api.Test;

/**
 * Teste de ponta a ponta pela interface gráfica (guia 13.4), com AssertJ Swing:
 * o robô clica e digita nas telas de verdade, num banco temporário.
 *
 * 1. autor1 cria um evento e anexa uma imagem e um vídeo; 2. compartilha com visu1;
 * 3. visu1 vê o evento, ordena a lista pelo nome e abre os detalhes; 4. visu2 não vê;
 * 5. autor1 revoga e visu1 deixa de ver. Cada perfil só vê a aba das suas operações.
 *
 * Executar com: mvn verify -Pe2e (precisa de tela; o mouse é usado pelo teste).
 */
class FluxoCompartilhamentoE2E extends BaseE2E
{
   private static final String EVENTO = "Churrasco da turma E2E";

   @Test
   void compartilharVerERevogarPelaInterface() throws Exception
   {
      File imagem = criarImagem();
      File video = copiarVideoDeDemonstracao();

      // 1. autor1 cria o evento e anexa uma imagem e um vídeo
      FrameFixture principal = entrar("autor1");
      principal.tabbedPane("abas").requireTabTitles("Meus eventos");
      principal.button("botaoNovoEvento").click();
      DialogFixture dialogoEvento = WindowFinder.findDialog("dialogoEvento").withTimeout(10000).using(robo);
      dialogoEvento.textBox("campoNomeEvento").setText(EVENTO);
      preencher("campoDataEvento", "20/12/2026");
      dialogoEvento.textBox("campoLocalEvento").setText("Niterói");
      dialogoEvento.textBox("campoDescricaoEvento").setText("Criado pelo teste de interface.");
      dialogoEvento.button("botaoSalvarEvento").click();
      esperarTarefas();
      assertThat(coluna(principal.table("tabelaEventos"), 0)).contains(EVENTO);

      principal.table("tabelaEventos").selectRows(linhaCom(principal.table("tabelaEventos"), 0, EVENTO));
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
      midias.button("botaoAdicionarMidia").click();
      seletor = JFileChooserFinder.findFileChooser().withTimeout(10000).using(robo);
      seletor.setCurrentDirectory(video.getParentFile());
      seletor.selectFile(video);
      seletor.approve();
      esperarTarefas();
      JOptionPaneFinder.findOptionPane().withTimeout(15000).using(robo).okButton().click();
      assertThat(midias.list("listaMiniaturas").contents()).hasSize(2);
      midias.button("botaoFecharMidias").click();

      // 2. compartilha com visu1
      principal.table("tabelaEventos").selectRows(linhaCom(principal.table("tabelaEventos"), 0, EVENTO));
      principal.button("botaoCompartilhar").click();
      DialogFixture compartilhar = WindowFinder.findDialog("dialogoCompartilhamento").withTimeout(10000).using(robo);
      compartilhar.comboBox("comboDisponiveis").selectItem(Pattern.compile(".*visu1.*"));
      compartilhar.button("botaoConceder").click();
      esperarTarefas();
      assertThat(compartilhar.table("tabelaComAcesso").contents()).hasNumberOfRows(1);
      compartilhar.button("botaoFecharCompartilhamento").click();
      sair(principal);

      // 3. visu1 vê o evento, ordena pelo nome e abre os detalhes, com a imagem e o vídeo
      principal = entrar("visu1");
      principal.tabbedPane("abas").requireTabTitles("Eventos compartilhados");
      assertThat(coluna(principal.table("tabelaCompartilhados"), 0)).contains(EVENTO);
      principal.table("tabelaCompartilhados").tableHeader().clickColumn(0);
      List<String> nomes = coluna(principal.table("tabelaCompartilhados"), 0);
      assertThat(nomes).isSortedAccordingTo(Collator.getInstance(Locale.forLanguageTag("pt-BR")));
      principal.table("tabelaCompartilhados").selectRows(linhaCom(principal.table("tabelaCompartilhados"), 0, EVENTO));
      principal.button("botaoDetalhesCompartilhado").click();
      DialogFixture detalhes = WindowFinder.findDialog("dialogoDetalhes").withTimeout(10000).using(robo);
      detalhes.label("rotuloNomeDetalhes").requireText(EVENTO);
      assertThat(detalhes.list("listaMiniaturas").contents()).hasSize(1);
      assertThat(detalhes.list("listaVideos").contents()).hasSize(1);
      detalhes.button("botaoReproduzir").requireEnabled();
      detalhes.button("botaoFecharDetalhes").click();
      sair(principal);

      // 4. visu2 não vê
      principal = entrar("visu2");
      assertThat(coluna(principal.table("tabelaCompartilhados"), 0)).doesNotContain(EVENTO);
      sair(principal);

      // 5. autor1 revoga; visu1 deixa de ver
      principal = entrar("autor1");
      principal.table("tabelaEventos").selectRows(linhaCom(principal.table("tabelaEventos"), 0, EVENTO));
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
      assertThat(coluna(principal.table("tabelaCompartilhados"), 0)).doesNotContain(EVENTO);
      sair(principal);
   }

   private File copiarVideoDeDemonstracao() throws Exception
   {
      File arquivo = pasta.resolve("churrasco.mp4").toFile();
      try (InputStream entrada = getClass().getResourceAsStream("/demo/formatura-video.mp4"))
      {
         Files.write(arquivo.toPath(), entrada.readAllBytes());
      }
      return arquivo;
   }

   private File criarImagem() throws Exception
   {
      File arquivo = pasta.resolve("churrasco.png").toFile();
      BufferedImage imagem = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
      Graphics2D g = imagem.createGraphics();
      g.setPaint(new GradientPaint(0, 0, Color.ORANGE, 320, 200, Color.RED));
      g.fillRect(0, 0, 320, 200);
      g.dispose();
      ImageIO.write(imagem, "png", arquivo);
      return arquivo;
   }
}
