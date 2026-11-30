package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ArquivosTemporarios;
import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.jdbc.JdbcCompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcEventoRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcMidiaRepository;
import br.edu.faeterj.eventos.repository.jdbc.JdbcUsuarioRepository;
import br.edu.faeterj.eventos.service.exportacao.EventoExportado;
import br.edu.faeterj.eventos.service.exportacao.Exportador;
import br.edu.faeterj.eventos.service.exportacao.ExportadorBinario;
import br.edu.faeterj.eventos.service.exportacao.ExportadorJson;
import br.edu.faeterj.eventos.service.exportacao.MidiaExportada;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.support.Fabrica;

/**
 * Exportação seguida de importação num banco limpo, com SQLite real.
 */
class ExportacaoServiceIT
{
   private static final byte CABECALHO_MP4[] = { 0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6F, 0x6D };

   @TempDir
   Path pasta;

   /** Serviços e repositórios ligados a um banco. */
   private static class Ambiente
   {
      JdbcUsuarioRepository usuarios;
      JdbcEventoRepository eventos;
      JdbcMidiaRepository midias;
      JdbcCompartilhamentoRepository compartilhamentos;
      MidiaService midiaService;
      CompartilhamentoService compartilhamentoService;
      ExportacaoService exportacao;

      Ambiente(Path diretorio)
      {
         Conexao conexao = BancoTeste.criarConexao(diretorio);
         usuarios = new JdbcUsuarioRepository(conexao);
         eventos = new JdbcEventoRepository(conexao);
         midias = new JdbcMidiaRepository(conexao);
         compartilhamentos = new JdbcCompartilhamentoRepository(conexao);
         AutorizacaoService autorizacao = new AutorizacaoService(compartilhamentos);
         EventoService eventoService = new EventoService(eventos, autorizacao);
         midiaService = new MidiaService(midias, eventos, autorizacao, new GeradorMiniatura(),
            new ArquivosTemporarios(diretorio.resolve("tmp")));
         compartilhamentoService = new CompartilhamentoService(compartilhamentos, eventos, usuarios, autorizacao, conexao);
         exportacao = new ExportacaoService(eventos, midias, compartilhamentos, usuarios, eventoService, midiaService,
            autorizacao, conexao);
      }
   }

   @Test
   void jsonExportadoEImportadoNoutroBanco() throws Exception
   {
      exportarEImportar(new ExportadorJson());
   }

   @Test
   void binarioExportadoEImportadoNoutroBanco() throws Exception
   {
      exportarEImportar(new ExportadorBinario());
   }

   private void exportarEImportar(Exportador exportador) throws Exception
   {
      Ambiente origem = new Ambiente(pasta.resolve("origem"));
      Usuario autor1 = Fabrica.usuario(origem.usuarios, "Ana", "autor1", Perfil.AUTOR);
      Usuario visu1 = Fabrica.usuario(origem.usuarios, "Carla", "visu1", Perfil.VISUALIZADOR);
      Usuario visu2 = Fabrica.usuario(origem.usuarios, "Diego", "visu2", Perfil.VISUALIZADOR);
      Evento formatura = Fabrica.evento(origem.eventos, autor1.getId(), "Formatura", "2026-12-20", "Rio");
      Fabrica.evento(origem.eventos, autor1.getId(), "Reunião", "2026-03-02", "Niterói");
      origem.midiaService.adicionar(autor1, formatura.getId(), "palco.png", png());
      origem.midiaService.adicionar(autor1, formatura.getId(), "discurso.mp4", Arrays.copyOf(CABECALHO_MP4, 2048));
      origem.compartilhamentoService.compartilhar(autor1, formatura.getId(), visu1.getId());
      origem.compartilhamentoService.compartilhar(autor1, formatura.getId(), visu2.getId());

      ByteArrayOutputStream arquivo = new ByteArrayOutputStream();
      origem.exportacao.exportar(autor1, List.of(), exportador, arquivo);

      Ambiente destino = new Ambiente(pasta.resolve("destino"));
      Usuario autor2 = Fabrica.usuario(destino.usuarios, "Bruno", "autor2", Perfil.AUTOR);
      Usuario visu1Destino = Fabrica.usuario(destino.usuarios, "Carla", "visu1", Perfil.VISUALIZADOR);

      RelatorioImportacao relatorio = destino.exportacao.importar(autor2, exportador,
         new ByteArrayInputStream(arquivo.toByteArray()));

      assertThat(relatorio.getEventos()).isEqualTo(2);
      assertThat(relatorio.getMidias()).isEqualTo(2);
      assertThat(relatorio.getCompartilhamentos()).isEqualTo(1);
      assertThat(relatorio.getAvisos()).containsExactly("Login 'visu2' ignorado: não é um visualizador ativo.");

      List<Evento> importados = destino.eventos.listarDoAutor(autor2.getId(), new FiltroEvento());
      assertThat(importados).extracting(Evento::getNome).containsExactly("Reunião", "Formatura");
      Evento formaturaImportada = importados.get(1);
      assertThat(formaturaImportada.getAutorId()).isEqualTo(autor2.getId());
      assertThat(shas(destino.midias.listarDoEvento(formaturaImportada.getId())))
         .isEqualTo(shas(origem.midias.listarDoEvento(formatura.getId())));
      assertThat(destino.compartilhamentos.listarDoEvento(formaturaImportada.getId()))
         .extracting(Compartilhamento::getVisualizadorId).containsExactly(visu1Destino.getId());
      assertThat(relatorio.resumo()).contains("2 eventos").contains("2 mídias").contains("1 compartilhamento");
   }

   @Test
   void erroEmQualquerEventoDesfazAImportacaoInteira()
   {
      Ambiente ambiente = new Ambiente(pasta.resolve("banco"));
      Usuario autor = Fabrica.usuario(ambiente.usuarios, "Ana", "autor1", Perfil.AUTOR);
      List<EventoExportado> lote = new ArrayList<>();
      EventoExportado valido = new EventoExportado("Válido", "2026-01-10", "Rio", null);
      valido.getMidias().add(new MidiaExportada(TipoMidia.VIDEO, "a.mp4", "video/mp4", Arrays.copyOf(CABECALHO_MP4, 64)));
      lote.add(valido);
      lote.add(new EventoExportado("   ", "2026-01-11", "Rio", null));

      assertThatThrownBy(() -> ambiente.exportacao.importar(autor, fixo(lote), InputStream.nullInputStream()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessageContaining("Evento 2")
         .hasMessageContaining("Informe o nome do evento.");
      assertThat(ambiente.eventos.contarDoAutor(autor.getId())).isZero();
   }

   @Test
   void dataInvalidaNoArquivoRejeitada()
   {
      Ambiente ambiente = new Ambiente(pasta.resolve("banco"));
      Usuario autor = Fabrica.usuario(ambiente.usuarios, "Ana", "autor1", Perfil.AUTOR);
      List<EventoExportado> lote = List.of(new EventoExportado("Festa", "2026-02-31", "Rio", null));

      assertThatThrownBy(() -> ambiente.exportacao.importar(autor, fixo(lote), InputStream.nullInputStream()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Evento 1 (Festa): data inválida no arquivo.");
   }

   @Test
   void midiaComConteudoFalsoNaImportacaoRejeitada()
   {
      Ambiente ambiente = new Ambiente(pasta.resolve("banco"));
      Usuario autor = Fabrica.usuario(ambiente.usuarios, "Ana", "autor1", Perfil.AUTOR);
      EventoExportado evento = new EventoExportado("Festa", "2026-02-10", "Rio", null);
      evento.getMidias().add(new MidiaExportada(TipoMidia.IMAGEM, "foto.jpg", "image/jpeg", new byte[] { 0x4D, 0x5A, 0, 0 }));

      assertThatThrownBy(() -> ambiente.exportacao.importar(autor, fixo(List.of(evento)), InputStream.nullInputStream()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessageContaining("Evento 1 (Festa)");
      assertThat(ambiente.eventos.contarDoAutor(autor.getId())).isZero();
   }

   @Test
   void soOAutorExportaOsProprios()
   {
      Ambiente ambiente = new Ambiente(pasta.resolve("banco"));
      Usuario autor1 = Fabrica.usuario(ambiente.usuarios, "Ana", "autor1", Perfil.AUTOR);
      Usuario autor2 = Fabrica.usuario(ambiente.usuarios, "Bruno", "autor2", Perfil.AUTOR);
      Usuario visu1 = Fabrica.usuario(ambiente.usuarios, "Carla", "visu1", Perfil.VISUALIZADOR);
      Evento deAna = Fabrica.evento(ambiente.eventos, autor1.getId(), "Formatura", "2026-12-20", "Rio");

      assertThatThrownBy(() -> ambiente.exportacao.exportar(autor2, List.of(deAna.getId()), new ExportadorJson(), OutputStream.nullOutputStream()))
         .isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> ambiente.exportacao.exportar(visu1, List.of(), new ExportadorJson(), OutputStream.nullOutputStream()))
         .isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> ambiente.exportacao.importar(visu1, new ExportadorJson(), InputStream.nullInputStream()))
         .isInstanceOf(AcessoNegadoException.class);
   }

   /** Exportador falso que devolve uma lista pronta, para testar só as regras de importação. */
   private static Exportador fixo(List<EventoExportado> eventos)
   {
      return new Exportador()
      {
         @Override
         public void exportar(List<EventoExportado> lista, OutputStream saida)
         {
         }

         @Override
         public List<EventoExportado> importar(InputStream entrada)
         {
            return eventos;
         }

         @Override
         public String getExtensao()
         {
            return "teste";
         }

         @Override
         public String getDescricao()
         {
            return "Teste";
         }
      };
   }

   private static List<String> shas(List<Midia> midias)
   {
      return midias.stream().map(Midia::getSha256).sorted().toList();
   }

   private static byte[] png() throws Exception
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      ImageIO.write(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB), "png", saida);
      return saida.toByteArray();
   }
}
