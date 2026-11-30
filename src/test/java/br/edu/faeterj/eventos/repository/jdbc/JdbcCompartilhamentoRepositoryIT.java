package br.edu.faeterj.eventos.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.support.Fabrica;

class JdbcCompartilhamentoRepositoryIT
{
   @TempDir
   Path pasta;

   private JdbcUsuarioRepository usuarios;
   private JdbcCompartilhamentoRepository compartilhamentos;
   private Evento evento;
   private Usuario visu1;
   private Usuario visu2;

   @BeforeEach
   void preparar()
   {
      Conexao conexao = BancoTeste.criarConexao(pasta);
      usuarios = new JdbcUsuarioRepository(conexao);
      JdbcEventoRepository eventos = new JdbcEventoRepository(conexao);
      compartilhamentos = new JdbcCompartilhamentoRepository(conexao);
      Usuario autor = Fabrica.usuario(usuarios, "Ana", "autor1", Perfil.AUTOR);
      visu1 = Fabrica.usuario(usuarios, "Carla", "visu1", Perfil.VISUALIZADOR);
      visu2 = Fabrica.usuario(usuarios, "Bia", "visu2", Perfil.VISUALIZADOR);
      evento = Fabrica.evento(eventos, autor.getId(), "Formatura", "2026-12-20", "Rio");
   }

   @Test
   void inserirEExiste()
   {
      compartilhamentos.inserir(evento.getId(), visu1.getId());

      assertThat(compartilhamentos.existe(evento.getId(), visu1.getId())).isTrue();
      assertThat(compartilhamentos.existe(evento.getId(), visu2.getId())).isFalse();
   }

   @Test
   void compartilhamentoDuplicadoViolaChave()
   {
      compartilhamentos.inserir(evento.getId(), visu1.getId());

      assertThatThrownBy(() -> compartilhamentos.inserir(evento.getId(), visu1.getId()))
         .isInstanceOf(PersistenciaException.class);
   }

   @Test
   void removerDevolveSeHaviaRegistro()
   {
      compartilhamentos.inserir(evento.getId(), visu1.getId());

      assertThat(compartilhamentos.remover(evento.getId(), visu1.getId())).isTrue();
      assertThat(compartilhamentos.remover(evento.getId(), visu1.getId())).isFalse();
      assertThat(compartilhamentos.existe(evento.getId(), visu1.getId())).isFalse();
   }

   @Test
   void listarDoEventoComNomeELoginOrdenadoPorNome()
   {
      compartilhamentos.inserir(evento.getId(), visu1.getId());
      compartilhamentos.inserir(evento.getId(), visu2.getId());

      List<Compartilhamento> lista = compartilhamentos.listarDoEvento(evento.getId());

      assertThat(lista).extracting(Compartilhamento::getVisualizadorNome).containsExactly("Bia", "Carla");
      assertThat(lista).extracting(Compartilhamento::getVisualizadorLogin).containsExactly("visu2", "visu1");
      assertThat(lista.get(0).getEventoId()).isEqualTo(evento.getId());
      assertThat(lista.get(0).getCriadoEm()).isNotNull();
   }

   @Test
   void excluirVisualizadorRemoveCompartilhamentos()
   {
      compartilhamentos.inserir(evento.getId(), visu1.getId());

      usuarios.excluir(visu1.getId());

      assertThat(compartilhamentos.listarDoEvento(evento.getId())).isEmpty();
   }
}
