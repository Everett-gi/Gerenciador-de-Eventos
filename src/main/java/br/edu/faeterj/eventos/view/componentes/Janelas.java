package br.edu.faeterj.eventos.view.componentes;

import java.awt.Window;
import java.awt.event.KeyEvent;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.KeyStroke;

/**
 * Ajustes comuns a todas as janelas: ícone da aplicação (critério de identidade
 * visual) e, nos diálogos, fechar com a tecla Esc.
 */
public final class Janelas
{
   private Janelas()
   {
   }

   public static void configurar(Window janela)
   {
      janela.setIconImages(Imagens.getIconesAplicacao());
      if (janela instanceof JDialog dialogo)
      {
         dialogo.getRootPane().registerKeyboardAction(evento -> dialogo.dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
      }
   }
}
