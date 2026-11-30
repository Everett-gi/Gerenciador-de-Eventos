package br.edu.faeterj.eventos.service.exportacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import br.edu.faeterj.eventos.exception.ValidacaoException;

class ExportadorJsonTest
{
   private ExportadorJson exportador = new ExportadorJson();

   @Test
   void idaEVoltaPreservaTudo() throws Exception
   {
      List<EventoExportado> originais = DadosExportacao.exemplo();

      byte arquivo[] = exportar(originais);
      List<EventoExportado> lidos = exportador.importar(new ByteArrayInputStream(arquivo));

      DadosExportacao.conferirIgual(lidos, originais);
      assertThat(exportador.getExtensao()).isEqualTo("json");
   }

   @Test
   void arquivoEmTextoLegivelComMidiasEmBase64() throws Exception
   {
      String texto = new String(exportar(DadosExportacao.exemplo()), StandardCharsets.UTF_8);

      assertThat(texto).contains("\"formato\": \"gerenciador-eventos\"");
      assertThat(texto).contains("\"versao\": 1");
      assertThat(texto).contains("\"conteudoBase64\"");
      assertThat(texto).contains("\"sha256\"");
      assertThat(texto).contains("Formatura de Engenharia");
   }

   @Test
   void truncadoNaMetadeRejeitado() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());

      assertInvalido(Arrays.copyOf(arquivo, arquivo.length / 2));
   }

   @Test
   void hashAlteradoRejeitado() throws Exception
   {
      String texto = new String(exportar(DadosExportacao.exemplo()), StandardCharsets.UTF_8);
      String adulterado = texto.replaceFirst("\"sha256\": \"[0-9a-f]{4}", "\"sha256\": \"0000");

      assertThat(adulterado).isNotEqualTo(texto);
      assertInvalido(adulterado.getBytes(StandardCharsets.UTF_8));
   }

   @Test
   void tamanhoDivergenteRejeitado() throws Exception
   {
      String texto = new String(exportar(DadosExportacao.exemplo()), StandardCharsets.UTF_8);

      assertInvalido(texto.replaceFirst("\"tamanho\": 11", "\"tamanho\": 12").getBytes(StandardCharsets.UTF_8));
   }

   @ParameterizedTest
   @ValueSource(strings = {
      "",
      "{[",
      "[]",
      "{\"formato\":\"outro\",\"versao\":1,\"eventos\":[]}",
      "{\"formato\":\"gerenciador-eventos\",\"versao\":2,\"eventos\":[]}",
      "{\"formato\":\"gerenciador-eventos\",\"versao\":1}",
      "{\"formato\":\"gerenciador-eventos\",\"versao\":1,\"eventos\":[{\"nome\":\"x\"}]}",
      "{\"formato\":\"gerenciador-eventos\",\"versao\":1,\"eventos\":[{\"nome\":1,\"data\":{},\"local\":[]}]}",
      "{\"formato\":\"gerenciador-eventos\",\"versao\":1,\"eventos\":[{\"nome\":\"a\",\"data\":\"2026-01-01\",\"local\":\"b\",\"midias\":[{\"tipo\":\"AUDIO\"}]}]}",
      "{\"formato\":\"gerenciador-eventos\",\"versao\":1,\"eventos\":[{\"nome\":\"a\",\"data\":\"2026-01-01\",\"local\":\"b\",\"midias\":[{\"tipo\":\"IMAGEM\",\"nomeOriginal\":\"a.png\",\"tipoMime\":\"image/png\",\"tamanho\":3,\"sha256\":\"x\",\"conteudoBase64\":\"@@@\"}]}]}"
   })
   void estruturasInvalidasRejeitadas(String json)
   {
      assertInvalido(json.getBytes(StandardCharsets.UTF_8));
   }

   @Test
   void somaDasMidiasAcimaDoLimiteRejeitada() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());
      ExportadorJson comLimitePequeno = new ExportadorJson(20);

      assertThatThrownBy(() -> comLimitePequeno.importar(new ByteArrayInputStream(arquivo)))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(Exportador.MIDIAS_DEMAIS);
      assertThat(new ExportadorJson(25).importar(new ByteArrayInputStream(arquivo))).hasSize(2);
   }

   @Test
   void cabecalhoPrecisaVirAntesDosEventos()
   {
      String json = "{\"eventos\":[],\"formato\":\"gerenciador-eventos\",\"versao\":1}";

      assertInvalido(json.getBytes(StandardCharsets.UTF_8));
   }

   @Test
   void camposDesconhecidosSaoIgnorados() throws Exception
   {
      String json = "{\"formato\":\"gerenciador-eventos\",\"versao\":1,\"geradoPor\":{\"app\":\"x\"},"
         + "\"eventos\":[{\"nome\":\"Festa\",\"data\":\"2026-05-01\",\"local\":\"Rio\",\"extra\":[1,2]}]}";

      assertThat(exportador.importar(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)))).hasSize(1);
   }

   @Test
   void eventoSemMidiasNemCompartilhamentosAceito() throws Exception
   {
      String json = "{\"formato\":\"gerenciador-eventos\",\"versao\":1,\"eventos\":[{\"nome\":\"Festa\",\"data\":\"2026-05-01\",\"local\":\"Rio\"}]}";

      List<EventoExportado> lidos = exportador.importar(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));

      assertThat(lidos).hasSize(1);
      assertThat(lidos.get(0).getMidias()).isEmpty();
      assertThat(lidos.get(0).getLoginsCompartilhados()).isEmpty();
      assertThat(lidos.get(0).getDescricao()).isNull();
   }

   private byte[] exportar(List<EventoExportado> eventos) throws Exception
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      exportador.exportar(eventos, saida);
      return saida.toByteArray();
   }

   private void assertInvalido(byte arquivo[])
   {
      assertThatThrownBy(() -> exportador.importar(new ByteArrayInputStream(arquivo)))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(Exportador.ARQUIVO_INVALIDO);
   }
}
