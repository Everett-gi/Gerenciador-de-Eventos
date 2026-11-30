package br.edu.faeterj.eventos.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import br.edu.faeterj.eventos.exception.PersistenciaException;

/**
 * Cria as tabelas executando o script db/schema.sql (idempotente) e informa
 * se o banco ainda não tem usuários, para carregar os dados de demonstração.
 */
public class InicializadorBanco
{
   private static final String SCRIPT = "/db/schema.sql";

   private Conexao conexao;

   public InicializadorBanco(Conexao conexao)
   {
      this.conexao = conexao;
   }

   public void inicializar()
   {
      List<String> comandos = separarComandos(lerScript());
      try (Connection c = conexao.abrir(); Statement st = c.createStatement())
      {
         for (String comando : comandos)
            st.execute(comando);
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Não foi possível criar as tabelas do banco de dados.", e);
      }
   }

   public boolean bancoVazio()
   {
      try (Connection c = conexao.abrir(); Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM usuario"))
      {
         return rs.next() && rs.getInt(1) == 0;
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Não foi possível consultar o banco de dados.", e);
      }
   }

   /** Remove comentários "--" e separa os comandos pelo ponto e vírgula. */
   static List<String> separarComandos(String script)
   {
      StringBuilder semComentarios = new StringBuilder();
      for (String linha : script.split("\\R"))
      {
         int comentario = linha.indexOf("--");
         semComentarios.append(comentario == -1 ? linha : linha.substring(0, comentario)).append('\n');
      }

      List<String> comandos = new ArrayList<>();
      for (String comando : semComentarios.toString().split(";"))
      {
         if (!comando.isBlank())
            comandos.add(comando.trim());
      }
      return comandos;
   }

   private static String lerScript()
   {
      try (InputStream entrada = InicializadorBanco.class.getResourceAsStream(SCRIPT))
      {
         if (entrada == null)
            throw new IllegalStateException("Recurso " + SCRIPT + " não encontrado.");
         return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
      }
      catch (IOException e)
      {
         throw new UncheckedIOException(e);
      }
   }
}
