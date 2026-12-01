package br.edu.faeterj.eventos.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Properties;

import br.edu.faeterj.eventos.security.GeradorHashSenha;

/**
 * Onde ficam os dados da aplicação e parâmetros ajustáveis.
 *
 * Os dados ficam na pasta do usuário (${user.home}/.gerenciador-eventos), nunca na
 * pasta de instalação, que pode ser somente leitura no Windows. Propriedades de
 * sistema permitem trocar a pasta e as iterações do PBKDF2 (usado nos testes).
 */
public class Configuracao
{
   public static final String PROPRIEDADE_DIRETORIO = "eventos.dir";
   public static final String PROPRIEDADE_ITERACOES = "eventos.pbkdf2.iteracoes";
   public static final String PASTA_PADRAO = ".gerenciador-eventos";
   public static final String ARQUIVO_BANCO = "eventos.db";

   private Path diretorioDados;
   private int iteracoesPbkdf2;

   public Configuracao(Path diretorioDados, int iteracoesPbkdf2)
   {
      this.diretorioDados = diretorioDados;
      this.iteracoesPbkdf2 = iteracoesPbkdf2;
   }

   /** Configuração de produção, com sobrescritas opcionais por propriedades de sistema. */
   public static Configuracao padrao()
   {
      String diretorio = System.getProperty(PROPRIEDADE_DIRETORIO);
      Path pasta;
      if (diretorio == null || diretorio.isBlank())
         pasta = Path.of(System.getProperty("user.home"), PASTA_PADRAO);
      else
         pasta = Path.of(diretorio).toAbsolutePath();

      return new Configuracao(pasta, lerIteracoes());
   }

   private static int lerIteracoes()
   {
      String valor = System.getProperty(PROPRIEDADE_ITERACOES);
      if (valor == null)
         return GeradorHashSenha.ITERACOES_PADRAO;
      try
      {
         int iteracoes = Integer.parseInt(valor.trim());
         return iteracoes > 0 ? iteracoes : GeradorHashSenha.ITERACOES_PADRAO;
      }
      catch (NumberFormatException e)
      {
         return GeradorHashSenha.ITERACOES_PADRAO;
      }
   }

   /** Versão da aplicação, gravada pelo Maven em versao.properties. */
   public static String getVersao()
   {
      Properties propriedades = new Properties();
      try (InputStream entrada = Configuracao.class.getResourceAsStream("/versao.properties"))
      {
         if (entrada == null)
            return "desconhecida";
         propriedades.load(entrada);
         return propriedades.getProperty("versao", "desconhecida");
      }
      catch (IOException e)
      {
         return "desconhecida";
      }
   }

   public void criarDiretorios()
   {
      try
      {
         Files.createDirectories(getDiretorioDados());
         Files.createDirectories(getDiretorioLogs());
         Files.createDirectories(getDiretorioTemporario());
         restringirAoDono(getDiretorioDados());
      }
      catch (IOException e)
      {
         throw new UncheckedIOException("Não foi possível criar a pasta de dados " + diretorioDados, e);
      }
   }

   /**
    * Em sistemas POSIX (Linux), só o dono entra na pasta de dados: banco, logs e vídeos temporários
    * ficam fora do alcance de outras contas do computador. No Windows a pasta do usuário já é privada.
    */
   private static void restringirAoDono(Path pasta) throws IOException
   {
      if (Files.getFileStore(pasta).supportsFileAttributeView(PosixFileAttributeView.class))
         Files.setPosixFilePermissions(pasta, PosixFilePermissions.fromString("rwx------"));
   }

   public Path getDiretorioDados()
   {
      return diretorioDados;
   }

   public Path getArquivoBanco()
   {
      return diretorioDados.resolve(ARQUIVO_BANCO);
   }

   public Path getDiretorioLogs()
   {
      return diretorioDados.resolve("logs");
   }

   public Path getDiretorioTemporario()
   {
      return diretorioDados.resolve("tmp");
   }

   public int getIteracoesPbkdf2()
   {
      return iteracoesPbkdf2;
   }
}
