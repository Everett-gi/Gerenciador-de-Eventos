package br.edu.faeterj.eventos.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class UtilSqlTest
{
   @Test
   void escapaCuringas()
   {
      assertThat(UtilSql.escaparLike("50%_a\\b")).isEqualTo("50\\%\\_a\\\\b");
   }

   @Test
   void padraoContemComEspacosAparados()
   {
      assertThat(UtilSql.padraoContem("  festa ")).isEqualTo("%festa%");
      assertThat(UtilSql.padraoContem("100%")).isEqualTo("%100\\%%");
   }

   @Test
   void temTexto()
   {
      assertThat(UtilSql.temTexto(null)).isFalse();
      assertThat(UtilSql.temTexto("   ")).isFalse();
      assertThat(UtilSql.temTexto(" a ")).isTrue();
   }

   @Test
   void leDatasDoBanco()
   {
      assertThat(UtilSql.lerData("2026-12-20")).isEqualTo(LocalDate.of(2026, 12, 20));
      assertThat(UtilSql.lerDataHora("2026-11-30 13:45:10", ZoneOffset.UTC))
         .isEqualTo(LocalDateTime.of(2026, 11, 30, 13, 45, 10));
      assertThat(UtilSql.lerDataHora(null)).isNull();
      assertThat(UtilSql.lerData(null)).isNull();
   }

   /** datetime('now') do SQLite grava em UTC: a tela deve mostrar o horário local (achado no teste do .deb). */
   @Test
   void dataHoraGravadaEmUtcEhConvertidaParaOFusoLocal()
   {
      ZoneId brasilia = ZoneId.of("America/Sao_Paulo");
      assertThat(UtilSql.lerDataHora("2026-12-01 01:13:00", brasilia))
         .isEqualTo(LocalDateTime.of(2026, 11, 30, 22, 13, 0));
      LocalDateTime esperado = LocalDateTime.of(2026, 12, 1, 1, 13, 0).atOffset(ZoneOffset.UTC)
         .atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
      assertThat(UtilSql.lerDataHora("2026-12-01 01:13:00")).isEqualTo(esperado);
   }
}
