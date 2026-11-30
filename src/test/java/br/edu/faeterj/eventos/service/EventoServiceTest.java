package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;

class EventoServiceTest
{
   private EventoRepository eventos;
   private CompartilhamentoRepository compartilhamentos;
   private EventoService servico;
   private Usuario admin;
   private Usuario autor1;
   private Usuario autor2;
   private Usuario visu1;
   private Evento formatura;

   @BeforeEach
   void preparar()
   {
      eventos = mock(EventoRepository.class);
      compartilhamentos = mock(CompartilhamentoRepository.class);
      servico = new EventoService(eventos, new AutorizacaoService(compartilhamentos));
      admin = usuario(1, Perfil.ADMINISTRADOR);
      autor1 = usuario(2, Perfil.AUTOR);
      autor2 = usuario(3, Perfil.AUTOR);
      visu1 = usuario(4, Perfil.VISUALIZADOR);

      formatura = new Evento("Formatura", LocalDate.of(2026, 12, 20), "Rio", "Festa", 2);
      formatura.setId(10);
      when(eventos.buscarPorId(10)).thenReturn(Optional.of(formatura));
      when(eventos.buscarPorId(99)).thenReturn(Optional.empty());
      when(eventos.inserir(any())).thenAnswer(chamada -> chamada.getArgument(0));
   }

   @Test
   void criarUsaOAutorDaSessaoEAparaOsCampos()
   {
      Evento criado = servico.criar(autor1, "  Formatura  ", "20/12/2026", "  Rio de Janeiro ", "  ");

      assertThat(criado.getNome()).isEqualTo("Formatura");
      assertThat(criado.getData()).isEqualTo(LocalDate.of(2026, 12, 20));
      assertThat(criado.getLocal()).isEqualTo("Rio de Janeiro");
      assertThat(criado.getDescricao()).isNull();
      assertThat(criado.getAutorId()).isEqualTo(2);
   }

   @ParameterizedTest
   @ValueSource(strings = { "31/02/2026", "29/02/2026", "00/01/2026", "32/01/2026", "15/13/2026", "2026-12-20", "20/12/26", "abc" })
   void datasInvalidasRejeitadas(String data)
   {
      assertValidacao(() -> servico.criar(autor1, "Festa", data, "Rio", null), "Data inválida. Use o formato dd/mm/aaaa.");
      verify(eventos, never()).inserir(any());
   }

   @Test
   void vinteENoveDeFevereiroEmAnoBissextoAceito()
   {
      assertThat(servico.criar(autor1, "Festa", "29/02/2028", "Rio", null).getData()).isEqualTo(LocalDate.of(2028, 2, 29));
   }

   @Test
   void anoForaDoIntervaloRejeitado()
   {
      assertValidacao(() -> servico.criar(autor1, "Festa", "31/12/1899", "Rio", null), "A data deve estar entre os anos 1900 e 2100.");
      assertValidacao(() -> servico.criar(autor1, "Festa", "01/01/2101", "Rio", null), "A data deve estar entre os anos 1900 e 2100.");
   }

   @Test
   void camposObrigatoriosAposTrim()
   {
      assertValidacao(() -> servico.criar(autor1, "   ", "20/12/2026", "Rio", null), "Informe o nome do evento.");
      assertValidacao(() -> servico.criar(autor1, "Festa", "20/12/2026", "   ", null), "Informe o local do evento.");
      assertValidacao(() -> servico.criar(autor1, "Festa", "  ", "Rio", null), "Informe a data do evento.");
      assertValidacao(() -> servico.criar(autor1, null, "20/12/2026", "Rio", null), "Informe o nome do evento.");
   }

   @Test
   void limitesDeTamanho()
   {
      assertValidacao(() -> servico.criar(autor1, "N".repeat(121), "20/12/2026", "Rio", null),
         "O nome do evento deve ter no máximo 120 caracteres.");
      assertValidacao(() -> servico.criar(autor1, "Festa", "20/12/2026", "L".repeat(121), null),
         "O local do evento deve ter no máximo 120 caracteres.");
      assertValidacao(() -> servico.criar(autor1, "Festa", "20/12/2026", "Rio", "D".repeat(2001)),
         "A descrição deve ter no máximo 2000 caracteres.");

      assertThat(servico.criar(autor1, "N".repeat(120), "20/12/2026", "L".repeat(120), "D".repeat(2000))).isNotNull();
   }

   @Test
   void administradorEVisualizadorNaoCriam()
   {
      assertThatThrownBy(() -> servico.criar(admin, "Festa", "20/12/2026", "Rio", null)).isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> servico.criar(visu1, "Festa", "20/12/2026", "Rio", null)).isInstanceOf(AcessoNegadoException.class);
   }

   @Test
   void autorNaoAlteraNemExcluiEventoDeOutroAutor()
   {
      assertNaoEncontrado(() -> servico.atualizar(autor2, 10, "Invadido", "20/12/2026", "Rio", null));
      assertNaoEncontrado(() -> servico.excluir(autor2, 10));
      assertNaoEncontrado(() -> servico.buscarParaAlteracao(autor2, 10));
      verify(eventos, never()).atualizar(any());
      verify(eventos, never()).excluir(anyInt());
   }

   @Test
   void donoAtualizaEExclui()
   {
      servico.atualizar(autor1, 10, "Formatura 2026", "21/12/2026", "Niterói", "Nova descrição");
      ArgumentCaptor<Evento> gravado = ArgumentCaptor.forClass(Evento.class);
      verify(eventos).atualizar(gravado.capture());
      assertThat(gravado.getValue().getNome()).isEqualTo("Formatura 2026");
      assertThat(gravado.getValue().getData()).isEqualTo(LocalDate.of(2026, 12, 21));
      assertThat(gravado.getValue().getAutorId()).isEqualTo(2);

      servico.excluir(autor1, 10);
      verify(eventos).excluir(10);
   }

   @Test
   void visualizacaoSegueOCompartilhamento()
   {
      assertNaoEncontrado(() -> servico.buscarParaVisualizacao(visu1, 10));

      when(compartilhamentos.existe(10, 4)).thenReturn(true);
      assertThat(servico.buscarParaVisualizacao(visu1, 10)).isSameAs(formatura);
      assertThat(servico.buscarParaVisualizacao(autor1, 10)).isSameAs(formatura);
   }

   @Test
   void administradorNaoVeEvento()
   {
      when(compartilhamentos.existe(anyInt(), anyInt())).thenReturn(true);

      assertNaoEncontrado(() -> servico.buscarParaVisualizacao(admin, 10));
   }

   @Test
   void eventoInexistente()
   {
      assertNaoEncontrado(() -> servico.buscarParaVisualizacao(autor1, 99));
   }

   @Test
   void listagensPorPerfil()
   {
      FiltroEvento filtro = new FiltroEvento();
      when(eventos.listarDoAutor(2, filtro)).thenReturn(List.of(formatura));

      assertThat(servico.listarDoAutor(autor1, filtro)).containsExactly(formatura);
      servico.listarCompartilhados(visu1, filtro);
      verify(eventos).listarCompartilhadosCom(4, filtro);

      assertThatThrownBy(() -> servico.listarDoAutor(visu1, filtro)).isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> servico.listarCompartilhados(autor1, filtro)).isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> servico.listarDoAutor(admin, filtro)).isInstanceOf(AcessoNegadoException.class);
   }

   @Test
   void filtroComDataInicialDepoisDaFinal()
   {
      FiltroEvento filtro = new FiltroEvento(null, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), null, null);

      assertValidacao(() -> servico.listarDoAutor(autor1, filtro), "A data inicial não pode ser posterior à data final.");
   }

   @Test
   void conversaoOpcionalDeDatas()
   {
      assertThat(EventoService.converterDataOpcional(null)).isNull();
      assertThat(EventoService.converterDataOpcional("  /  /    ")).isNull();
      assertThat(EventoService.converterDataOpcional("__/__/____")).isNull();
      assertThat(EventoService.converterDataOpcional("05/03/2026")).isEqualTo(LocalDate.of(2026, 3, 5));
      assertThat(EventoService.formatarData(LocalDate.of(2026, 3, 5))).isEqualTo("05/03/2026");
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

   private static void assertNaoEncontrado(Executable chamada)
   {
      assertThatThrownBy(chamada::execute).isInstanceOf(NaoEncontradoException.class).hasMessage("Evento não encontrado.");
   }
}
