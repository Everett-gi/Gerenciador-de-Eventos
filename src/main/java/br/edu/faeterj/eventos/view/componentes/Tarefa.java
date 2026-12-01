package br.edu.faeterj.eventos.view.componentes;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Executa uma operação demorada (login com PBKDF2, mídias, vídeo, exportação,
 * importação) fora da thread de eventos do Swing, com cursor de espera e o
 * componente de origem desabilitado (evita clique duplo).
 */
public final class Tarefa
{
   private static final AtomicInteger EM_ANDAMENTO = new AtomicInteger();

   private Tarefa()
   {
   }

   /** Quantidade de tarefas em execução (usado pelos testes de interface para esperar). */
   public static int emAndamento()
   {
      return EM_ANDAMENTO.get();
   }

   /** Erros são mostrados por Mensagens.erro. */
   public static <T> void executar(Component origem, Callable<T> trabalho, Consumer<T> aoConcluir)
   {
      Window janela = janelaDe(origem);
      executarComErro(origem, trabalho, aoConcluir, erro -> Mensagens.erro(janela, erro));
   }

   /** Erros (já desembrulhados) vão para aoFalhar, na thread de eventos. */
   public static <T> void executarComErro(Component origem, Callable<T> trabalho, Consumer<T> aoConcluir,
                                          Consumer<Throwable> aoFalhar)
   {
      Window janela = janelaDe(origem);
      boolean desabilitar = origem != null && !(origem instanceof Window) && origem.isEnabled();
      if (desabilitar)
         origem.setEnabled(false);
      Cursor anterior = janela != null ? janela.getCursor() : null;
      if (janela != null)
         janela.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
      EM_ANDAMENTO.incrementAndGet();

      new SwingWorker<T, Void>()
      {
         @Override
         protected T doInBackground() throws Exception
         {
            return trabalho.call();
         }

         @Override
         protected void done()
         {
            // o trabalho em segundo plano acabou: libera a tela antes dos callbacks,
            // que podem abrir diálogos modais (resumo, erro)
            if (desabilitar)
               origem.setEnabled(true);
            if (janela != null)
               janela.setCursor(anterior);
            EM_ANDAMENTO.decrementAndGet();
            try
            {
               T resultado = get();
               if (aoConcluir != null)
                  aoConcluir.accept(resultado);
            }
            catch (ExecutionException e)
            {
               aoFalhar.accept(e.getCause() != null ? e.getCause() : e);
            }
            catch (InterruptedException e)
            {
               Thread.currentThread().interrupt();
            }
            catch (RuntimeException e)
            {
               aoFalhar.accept(e);
            }
         }
      }.execute();
   }

   private static Window janelaDe(Component origem)
   {
      if (origem instanceof Window propria)
         return propria;
      return origem == null ? null : SwingUtilities.getWindowAncestor(origem);
   }
}
