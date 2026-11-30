import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.DialogoCompartilhamento;
import br.edu.faeterj.eventos.view.DialogoDetalhesEvento;
import br.edu.faeterj.eventos.view.DialogoMidias;
import br.edu.faeterj.eventos.view.DialogoMinhaConta;
import br.edu.faeterj.eventos.view.DialogoSobre;
import br.edu.faeterj.eventos.view.JanelaSplash;
import br.edu.faeterj.eventos.view.TelaLogin;
import br.edu.faeterj.eventos.view.TelaPrincipal;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Ferramenta de desenvolvimento: abre as telas com os dados de demonstração
 * (num banco temporário) e grava uma imagem PNG de cada uma, para conferência
 * visual e para a documentação. Não faz parte do produto.
 *
 * Uso, da raiz do projeto, depois de "mvn package":
 *    java -cp target/gerenciador-eventos.jar scripts/CapturarTelas.java docs/imagens/telas
 */
public class CapturarTelas
{
   private static Path destino;

   public static void main(String args[]) throws Exception
   {
      destino = Path.of(args.length > 0 ? args[0] : "docs/imagens/telas");
      Files.createDirectories(destino);
      Path dados = Files.createTempDirectory("capturas-eventos");
      ContextoAplicacao contexto = new ContextoAplicacao(new Configuracao(dados, 1000));
      contexto.inicializarBanco(true);

      SwingUtilities.invokeAndWait(Tema::aplicar);
      capturar("01-splash", () -> new JanelaSplash());
      capturar("02-login", () -> new TelaLogin(contexto));

      entrar(contexto, "admin");
      capturar("03-principal-administrador", () -> new TelaPrincipal(contexto));
      capturar("04-minha-conta", () -> new DialogoMinhaConta(null, contexto, null));
      capturar("05-sobre", () -> new DialogoSobre(null));
      contexto.getLoginController().sair();

      entrar(contexto, "autor1");
      capturar("06-principal-autor", () -> new TelaPrincipal(contexto));
      Evento principal = contexto.getEventoController().listarMeusEventos(DadosDemo.EVENTO_PRINCIPAL, null, null, null).get(0);
      capturar("07-midias-do-evento", () -> new DialogoMidias(null, contexto, principal));
      capturar("08-compartilhamento", () -> new DialogoCompartilhamento(null, contexto, principal));
      capturar("09-detalhes-autor", () -> new DialogoDetalhesEvento(null, contexto, principal.getId()));
      contexto.getLoginController().sair();

      entrar(contexto, "visu1");
      capturar("10-principal-visualizador", () -> new TelaPrincipal(contexto));
      capturar("11-detalhes-visualizador", () -> new DialogoDetalhesEvento(null, contexto, principal.getId()));
      contexto.getLoginController().sair();

      entrar(contexto, "visu2");
      capturar("12-principal-visu2-sem-o-evento-principal", () -> new TelaPrincipal(contexto));
      System.exit(0);
   }

   private static void entrar(ContextoAplicacao contexto, String login)
   {
      contexto.getLoginController().entrar(login, DadosDemo.SENHA_DEMO.toCharArray());
   }

   private static void capturar(String nome, Supplier<Window> fabrica) throws Exception
   {
      Window janela[] = new Window[1];
      SwingUtilities.invokeAndWait(() ->
      {
         janela[0] = fabrica.get();
         if (janela[0] instanceof JDialog dialogo)
            dialogo.setModal(false);
         janela[0].setVisible(true);
      });
      esperar();
      SwingUtilities.invokeAndWait(() ->
      {
         Component raiz = ((RootPaneContainer) janela[0]).getRootPane();
         BufferedImage imagem = new BufferedImage(raiz.getWidth(), raiz.getHeight(), BufferedImage.TYPE_INT_RGB);
         Graphics2D g = imagem.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         raiz.paint(g);
         g.dispose();
         try
         {
            ImageIO.write(imagem, "png", new File(destino.toFile(), nome + ".png"));
         }
         catch (Exception e)
         {
            throw new IllegalStateException(e);
         }
         if (janela[0] instanceof JFrame quadro)
            quadro.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
         janela[0].dispose();
      });
      System.out.println("capturada: " + nome);
   }

   /** Espera as tarefas em segundo plano e a fila de eventos esvaziarem. */
   private static void esperar() throws Exception
   {
      for (int i = 0; i < 100 && Tarefa.emAndamento() > 0; i++)
         Thread.sleep(50);
      Thread.sleep(400);
      SwingUtilities.invokeAndWait(() -> { });
   }
}
