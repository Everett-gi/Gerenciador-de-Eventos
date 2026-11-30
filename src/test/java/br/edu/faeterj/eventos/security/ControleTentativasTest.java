package br.edu.faeterj.eventos.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class ControleTentativasTest
{
   /** Relógio que o teste consegue avançar. */
   private static class RelogioAjustavel extends Clock
   {
      private Instant agora = Instant.parse("2026-11-30T12:00:00Z");

      void avancar(Duration duracao)
      {
         agora = agora.plus(duracao);
      }

      @Override
      public ZoneId getZone()
      {
         return ZoneOffset.UTC;
      }

      @Override
      public Clock withZone(ZoneId zona)
      {
         return this;
      }

      @Override
      public Instant instant()
      {
         return agora;
      }
   }

   private RelogioAjustavel relogio = new RelogioAjustavel();
   private ControleTentativas controle = new ControleTentativas(relogio);

   @Test
   void bloqueiaNaQuintaFalha()
   {
      for (int i = 1; i <= 4; i++)
         controle.registrarFalha("autor1");
      assertThat(controle.estaBloqueado("autor1")).isFalse();

      controle.registrarFalha("autor1");
      assertThat(controle.estaBloqueado("autor1")).isTrue();
   }

   @Test
   void loginNormalizadoNaChave()
   {
      for (int i = 1; i <= ControleTentativas.MAXIMO_FALHAS; i++)
         controle.registrarFalha(" AUTOR1 ");

      assertThat(controle.estaBloqueado("autor1")).isTrue();
      assertThat(controle.estaBloqueado("autor2")).isFalse();
   }

   @Test
   void liberaDepoisDeCincoMinutos()
   {
      for (int i = 1; i <= ControleTentativas.MAXIMO_FALHAS; i++)
         controle.registrarFalha("autor1");

      relogio.avancar(Duration.ofMinutes(4).plusSeconds(59));
      assertThat(controle.estaBloqueado("autor1")).isTrue();

      relogio.avancar(Duration.ofSeconds(1));
      assertThat(controle.estaBloqueado("autor1")).isFalse();
   }

   @Test
   void sucessoZeraContador()
   {
      for (int i = 1; i <= 4; i++)
         controle.registrarFalha("autor1");
      controle.registrarSucesso("autor1");
      controle.registrarFalha("autor1");

      assertThat(controle.estaBloqueado("autor1")).isFalse();
   }
}
