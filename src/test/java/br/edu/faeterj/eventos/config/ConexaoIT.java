package br.edu.faeterj.eventos.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.support.BancoTeste;

class ConexaoIT
{
   @TempDir
   Path pasta;

   private Conexao conexao;

   @BeforeEach
   void preparar()
   {
      conexao = BancoTeste.criarConexao(pasta);
   }

   @Test
   void foreignKeysLigadas() throws SQLException
   {
      try (Connection c = conexao.abrir(); Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("PRAGMA foreign_keys"))
      {
         assertThat(rs.next()).isTrue();
         assertThat(rs.getInt(1)).isEqualTo(1);
      }
   }

   @Test
   void chaveEstrangeiraInvalidaRejeitada()
   {
      assertThatThrownBy(() -> inserirEvento(9999)).isInstanceOf(SQLException.class);
   }

   @Test
   void commitPersiste() throws SQLException
   {
      conexao.emTransacao(() ->
      {
         inserirUsuario("autor1");
         return null;
      });

      assertThat(contarUsuarios()).isEqualTo(1);
   }

   @Test
   void rollbackDesfazInsercoes() throws SQLException
   {
      assertThatThrownBy(() -> conexao.emTransacao(() ->
      {
         inserirUsuario("autor1");
         inserirUsuario("autor2");
         throw new ValidacaoException("falha no meio");
      })).isInstanceOf(ValidacaoException.class).hasMessage("falha no meio");

      assertThat(contarUsuarios()).isZero();
   }

   @Test
   void excecaoChecadaViraPersistencia() throws SQLException
   {
      assertThatThrownBy(() -> conexao.emTransacao(() ->
      {
         inserirUsuario("autor1");
         throw new IOException("disco");
      })).isInstanceOf(PersistenciaException.class).hasCauseInstanceOf(IOException.class);

      assertThat(contarUsuarios()).isZero();
   }

   @Test
   void closeDentroDaTransacaoNaoFecha()
   {
      conexao.emTransacao(() ->
      {
         Connection primeira = conexao.abrir();
         primeira.close();
         Connection segunda = conexao.abrir();
         assertThat(segunda.isClosed()).isFalse();
         inserirUsuario("autor1");
         return null;
      });
   }

   @Test
   void transacaoAninhadaReaproveitaAExterna() throws SQLException
   {
      assertThatThrownBy(() -> conexao.emTransacao(() ->
      {
         conexao.emTransacao(() ->
         {
            inserirUsuario("autor1");
            return null;
         });
         throw new ValidacaoException("desfazer tudo");
      })).isInstanceOf(ValidacaoException.class);

      assertThat(contarUsuarios()).isZero();
   }

   @Test
   void transacaoReservaAEscritaDesdeOInicio()
   {
      // Modo IMMEDIATE: verificar e gravar dentro da transação não sofre corrida
      // com outra instância do programa, que espera a transação terminar.
      String url = "jdbc:sqlite:" + BancoTeste.configuracao(pasta).getArquivoBanco().toAbsolutePath();
      conexao.emTransacao(() ->
      {
         try (Connection outra = java.sql.DriverManager.getConnection(url); Statement st = outra.createStatement())
         {
            st.execute("PRAGMA busy_timeout = 0");
            assertThatThrownBy(() -> st.execute("BEGIN IMMEDIATE"))
               .isInstanceOf(SQLException.class)
               .hasMessageContaining("locked");
         }
         return null;
      });
   }

   @Test
   void foraDaTransacaoCadaConexaoEhNova() throws SQLException
   {
      Connection primeira = conexao.abrir();
      primeira.close();
      assertThat(primeira.isClosed()).isTrue();
   }

   private void inserirUsuario(String login) throws SQLException
   {
      try (Connection c = conexao.abrir();
           PreparedStatement ps = c.prepareStatement(
              "INSERT INTO usuario (nome, login, senha_hash, perfil) VALUES (?, ?, 'x', 'AUTOR')"))
      {
         ps.setString(1, "Nome " + login);
         ps.setString(2, login);
         ps.executeUpdate();
      }
   }

   private void inserirEvento(int autorId) throws SQLException
   {
      try (Connection c = conexao.abrir();
           PreparedStatement ps = c.prepareStatement(
              "INSERT INTO evento (nome, data, local, autor_id) VALUES ('Festa', '2026-12-20', 'Rio', ?)"))
      {
         ps.setInt(1, autorId);
         ps.executeUpdate();
      }
   }

   private int contarUsuarios() throws SQLException
   {
      try (Connection c = conexao.abrir(); Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM usuario"))
      {
         rs.next();
         return rs.getInt(1);
      }
   }
}
