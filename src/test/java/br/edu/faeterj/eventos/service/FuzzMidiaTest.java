package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.config.ArquivosTemporarios;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.MidiaRepository;
import br.edu.faeterj.eventos.support.Mutacoes;

/**
 * Fuzzing da validação de mídias (PDF 5.5 e 7.6, "tratamento de arquivos de mídia inválidos"): versões
 * corrompidas das imagens e do vídeo de demonstração e bytes aleatórios com cada extensão aceita. Cada
 * arquivo tem de ser aceito ou recusado com ValidacaoException (mensagem para a pessoa); nunca outra exceção.
 */
class FuzzMidiaTest
{
   private static final int ITERACOES_POR_ARQUIVO = 400;

   private final MidiaService servico = new MidiaService(mock(MidiaRepository.class), mock(EventoRepository.class),
      new AutorizacaoService(mock(CompartilhamentoRepository.class)), new GeradorMiniatura(),
      mock(ArquivosTemporarios.class));

   @Test
   void midiaCorrompidaNuncaGeraErroInesperado() throws Exception
   {
      List<String> falhas = new ArrayList<>();
      String exemplos[][] = { { "/demo/formatura-1.jpg", "foto.jpg" }, { "/demo/aniversario-1.png", "foto.png" },
         { "/demo/formatura-video.mp4", "video.mp4" } };
      for (String exemplo[] : exemplos)
      {
         byte original[] = ler(exemplo[0]);
         for (int i = 0; i < ITERACOES_POR_ARQUIVO && falhas.size() < 10; i++)
            conferir(exemplo[1], Mutacoes.mutar(original, i), exemplo[1] + " iteração " + i, falhas);
      }

      Random sorteio = new Random(42);
      String nomes[] = { "a.jpg", "a.jpeg", "a.png", "a.mp4" };
      for (int i = 0; i < 400 && falhas.size() < 10; i++)
      {
         byte aleatorio[] = new byte[1 + sorteio.nextInt(4096)];
         sorteio.nextBytes(aleatorio);
         conferir(nomes[i % nomes.length], aleatorio, "aleatório " + i, falhas);
      }

      assertThat(falhas).isEmpty();
   }

   private void conferir(String nome, byte conteudo[], String descricao, List<String> falhas)
   {
      try
      {
         servico.preparar(nome, conteudo);
      }
      catch (ValidacaoException e)
      {
         // recusa esperada, com mensagem para a pessoa
      }
      catch (Throwable e)
      {
         falhas.add(descricao + ": " + e.getClass().getName() + " (" + e.getMessage() + ")");
      }
   }

   private static byte[] ler(String recurso) throws Exception
   {
      try (InputStream entrada = FuzzMidiaTest.class.getResourceAsStream(recurso))
      {
         return entrada.readAllBytes();
      }
   }
}
