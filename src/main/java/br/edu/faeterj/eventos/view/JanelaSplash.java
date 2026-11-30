package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JWindow;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.view.componentes.Imagens;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Tela de abertura: logo, versão e barra de progresso enquanto o banco é
 * preparado (na primeira execução, também os dados de demonstração).
 */
public class JanelaSplash extends JWindow
{
   private static final long serialVersionUID = 1L;

   private JLabel rotuloStatus;

   public JanelaSplash()
   {
      setName("janelaSplash");
      BufferedImage fundo = Imagens.getSplash();

      JPanel painel = new JPanel(new BorderLayout())
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected void paintComponent(Graphics g)
         {
            super.paintComponent(g);
            g.drawImage(fundo, 0, 0, getWidth(), getHeight(), null);
         }
      };
      painel.setPreferredSize(new Dimension(fundo.getWidth(), fundo.getHeight()));

      JPanel rodape = new JPanel(new BorderLayout(0, 6));
      rodape.setOpaque(false);
      rodape.setBorder(BorderFactory.createEmptyBorder(0, 24, 18, 24));

      JLabel versao = new JLabel("Versão " + Configuracao.getVersao());
      versao.setForeground(new Color(255, 255, 255, 220));
      versao.setFont(Tema.fonte(Font.PLAIN, 12f));

      rotuloStatus = new JLabel("Iniciando...");
      rotuloStatus.setName("rotuloStatusSplash");
      rotuloStatus.setForeground(Color.WHITE);
      rotuloStatus.setFont(Tema.fonte(Font.PLAIN, 12f));

      JPanel textos = new JPanel(new BorderLayout());
      textos.setOpaque(false);
      textos.add(rotuloStatus, BorderLayout.WEST);
      textos.add(versao, BorderLayout.EAST);

      JProgressBar barra = new JProgressBar();
      barra.setName("barraSplash");
      barra.setIndeterminate(true);
      barra.setPreferredSize(new Dimension(10, 6));

      rodape.add(textos, BorderLayout.NORTH);
      rodape.add(barra, BorderLayout.SOUTH);
      painel.add(rodape, BorderLayout.SOUTH);

      setContentPane(painel);
      Janelas.configurar(this);
      pack();
      setLocationRelativeTo(null);
   }

   public void setStatus(String texto)
   {
      rotuloStatus.setText(texto);
   }
}
