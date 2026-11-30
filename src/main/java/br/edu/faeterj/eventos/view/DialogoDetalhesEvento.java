package br.edu.faeterj.eventos.view;

import java.awt.Window;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.view.componentes.Janelas;

/**
 * Esboço provisório do diálogo "Detalhes do evento", substituído na implementação das telas.
 * Contrato: construtor (Window dono, ContextoAplicacao contexto, int eventoId).
 */
public class DialogoDetalhesEvento extends JDialog
{
   private static final long serialVersionUID = 1L;

   public DialogoDetalhesEvento(Window dono, ContextoAplicacao contexto, int eventoId)
   {
      super(dono, "Detalhes do evento", ModalityType.APPLICATION_MODAL);
      setName("dialogoDetalhes");
      add(new JLabel("Detalhes do evento — em construção", SwingConstants.CENTER));
      Janelas.configurar(this);
      setSize(480, 320);
      setLocationRelativeTo(dono);
   }
}
