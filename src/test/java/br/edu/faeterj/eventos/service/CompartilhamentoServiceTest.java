package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.support.TransacaoDireta;

class CompartilhamentoServiceTest
{
   private CompartilhamentoRepository compartilhamentos;
   private UsuarioRepository usuarios;
   private CompartilhamentoService servico;
   private TransacaoDireta transacao;
   private Usuario admin;
   private Usuario autor1;
   private Usuario autor2;
   private Usuario visu1;
   private Usuario visu2;

   @BeforeEach
   void preparar()
   {
      compartilhamentos = mock(CompartilhamentoRepository.class);
      EventoRepository eventos = mock(EventoRepository.class);
      usuarios = mock(UsuarioRepository.class);
      transacao = new TransacaoDireta();
      servico = new CompartilhamentoService(compartilhamentos, eventos, usuarios, new AutorizacaoService(compartilhamentos),
         transacao.getConexao());

      admin = usuario(1, Perfil.ADMINISTRADOR);
      autor1 = usuario(2, Perfil.AUTOR);
      autor2 = usuario(3, Perfil.AUTOR);
      visu1 = usuario(4, Perfil.VISUALIZADOR);
      visu2 = usuario(5, Perfil.VISUALIZADOR);
      for (Usuario usuario : new Usuario[] { admin, autor1, autor2, visu1, visu2 })
         when(usuarios.buscarPorId(usuario.getId())).thenReturn(Optional.of(usuario));

      Evento evento = new Evento("Formatura", LocalDate.of(2026, 12, 20), "Rio", null, 2);
      evento.setId(10);
      when(eventos.buscarPorId(10)).thenReturn(Optional.of(evento));
   }

   @Test
   void donoCompartilhaComVisualizadorAtivo()
   {
      servico.compartilhar(autor1, 10, 4);

      verify(compartilhamentos).inserir(10, 4);
   }

   @Test
   void destinoConferidoEGravadoNaMesmaTransacao()
   {
      when(usuarios.buscarPorId(4)).thenAnswer(chamada ->
      {
         assertThat(transacao.isAtiva()).as("validação do destino dentro da transação").isTrue();
         return Optional.of(visu1);
      });
      org.mockito.Mockito.doAnswer(chamada ->
      {
         assertThat(transacao.isAtiva()).as("inserção dentro da transação").isTrue();
         return null;
      }).when(compartilhamentos).inserir(10, 4);

      servico.compartilhar(autor1, 10, 4);

      verify(compartilhamentos).inserir(10, 4);
   }

   @Test
   void duplicadoRejeitado()
   {
      when(compartilhamentos.existe(10, 4)).thenReturn(true);

      assertValidacao(() -> servico.compartilhar(autor1, 10, 4), "Este evento já está compartilhado com esse usuário.");
      verify(compartilhamentos, never()).inserir(anyInt(), anyInt());
   }

   @Test
   void soComVisualizadoresAtivos()
   {
      String mensagem = "Só é possível compartilhar com visualizadores ativos.";
      assertValidacao(() -> servico.compartilhar(autor1, 10, 3), mensagem);
      assertValidacao(() -> servico.compartilhar(autor1, 10, 1), mensagem);

      visu2.setAtivo(false);
      assertValidacao(() -> servico.compartilhar(autor1, 10, 5), mensagem);

      when(usuarios.buscarPorId(77)).thenReturn(Optional.empty());
      assertValidacao(() -> servico.compartilhar(autor1, 10, 77), mensagem);
      verify(compartilhamentos, never()).inserir(anyInt(), anyInt());
   }

   @Test
   void quemNaoEDonoNaoCompartilhaNemRevogaNemLista()
   {
      for (Usuario semPermissao : new Usuario[] { autor2, visu1, admin })
      {
         assertNaoEncontrado(() -> servico.compartilhar(semPermissao, 10, 5));
         assertNaoEncontrado(() -> servico.revogar(semPermissao, 10, 4));
         assertNaoEncontrado(() -> servico.listar(semPermissao, 10));
         assertNaoEncontrado(() -> servico.listarDisponiveis(semPermissao, 10));
      }
      verify(compartilhamentos, never()).inserir(anyInt(), anyInt());
      verify(compartilhamentos, never()).remover(anyInt(), anyInt());
   }

   @Test
   void revogarRemoveORegistro()
   {
      when(compartilhamentos.remover(10, 4)).thenReturn(true);

      servico.revogar(autor1, 10, 4);

      verify(compartilhamentos).remover(10, 4);
   }

   @Test
   void revogarInexistente()
   {
      when(compartilhamentos.remover(10, 5)).thenReturn(false);

      assertThatThrownBy(() -> servico.revogar(autor1, 10, 5))
         .isInstanceOf(NaoEncontradoException.class)
         .hasMessage("Compartilhamento não encontrado.");
   }

   @Test
   void disponiveisExcluemQuemJaTemAcesso()
   {
      Compartilhamento existente = new Compartilhamento(10, 4);
      when(compartilhamentos.listarDoEvento(10)).thenReturn(List.of(existente));
      when(usuarios.listarVisualizadoresAtivos()).thenReturn(List.of(visu1, visu2));

      assertThat(servico.listarDisponiveis(autor1, 10)).containsExactly(visu2);
      assertThat(servico.listar(autor1, 10)).containsExactly(existente);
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
