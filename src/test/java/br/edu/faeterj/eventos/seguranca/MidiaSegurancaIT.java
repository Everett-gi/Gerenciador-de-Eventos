package br.edu.faeterj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * SEG-06 (arquivos, caminhos e mídias): extensão falsa, nomes com "../",
 * arquivo gigante e arquivos temporários de reprodução.
 */
class MidiaSegurancaIT
{
   @TempDir
   Path pasta;

   private ContextoAplicacao app;
   private int eventoId;

   @BeforeEach
   void preparar()
   {
      app = BancoTeste.criarContexto(pasta);
      app.getLoginController().entrar("autor1", DadosDemo.SENHA_DEMO.toCharArray());
      eventoId = app.getEventoController().listarMeusEventos(DadosDemo.EVENTO_PRINCIPAL, null, null, null).get(0).getId();
   }

   @Test
   void executavelComExtensaoDeImagemRecusado() throws Exception
   {
      Path falso = pasta.resolve("foto.png");
      Files.write(falso, new byte[] { 'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0, 4, 0, 0, 0 });

      assertThatThrownBy(() -> app.getMidiaController().adicionar(eventoId, falso))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("O conteúdo do arquivo não corresponde a uma imagem JPEG/PNG ou a um vídeo MP4.");
   }

   @Test
   void arquivoGiganteRecusadoSemSerLido() throws Exception
   {
      Path gigante = pasta.resolve("gigante.mp4");
      try (RandomAccessFile arquivo = new RandomAccessFile(gigante.toFile(), "rw"))
      {
         arquivo.setLength(2L * Video.TAMANHO_MAXIMO);
      }

      assertThatThrownBy(() -> app.getMidiaController().adicionar(eventoId, gigante))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Arquivo acima do limite de 100 MB para vídeos.");
   }

   @Test
   void nomeComCaminhoRelativoGuardadoSoComoTextoEReproducaoNaPastaTemporaria() throws Exception
   {
      Path video = pasta.resolve("filme.mp4");
      Files.write(video, new byte[] { 0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm', 1, 2, 3 });
      Midia salva = app.getMidiaService().adicionar(app.getLoginController().getUsuarioLogado(), eventoId,
         "..\\..\\..\\Windows\\System32\\filme.mp4", Files.readAllBytes(video));

      assertThat(salva.getNomeOriginal()).isEqualTo("filme.mp4");

      Path extraido = app.getMidiaController().prepararReproducao(salva.getId());
      Path temporaria = app.getConfiguracao().getDiretorioTemporario().toAbsolutePath().normalize();
      assertThat(extraido.toAbsolutePath().normalize().getParent()).isEqualTo(temporaria);
      assertThat(extraido.getFileName().toString()).matches("midia-[0-9a-f-]{36}\\.mp4");

      app.getTemporarios().limpar();
      assertThat(Files.exists(extraido)).isFalse();
   }
}
