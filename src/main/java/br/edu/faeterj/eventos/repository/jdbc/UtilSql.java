package br.edu.faeterj.eventos.repository.jdbc;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Apoio aos repositórios JDBC: escape de curingas do LIKE, preenchimento de
 * parâmetros e conversão das datas gravadas em texto pelo SQLite.
 */
public final class UtilSql
{
   /** Trecho padrão usado em todo filtro por parte do texto. */
   public static final String LIKE = " LIKE ? ESCAPE '\\'";

   private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

   private UtilSql()
   {
   }

   /** Escapa \, % e _ para que sejam procurados literalmente num LIKE com ESCAPE '\'. */
   public static String escaparLike(String texto)
   {
      StringBuilder resultado = new StringBuilder(texto.length() + 8);
      for (int i = 0; i < texto.length(); i++)
      {
         char c = texto.charAt(i);
         if (c == '\\' || c == '%' || c == '_')
            resultado.append('\\');
         resultado.append(c);
      }
      return resultado.toString();
   }

   /** Padrão "contém" para LIKE, com o texto aparado e escapado. */
   public static String padraoContem(String texto)
   {
      return "%" + escaparLike(texto.trim()) + "%";
   }

   public static boolean temTexto(String texto)
   {
      return texto != null && !texto.isBlank();
   }

   /** Preenche os parâmetros na ordem, conforme o tipo de cada valor. */
   public static void preencher(PreparedStatement comando, List<Object> parametros) throws SQLException
   {
      for (int i = 0; i < parametros.size(); i++)
      {
         Object valor = parametros.get(i);
         if (valor instanceof Integer inteiro)
            comando.setInt(i + 1, inteiro);
         else if (valor instanceof Long longo)
            comando.setLong(i + 1, longo);
         else if (valor instanceof byte[] bytes)
            comando.setBytes(i + 1, bytes);
         else if (valor == null)
            comando.setObject(i + 1, null);
         else
            comando.setString(i + 1, valor.toString());
      }
   }

   public static LocalDate lerData(String texto)
   {
      return texto == null ? null : LocalDate.parse(texto);
   }

   /** Data e hora gravadas pelo datetime('now') do SQLite (UTC), convertidas para o fuso do computador. */
   public static LocalDateTime lerDataHora(String texto)
   {
      return lerDataHora(texto, ZoneId.systemDefault());
   }

   /** Converte a data e hora em UTC gravada no banco para o fuso informado. */
   public static LocalDateTime lerDataHora(String texto, ZoneId zona)
   {
      if (texto == null)
         return null;
      return LocalDateTime.parse(texto, FORMATO_DATA_HORA).atOffset(ZoneOffset.UTC)
         .atZoneSameInstant(zona).toLocalDateTime();
   }
}
