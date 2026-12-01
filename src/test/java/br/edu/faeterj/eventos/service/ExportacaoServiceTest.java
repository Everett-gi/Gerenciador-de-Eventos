package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.MidiaRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.service.exportacao.EventoExportado;
import br.edu.faeterj.eventos.service.exportacao.Exportador;
import br.edu.faeterj.eventos.service.exportacao.ExportadorBinario;
import br.edu.faeterj.eventos.service.exportacao.MidiaExportada;
import br.edu.faeterj.eventos.support.TransacaoDireta;

/**
 * Revisão final (achado Important 3): a exportação precisa caber na importação (senão o
 * "backup" não volta) e não pode carregar as mídias de todos os eventos de uma vez na memória.
 */
class ExportacaoServiceTest
{
   private static final long MB = 1024L * 1024;

   private EventoRepository eventos;
   private MidiaRepository midias;
   private UsuarioRepository usuarios;
   private ExportacaoService servico;
   private Usuario autor;

   @BeforeEach
   void preparar()
   {
      eventos = mock(EventoRepository.class);
      midias = mock(MidiaRepository.class);
      CompartilhamentoRepository compartilhamentos = mock(CompartilhamentoRepository.class);
      AutorizacaoService autorizacao = new AutorizacaoService(compartilhamentos);
      usuarios = mock(UsuarioRepository.class);
      servico = new ExportacaoService(eventos, midias, compartilhamentos, usuarios,
         mock(EventoService.class), mock(MidiaService.class), autorizacao, new TransacaoDireta().getConexao());

      autor = new Usuario("Ana Autora", "autor1", Perfil.AUTOR);
      autor.setId(2);
      autor.setAtivo(true);
      Evento evento = new Evento("Formatura", LocalDate.of(2026, 12, 19), "Rio", null, 2);
      evento.setId(10);
      when(eventos.listarDoAutor(eq(2), any())).thenReturn(List.of(evento));
      when(usuarios.buscarPorId(2)).thenReturn(Optional.of(autor));
   }

   /**
    * Auditoria 2 (A-08): a leitura de um arquivo grande acontece antes da transação. Se o administrador
    * desativar a conta nesse meio-tempo, nada pode ser gravado: o autor é relido dentro da transação.
    */
   @Test
   void contaDesativadaDuranteALeituraDoArquivoNaoImportaNada()
   {
      Usuario desativado = new Usuario("Ana Autora", "autor1", Perfil.AUTOR);
      desativado.setId(2);
      desativado.setAtivo(false);
      when(usuarios.buscarPorId(2)).thenReturn(Optional.of(desativado));
      Exportador umEvento = new ExportadorFalso(List.of(new EventoExportado("Festa", "2026-12-20", "Rio", null)));

      assertThatThrownBy(() -> servico.importar(autor, umEvento, InputStream.nullInputStream()))
         .isInstanceOf(AcessoNegadoException.class);
      verify(eventos, never()).inserir(any());
   }

   @Test
   void exportacaoAcimaDoLimiteDaImportacaoEhRecusadaSemLerOsConteudos()
   {
      when(midias.listarDoEvento(10)).thenReturn(List.of(video(1, 300 * MB), video(2, 300 * MB)));
      ByteArrayOutputStream saida = new ByteArrayOutputStream();

      assertThatThrownBy(() -> servico.exportar(autor, List.of(), new ExportadorBinario(), saida))
         .isInstanceOf(ValidacaoException.class)
         .hasMessageContaining("512 MB");
      verify(midias, never()).buscarConteudo(anyInt());
      assertThat(saida.size()).isZero();
   }

   @Test
   void conteudoDeCadaMidiaEhLidoSoNaHoraDeGravar() throws Exception
   {
      when(midias.listarDoEvento(10)).thenReturn(List.of(video(1, 3), video(2, 2)));
      when(midias.buscarConteudo(1)).thenReturn(Optional.of(new byte[] { 1, 2, 3 }));
      when(midias.buscarConteudo(2)).thenReturn(Optional.of(new byte[] { 4, 5 }));
      List<byte[]> gravados = new ArrayList<>();

      servico.exportar(autor, List.of(), new Exportador()
      {
         @Override
         public void exportar(List<EventoExportado> lista, OutputStream saida)
         {
            // nada foi lido do banco antes de o exportador começar a gravar
            verify(midias, never()).buscarConteudo(anyInt());
            for (MidiaExportada midia : lista.get(0).getMidias())
               gravados.add(midia.getConteudo());
         }

         @Override
         public List<EventoExportado> importar(InputStream entrada)
         {
            throw new UnsupportedOperationException();
         }

         @Override
         public String getExtensao()
         {
            return "teste";
         }

         @Override
         public String getDescricao()
         {
            return "teste";
         }
      }, new ByteArrayOutputStream());

      assertThat(gravados).containsExactly(new byte[] { 1, 2, 3 }, new byte[] { 4, 5 });
   }

   /** Exportador que devolve uma lista pronta na importação (sem ler arquivo). */
   private record ExportadorFalso(List<EventoExportado> lidos) implements Exportador
   {
      @Override
      public void exportar(List<EventoExportado> eventos, OutputStream saida)
      {
         throw new UnsupportedOperationException();
      }

      @Override
      public List<EventoExportado> importar(InputStream entrada)
      {
         return lidos;
      }

      @Override
      public String getExtensao()
      {
         return "falso";
      }

      @Override
      public String getDescricao()
      {
         return "falso";
      }
   }

   private static Midia video(int id, long tamanho)
   {
      Midia midia = Midia.nova(TipoMidia.VIDEO);
      midia.setId(id);
      midia.setEventoId(10);
      midia.setNomeOriginal("video-" + id + ".mp4");
      midia.setTipoMime("video/mp4");
      midia.setTamanho(tamanho);
      return midia;
   }
}
