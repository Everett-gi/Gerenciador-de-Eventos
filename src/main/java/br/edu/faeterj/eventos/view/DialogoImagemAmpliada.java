package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Janelas;

/**
 * Imagem em tamanho real, com rolagem, ou ajustada à janela.
 */
public final class DialogoImagemAmpliada extends JDialog
{
   private static final long serialVersionUID = 1L;

   private BufferedImage imagem;
   private JLabel rotuloImagem;
   private JScrollPane rolagem;

   public DialogoImagemAmpliada(Window dono, String titulo, byte conteudo[])
   {
      super(dono, titulo, ModalityType.APPLICATION_MODAL);
      setName("dialogoImagemAmpliada");
      imagem = decodificar(conteudo);

      rotuloImagem = new JLabel(new ImageIcon(imagem));
      rotuloImagem.setName("rotuloImagemAmpliada");
      rotuloImagem.setHorizontalAlignment(SwingConstants.CENTER);
      rolagem = new JScrollPane(rotuloImagem);
      rolagem.getVerticalScrollBar().setUnitIncrement(24);
      rolagem.getHorizontalScrollBar().setUnitIncrement(24);

      JCheckBox ajustar = new JCheckBox("Ajustar à janela");
      ajustar.setName("caixaAjustarImagem");
      ajustar.setMnemonic('A');
      ajustar.addActionListener(evento -> mostrar(ajustar.isSelected()));

      JLabel informacoes = new JLabel(imagem.getWidth() + " × " + imagem.getHeight() + " pixels · "
         + Formatos.tamanho(conteudo.length));
      JButton fechar = Botoes.criar("Fechar", Icones.CANCELAR, "botaoFecharImagem");
      fechar.addActionListener(evento -> dispose());

      JPanel rodape = new JPanel(new BorderLayout());
      rodape.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
      JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
      esquerda.add(ajustar);
      esquerda.add(informacoes);
      rodape.add(esquerda, BorderLayout.WEST);
      rodape.add(fechar, BorderLayout.EAST);

      add(rolagem, BorderLayout.CENTER);
      add(rodape, BorderLayout.SOUTH);
      Janelas.configurar(this);

      Dimension tela = Toolkit.getDefaultToolkit().getScreenSize();
      int largura = Math.min(imagem.getWidth() + 40, (int) (tela.width * 0.85));
      int altura = Math.min(imagem.getHeight() + 110, (int) (tela.height * 0.85));
      setSize(Math.max(largura, 480), Math.max(altura, 360));
      setLocationRelativeTo(dono);
      getRootPane().setDefaultButton(fechar);
   }

   private void mostrar(boolean ajustar)
   {
      if (!ajustar)
      {
         rotuloImagem.setIcon(new ImageIcon(imagem));
         return;
      }
      Dimension area = rolagem.getViewport().getExtentSize();
      double escala = Math.min(1.0, Math.min((double) area.width / imagem.getWidth(), (double) area.height / imagem.getHeight()));
      int largura = Math.max(1, (int) (imagem.getWidth() * escala));
      int altura = Math.max(1, (int) (imagem.getHeight() * escala));
      rotuloImagem.setIcon(new ImageIcon(imagem.getScaledInstance(largura, altura, Image.SCALE_SMOOTH)));
   }

   private static BufferedImage decodificar(byte conteudo[])
   {
      try
      {
         BufferedImage lida = ImageIO.read(new ByteArrayInputStream(conteudo));
         if (lida == null)
            throw new ValidacaoException("Não foi possível exibir a imagem.");
         return lida;
      }
      catch (IOException e)
      {
         throw new ValidacaoException("Não foi possível exibir a imagem.");
      }
   }
}
