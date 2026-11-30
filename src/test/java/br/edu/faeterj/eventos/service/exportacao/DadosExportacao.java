package br.edu.faeterj.eventos.service.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import br.edu.faeterj.eventos.entity.TipoMidia;

/**
 * Dados de exemplo compartilhados pelos testes dos dois exportadores.
 */
final class DadosExportacao
{
   static final byte CABECALHO_PNG[] = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3 };
   static final byte CABECALHO_MP4[] = { 0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6F, 0x6D, 9, 9 };

   private DadosExportacao()
   {
   }

   static List<EventoExportado> exemplo()
   {
      EventoExportado formatura = new EventoExportado("Formatura de Engenharia", "2026-12-20", "Rio de Janeiro",
         "Colação de grau — turma 2026 \"ção\"");
      formatura.getMidias().add(new MidiaExportada(TipoMidia.IMAGEM, "palco.png", "image/png", CABECALHO_PNG.clone()));
      formatura.getMidias().add(new MidiaExportada(TipoMidia.VIDEO, "discurso.mp4", "video/mp4", CABECALHO_MP4.clone()));
      formatura.getLoginsCompartilhados().add("visu1");
      formatura.getLoginsCompartilhados().add("visu2");

      EventoExportado reuniao = new EventoExportado("Reunião", "2026-03-02", "Niterói", null);

      List<EventoExportado> lista = new ArrayList<>();
      lista.add(formatura);
      lista.add(reuniao);
      return lista;
   }

   static void conferirIgual(List<EventoExportado> lidos, List<EventoExportado> esperados)
   {
      assertThat(lidos).hasSize(esperados.size());
      for (int i = 0; i < esperados.size(); i++)
      {
         EventoExportado lido = lidos.get(i);
         EventoExportado esperado = esperados.get(i);
         assertThat(lido.getNome()).isEqualTo(esperado.getNome());
         assertThat(lido.getData()).isEqualTo(esperado.getData());
         assertThat(lido.getLocal()).isEqualTo(esperado.getLocal());
         assertThat(vazioComoNulo(lido.getDescricao())).isEqualTo(vazioComoNulo(esperado.getDescricao()));
         assertThat(lido.getLoginsCompartilhados()).isEqualTo(esperado.getLoginsCompartilhados());
         assertThat(lido.getMidias()).hasSize(esperado.getMidias().size());
         for (int j = 0; j < esperado.getMidias().size(); j++)
         {
            MidiaExportada midiaLida = lido.getMidias().get(j);
            MidiaExportada midiaEsperada = esperado.getMidias().get(j);
            assertThat(midiaLida.getTipo()).isEqualTo(midiaEsperada.getTipo());
            assertThat(midiaLida.getNomeOriginal()).isEqualTo(midiaEsperada.getNomeOriginal());
            assertThat(midiaLida.getTipoMime()).isEqualTo(midiaEsperada.getTipoMime());
            assertThat(Arrays.equals(midiaLida.getConteudo(), midiaEsperada.getConteudo())).isTrue();
         }
      }
   }

   private static String vazioComoNulo(String texto)
   {
      return texto == null || texto.isEmpty() ? null : texto;
   }
}
