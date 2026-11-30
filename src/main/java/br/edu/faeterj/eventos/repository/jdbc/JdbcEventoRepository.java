package br.edu.faeterj.eventos.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.repository.EventoRepository;

/**
 * Implementação JDBC de EventoRepository. Datas gravadas em ISO (yyyy-MM-dd),
 * o que permite comparar intervalos como texto.
 */
public class JdbcEventoRepository implements EventoRepository
{
   private static final String SELECAO =
      "SELECT e.id, e.nome, e.data, e.local, e.descricao, e.autor_id, u.nome AS autor_nome, e.criado_em "
      + "FROM evento e JOIN usuario u ON u.id = e.autor_id";
   private static final String ORDEM = " ORDER BY e.data, e.nome COLLATE NOCASE, e.id";

   private Conexao conexao;

   public JdbcEventoRepository(Conexao conexao)
   {
      this.conexao = conexao;
   }

   @Override
   public Evento inserir(Evento evento)
   {
      String sql = "INSERT INTO evento (nome, data, local, descricao, autor_id) VALUES (?, ?, ?, ?, ?) RETURNING id";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setString(1, evento.getNome());
         ps.setString(2, evento.getData().toString());
         ps.setString(3, evento.getLocal());
         ps.setString(4, evento.getDescricao());
         ps.setInt(5, evento.getAutorId());
         int id;
         try (ResultSet rs = ps.executeQuery())
         {
            rs.next();
            id = rs.getInt(1);
         }
         return buscarPorId(id).orElseThrow();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao gravar o evento.", e);
      }
   }

   @Override
   public void atualizar(Evento evento)
   {
      String sql = "UPDATE evento SET nome = ?, data = ?, local = ?, descricao = ? WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setString(1, evento.getNome());
         ps.setString(2, evento.getData().toString());
         ps.setString(3, evento.getLocal());
         ps.setString(4, evento.getDescricao());
         ps.setInt(5, evento.getId());
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao atualizar o evento.", e);
      }
   }

   @Override
   public void excluir(int id)
   {
      String sql = "DELETE FROM evento WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, id);
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao excluir o evento.", e);
      }
   }

   @Override
   public Optional<Evento> buscarPorId(int id)
   {
      List<Evento> lista = consultar(SELECAO + " WHERE e.id = ?", List.of(id));
      return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
   }

   @Override
   public List<Evento> listarDoAutor(int autorId, FiltroEvento filtro)
   {
      StringBuilder sql = new StringBuilder(SELECAO + " WHERE e.autor_id = ?");
      List<Object> parametros = new ArrayList<>();
      parametros.add(autorId);
      aplicarFiltro(filtro, false, sql, parametros);
      sql.append(ORDEM);
      return consultar(sql.toString(), parametros);
   }

   @Override
   public List<Evento> listarCompartilhadosCom(int visualizadorId, FiltroEvento filtro)
   {
      StringBuilder sql = new StringBuilder(SELECAO
         + " JOIN compartilhamento c ON c.evento_id = e.id WHERE c.visualizador_id = ?");
      List<Object> parametros = new ArrayList<>();
      parametros.add(visualizadorId);
      aplicarFiltro(filtro, true, sql, parametros);
      sql.append(ORDEM);
      return consultar(sql.toString(), parametros);
   }

   @Override
   public int contarDoAutor(int autorId)
   {
      String sql = "SELECT COUNT(*) FROM evento WHERE autor_id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, autorId);
         try (ResultSet rs = ps.executeQuery())
         {
            return rs.next() ? rs.getInt(1) : 0;
         }
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao contar eventos.", e);
      }
   }

   /** Acrescenta ao SQL só trechos fixos com "?"; os valores vão como parâmetros. */
   private static void aplicarFiltro(FiltroEvento filtro, boolean incluirAutor, StringBuilder sql, List<Object> parametros)
   {
      if (filtro == null)
         return;
      if (UtilSql.temTexto(filtro.getNome()))
      {
         sql.append(" AND e.nome").append(UtilSql.LIKE);
         parametros.add(UtilSql.padraoContem(filtro.getNome()));
      }
      if (filtro.getDataInicio() != null)
      {
         sql.append(" AND e.data >= ?");
         parametros.add(filtro.getDataInicio().toString());
      }
      if (filtro.getDataFim() != null)
      {
         sql.append(" AND e.data <= ?");
         parametros.add(filtro.getDataFim().toString());
      }
      if (UtilSql.temTexto(filtro.getLocal()))
      {
         sql.append(" AND e.local").append(UtilSql.LIKE);
         parametros.add(UtilSql.padraoContem(filtro.getLocal()));
      }
      if (incluirAutor && UtilSql.temTexto(filtro.getAutor()))
      {
         sql.append(" AND u.nome").append(UtilSql.LIKE);
         parametros.add(UtilSql.padraoContem(filtro.getAutor()));
      }
   }

   private List<Evento> consultar(String sql, List<Object> parametros)
   {
      List<Evento> eventos = new ArrayList<>();
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         UtilSql.preencher(ps, parametros);
         try (ResultSet rs = ps.executeQuery())
         {
            while (rs.next())
               eventos.add(mapear(rs));
         }
         return eventos;
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao consultar eventos.", e);
      }
   }

   private static Evento mapear(ResultSet rs) throws SQLException
   {
      Evento evento = new Evento();
      evento.setId(rs.getInt("id"));
      evento.setNome(rs.getString("nome"));
      evento.setData(UtilSql.lerData(rs.getString("data")));
      evento.setLocal(rs.getString("local"));
      evento.setDescricao(rs.getString("descricao"));
      evento.setAutorId(rs.getInt("autor_id"));
      evento.setAutorNome(rs.getString("autor_nome"));
      evento.setCriadoEm(UtilSql.lerDataHora(rs.getString("criado_em")));
      return evento;
   }
}
