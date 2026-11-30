package br.edu.faeterj.eventos.config;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.sqlite.SQLiteConfig;

import br.edu.faeterj.eventos.exception.PersistenciaException;

/**
 * Fornece conexões JDBC com o arquivo SQLite.
 *
 * Toda conexão nova liga as chaves estrangeiras (o SQLite vem com elas
 * desligadas). Dentro de {@link #emTransacao}, os repositórios recebem a mesma
 * conexão da transação, embrulhada para que o close() deles não a feche: assim
 * várias operações de repositórios diferentes entram ou saem juntas.
 */
public class Conexao
{
   private static final Logger LOG = Logger.getLogger(Conexao.class.getName());
   private static final int ESPERA_BLOQUEIO_MS = 5000;

   private String url;
   private ThreadLocal<Connection> transacaoAtual;

   public Conexao(Path arquivoBanco)
   {
      this.url = "jdbc:sqlite:" + arquivoBanco.toAbsolutePath();
      this.transacaoAtual = new ThreadLocal<>();
   }

   /**
    * Conexão para uso com try-with-resources. Fora de transação é nova; dentro,
    * é a da transação corrente, cujo close() não tem efeito.
    */
   public Connection abrir() throws SQLException
   {
      Connection atual = transacaoAtual.get();
      if (atual != null)
         return protegida(atual);
      return novaConexao();
   }

   /**
    * Executa a operação numa transação: confirma se terminar normalmente e desfaz
    * se lançar qualquer exceção. Exceções de execução (inclusive as de negócio)
    * são relançadas como estão; as verificadas viram PersistenciaException.
    * Chamada dentro de outra transação, participa da externa.
    */
   public <T> T emTransacao(OperacaoTransacional<T> operacao)
   {
      if (transacaoAtual.get() != null)
         return executar(operacao);

      Connection conexao;
      try
      {
         conexao = novaConexao();
         conexao.setAutoCommit(false);
      }
      catch (SQLException e)
      {
         throw new PersistenciaException("Não foi possível iniciar a transação.", e);
      }

      transacaoAtual.set(conexao);
      try
      {
         T resultado = executar(operacao);
         conexao.commit();
         return resultado;
      }
      catch (SQLException e)
      {
         desfazer(conexao);
         throw new PersistenciaException("Não foi possível confirmar a transação.", e);
      }
      catch (RuntimeException | Error e)
      {
         desfazer(conexao);
         throw e;
      }
      finally
      {
         transacaoAtual.remove();
         fechar(conexao);
      }
   }

   private static <T> T executar(OperacaoTransacional<T> operacao)
   {
      try
      {
         return operacao.executar();
      }
      catch (RuntimeException e)
      {
         throw e;
      }
      catch (Exception e)
      {
         throw new PersistenciaException("Falha durante a transação.", e);
      }
   }

   private Connection novaConexao() throws SQLException
   {
      SQLiteConfig configuracao = new SQLiteConfig();
      configuracao.enforceForeignKeys(true);
      configuracao.setBusyTimeout(ESPERA_BLOQUEIO_MS);
      // BEGIN IMMEDIATE: a transação reserva a escrita ao começar, então "verificar
      // e depois gravar" não sofre corrida com outra instância do programa
      configuracao.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);

      Connection conexao = DriverManager.getConnection(url, configuracao.toProperties());
      try (Statement comando = conexao.createStatement())
      {
         // explícito, além da configuração do driver: requisito do guia (seção 6.2)
         comando.execute("PRAGMA foreign_keys = ON");
      }
      catch (SQLException e)
      {
         fechar(conexao);
         throw e;
      }
      return conexao;
   }

   /** Embrulha a conexão da transação: close, commit, rollback e setAutoCommit não têm efeito. */
   private static Connection protegida(Connection real)
   {
      return (Connection) Proxy.newProxyInstance(
         Conexao.class.getClassLoader(),
         new Class<?>[] { Connection.class },
         (proxy, metodo, argumentos) ->
         {
            String nome = metodo.getName();
            if ("close".equals(nome) || "commit".equals(nome) || "rollback".equals(nome)
               || "setAutoCommit".equals(nome))
               return null;
            try
            {
               return metodo.invoke(real, argumentos);
            }
            catch (InvocationTargetException e)
            {
               throw e.getCause();
            }
         });
   }

   private static void desfazer(Connection conexao)
   {
      try
      {
         conexao.rollback();
      }
      catch (SQLException e)
      {
         LOG.log(Level.WARNING, "Falha ao desfazer a transação", e);
      }
   }

   private static void fechar(Connection conexao)
   {
      try
      {
         conexao.close();
      }
      catch (SQLException e)
      {
         LOG.log(Level.WARNING, "Falha ao fechar a conexão", e);
      }
   }
}
