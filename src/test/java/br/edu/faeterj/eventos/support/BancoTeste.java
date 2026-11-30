package br.edu.faeterj.eventos.support;

import java.nio.file.Path;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.config.InicializadorBanco;

/**
 * Apoio aos testes de integração: banco SQLite novo dentro da pasta temporária
 * do JUnit (@TempDir), nunca o banco real do usuário. Usa poucas iterações do
 * PBKDF2 para os testes rodarem rápido.
 */
public final class BancoTeste
{
   public static final int ITERACOES_TESTE = 1000;

   private BancoTeste()
   {
   }

   public static Configuracao configuracao(Path diretorio)
   {
      return new Configuracao(diretorio, ITERACOES_TESTE);
   }

   /** Conexão com o schema já aplicado. */
   public static Conexao criarConexao(Path diretorio)
   {
      Configuracao configuracao = configuracao(diretorio);
      configuracao.criarDiretorios();
      Conexao conexao = new Conexao(configuracao.getArquivoBanco());
      new InicializadorBanco(conexao).inicializar();
      return conexao;
   }
}
