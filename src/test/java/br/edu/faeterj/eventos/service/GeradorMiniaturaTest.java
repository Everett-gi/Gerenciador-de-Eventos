package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class GeradorMiniaturaTest
{
   private GeradorMiniatura gerador = new GeradorMiniatura();

   @Test
   void reduzMantendoProporcaoEmPng() throws Exception
   {
      byte miniatura[] = gerador.gerar(new BufferedImage(800, 400, BufferedImage.TYPE_INT_RGB));

      BufferedImage lida = ImageIO.read(new ByteArrayInputStream(miniatura));
      assertThat(miniatura[0]).isEqualTo((byte) 0x89);
      assertThat(lida.getWidth()).isEqualTo(GeradorMiniatura.LADO_MAXIMO);
      assertThat(lida.getHeight()).isEqualTo(100);
   }

   @Test
   void retratoLimitadoPelaAltura() throws Exception
   {
      BufferedImage lida = ImageIO.read(new ByteArrayInputStream(gerador.gerar(new BufferedImage(300, 600, BufferedImage.TYPE_INT_ARGB))));

      assertThat(lida.getWidth()).isEqualTo(100);
      assertThat(lida.getHeight()).isEqualTo(200);
   }

   @Test
   void imagemPequenaNaoEAmpliada() throws Exception
   {
      BufferedImage lida = ImageIO.read(new ByteArrayInputStream(gerador.gerar(new BufferedImage(50, 30, BufferedImage.TYPE_INT_RGB))));

      assertThat(lida.getWidth()).isEqualTo(50);
      assertThat(lida.getHeight()).isEqualTo(30);
   }
}
