package br.edu.faeterj.eventos.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GeradorHashSenhaTest
{
   private GeradorHashSenha gerador = new GeradorHashSenha(1000);

   @Test
   void hashesDiferentesParaMesmaSenha()
   {
      String primeiro = gerador.gerarHash("Demo@2026".toCharArray());
      String segundo = gerador.gerarHash("Demo@2026".toCharArray());

      assertThat(primeiro).isNotEqualTo(segundo);
   }

   @Test
   void formatoPbkdf2()
   {
      String hash = gerador.gerarHash("Demo@2026".toCharArray());

      assertThat(hash).matches("^pbkdf2\\$1000\\$[A-Za-z0-9+/=]+\\$[A-Za-z0-9+/=]+$");
      assertThat(hash).doesNotContain("Demo@2026");
   }

   @Test
   void verificaSenhaCorreta()
   {
      String hash = gerador.gerarHash("Demo@2026".toCharArray());

      assertThat(gerador.verificar("Demo@2026".toCharArray(), hash)).isTrue();
   }

   @Test
   void rejeitaSenhaIncorreta()
   {
      String hash = gerador.gerarHash("Demo@2026".toCharArray());

      assertThat(gerador.verificar("demo@2026".toCharArray(), hash)).isFalse();
      assertThat(gerador.verificar("".toCharArray(), hash)).isFalse();
   }

   @Test
   void armazenadoMalformadoRetornaFalse()
   {
      char senha[] = "Demo@2026".toCharArray();

      assertThat(gerador.verificar(senha, "abc")).isFalse();
      assertThat(gerador.verificar(senha, "pbkdf2$x$y$z")).isFalse();
      assertThat(gerador.verificar(senha, "pbkdf2$0$AAAA$AAAA")).isFalse();
      assertThat(gerador.verificar(senha, "sha1$1000$AAAA$AAAA")).isFalse();
      assertThat(gerador.verificar(senha, null)).isFalse();
      assertThat(gerador.verificar(null, "pbkdf2$1000$AAAA$AAAA")).isFalse();
   }

   @Test
   void respeitaIteracoesGravadas()
   {
      String hash = gerador.gerarHash("Demo@2026".toCharArray());
      GeradorHashSenha outro = new GeradorHashSenha(2000);

      assertThat(outro.verificar("Demo@2026".toCharArray(), hash)).isTrue();
   }

   @Test
   void padraoOwaspDe600MilIteracoes()
   {
      assertThat(GeradorHashSenha.ITERACOES_PADRAO).isEqualTo(600000);
   }
}
