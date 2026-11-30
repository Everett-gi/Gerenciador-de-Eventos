package br.edu.faeterj.eventos.view;

import java.awt.Window;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.componentes.Janelas;

/**
 * Esboço provisório do diálogo "Compartilhamento", substituído na implementação das telas.
 * Contrato: construtor (Window dono, ContextoAplicacao contexto, Evento evento).
 */
public class DialogoCompartilhamento extends JDialog
{
   private static final long serialVersionUID = 1L;

   public DialogoCompartilhamento(Window dono, ContextoAplicacao contexto, Evento evento)
   {
      super(dono, "Compartilhamento", ModalityType.APPLICATION_MODAL);
      setName("dialogoCompartilhamento");
      add(new JLabel("Compartilhamento — em construção", SwingConstants.CENTER));
      Janelas.configurar(this);
      setSize(480, 320);
      setLocationRelativeTo(dono);
   }
}
