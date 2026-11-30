package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ArquivosTemporarios;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Imagem;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.MidiaRepository;

class MidiaServiceTest
{
   private static final byte CABECALHO_MP4[] = { 0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6F, 0x6D };

   @TempDir
   Path pasta;

   private MidiaRepository midias;
   private CompartilhamentoRepository compartilhamentos;
   private MidiaService servico;
   private Usuario autor1;
   private Usuario autor2;
   private Usuario visu1;
   private Usuario admin;
   private byte png[];

   @BeforeEach
   void preparar() throws Exception
   {
      midias = mock(MidiaRepository.class);
      EventoRepository eventos = mock(EventoRepository.class);
      compartilhamentos = mock(CompartilhamentoRepository.class);
      servico = new MidiaService(midias, eventos, new AutorizacaoService(compartilhamentos), new GeradorMiniatura(),
         new ArquivosTemporarios(pasta.resolve("tmp")));

      autor1 = usuario(2, Perfil.AUTOR);
      autor2 = usuario(3, Perfil.AUTOR);
      visu1 = usuario(4, Perfil.VISUALIZADOR);
      admin = usuario(1, Perfil.ADMINISTRADOR);

      Evento evento = new Evento("Formatura", LocalDate.of(2026, 12, 20), "Rio", null, 2);
      evento.setId(10);
      when(eventos.buscarPorId(10)).thenReturn(Optional.of(evento));
      when(midias.inserir(any(), any())).thenAnswer(chamada ->
      {
         Midia midia = chamada.getArgument(0);
         midia.setId(50);
         return midia;
      });
      png = pngDe(800, 400);
   }

   @Test
   void pngRealAceitoComMiniaturaHashEMime() throws Exception
   {
      Midia midia = servico.adicionar(autor1, 10, "foto.PNG", png);

      assertThat(midia).isInstanceOf(Imagem.class);
      assertThat(midia.getEventoId()).isEqualTo(10);
      assertThat(midia.getTipoMime()).isEqualTo("image/png");
      assertThat(midia.getTamanho()).isEqualTo(png.length);
      assertThat(midia.getSha256()).matches("[0-9a-f]{64}");
      assertThat(midia.getNomeOriginal()).isEqualTo("foto.PNG");
      BufferedImage miniatura = ImageIO.read(new java.io.ByteArrayInputStream(midia.getMiniatura()));
      assertThat(miniatura.getWidth()).isLessThanOrEqualTo(GeradorMiniatura.LADO_MAXIMO);
      verify(midias).inserir(midia, png);
   }

   @Test
   void executavelRenomeadoParaJpgRejeitado()
   {
      byte executavel[] = { 0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00, 0x04, 0x00 };

      assertValidacao(() -> servico.adicionar(autor1, 10, "virus.jpg", executavel),
         "O conteúdo do arquivo não corresponde a uma imagem JPEG/PNG ou a um vídeo MP4.");
      verify(midias, never()).inserir(any(), any());
   }

   @Test
   void pngRenomeadoParaMp4Rejeitado()
   {
      assertValidacao(() -> servico.adicionar(autor1, 10, "filme.mp4", png),
         "O conteúdo do arquivo não corresponde a uma imagem JPEG/PNG ou a um vídeo MP4.");
   }

   @Test
   void arquivoVazioRejeitado()
   {
      assertValidacao(() -> servico.adicionar(autor1, 10, "foto.jpg", new byte[0]), "O arquivo está vazio.");
   }

   @Test
   void extensaoNaoSuportadaRejeitada()
   {
      assertValidacao(() -> servico.adicionar(autor1, 10, "animacao.gif", png), "Formato não suportado. Use JPEG, PNG ou MP4.");
      assertValidacao(() -> servico.adicionar(autor1, 10, "semextensao", png), "Formato não suportado. Use JPEG, PNG ou MP4.");
   }

   @Test
   void imagemNoLimiteExatoAceitaEUmByteAMaisRejeitada()
   {
      byte exato[] = Arrays.copyOf(png, (int) Imagem.TAMANHO_MAXIMO);
      assertThat(servico.adicionar(autor1, 10, "grande.png", exato).getTamanho()).isEqualTo(Imagem.TAMANHO_MAXIMO);

      byte acima[] = Arrays.copyOf(png, (int) Imagem.TAMANHO_MAXIMO + 1);
      assertValidacao(() -> servico.adicionar(autor1, 10, "grande.png", acima), "Arquivo acima do limite de 10 MB para imagens.");
   }

   @Test
   void videoNoLimiteExatoAceitoEUmByteAMaisRejeitado()
   {
      byte exato[] = Arrays.copyOf(CABECALHO_MP4, (int) Video.TAMANHO_MAXIMO);
      assertThat(servico.adicionar(autor1, 10, "filme.mp4", exato)).isInstanceOf(Video.class);

      byte acima[] = Arrays.copyOf(CABECALHO_MP4, (int) Video.TAMANHO_MAXIMO + 1);
      assertValidacao(() -> servico.adicionar(autor1, 10, "filme.mp4", acima), "Arquivo acima do limite de 100 MB para vídeos.");
   }

   @Test
   void jpegCorrompidoRejeitado()
   {
      byte quebrado[] = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3, 4, 5, 6, 7, 8 };

      assertValidacao(() -> servico.adicionar(autor1, 10, "quebrada.jpg", quebrado),
         "Não foi possível ler a imagem: o arquivo está corrompido ou incompleto.");
   }

   @Test
   void bombaDeDescompressaoRejeitadaPeloCabecalho() throws Exception
   {
      // PNG pequeno cujo cabeçalho IHDR declara 20000 x 20000 pixels
      byte bomba[] = pngDe(2, 2);
      java.nio.ByteBuffer.wrap(bomba, 16, 8).putInt(20000).putInt(20000);

      assertValidacao(() -> servico.adicionar(autor1, 10, "bomba.png", bomba),
         "A imagem tem dimensões acima do permitido (até 12000 pixels por lado e 40 megapixels).");
   }

   @Test
   void arquivoDoDiscoAcimaDoLimiteRejeitadoPeloTamanho() throws Exception
   {
      Path grande = pasta.resolve("grande.jpg");
      Files.write(grande, new byte[(int) Imagem.TAMANHO_MAXIMO + 1]);

      assertValidacao(() -> servico.adicionar(autor1, 10, grande), "Arquivo acima do limite de 10 MB para imagens.");
   }

   @Test
   void arquivoDoDiscoValidoAceito() throws Exception
   {
      Path foto = pasta.resolve("praia.png");
      Files.write(foto, png);

      assertThat(servico.adicionar(autor1, 10, foto).getNomeOriginal()).isEqualTo("praia.png");
   }

   @Test
   void soODonoAdicionaERemove()
   {
      assertNaoEncontrado(() -> servico.adicionar(autor2, 10, "foto.png", png), "Evento não encontrado.");
      assertNaoEncontrado(() -> servico.adicionar(visu1, 10, "foto.png", png), "Evento não encontrado.");

      when(midias.buscarPorId(50)).thenReturn(Optional.of(midiaDoEvento(50, new Imagem(), "foto.png")));
      assertNaoEncontrado(() -> servico.remover(autor2, 50), "Mídia não encontrada.");
      verify(midias, never()).excluir(anyInt());

      servico.remover(autor1, 50);
      verify(midias).excluir(50);
   }

   @Test
   void visualizadorSemCompartilhamentoNaoLeConteudoNemLista()
   {
      when(midias.buscarPorId(50)).thenReturn(Optional.of(midiaDoEvento(50, new Imagem(), "foto.png")));
      when(midias.buscarConteudo(50)).thenReturn(Optional.of(png));

      assertNaoEncontrado(() -> servico.obterConteudo(visu1, 50), "Mídia não encontrada.");
      assertNaoEncontrado(() -> servico.obterConteudo(admin, 50), "Mídia não encontrada.");
      assertNaoEncontrado(() -> servico.listar(visu1, 10), "Evento não encontrado.");
      verify(midias, never()).buscarConteudo(anyInt());

      when(compartilhamentos.existe(10, 4)).thenReturn(true);
      assertThat(servico.obterConteudo(visu1, 50)).isEqualTo(png);
      when(midias.listarDoEvento(10)).thenReturn(List.of());
      assertThat(servico.listar(visu1, 10)).isEmpty();
   }

   @Test
   void temporarioUsaNomeGeradoDentroDaPasta() throws Exception
   {
      when(midias.buscarPorId(51)).thenReturn(Optional.of(midiaDoEvento(51, new Video(), "../../../Windows/x.mp4")));
      byte video[] = Arrays.copyOf(CABECALHO_MP4, 64);
      when(midias.buscarConteudo(51)).thenReturn(Optional.of(video));

      Path extraido = servico.extrairParaArquivoTemporario(autor1, 51);

      assertThat(extraido.getParent()).isEqualTo(pasta.resolve("tmp"));
      assertThat(extraido.getFileName().toString()).matches("midia-[0-9a-f-]{36}\\.mp4");
      assertThat(Files.readAllBytes(extraido)).isEqualTo(video);
   }

   @Test
   void nomeOriginalGuardaSoONomeDoArquivo()
   {
      Midia midia = servico.preparar("C:\\Users\\ana\\Fotos\\..\\praia.png", png);

      assertThat(midia.getNomeOriginal()).isEqualTo("praia.png");
   }

   private Midia midiaDoEvento(int id, Midia midia, String nome)
   {
      midia.setId(id);
      midia.setEventoId(10);
      midia.setNomeOriginal(nome);
      midia.setTipoMime(midia instanceof Video ? "video/mp4" : "image/png");
      return midia;
   }

   private static byte[] pngDe(int largura, int altura) throws Exception
   {
      BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
      Graphics2D g = imagem.createGraphics();
      g.setColor(Color.ORANGE);
      g.fillRect(0, 0, largura, altura);
      g.dispose();
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      ImageIO.write(imagem, "png", saida);
      return saida.toByteArray();
   }

   private static Usuario usuario(int id, Perfil perfil)
   {
      Usuario usuario = new Usuario("Usuário " + id, "u" + id, perfil);
      usuario.setId(id);
      return usuario;
   }

   private static void assertValidacao(Executable chamada, String mensagem)
   {
      assertThatThrownBy(chamada::execute).isInstanceOf(ValidacaoException.class).hasMessage(mensagem);
   }

   private static void assertNaoEncontrado(Executable chamada, String mensagem)
   {
      assertThatThrownBy(chamada::execute).isInstanceOf(NaoEncontradoException.class).hasMessage(mensagem);
   }
}
