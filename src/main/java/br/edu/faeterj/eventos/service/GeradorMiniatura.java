package br.edu.faeterj.eventos.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

import javax.imageio.ImageIO;

/**
 * Gera a miniatura (PNG, lado maior de até 200 px, proporção mantida) gravada
 * junto com a imagem, para listar mídias sem carregar as imagens inteiras.
 */
public class GeradorMiniatura
{
   public static final int LADO_MAXIMO = 200;

   public byte[] gerar(BufferedImage imagem)
   {
      int largura = imagem.getWidth();
      int altura = imagem.getHeight();
      double escala = Math.min(1.0, Math.min((double) LADO_MAXIMO / largura, (double) LADO_MAXIMO / altura));
      int larguraFinal = Math.max(1, (int) Math.round(largura * escala));
      int alturaFinal = Math.max(1, (int) Math.round(altura * escala));

      // reduções sucessivas pela metade evitam o serrilhado de uma redução grande de uma vez
      BufferedImage atual = imagem;
      while (atual.getWidth() / 2 >= larguraFinal && atual.getHeight() / 2 >= alturaFinal)
         atual = redimensionar(atual, atual.getWidth() / 2, atual.getHeight() / 2);
      atual = redimensionar(atual, larguraFinal, alturaFinal);

      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      try
      {
         ImageIO.write(atual, "png", saida);
      }
      catch (IOException e)
      {
         throw new UncheckedIOException("Falha ao gerar a miniatura.", e);
      }
      return saida.toByteArray();
   }

   private static BufferedImage redimensionar(BufferedImage origem, int largura, int altura)
   {
      BufferedImage destino = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = destino.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.drawImage(origem, 0, 0, largura, altura, null);
      g.dispose();
      return destino;
   }
}
