package br.edu.faeterj.eventos.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MidiaTest
{
   private static final byte CABECALHO_JPEG[] = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10 };
   private static final byte CABECALHO_PNG[] = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0 };
   private static final byte CABECALHO_MP4[] = { 0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6F, 0x6D };

   @Test
   void jpegValido()
   {
      Imagem imagem = new Imagem();
      assertThat(imagem.formatoValido(CABECALHO_JPEG)).isTrue();
      assertThat(imagem.mimePara(CABECALHO_JPEG)).isEqualTo("image/jpeg");
   }

   @Test
   void pngValido()
   {
      Imagem imagem = new Imagem();
      assertThat(imagem.formatoValido(CABECALHO_PNG)).isTrue();
      assertThat(imagem.mimePara(CABECALHO_PNG)).isEqualTo("image/png");
   }

   @Test
   void mp4Valido()
   {
      assertThat(new Video().formatoValido(CABECALHO_MP4)).isTrue();
   }

   @Test
   void pngComExtensaoMp4Invalido()
   {
      Midia midia = Midia.paraArquivo("foto.mp4");
      assertThat(midia).isInstanceOf(Video.class);
      assertThat(midia.formatoValido(CABECALHO_PNG)).isFalse();
   }

   @Test
   void executavelComoImagemInvalido()
   {
      byte executavel[] = { 0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00 };
      assertThat(new Imagem().formatoValido(executavel)).isFalse();
   }

   @Test
   void cabecalhoCurtoInvalido()
   {
      byte curto[] = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
      assertThat(new Video().formatoValido(curto)).isFalse();
      assertThat(new Imagem().formatoValido(new byte[0])).isFalse();
      assertThat(new Imagem().formatoValido(null)).isFalse();
   }

   @Test
   void paraArquivoPorExtensao()
   {
      assertThat(Midia.paraArquivo("FOTO.JPG")).isInstanceOf(Imagem.class);
      assertThat(Midia.paraArquivo("praia.jpeg")).isInstanceOf(Imagem.class);
      assertThat(Midia.paraArquivo("logo.png")).isInstanceOf(Imagem.class);
      assertThat(Midia.paraArquivo("x.mp4")).isInstanceOf(Video.class);
      assertThat(Midia.paraArquivo("x.exe")).isNull();
      assertThat(Midia.paraArquivo("semextensao")).isNull();
      assertThat(Midia.paraArquivo(null)).isNull();
   }

   @Test
   void limites()
   {
      assertThat(new Imagem().getTamanhoMaximo()).isEqualTo(10485760L);
      assertThat(new Video().getTamanhoMaximo()).isEqualTo(104857600L);
   }

   @Test
   void novaPorTipo()
   {
      assertThat(Midia.nova(TipoMidia.IMAGEM)).isInstanceOf(Imagem.class);
      assertThat(Midia.nova(TipoMidia.VIDEO)).isInstanceOf(Video.class);
      assertThat(Midia.nova(TipoMidia.VIDEO).getTipo()).isEqualTo(TipoMidia.VIDEO);
      assertThat(Midia.nova(TipoMidia.IMAGEM).getDescricaoTipo()).isEqualTo("Imagem");
   }

   @Test
   void perfilTemDescricaoEmPortugues()
   {
      assertThat(Perfil.ADMINISTRADOR.getDescricao()).isEqualTo("Administrador");
      assertThat(Perfil.AUTOR.getDescricao()).isEqualTo("Autor");
      assertThat(Perfil.VISUALIZADOR.getDescricao()).isEqualTo("Visualizador");
   }
}
