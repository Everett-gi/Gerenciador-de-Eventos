package br.edu.faeterj.eventos.service.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.support.Mutacoes;

/**
 * Fuzzing da leitura dos arquivos de importação (entrada não confiável, PDF 5.4 e 7.6): 4.000 versões
 * corrompidas de um arquivo válido, em cada formato. Cada uma tem de ser lida ou recusada com uma das
 * mensagens previstas; nunca outra exceção (que viraria "erro inesperado") nem demora excessiva.
 */
class FuzzImportacaoTest
{
   private static final int ITERACOES = 4000;
   private static final long TEMPO_MAXIMO_MS = 2000;

   static Stream<Exportador> formatos()
   {
      return Stream.of(new ExportadorJson(), new ExportadorBinario());
   }

   @ParameterizedTest
   @MethodSource("formatos")
   void arquivoCorrompidoNuncaGeraErroInesperado(Exportador formato) throws Exception
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      formato.exportar(exemplo(), saida);
      byte valido[] = saida.toByteArray();
      List<String> falhas = new ArrayList<>();

      for (int i = 0; i < ITERACOES && falhas.size() < 10; i++)
      {
         byte corrompido[] = Mutacoes.mutar(valido, i);
         long inicio = System.nanoTime();
         try
         {
            formato.importar(new ByteArrayInputStream(corrompido));
         }
         catch (ValidacaoException e)
         {
            if (!List.of(Exportador.ARQUIVO_INVALIDO, Exportador.ARQUIVO_GRANDE, Exportador.MIDIAS_DEMAIS)
               .contains(e.getMessage()))
               falhas.add("iteração " + i + ": mensagem inesperada \"" + e.getMessage() + "\"");
         }
         catch (Throwable e)
         {
            falhas.add("iteração " + i + ": " + e.getClass().getName() + " (" + e.getMessage() + ")");
         }
         long duracao = (System.nanoTime() - inicio) / 1_000_000;
         if (duracao > TEMPO_MAXIMO_MS)
            falhas.add("iteração " + i + ": levou " + duracao + " ms");
      }

      assertThat(falhas).as(formato.getExtensao()).isEmpty();
   }

   static List<EventoExportado> exemplo() throws Exception
   {
      BufferedImage imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
      Graphics2D g = imagem.createGraphics();
      g.setColor(Color.ORANGE);
      g.fillRect(0, 0, 16, 8);
      g.dispose();
      ByteArrayOutputStream png = new ByteArrayOutputStream();
      ImageIO.write(imagem, "png", png);

      EventoExportado festa = new EventoExportado("Festa da turma", "2026-12-20", "Niterói", "Traga bebida");
      festa.getMidias().add(new MidiaExportada(TipoMidia.IMAGEM, "festa.png", "image/png", png.toByteArray()));
      festa.getLoginsCompartilhados().add("visu1");
      festa.getLoginsCompartilhados().add("visu2");
      EventoExportado reuniao = new EventoExportado("Reunião", "2027-01-10", "Sala 204", null);
      return List.of(festa, reuniao);
   }
}
