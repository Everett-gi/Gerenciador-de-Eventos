package br.edu.faeterj.eventos.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.repository.MidiaRepository;

/**
 * Implementação JDBC de MidiaRepository. O conteúdo binário (BLOB) fica em
 * midia_conteudo e só é lido por buscarConteudo.
 */
public class JdbcMidiaRepository implements MidiaRepository
{
   private static final String COLUNAS =
      "id, evento_id, tipo, nome_original, tipo_mime, tamanho, sha256, miniatura, criado_em";

   private Conexao conexao;

   public JdbcMidiaRepository(Conexao conexao)
   {
      this.conexao = conexao;
   }

   @Override
   public Midia inserir(Midia midia, byte conteudo[])
   {
      return conexao.emTransacao(() ->
      {
         int id = inserirDados(midia);
         inserirConteudo(id, conteudo);
         return buscarPorId(id).orElseThrow();
      });
   }

   private int inserirDados(Midia midia) throws SQLException
   {
      String sql = "INSERT INTO midia (evento_id, tipo, nome_original, tipo_mime, tamanho, sha256, miniatura) "
         + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, midia.getEventoId());
         ps.setString(2, midia.getTipo().name());
         ps.setString(3, midia.getNomeOriginal());
         ps.setString(4, midia.getTipoMime());
         ps.setLong(5, midia.getTamanho());
         ps.setString(6, midia.getSha256());
         ps.setBytes(7, midia.getMiniatura());
         try (ResultSet rs = ps.executeQuery())
         {
            rs.next();
            return rs.getInt(1);
         }
      }
   }

   private void inserirConteudo(int midiaId, byte conteudo[]) throws SQLException
   {
      String sql = "INSERT INTO midia_conteudo (midia_id, conteudo) VALUES (?, ?)";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, midiaId);
         ps.setBytes(2, conteudo);
         ps.executeUpdate();
      }
   }

   @Override
   public List<Midia> listarDoEvento(int eventoId)
   {
      return consultar("SELECT " + COLUNAS + " FROM midia WHERE evento_id = ? ORDER BY tipo, id", eventoId);
   }

   @Override
   public Optional<Midia> buscarPorId(int id)
   {
      List<Midia> lista = consultar("SELECT " + COLUNAS + " FROM midia WHERE id = ?", id);
      return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
   }

   @Override
   public Optional<byte[]> buscarConteudo(int midiaId)
   {
      String sql = "SELECT conteudo FROM midia_conteudo WHERE midia_id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, midiaId);
         try (ResultSet rs = ps.executeQuery())
         {
            return rs.next() ? Optional.of(rs.getBytes(1)) : Optional.empty();
         }
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao ler o conteúdo da mídia.", e);
      }
   }

   @Override
   public void excluir(int id)
   {
      String sql = "DELETE FROM midia WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, id);
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao excluir a mídia.", e);
      }
   }

   private List<Midia> consultar(String sql, int parametro)
   {
      List<Midia> midias = new ArrayList<>();
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, parametro);
         try (ResultSet rs = ps.executeQuery())
         {
            while (rs.next())
               midias.add(mapear(rs));
         }
         return midias;
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao consultar mídias.", e);
      }
   }

   private static Midia mapear(ResultSet rs) throws SQLException
   {
      Midia midia = Midia.nova(TipoMidia.valueOf(rs.getString("tipo")));
      midia.setId(rs.getInt("id"));
      midia.setEventoId(rs.getInt("evento_id"));
      midia.setNomeOriginal(rs.getString("nome_original"));
      midia.setTipoMime(rs.getString("tipo_mime"));
      midia.setTamanho(rs.getLong("tamanho"));
      midia.setSha256(rs.getString("sha256"));
      midia.setMiniatura(rs.getBytes("miniatura"));
      midia.setCriadoEm(UtilSql.lerDataHora(rs.getString("criado_em")));
      return midia;
   }
}
