package br.edu.faeterj.eventos.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.entity.Imagem;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.support.Fabrica;

class JdbcEventoRepositoryIT
{
   @TempDir
   Path pasta;

   private JdbcUsuarioRepository usuarios;
   private JdbcEventoRepository eventos;
   private JdbcMidiaRepository midias;
   private JdbcCompartilhamentoRepository compartilhamentos;
   private Usuario autor1;
   private Usuario autor2;
   private Usuario visu1;

   @BeforeEach
   void preparar()
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);
      usuarios = new JdbcUsuarioRepository(conexao);
      eventos = new JdbcEventoRepository(conexao);
      midias = new JdbcMidiaRepository(conexao);
      compartilhamentos = new JdbcCompartilhamentoRepository(conexao);
      autor1 = Fabrica.usuario(usuarios, "Ana Autora", "autor1", Perfil.AUTOR);
      autor2 = Fabrica.usuario(usuarios, "Bruno Autor", "autor2", Perfil.AUTOR);
      visu1 = Fabrica.usuario(usuarios, "Carla", "visu1", Perfil.VISUALIZADOR);
   }

   @Test
   void inserirEBuscarComNomeDoAutor()
   {
      Evento criado = Fabrica.evento(eventos, autor1.getId(), "Formatura", "2026-12-20", "Rio de Janeiro");

      Evento lido = eventos.buscarPorId(criado.getId()).orElseThrow();
      assertThat(lido.getNome()).isEqualTo("Formatura");
      assertThat(lido.getData()).isEqualTo(LocalDate.of(2026, 12, 20));
      assertThat(lido.getLocal()).isEqualTo("Rio de Janeiro");
      assertThat(lido.getDescricao()).isEqualTo("Descrição de Formatura");
      assertThat(lido.getAutorId()).isEqualTo(autor1.getId());
      assertThat(lido.getAutorNome()).isEqualTo("Ana Autora");
      assertThat(lido.getCriadoEm()).isNotNull();
   }

   @Test
   void atualizarMantemOAutor()
   {
      Evento evento = Fabrica.evento(eventos, autor1.getId(), "Formatura", "2026-12-20", "Rio");
      evento.setNome("Formatura 2026");
      evento.setData(LocalDate.of(2026, 12, 21));
      evento.setLocal("Niterói");
      evento.setDescricao(null);
      evento.setAutorId(autor2.getId());

      eventos.atualizar(evento);

      Evento lido = eventos.buscarPorId(evento.getId()).orElseThrow();
      assertThat(lido.getNome()).isEqualTo("Formatura 2026");
      assertThat(lido.getData()).isEqualTo(LocalDate.of(2026, 12, 21));
      assertThat(lido.getLocal()).isEqualTo("Niterói");
      assertThat(lido.getDescricao()).isNull();
      assertThat(lido.getAutorId()).isEqualTo(autor1.getId());
   }

   @Test
   void listarDoAutorOrdenadoPorDataENome()
   {
      Fabrica.evento(eventos, autor1.getId(), "Zeta", "2026-12-20", "Rio");
      Fabrica.evento(eventos, autor1.getId(), "Alfa", "2026-12-20", "Rio");
      Fabrica.evento(eventos, autor1.getId(), "Antes", "2026-01-05", "Rio");
      Fabrica.evento(eventos, autor2.getId(), "Do outro autor", "2026-03-01", "Rio");

      assertThat(nomes(eventos.listarDoAutor(autor1.getId(), new FiltroEvento())))
         .containsExactly("Antes", "Alfa", "Zeta");
      assertThat(eventos.contarDoAutor(autor1.getId())).isEqualTo(3);
   }

   @Test
   void filtrosPorNomeDatasELocal()
   {
      Fabrica.evento(eventos, autor1.getId(), "Formatura de Engenharia", "2026-12-20", "Rio de Janeiro");
      Fabrica.evento(eventos, autor1.getId(), "Viagem a Paraty", "2026-07-10", "Paraty");
      Fabrica.evento(eventos, autor1.getId(), "Reunião", "2026-03-02", "Rio de Janeiro");

      assertThat(nomes(eventos.listarDoAutor(autor1.getId(), new FiltroEvento("formatura", null, null, null, null))))
         .containsExactly("Formatura de Engenharia");
      assertThat(nomes(eventos.listarDoAutor(autor1.getId(),
         new FiltroEvento(null, LocalDate.of(2026, 3, 2), LocalDate.of(2026, 7, 10), null, null))))
         .containsExactly("Reunião", "Viagem a Paraty");
      assertThat(nomes(eventos.listarDoAutor(autor1.getId(), new FiltroEvento(null, null, null, "rio", null))))
         .containsExactly("Reunião", "Formatura de Engenharia");
   }

   @Test
   void filtroComCuringasELiteral()
   {
      Fabrica.evento(eventos, autor1.getId(), "100% festa", "2026-12-20", "Rio");
      Fabrica.evento(eventos, autor1.getId(), "1000 festa", "2026-12-21", "Rio");

      assertThat(nomes(eventos.listarDoAutor(autor1.getId(), new FiltroEvento("100%", null, null, null, null))))
         .containsExactly("100% festa");
      assertThat(eventos.listarDoAutor(autor1.getId(), new FiltroEvento("' OR '1'='1", null, null, null, null))).isEmpty();
      assertThat(eventos.listarDoAutor(autor1.getId(), new FiltroEvento(null, null, null, "%", null))).isEmpty();
   }

   @Test
   void listarCompartilhadosComFiltroPorAutor()
   {
      Evento deAna = Fabrica.evento(eventos, autor1.getId(), "Formatura", "2026-12-20", "Rio");
      Evento deBruno = Fabrica.evento(eventos, autor2.getId(), "Aniversário", "2026-05-01", "Niterói");
      Fabrica.evento(eventos, autor1.getId(), "Privado", "2026-06-01", "Rio");
      compartilhamentos.inserir(deAna.getId(), visu1.getId());
      compartilhamentos.inserir(deBruno.getId(), visu1.getId());

      assertThat(nomes(eventos.listarCompartilhadosCom(visu1.getId(), new FiltroEvento())))
         .containsExactly("Aniversário", "Formatura");
      assertThat(nomes(eventos.listarCompartilhadosCom(visu1.getId(), new FiltroEvento(null, null, null, null, "bruno"))))
         .containsExactly("Aniversário");
   }

   @Test
   void excluirEventoApagaMidiasECompartilhamentos()
   {
      Evento evento = Fabrica.evento(eventos, autor1.getId(), "Formatura", "2026-12-20", "Rio");
      Imagem imagem = new Imagem();
      imagem.setEventoId(evento.getId());
      imagem.setNomeOriginal("foto.png");
      imagem.setTipoMime("image/png");
      imagem.setTamanho(3);
      imagem.setSha256("abc");
      int midiaId = midias.inserir(imagem, new byte[] { 1, 2, 3 }).getId();
      compartilhamentos.inserir(evento.getId(), visu1.getId());

      eventos.excluir(evento.getId());

      assertThat(eventos.buscarPorId(evento.getId())).isEmpty();
      assertThat(midias.buscarPorId(midiaId)).isEmpty();
      assertThat(midias.buscarConteudo(midiaId)).isEmpty();
      assertThat(compartilhamentos.existe(evento.getId(), visu1.getId())).isFalse();
   }

   private static List<String> nomes(List<Evento> lista)
   {
      return lista.stream().map(Evento::getNome).toList();
   }
}
