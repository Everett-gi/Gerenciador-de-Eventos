package br.edu.faeterj.eventos.service.exportacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.exception.ValidacaoException;

/**
 * Auditoria 2 (achado A-09): os limites de contagem eram só por evento. Um arquivo com 10 mil eventos, cada um
 * com milhares de logins ou textos longos, cabia em 1 GB e enchia a memória antes de qualquer gravação. Os limites
 * agora valem para o arquivo inteiro e cada texto tem tamanho máximo, nos dois formatos.
 */
class LimitesImportacaoTest
{
   static Stream<Exportador> formatos()
   {
      return Stream.of(new ExportadorJson(), new ExportadorBinario());
   }

   @ParameterizedTest
   @MethodSource("formatos")
   void totalDeCompartilhamentosNoArquivoTemLimiteGlobal(Exportador formato) throws Exception
   {
      int porEvento = Exportador.MAXIMO_COMPARTILHAMENTOS / 2 + 1;
      List<EventoExportado> eventos = List.of(comLogins("A", porEvento), comLogins("B", porEvento));

      assertInvalido(formato, eventos);
   }

   @ParameterizedTest
   @MethodSource("formatos")
   void compartilhamentosDentroDoLimiteSaoAceitos(Exportador formato) throws Exception
   {
      int porEvento = Exportador.MAXIMO_COMPARTILHAMENTOS / 2;
      List<EventoExportado> eventos = List.of(comLogins("A", porEvento), comLogins("B", porEvento));

      assertThat(ler(formato, eventos)).hasSize(2);
   }

   @ParameterizedTest
   @MethodSource("formatos")
   void totalDeMidiasNoArquivoTemLimiteGlobal(Exportador formato) throws Exception
   {
      List<EventoExportado> eventos = new ArrayList<>();
      int restantes = Exportador.MAXIMO_MIDIAS + 1;
      int numero = 0;
      while (restantes > 0)
      {
         int quantidade = Math.min(restantes, Exportador.MAXIMO_MIDIAS_POR_EVENTO);
         eventos.add(comMidias("E" + numero++, quantidade));
         restantes -= quantidade;
      }

      assertInvalido(formato, eventos);
   }

   @ParameterizedTest
   @MethodSource("formatos")
   void textosComTamanhoMaximo(Exportador formato) throws Exception
   {
      String limite = "x".repeat(Exportador.MAXIMO_TEXTO);
      assertThat(ler(formato, List.of(new EventoExportado(limite, "2026-12-20", limite, null)))).hasSize(1);

      String grande = "x".repeat(Exportador.MAXIMO_TEXTO + 1);
      assertInvalido(formato, List.of(new EventoExportado(grande, "2026-12-20", "Local", null)));
      assertInvalido(formato, List.of(new EventoExportado("Nome", "2026-12-20", grande, null)));
      assertInvalido(formato, List.of(new EventoExportado("Nome", "2026-12-20", "Local",
         "d".repeat(Exportador.MAXIMO_DESCRICAO + 1))));
      EventoExportado comLoginGrande = new EventoExportado("Nome", "2026-12-20", "Local", null);
      comLoginGrande.getLoginsCompartilhados().add(grande);
      assertInvalido(formato, List.of(comLoginGrande));
      EventoExportado comNomeDeArquivoGrande = new EventoExportado("Nome", "2026-12-20", "Local", null);
      comNomeDeArquivoGrande.getMidias().add(new MidiaExportada(TipoMidia.IMAGEM, grande + ".png", "image/png",
         new byte[] { 1 }));
      assertInvalido(formato, List.of(comNomeDeArquivoGrande));
   }

   private static EventoExportado comLogins(String nome, int quantidade)
   {
      EventoExportado evento = new EventoExportado(nome, "2026-12-20", "Local", null);
      for (int i = 0; i < quantidade; i++)
         evento.getLoginsCompartilhados().add("visu" + i);
      return evento;
   }

   private static EventoExportado comMidias(String nome, int quantidade)
   {
      EventoExportado evento = new EventoExportado(nome, "2026-12-20", "Local", null);
      for (int i = 0; i < quantidade; i++)
         evento.getMidias().add(new MidiaExportada(TipoMidia.IMAGEM, "m" + i + ".png", "image/png", new byte[] { 1 }));
      return evento;
   }

   private static List<EventoExportado> ler(Exportador formato, List<EventoExportado> eventos) throws Exception
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      formato.exportar(eventos, saida);
      return formato.importar(new ByteArrayInputStream(saida.toByteArray()));
   }

   private static void assertInvalido(Exportador formato, List<EventoExportado> eventos) throws Exception
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      formato.exportar(eventos, saida);
      byte arquivo[] = saida.toByteArray();
      assertThatThrownBy(() -> formato.importar(new ByteArrayInputStream(arquivo)))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(Exportador.ARQUIVO_INVALIDO);
   }
}
