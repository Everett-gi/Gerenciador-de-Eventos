package br.edu.faeterj.eventos;

import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.Log;
import br.edu.faeterj.eventos.view.JanelaSplash;
import br.edu.faeterj.eventos.view.TelaLogin;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Ponto de entrada (equivale ao JogoVelha do professor): cria os objetos e
 * orquestra a abertura, sem regra de negócio. Mostra o splash enquanto o banco
 * é preparado fora da thread de eventos e depois abre o login.
 *
 * Opção de linha de comando: --reset-demo apaga o banco e recria os dados de demonstração.
 */
public class App
{
   public static final String OPCAO_RESET_DEMO = "--reset-demo";
   private static final long TEMPO_MINIMO_SPLASH_MS = 1200;
   private static final Logger LOG = Logger.getLogger(App.class.getName());

   public static void main(String args[])
   {
      boolean recriarDemo = Arrays.asList(args).contains(OPCAO_RESET_DEMO);
      Configuracao configuracao = Configuracao.padrao();
      Log.configurar(configuracao.getDiretorioLogs());
      LOG.info("Iniciando o Gerenciador de Eventos " + Configuracao.getVersao() + " (dados em "
         + configuracao.getDiretorioDados() + ")");
      SwingUtilities.invokeLater(() -> iniciar(configuracao, recriarDemo));
   }

   private static void iniciar(Configuracao configuracao, boolean recriarDemo)
   {
      Tema.aplicar();
      JanelaSplash splash = new JanelaSplash();
      splash.setVisible(true);
      splash.setStatus(recriarDemo ? "Recriando os dados de demonstração..." : "Preparando o banco de dados...");

      ContextoAplicacao contexto = new ContextoAplicacao(configuracao);
      Runtime.getRuntime().addShutdownHook(new Thread(() -> contexto.getTemporarios().limpar(), "limpeza-temporarios"));

      new SwingWorker<Void, Void>()
      {
         @Override
         protected Void doInBackground() throws Exception
         {
            long inicio = System.currentTimeMillis();
            contexto.inicializarBanco(recriarDemo);
            contexto.getTemporarios().limpar();
            long restante = TEMPO_MINIMO_SPLASH_MS - (System.currentTimeMillis() - inicio);
            if (restante > 0)
               Thread.sleep(restante);
            return null;
         }

         @Override
         protected void done()
         {
            splash.dispose();
            try
            {
               get();
               new TelaLogin(contexto).setVisible(true);
            }
            catch (InterruptedException e)
            {
               Thread.currentThread().interrupt();
            }
            catch (ExecutionException e)
            {
               LOG.log(Level.SEVERE, "Falha ao iniciar a aplicação", e.getCause());
               JOptionPane.showMessageDialog(null,
                  "Não foi possível iniciar o Gerenciador de Eventos.\nVerifique se a pasta "
                     + configuracao.getDiretorioDados() + " pode ser gravada.\nDetalhes no log: "
                     + configuracao.getDiretorioLogs(),
                  "Erro ao iniciar", JOptionPane.ERROR_MESSAGE);
               System.exit(1);
            }
         }
      }.execute();
   }
}
