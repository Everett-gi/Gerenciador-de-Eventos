package br.edu.faeterj.eventos.view.componentes;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/**
 * Imagens da aplicação (logo, ícone da janela em vários tamanhos e splash),
 * geradas por scripts/GerarRecursos.java e embutidas no JAR.
 */
public final class Imagens
{
   private static final int TAMANHOS_ICONE[] = { 16, 24, 32, 48, 64, 128, 256 };
   private static final Logger LOG = Logger.getLogger(Imagens.class.getName());

   private static final Object TRAVA = new Object();

   private static List<Image> iconesAplicacao;
   private static BufferedImage logo;

   private Imagens()
   {
   }

   /** Ícone da aplicação em todos os tamanhos, para setIconImages de cada janela. */
   public static List<Image> getIconesAplicacao()
   {
      synchronized (TRAVA)
      {
         if (iconesAplicacao != null)
            return iconesAplicacao;
         List<Image> icones = new ArrayList<>();
         for (int tamanho : TAMANHOS_ICONE)
         {
            BufferedImage icone = ler("/imagens/icone-" + tamanho + ".png");
            if (icone != null)
               icones.add(icone);
         }
         iconesAplicacao = Collections.unmodifiableList(icones);
         return iconesAplicacao;
      }
   }

   public static BufferedImage getSplash()
   {
      BufferedImage splash = ler("/imagens/splash.png");
      return splash != null ? splash : new BufferedImage(600, 340, BufferedImage.TYPE_INT_RGB);
   }

   /** Logo redimensionado com qualidade, como ícone de rótulo. */
   public static ImageIcon getLogo(int lado)
   {
      BufferedImage original;
      synchronized (TRAVA)
      {
         if (logo == null)
            logo = ler("/imagens/logo.png");
         original = logo;
      }
      if (original == null)
         return new ImageIcon(new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB));
      return new ImageIcon(original.getScaledInstance(lado, lado, Image.SCALE_SMOOTH));
   }

   private static BufferedImage ler(String caminho)
   {
      try (InputStream entrada = Imagens.class.getResourceAsStream(caminho))
      {
         if (entrada == null)
         {
            LOG.warning("Imagem não encontrada no JAR: " + caminho);
            return null;
         }
         return ImageIO.read(entrada);
      }
      catch (IOException e)
      {
         LOG.log(Level.WARNING, "Falha ao ler a imagem " + caminho, e);
         return null;
      }
   }
}
