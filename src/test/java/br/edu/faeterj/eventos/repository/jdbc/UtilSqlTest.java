package br.edu.faeterj.eventos.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
      assertThat(UtilSql.lerDataHora("2026-11-30 13:45:10")).isEqualTo(LocalDateTime.of(2026, 11, 30, 13, 45, 10));
      assertThat(UtilSql.lerDataHora(null)).isNull();
      assertThat(UtilSql.lerData(null)).isNull();
   }
}
