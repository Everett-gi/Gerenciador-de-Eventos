package br.edu.faeterj.eventos.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.support.Fabrica;

class JdbcUsuarioRepositoryIT
{
   @TempDir
   Path pasta;

   private JdbcUsuarioRepository repositorio;

   @BeforeEach
   void preparar()
   {
      repositorio = new JdbcUsuarioRepository(BancoTeste.criarConexao(pasta));
   }

   @Test
   void inserirEBuscarPorId()
   {
      Usuario criado = Fabrica.usuario(repositorio, "Ana Autora", "autor1", Perfil.AUTOR);

      Usuario lido = repositorio.buscarPorId(criado.getId()).orElseThrow();
      assertThat(criado.getId()).isPositive();
      assertThat(lido.getNome()).isEqualTo("Ana Autora");
      assertThat(lido.getLogin()).isEqualTo("autor1");
      assertThat(lido.getPerfil()).isEqualTo(Perfil.AUTOR);
      assertThat(repositorio.buscarSenhaHash(criado.getId())).contains("pbkdf2$1$AAAA$AAAA");
      assertThat(lido.isAtivo()).isTrue();
      assertThat(lido.getCriadoEm()).isNotNull();
   }

   /** O banco grava em UTC; o que a tela recebe é a hora local de agora (achado no teste do .deb). */
   @Test
   void criadoEmVemNoHorarioLocal()
   {
      Usuario criado = Fabrica.usuario(repositorio, "Ana Autora", "autor1", Perfil.AUTOR);

      Usuario lido = repositorio.buscarPorId(criado.getId()).orElseThrow();
      assertThat(lido.getCriadoEm()).isCloseTo(LocalDateTime.now(), within(2, ChronoUnit.MINUTES));
   }

   @Test
   void hashDaSenhaNaoSaiNasConsultasAdministrativas()
   {
      Usuario criado = Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);
      Fabrica.usuario(repositorio, "Carla", "visu1", Perfil.VISUALIZADOR);

      assertThat(criado.getSenhaHash()).isNull();
      assertThat(repositorio.buscarPorId(criado.getId()).orElseThrow().getSenhaHash()).isNull();
      assertThat(repositorio.listar(new FiltroUsuario())).allSatisfy(u -> assertThat(u.getSenhaHash()).isNull());
      assertThat(repositorio.listarVisualizadoresAtivos()).allSatisfy(u -> assertThat(u.getSenhaHash()).isNull());
      assertThat(repositorio.buscarPorLogin("autor1").orElseThrow().getSenhaHash()).isEqualTo("pbkdf2$1$AAAA$AAAA");
      assertThat(repositorio.buscarSenhaHash(9999)).isEmpty();
   }

   @Test
   void buscarPorLoginSemDiferenciarMaiusculas()
   {
      Fabrica.usuario(repositorio, "Ana Autora", "autor1", Perfil.AUTOR);

      assertThat(repositorio.buscarPorLogin("AUTOR1")).isPresent();
      assertThat(repositorio.buscarPorLogin("autor9")).isEmpty();
   }

   @Test
   void loginUnicoSemDiferenciarMaiusculas()
   {
      Fabrica.usuario(repositorio, "Ana Autora", "autor1", Perfil.AUTOR);

      assertThatThrownBy(() -> Fabrica.usuario(repositorio, "Outra", "AUTOR1", Perfil.AUTOR))
         .isInstanceOf(PersistenciaException.class);
   }

   @Test
   void atualizarDadosESituacao()
   {
      Usuario usuario = Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);
      usuario.setNome("Ana Maria");
      usuario.setLogin("ana");
      usuario.setPerfil(Perfil.VISUALIZADOR);
      usuario.setAtivo(false);

      repositorio.atualizar(usuario);

      Usuario lido = repositorio.buscarPorId(usuario.getId()).orElseThrow();
      assertThat(lido.getNome()).isEqualTo("Ana Maria");
      assertThat(lido.getLogin()).isEqualTo("ana");
      assertThat(lido.getPerfil()).isEqualTo(Perfil.VISUALIZADOR);
      assertThat(lido.isAtivo()).isFalse();
   }

   @Test
   void atualizarSenha()
   {
      Usuario usuario = Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);

      repositorio.atualizarSenha(usuario.getId(), "pbkdf2$2$BBBB$BBBB");

      assertThat(repositorio.buscarSenhaHash(usuario.getId())).contains("pbkdf2$2$BBBB$BBBB");
   }

   @Test
   void excluir()
   {
      Usuario usuario = Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);

      repositorio.excluir(usuario.getId());

      assertThat(repositorio.buscarPorId(usuario.getId())).isEmpty();
   }

   @Test
   void listarComFiltrosOrdenadoPorNome()
   {
      Fabrica.usuario(repositorio, "Bruno Autor", "autor2", Perfil.AUTOR);
      Fabrica.usuario(repositorio, "Ana Autora", "autor1", Perfil.AUTOR);
      Fabrica.usuario(repositorio, "Carla Visualizadora", "visu1", Perfil.VISUALIZADOR);

      assertThat(nomes(repositorio.listar(new FiltroUsuario()))).containsExactly("Ana Autora", "Bruno Autor", "Carla Visualizadora");
      assertThat(nomes(repositorio.listar(new FiltroUsuario("autor", null, null)))).containsExactly("Ana Autora", "Bruno Autor");
      assertThat(nomes(repositorio.listar(new FiltroUsuario(null, "VISU", null)))).containsExactly("Carla Visualizadora");
      assertThat(nomes(repositorio.listar(new FiltroUsuario(null, null, Perfil.AUTOR)))).containsExactly("Ana Autora", "Bruno Autor");
      assertThat(repositorio.listar(new FiltroUsuario("ana", "autor2", null))).isEmpty();
   }

   @Test
   void filtroComCuringasELiteral()
   {
      Fabrica.usuario(repositorio, "100% Silva", "cem", Perfil.AUTOR);
      Fabrica.usuario(repositorio, "1000 Silva", "mil", Perfil.AUTOR);

      assertThat(nomes(repositorio.listar(new FiltroUsuario("100%", null, null)))).containsExactly("100% Silva");
      assertThat(nomes(repositorio.listar(new FiltroUsuario("_", null, null)))).isEmpty();
      assertThat(repositorio.listar(new FiltroUsuario("' OR '1'='1", null, null))).isEmpty();
   }

   @Test
   void existeLoginIgnorandoOProprio()
   {
      Usuario usuario = Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);

      assertThat(repositorio.existeLogin("Autor1", 0)).isTrue();
      assertThat(repositorio.existeLogin("autor1", usuario.getId())).isFalse();
      assertThat(repositorio.existeLogin("outro", 0)).isFalse();
   }

   @Test
   void contarAdministradoresAtivos()
   {
      Fabrica.usuario(repositorio, "Admin", "admin", Perfil.ADMINISTRADOR);
      Usuario inativo = Fabrica.usuario(repositorio, "Admin 2", "admin2", Perfil.ADMINISTRADOR);
      inativo.setAtivo(false);
      repositorio.atualizar(inativo);
      Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);

      assertThat(repositorio.contarAdministradoresAtivos()).isEqualTo(1);
      assertThat(repositorio.contar()).isEqualTo(3);
   }

   @Test
   void listarVisualizadoresAtivos()
   {
      Fabrica.usuario(repositorio, "Diego", "visu2", Perfil.VISUALIZADOR);
      Fabrica.usuario(repositorio, "Carla", "visu1", Perfil.VISUALIZADOR);
      Usuario inativo = Fabrica.usuario(repositorio, "Eva", "visu3", Perfil.VISUALIZADOR);
      inativo.setAtivo(false);
      repositorio.atualizar(inativo);
      Fabrica.usuario(repositorio, "Ana", "autor1", Perfil.AUTOR);

      assertThat(nomes(repositorio.listarVisualizadoresAtivos())).containsExactly("Carla", "Diego");
   }

   private static List<String> nomes(List<Usuario> usuarios)
   {
      return usuarios.stream().map(Usuario::getNome).toList();
   }
}
