package br.edu.faeterj.eventos.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.support.BancoTeste;

class InicializadorBancoIT
{
   @TempDir
   Path pasta;

   @Test
   void criaTodasAsTabelas() throws SQLException
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);

      assertThat(tabelas(conexao))
         .contains("usuario", "evento", "midia", "midia_conteudo", "compartilhamento");
   }

   @Test
   void schemaIdempotente()
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);
      InicializadorBanco inicializador = new InicializadorBanco(conexao);

      inicializador.inicializar();
      inicializador.inicializar();

      assertThat(inicializador.bancoVazio()).isTrue();
   }

   @Test
   void bancoVazioAntesDeUsuarios() throws SQLException
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);
      InicializadorBanco inicializador = new InicializadorBanco(conexao);
      assertThat(inicializador.bancoVazio()).isTrue();

      try (Connection c = conexao.abrir(); Statement st = c.createStatement())
      {
         st.executeUpdate("INSERT INTO usuario (nome, login, senha_hash, perfil) VALUES ('Admin', 'admin', 'x', 'ADMINISTRADOR')");
      }
      assertThat(inicializador.bancoVazio()).isFalse();
   }

   @Test
   void restricoesDoSchemaValem() throws SQLException
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);
      try (Connection c = conexao.abrir(); Statement st = c.createStatement())
      {
         assertThat(falha(st, "INSERT INTO usuario (nome, login, senha_hash, perfil) VALUES ('  ', 'a', 'x', 'AUTOR')")).isTrue();
         assertThat(falha(st, "INSERT INTO usuario (nome, login, senha_hash, perfil) VALUES ('A', 'a', 'x', 'GERENTE')")).isTrue();
      }
   }

   @Test
   void configuracaoCriaDiretorios()
   {
      Configuracao configuracao = BancoTeste.configuracao(pasta.resolve("dados"));
      configuracao.criarDiretorios();

      assertThat(Files.isDirectory(configuracao.getDiretorioDados())).isTrue();
      assertThat(Files.isDirectory(configuracao.getDiretorioLogs())).isTrue();
      assertThat(Files.isDirectory(configuracao.getDiretorioTemporario())).isTrue();
      assertThat(configuracao.getArquivoBanco().getFileName().toString()).isEqualTo("eventos.db");
   }

   private static boolean falha(Statement st, String sql)
   {
      try
      {
         st.executeUpdate(sql);
         return false;
      }
      catch (SQLException e)
      {
         return true;
      }
   }

   private static List<String> tabelas(Conexao conexao) throws SQLException
   {
      List<String> nomes = new ArrayList<>();
      try (Connection c = conexao.abrir(); Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'"))
      {
         while (rs.next())
            nomes.add(rs.getString(1));
      }
      return nomes;
   }
}
