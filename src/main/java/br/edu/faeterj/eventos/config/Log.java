package br.edu.faeterj.eventos.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Log técnico em arquivo (java.util.logging). Erros inesperados vão para cá,
 * nunca para a tela do usuário. Arquivos eventos-0.log a eventos-2.log, 1 MB cada.
 */
public final class Log
{
   public static final String FORMATO = "%1$tF %1$tT %4$-7s %2$s - %5$s%6$s%n";
   private static final int TAMANHO_ARQUIVO = 1024 * 1024;
   private static final int QUANTIDADE_ARQUIVOS = 3;

   private Log()
   {
   }

   /**
    * Direciona o log para arquivos na pasta informada e remove a saída no console.
    * Devolve false se não conseguir criar o arquivo (a aplicação segue sem log).
    */
   public static boolean configurar(Path diretorioLogs)
   {
      System.setProperty("java.util.logging.SimpleFormatter.format", FORMATO);
      try
      {
         Files.createDirectories(diretorioLogs);
         String padrao = diretorioLogs.toAbsolutePath().toString().replace('\\', '/') + "/eventos-%g.log";
         FileHandler arquivo = new FileHandler(padrao, TAMANHO_ARQUIVO, QUANTIDADE_ARQUIVOS, true);
         arquivo.setEncoding("UTF-8");
         arquivo.setFormatter(new SimpleFormatter());

         Logger raiz = Logger.getLogger("");
         for (Handler existente : raiz.getHandlers())
         {
            raiz.removeHandler(existente);
            existente.close();
         }
         raiz.addHandler(arquivo);
         raiz.setLevel(Level.INFO);
         return true;
      }
      catch (IOException e)
      {
         return false;
      }
   }
}
