package br.edu.faeterj.eventos.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.ExportacaoService;
import br.edu.faeterj.eventos.service.RelatorioImportacao;
import br.edu.faeterj.eventos.service.exportacao.Exportador;
import br.edu.faeterj.eventos.service.exportacao.ExportadorBinario;
import br.edu.faeterj.eventos.service.exportacao.ExportadorJson;

/**
 * Ações de exportar e importar. Escolhe o formato pela extensão do arquivo
 * (polimorfismo: o service recebe um Exportador sem saber qual) e transforma
 * falhas de leitura/gravação em mensagens amigáveis.
 */
public class ExportacaoController
{
   public static final String SEM_MEMORIA =
      "O arquivo é grande demais para a memória disponível ou está corrompido. Nada foi importado.";

   private static final Logger LOG = Logger.getLogger(ExportacaoController.class.getName());

   private ExportacaoService servico;
   private Sessao sessao;
   private List<Exportador> formatos;

   public ExportacaoController(ExportacaoService servico, Sessao sessao)
   {
      this.servico = servico;
      this.sessao = sessao;
      this.formatos = List.of(new ExportadorJson(), new ExportadorBinario());
   }

   /** Formatos disponíveis, para os filtros do seletor de arquivos. */
   public List<Exportador> getFormatos()
   {
      return formatos;
   }

   /** Exporta os eventos (lista vazia = todos do autor) para o arquivo .json ou .gevt. */
   public void exportar(List<Integer> eventoIds, Path destino)
   {
      Exportador exportador = formatoPara(destino);
      // grava num temporário da mesma pasta: se falhar, o arquivo que seria substituído continua intacto
      Path temporario = null;
      try
      {
         Path pasta = destino.toAbsolutePath().getParent();
         if (pasta == null)
            throw new ValidacaoException("Escolha um arquivo .json ou .gevt dentro de uma pasta.");
         temporario = Files.createTempFile(pasta, ".exportando-", ".tmp");
         try (OutputStream saida = Files.newOutputStream(temporario))
         {
            servico.exportar(sessao.getUsuario(), eventoIds, exportador, saida);
         }
         substituir(temporario, destino);
         temporario = null;
      }
      catch (IOException e)
      {
         LOG.log(Level.WARNING, "Falha ao gravar a exportação", e);
         throw new ValidacaoException("Não foi possível gravar o arquivo de exportação.");
      }
      finally
      {
         if (temporario != null)
            apagarIncompleto(temporario);
      }
   }

   private static void substituir(Path temporario, Path destino) throws IOException
   {
      try
      {
         Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      }
      catch (AtomicMoveNotSupportedException e)
      {
         Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   public RelatorioImportacao importar(Path origem)
   {
      Exportador exportador = formatoPara(origem);
      try (InputStream entrada = Files.newInputStream(origem))
      {
         return servico.importar(sessao.getUsuario(), exportador, entrada);
      }
      catch (IOException e)
      {
         LOG.log(Level.WARNING, "Falha ao ler o arquivo de importação", e);
         throw new ValidacaoException("Não foi possível ler o arquivo de importação.");
      }
      catch (OutOfMemoryError e)
      {
         // a leitura do arquivo acontece antes da transação: a grande alocação falhou e nada foi gravado
         LOG.log(Level.WARNING, "Memória insuficiente ao ler o arquivo de importação", e);
         throw new ValidacaoException(SEM_MEMORIA);
      }
   }

   private Exportador formatoPara(Path arquivo)
   {
      Path nomeArquivo = arquivo.getFileName();
      String nome = nomeArquivo == null ? "" : nomeArquivo.toString().toLowerCase(Locale.ROOT);
      for (Exportador formato : formatos)
      {
         if (nome.endsWith("." + formato.getExtensao()))
            return formato;
      }
      throw new ValidacaoException("Escolha um arquivo .json ou .gevt.");
   }

   private static void apagarIncompleto(Path arquivo)
   {
      try
      {
         Files.deleteIfExists(arquivo);
      }
      catch (IOException e)
      {
         LOG.log(Level.FINE, "Não foi possível apagar a exportação incompleta", e);
      }
   }
}
