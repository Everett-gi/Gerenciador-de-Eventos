package br.edu.faeterj.eventos;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.Configuracao;

/**
 * Revisão final (achado Important 4): --reset-demo apagava o banco com todos os dados sem
 * perguntar. Quando já existe um banco, a aplicação precisa pedir confirmação antes.
 */
class AppTest
{
   @TempDir
   Path pasta;

   @Test
   void resetDemoComBancoExistentePedeConfirmacao() throws Exception
   {
      Configuracao configuracao = new Configuracao(pasta, 1000);
      configuracao.criarDiretorios();
      Files.write(configuracao.getArquivoBanco(), new byte[] { 1, 2, 3 });

      assertThat(App.precisaConfirmarReset(true, configuracao)).isTrue();
      assertThat(App.precisaConfirmarReset(false, configuracao)).isFalse();
   }

   @Test
   void resetDemoSemBancoNaoTemOQueConfirmar()
   {
      Configuracao configuracao = new Configuracao(pasta, 1000);

      assertThat(App.precisaConfirmarReset(true, configuracao)).isFalse();
   }
}
