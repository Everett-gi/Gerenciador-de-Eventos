package br.edu.faeterj.eventos.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfiguracaoTest
{
   @AfterEach
   void limpar()
   {
      System.clearProperty(Configuracao.PROPRIEDADE_DIRETORIO);
      System.clearProperty(Configuracao.PROPRIEDADE_ITERACOES);
   }

   @Test
   void padraoNaPastaDoUsuario()
   {
      Configuracao configuracao = Configuracao.padrao();

      Path esperado = Path.of(System.getProperty("user.home"), ".gerenciador-eventos");
      assertThat(configuracao.getDiretorioDados()).isEqualTo(esperado);
      assertThat(configuracao.getIteracoesPbkdf2()).isEqualTo(600000);
   }

   @Test
   void propriedadesDeSistemaSobrescrevem()
   {
      System.setProperty(Configuracao.PROPRIEDADE_DIRETORIO, "outra-pasta");
      System.setProperty(Configuracao.PROPRIEDADE_ITERACOES, "1234");

      Configuracao configuracao = Configuracao.padrao();

      assertThat(configuracao.getDiretorioDados()).isEqualTo(Path.of("outra-pasta").toAbsolutePath());
      assertThat(configuracao.getIteracoesPbkdf2()).isEqualTo(1234);
   }

   @Test
   void iteracoesInvalidasUsamPadrao()
   {
      System.setProperty(Configuracao.PROPRIEDADE_ITERACOES, "abc");
      assertThat(Configuracao.padrao().getIteracoesPbkdf2()).isEqualTo(600000);

      System.setProperty(Configuracao.PROPRIEDADE_ITERACOES, "0");
      assertThat(Configuracao.padrao().getIteracoesPbkdf2()).isEqualTo(600000);
   }

   @Test
   void caminhosDerivadosDaPastaDeDados()
   {
      Configuracao configuracao = new Configuracao(Path.of("base"), 10);

      assertThat(configuracao.getArquivoBanco()).isEqualTo(Path.of("base", "eventos.db"));
      assertThat(configuracao.getDiretorioLogs()).isEqualTo(Path.of("base", "logs"));
      assertThat(configuracao.getDiretorioTemporario()).isEqualTo(Path.of("base", "tmp"));
   }

   @Test
   void versaoDaAplicacao()
   {
      assertThat(Configuracao.getVersao()).isEqualTo("1.0.0");
   }

   /**
    * Auditoria 2 (A-11): no Linux, com umask 022, a pasta de dados nascia 755 e outra conta do computador
    * lia o banco (hashes, mídias privadas) e os vídeos temporários. Só o dono pode entrar nela.
    * No Windows a pasta do usuário já é privada pelas permissões do sistema; o teste só roda em POSIX.
    */
   @Test
   void pastaDeDadosSoODonoAcessaEmPosix(@TempDir Path pasta) throws Exception
   {
      assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
      Path dados = pasta.resolve("dados");
      Files.createDirectories(dados);
      Files.setPosixFilePermissions(dados, PosixFilePermissions.fromString("rwxr-xr-x"));

      new Configuracao(dados, 1000).criarDiretorios();

      assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(dados))).isEqualTo("rwx------");
   }
}
