package br.edu.faeterj.eventos.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;

/**
 * Implementação JDBC de CompartilhamentoRepository. Toda consulta lê do banco,
 * sem cache: a revogação vale na consulta seguinte.
 */
public class JdbcCompartilhamentoRepository implements CompartilhamentoRepository
{
   private Conexao conexao;

   public JdbcCompartilhamentoRepository(Conexao conexao)
   {
      this.conexao = conexao;
   }

   @Override
   public void inserir(int eventoId, int visualizadorId)
   {
      String sql = "INSERT INTO compartilhamento (evento_id, visualizador_id) VALUES (?, ?)";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, eventoId);
         ps.setInt(2, visualizadorId);
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao gravar o compartilhamento.", e);
      }
   }

   @Override
   public boolean remover(int eventoId, int visualizadorId)
   {
      String sql = "DELETE FROM compartilhamento WHERE evento_id = ? AND visualizador_id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, eventoId);
         ps.setInt(2, visualizadorId);
         return ps.executeUpdate() > 0;
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao remover o compartilhamento.", e);
      }
   }

   @Override
   public int removerDoVisualizador(int visualizadorId)
   {
      String sql = "DELETE FROM compartilhamento WHERE visualizador_id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, visualizadorId);
         return ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao remover os compartilhamentos do visualizador.", e);
      }
   }

   @Override
   public boolean existe(int eventoId, int visualizadorId)
   {
      String sql = "SELECT 1 FROM compartilhamento WHERE evento_id = ? AND visualizador_id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, eventoId);
         ps.setInt(2, visualizadorId);
         try (ResultSet rs = ps.executeQuery())
         {
            return rs.next();
         }
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao consultar o compartilhamento.", e);
      }
   }

   @Override
   public List<Compartilhamento> listarDoEvento(int eventoId)
   {
      String sql = "SELECT c.evento_id, c.visualizador_id, u.nome, u.login, c.criado_em "
         + "FROM compartilhamento c JOIN usuario u ON u.id = c.visualizador_id "
         + "WHERE c.evento_id = ? ORDER BY u.nome COLLATE NOCASE, u.id";
      List<Compartilhamento> lista = new ArrayList<>();
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, eventoId);
         try (ResultSet rs = ps.executeQuery())
         {
            while (rs.next())
            {
               Compartilhamento compartilhamento = new Compartilhamento(rs.getInt(1), rs.getInt(2));
               compartilhamento.setVisualizadorNome(rs.getString(3));
               compartilhamento.setVisualizadorLogin(rs.getString(4));
               compartilhamento.setCriadoEm(UtilSql.lerDataHora(rs.getString(5)));
               lista.add(compartilhamento);
            }
         }
         return lista;
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao listar os compartilhamentos.", e);
      }
   }
}
