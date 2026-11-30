package br.edu.faeterj.eventos.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.repository.UsuarioRepository;

/**
 * Implementação JDBC de UsuarioRepository. Todo SQL usa PreparedStatement;
 * nenhum valor digitado pelo usuário é concatenado no comando.
 */
public class JdbcUsuarioRepository implements UsuarioRepository
{
   /** Colunas das consultas comuns: sem o hash da senha (não sai da camada de dados à toa). */
   private static final String COLUNAS = "id, nome, login, perfil, ativo, criado_em";
   /** Só para a autenticação, que precisa conferir a senha. */
   private static final String COLUNAS_COM_HASH = COLUNAS + ", senha_hash";

   private Conexao conexao;

   public JdbcUsuarioRepository(Conexao conexao)
   {
      this.conexao = conexao;
   }

   @Override
   public Usuario inserir(Usuario usuario)
   {
      String sql = "INSERT INTO usuario (nome, login, senha_hash, perfil, ativo) VALUES (?, ?, ?, ?, ?) RETURNING id";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setString(1, usuario.getNome());
         ps.setString(2, usuario.getLogin());
         ps.setString(3, usuario.getSenhaHash());
         ps.setString(4, usuario.getPerfil().name());
         ps.setInt(5, usuario.isAtivo() ? 1 : 0);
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
         throw new PersistenciaException("Erro ao gravar o usuário.", e);
      }
   }

   @Override
   public void atualizar(Usuario usuario)
   {
      String sql = "UPDATE usuario SET nome = ?, login = ?, perfil = ?, ativo = ? WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setString(1, usuario.getNome());
         ps.setString(2, usuario.getLogin());
         ps.setString(3, usuario.getPerfil().name());
         ps.setInt(4, usuario.isAtivo() ? 1 : 0);
         ps.setInt(5, usuario.getId());
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao atualizar o usuário.", e);
      }
   }

   @Override
   public void atualizarSenha(int id, String senhaHash)
   {
      String sql = "UPDATE usuario SET senha_hash = ? WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setString(1, senhaHash);
         ps.setInt(2, id);
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao atualizar a senha.", e);
      }
   }

   @Override
   public void excluir(int id)
   {
      String sql = "DELETE FROM usuario WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, id);
         ps.executeUpdate();
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao excluir o usuário.", e);
      }
   }

   @Override
   public Optional<Usuario> buscarPorId(int id)
   {
      List<Usuario> lista = consultar("SELECT " + COLUNAS + " FROM usuario WHERE id = ?", List.of(id));
      return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
   }

   @Override
   public Optional<String> buscarSenhaHash(int id)
   {
      String sql = "SELECT senha_hash FROM usuario WHERE id = ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setInt(1, id);
         try (ResultSet rs = ps.executeQuery())
         {
            return rs.next() ? Optional.ofNullable(rs.getString(1)) : Optional.empty();
         }
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao consultar a senha.", e);
      }
   }

   @Override
   public Optional<Usuario> buscarPorLogin(String login)
   {
      // a coluna login é COLLATE NOCASE: a comparação ignora maiúsculas
      List<Usuario> lista = consultar("SELECT " + COLUNAS_COM_HASH + " FROM usuario WHERE login = ?", List.of(login));
      return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
   }

   @Override
   public List<Usuario> listar(FiltroUsuario filtro)
   {
      StringBuilder sql = new StringBuilder("SELECT " + COLUNAS + " FROM usuario WHERE 1 = 1");
      List<Object> parametros = new ArrayList<>();
      if (UtilSql.temTexto(filtro.getNome()))
      {
         sql.append(" AND nome").append(UtilSql.LIKE);
         parametros.add(UtilSql.padraoContem(filtro.getNome()));
      }
      if (UtilSql.temTexto(filtro.getLogin()))
      {
         sql.append(" AND login").append(UtilSql.LIKE);
         parametros.add(UtilSql.padraoContem(filtro.getLogin()));
      }
      if (filtro.getPerfil() != null)
      {
         sql.append(" AND perfil = ?");
         parametros.add(filtro.getPerfil().name());
      }
      sql.append(" ORDER BY nome COLLATE NOCASE, id");
      return consultar(sql.toString(), parametros);
   }

   @Override
   public boolean existeLogin(String login, int ignorarId)
   {
      String sql = "SELECT 1 FROM usuario WHERE login = ? AND id <> ?";
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         ps.setString(1, login);
         ps.setInt(2, ignorarId);
         try (ResultSet rs = ps.executeQuery())
         {
            return rs.next();
         }
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao verificar o login.", e);
      }
   }

   @Override
   public int contarAdministradoresAtivos()
   {
      return contar("SELECT COUNT(*) FROM usuario WHERE perfil = ? AND ativo = 1", List.of(Perfil.ADMINISTRADOR.name()));
   }

   @Override
   public List<Usuario> listarVisualizadoresAtivos()
   {
      String sql = "SELECT " + COLUNAS + " FROM usuario WHERE perfil = ? AND ativo = 1 ORDER BY nome COLLATE NOCASE, id";
      return consultar(sql, List.of(Perfil.VISUALIZADOR.name()));
   }

   @Override
   public int contar()
   {
      return contar("SELECT COUNT(*) FROM usuario", List.of());
   }

   private int contar(String sql, List<Object> parametros)
   {
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         UtilSql.preencher(ps, parametros);
         try (ResultSet rs = ps.executeQuery())
         {
            return rs.next() ? rs.getInt(1) : 0;
         }
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao contar usuários.", e);
      }
   }

   private List<Usuario> consultar(String sql, List<Object> parametros)
   {
      List<Usuario> usuarios = new ArrayList<>();
      try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql))
      {
         UtilSql.preencher(ps, parametros);
         try (ResultSet rs = ps.executeQuery())
         {
            while (rs.next())
               usuarios.add(mapear(rs));
         }
         return usuarios;
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Erro ao consultar usuários.", e);
      }
   }

   private static boolean temColuna(ResultSet rs, String nome) throws SQLException
   {
      java.sql.ResultSetMetaData metadados = rs.getMetaData();
      for (int i = 1; i <= metadados.getColumnCount(); i++)
      {
         if (nome.equalsIgnoreCase(metadados.getColumnLabel(i)))
            return true;
      }
      return false;
   }

   private static Usuario mapear(ResultSet rs) throws SQLException
   {
      Usuario usuario = new Usuario();
      usuario.setId(rs.getInt("id"));
      usuario.setNome(rs.getString("nome"));
      usuario.setLogin(rs.getString("login"));
      if (temColuna(rs, "senha_hash"))
         usuario.setSenhaHash(rs.getString("senha_hash"));
      usuario.setPerfil(Perfil.valueOf(rs.getString("perfil")));
      usuario.setAtivo(rs.getInt("ativo") == 1);
      usuario.setCriadoEm(UtilSql.lerDataHora(rs.getString("criado_em")));
      return usuario;
   }
}
