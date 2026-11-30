package br.edu.faeterj.eventos.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Imagem;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.support.Fabrica;

class JdbcMidiaRepositoryIT
{
   @TempDir
   Path pasta;

   private JdbcMidiaRepository midias;
   private Evento evento;

   @BeforeEach
   void preparar()
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);
      JdbcUsuarioRepository usuarios = new JdbcUsuarioRepository(conexao);
      JdbcEventoRepository eventos = new JdbcEventoRepository(conexao);
      midias = new JdbcMidiaRepository(conexao);
      Usuario autor = Fabrica.usuario(usuarios, "Ana", "autor1", Perfil.AUTOR);
      evento = Fabrica.evento(eventos, autor.getId(), "Formatura", "2026-12-20", "Rio");
   }

   @Test
   void blobIntegroDeCincoMegabytes() throws Exception
   {
      byte conteudo[] = new byte[5 * 1024 * 1024];
      new Random(42).nextBytes(conteudo);
      Video video = video("filme.mp4", conteudo);

      Midia salva = midias.inserir(video, conteudo);
      byte lido[] = midias.buscarConteudo(salva.getId()).orElseThrow();

      assertThat(sha256(lido)).isEqualTo(sha256(conteudo));
      assertThat(lido.length).isEqualTo(conteudo.length);
   }

   @Test
   void listarDevolveSubclasseCertaComMiniaturaESemConteudo()
   {
      Imagem imagem = new Imagem();
      imagem.setEventoId(evento.getId());
      imagem.setNomeOriginal("praia.jpg");
      imagem.setTipoMime("image/jpeg");
      imagem.setTamanho(4);
      imagem.setSha256("hash-imagem");
      imagem.setMiniatura(new byte[] { 9, 9 });
      midias.inserir(imagem, new byte[] { 1, 2, 3, 4 });
      midias.inserir(video("filme.mp4", new byte[] { 5, 6 }), new byte[] { 5, 6 });

      List<Midia> lista = midias.listarDoEvento(evento.getId());

      assertThat(lista).hasSize(2);
      Midia primeira = lista.get(0);
      assertThat(primeira).isInstanceOf(Imagem.class);
      assertThat(primeira.getTipo()).isEqualTo(TipoMidia.IMAGEM);
      assertThat(primeira.getNomeOriginal()).isEqualTo("praia.jpg");
      assertThat(primeira.getTipoMime()).isEqualTo("image/jpeg");
      assertThat(primeira.getTamanho()).isEqualTo(4);
      assertThat(primeira.getSha256()).isEqualTo("hash-imagem");
      assertThat(primeira.getMiniatura()).containsExactly(9, 9);
      assertThat(primeira.getCriadoEm()).isNotNull();
      assertThat(lista.get(1)).isInstanceOf(Video.class);
   }

   @Test
   void buscarPorIdEExcluir()
   {
      Midia salva = midias.inserir(video("filme.mp4", new byte[] { 1 }), new byte[] { 1 });

      assertThat(midias.buscarPorId(salva.getId())).isPresent();
      midias.excluir(salva.getId());

      assertThat(midias.buscarPorId(salva.getId())).isEmpty();
      assertThat(midias.buscarConteudo(salva.getId())).isEmpty();
      assertThat(midias.buscarConteudo(9999)).isEmpty();
   }

   private Video video(String nome, byte conteudo[])
   {
      Video video = new Video();
      video.setEventoId(evento.getId());
      video.setNomeOriginal(nome);
      video.setTipoMime("video/mp4");
      video.setTamanho(conteudo.length);
      video.setSha256("hash-" + nome);
      return video;
   }

   private static String sha256(byte dados[]) throws Exception
   {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
   }
}
