package br.edu.faeterj.eventos.view;

import java.awt.Window;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.componentes.Janelas;

/**
 * Esboço provisório do diálogo "Mídias do evento", substituído na implementação das telas.
 * Contrato: construtor (Window dono, ContextoAplicacao contexto, Evento evento).
 */
public class DialogoMidias extends JDialog
{
   private static final long serialVersionUID = 1L;

   public DialogoMidias(Window dono, ContextoAplicacao contexto, Evento evento)
   {
      super(dono, "Mídias do evento", ModalityType.APPLICATION_MODAL);
      setName("dialogoMidias");
      add(new JLabel("Mídias do evento — em construção", SwingConstants.CENTER));
      Janelas.configurar(this);
      setSize(480, 320);
      setLocationRelativeTo(dono);
   }
}
