package br.edu.faeterj.eventos.view.componentes;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Painel de formulário em duas colunas (rótulo e campo), com espaçamento
 * padrão e o rótulo ligado ao campo (acessibilidade e atalho de teclado).
 */
public class Formulario extends JPanel
{
   private static final long serialVersionUID = 1L;

   private int linha;

   public Formulario()
   {
      super(new GridBagLayout());
      setOpaque(false);
   }

   /** Linha com rótulo e campo; o caractere do mnemônico é a letra sublinhada (0 = nenhum). */
   public JLabel adicionar(String rotulo, JComponent campo, char mnemonico)
   {
      JLabel etiqueta = new JLabel(rotulo);
      etiqueta.setLabelFor(campo);
      if (mnemonico != 0)
         etiqueta.setDisplayedMnemonic(mnemonico);

      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = linha;
      c.anchor = GridBagConstraints.NORTHWEST;
      c.insets = new Insets(8, 0, 4, Tema.ESPACO);
      add(etiqueta, c);

      c = new GridBagConstraints();
      c.gridx = 1;
      c.gridy = linha;
      c.weightx = 1;
      c.fill = GridBagConstraints.HORIZONTAL;
      c.insets = new Insets(4, 0, 4, 0);
      add(campo, c);
      linha++;
      return etiqueta;
   }

   /** Linha que cresce na vertical (áreas de texto). */
   public JLabel adicionarExpansivel(String rotulo, JComponent campo, char mnemonico)
   {
      JLabel etiqueta = adicionar(rotulo, campo, mnemonico);
      GridBagLayout layout = (GridBagLayout) getLayout();
      GridBagConstraints c = layout.getConstraints(campo);
      c.weighty = 1;
      c.fill = GridBagConstraints.BOTH;
      layout.setConstraints(campo, c);
      return etiqueta;
   }
}
