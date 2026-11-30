package br.edu.faeterj.eventos.service.exportacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.ValidacaoException;

class ExportadorBinarioTest
{
   private ExportadorBinario exportador = new ExportadorBinario();

   @Test
   void idaEVoltaPreservaTudo() throws Exception
   {
      List<EventoExportado> originais = DadosExportacao.exemplo();

      List<EventoExportado> lidos = exportador.importar(new ByteArrayInputStream(exportar(originais)));

      DadosExportacao.conferirIgual(lidos, originais);
      assertThat(exportador.getExtensao()).isEqualTo("gevt");
   }

   @Test
   void cabecalhoComAssinaturaEVersao() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());

      assertThat(new String(arquivo, 0, 4, "US-ASCII")).isEqualTo("GEVT");
      assertThat(arquivo[7]).isEqualTo((byte) ExportadorBinario.VERSAO);
      assertThat(arquivo[11]).isEqualTo((byte) 2);
   }

   @Test
   void truncadoEmQualquerPontoRejeitado() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());

      for (int tamanho : new int[] { 0, 3, 6, 10, arquivo.length / 2, arquivo.length - 1 })
         assertInvalido(Arrays.copyOf(arquivo, tamanho));
   }

   @Test
   void assinaturaErradaRejeitada() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());
      arquivo[0] = 'X';

      assertInvalido(arquivo);
   }

   @Test
   void versaoDesconhecidaRejeitada() throws Exception
   {
      assertInvalido(cabecalho(99, 0));
   }

   @Test
   void quantidadeNegativaOuExageradaRejeitada() throws Exception
   {
      assertInvalido(cabecalho(ExportadorBinario.VERSAO, -1));
      assertInvalido(cabecalho(ExportadorBinario.VERSAO, ExportadorBinario.MAXIMO_EVENTOS + 1));
   }

   @Test
   void midiaComTamanhoAcimaDoLimiteRejeitadaSemAlocar() throws Exception
   {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      DataOutputStream saida = new DataOutputStream(bytes);
      saida.writeBytes("GEVT");
      saida.writeInt(ExportadorBinario.VERSAO);
      saida.writeInt(1);
      saida.writeUTF("Festa");
      saida.writeUTF("2026-01-01");
      saida.writeUTF("Rio");
      saida.writeUTF("");
      saida.writeInt(1);
      saida.writeUTF("VIDEO");
      saida.writeUTF("filme.mp4");
      saida.writeUTF("video/mp4");
      saida.writeLong(Video.TAMANHO_MAXIMO + 1);
      saida.flush();

      assertInvalido(bytes.toByteArray());
   }

   @Test
   void somaDasMidiasAcimaDoLimiteRejeitadaAntesDeAlocar() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());
      ExportadorBinario comLimitePequeno = new ExportadorBinario(20);

      assertThatThrownBy(() -> comLimitePequeno.importar(new ByteArrayInputStream(arquivo)))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(Exportador.MIDIAS_DEMAIS);
      assertThat(new ExportadorBinario(25).importar(new ByteArrayInputStream(arquivo))).hasSize(2);
   }

   @Test
   void lixoDepoisDoFimRejeitado() throws Exception
   {
      byte arquivo[] = exportar(DadosExportacao.exemplo());
      byte comLixo[] = Arrays.copyOf(arquivo, arquivo.length + 3);

      assertInvalido(comLixo);
   }

   @Test
   void entradaLimitadaBarraArquivoGrande()
   {
      EntradaLimitada entrada = new EntradaLimitada(new ByteArrayInputStream(new byte[20]), 10);

      assertThatThrownBy(() -> entrada.readAllBytes()).isInstanceOf(IOException.class);
   }

   private byte[] exportar(List<EventoExportado> eventos) throws Exception
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      exportador.exportar(eventos, saida);
      return saida.toByteArray();
   }

   private static byte[] cabecalho(int versao, int quantidade) throws IOException
   {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      DataOutputStream saida = new DataOutputStream(bytes);
      saida.writeBytes("GEVT");
      saida.writeInt(versao);
      saida.writeInt(quantidade);
      saida.flush();
      return bytes.toByteArray();
   }

   private void assertInvalido(byte arquivo[])
   {
      assertThatThrownBy(() -> exportador.importar(new ByteArrayInputStream(arquivo)))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(Exportador.ARQUIVO_INVALIDO);
   }
}
