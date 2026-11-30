package br.edu.faeterj.eventos.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Handler;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LogTest
{
   @TempDir
   Path pasta;

   @AfterEach
   void fecharArquivos()
   {
      Logger raiz = Logger.getLogger("");
      for (Handler handler : raiz.getHandlers())
      {
         raiz.removeHandler(handler);
         handler.close();
      }
   }

   @Test
   void gravaMensagensEmArquivoNaPastaDeLogs() throws Exception
   {
      Path logs = pasta.resolve("logs");

      assertThat(Log.configurar(logs)).isTrue();
      Logger.getLogger("teste").severe("mensagem de erro com acentuação");
      for (Handler handler : Logger.getLogger("").getHandlers())
         handler.flush();

      String conteudo = Files.readString(logs.resolve("eventos-0.log"), StandardCharsets.UTF_8);
      // o nome do nível é traduzido pela JVM (GRAVE em pt-BR, SEVERE em inglês)
      assertThat(conteudo).contains("LogTest").contains("mensagem de erro com acentuação");
   }
}
