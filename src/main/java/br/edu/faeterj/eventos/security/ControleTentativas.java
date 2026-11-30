package br.edu.faeterj.eventos.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Bloqueio temporário de login após falhas seguidas (guia 9.2): na 5ª falha,
 * o login fica bloqueado por 5 minutos. Fica em memória: reiniciar a
 * aplicação libera os bloqueios.
 */
public class ControleTentativas
{
   public static final int MAXIMO_FALHAS = 5;
   public static final Duration DURACAO_BLOQUEIO = Duration.ofMinutes(5);

   private Clock relogio;
   private Map<String, Integer> falhas;
   private Map<String, Instant> bloqueadosAte;

   public ControleTentativas(Clock relogio)
   {
      this.relogio = relogio;
      this.falhas = new HashMap<>();
      this.bloqueadosAte = new HashMap<>();
   }

   public synchronized boolean estaBloqueado(String login)
   {
      String chave = chave(login);
      Instant ate = bloqueadosAte.get(chave);
      if (ate == null)
         return false;

      if (relogio.instant().isBefore(ate))
         return true;

      bloqueadosAte.remove(chave);
      return false;
   }

   public synchronized void registrarFalha(String login)
   {
      String chave = chave(login);
      int quantidade = falhas.getOrDefault(chave, 0) + 1;
      if (quantidade >= MAXIMO_FALHAS)
      {
         bloqueadosAte.put(chave, relogio.instant().plus(DURACAO_BLOQUEIO));
         falhas.remove(chave);
      }
      else
      {
         falhas.put(chave, quantidade);
      }
   }

   public synchronized void registrarSucesso(String login)
   {
      String chave = chave(login);
      falhas.remove(chave);
      bloqueadosAte.remove(chave);
   }

   private static String chave(String login)
   {
      return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
   }
}
