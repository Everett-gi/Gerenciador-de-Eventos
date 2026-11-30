package br.edu.faeterj.eventos.config;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Arquivos temporários da aplicação (vídeos extraídos para o player do sistema).
 * O nome é sempre gerado aqui (midia-UUID.extensão) e nunca vem do nome original
 * do arquivo, o que impede path traversal ("../") e nomes maliciosos.
 */
public class ArquivosTemporarios
{
   public static final String PREFIXO = "midia-";
   private static final Pattern EXTENSAO_VALIDA = Pattern.compile("^[a-z0-9]{1,5}$");
   private static final Logger LOG = Logger.getLogger(ArquivosTemporarios.class.getName());

   private Path diretorio;

   public ArquivosTemporarios(Path diretorio)
   {
      this.diretorio = diretorio;
   }

   public Path getDiretorio()
   {
      return diretorio;
   }

   /** Caminho novo e único dentro da pasta temporária, com a extensão informada. */
   public Path criar(String extensao) throws IOException
   {
      if (extensao == null || !EXTENSAO_VALIDA.matcher(extensao).matches())
         throw new IllegalArgumentException("Extensão de arquivo temporário inválida.");
      Files.createDirectories(diretorio);
      return diretorio.resolve(PREFIXO + UUID.randomUUID() + "." + extensao);
   }

   /** Apaga os temporários de execuções anteriores; arquivos em uso são ignorados. */
   public void limpar()
   {
      if (!Files.isDirectory(diretorio))
         return;
      try (DirectoryStream<Path> arquivos = Files.newDirectoryStream(diretorio, PREFIXO + "*"))
      {
         for (Path arquivo : arquivos)
         {
            try
            {
               Files.deleteIfExists(arquivo);
            }
            catch (IOException e)
            {
               LOG.log(Level.FINE, "Temporário em uso, fica para a próxima limpeza: " + arquivo.getFileName(), e);
            }
         }
      }
      catch (IOException e)
      {
         LOG.log(Level.WARNING, "Não foi possível limpar a pasta temporária", e);
      }
   }
}
