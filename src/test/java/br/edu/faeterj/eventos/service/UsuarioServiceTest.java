package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;

import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.security.GeradorHashSenha;
import br.edu.faeterj.eventos.support.TransacaoDireta;

class UsuarioServiceTest
{
   private UsuarioRepository usuarios;
   private EventoRepository eventos;
   private CompartilhamentoRepository compartilhamentos;
   private GeradorHashSenha gerador;
   private UsuarioService servico;
   private TransacaoDireta transacao;
   private Usuario admin;
   private Usuario autor1;
   private Usuario visu1;

   @BeforeEach
   void preparar()
   {
      usuarios = mock(UsuarioRepository.class);
      eventos = mock(EventoRepository.class);
      compartilhamentos = mock(CompartilhamentoRepository.class);
      gerador = new GeradorHashSenha(1000);
      transacao = new TransacaoDireta();
      servico = new UsuarioService(usuarios, eventos, compartilhamentos, gerador,
         new AutorizacaoService(mock(CompartilhamentoRepository.class)), transacao.getConexao());

      admin = usuario(1, "Administrador", "admin", Perfil.ADMINISTRADOR);
      autor1 = usuario(2, "Ana Autora", "autor1", Perfil.AUTOR);
      visu1 = usuario(4, "Carla", "visu1", Perfil.VISUALIZADOR);
      when(usuarios.buscarSenhaHash(1)).thenReturn(Optional.of(gerador.gerarHash("Demo@2026".toCharArray())));
      when(usuarios.buscarPorId(1)).thenReturn(Optional.of(admin));
      when(usuarios.buscarPorId(2)).thenReturn(Optional.of(autor1));
      when(usuarios.buscarPorId(4)).thenReturn(Optional.of(visu1));
      when(usuarios.buscarPorId(99)).thenReturn(Optional.empty());
      when(usuarios.contarAdministradoresAtivos()).thenReturn(1);
      when(usuarios.inserir(any())).thenAnswer(chamada -> chamada.getArgument(0));
   }

   @Test
   void naoAdministradorNaoGerenciaUsuarios()
   {
      for (Usuario semPermissao : new Usuario[] { autor1, visu1 })
      {
         assertNegado(() -> servico.listar(semPermissao, new FiltroUsuario()));
         assertNegado(() -> servico.buscar(semPermissao, 1));
         assertNegado(() -> servico.criar(semPermissao, "Novo", "novo", Perfil.AUTOR, "Senha@123".toCharArray()));
         assertNegado(() -> servico.atualizar(semPermissao, 4, "X", "visu1", Perfil.VISUALIZADOR));
         assertNegado(() -> servico.excluir(semPermissao, 4));
         assertNegado(() -> servico.alterarSituacao(semPermissao, 4, false));
         assertNegado(() -> servico.redefinirSenha(semPermissao, 4, "Senha@123".toCharArray()));
      }
      verify(usuarios, never()).inserir(any());
      verify(usuarios, never()).excluir(anyInt());
      verify(usuarios, never()).atualizar(any());
      verify(usuarios, never()).atualizarSenha(anyInt(), anyString());
   }

   @Test
   void criarGravaHashPbkdf2ENomeAparado()
   {
      Usuario criado = servico.criar(admin, "  Nova Pessoa  ", " nova.pessoa ", Perfil.AUTOR, "Senha@123".toCharArray());

      assertThat(criado.getNome()).isEqualTo("Nova Pessoa");
      assertThat(criado.getLogin()).isEqualTo("nova.pessoa");
      assertThat(criado.getSenhaHash()).startsWith("pbkdf2$");
      assertThat(gerador.verificar("Senha@123".toCharArray(), criado.getSenhaHash())).isTrue();
      assertThat(criado.isAtivo()).isTrue();
   }

   @Test
   void loginDuplicadoRejeitado()
   {
      when(usuarios.existeLogin("AUTOR1", 0)).thenReturn(true);

      assertThatThrownBy(() -> servico.criar(admin, "Outra", "AUTOR1", Perfil.AUTOR, "Senha@123".toCharArray()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Já existe um usuário com este login.");
      verify(usuarios, never()).inserir(any());
   }

   @Test
   void camposObrigatorios()
   {
      assertValidacao(() -> servico.criar(admin, "   ", "novo", Perfil.AUTOR, "Senha@123".toCharArray()), "Informe o nome.");
      assertValidacao(() -> servico.criar(admin, null, "novo", Perfil.AUTOR, "Senha@123".toCharArray()), "Informe o nome.");
      assertValidacao(() -> servico.criar(admin, "Novo", "  ", Perfil.AUTOR, "Senha@123".toCharArray()), "Informe o login.");
      assertValidacao(() -> servico.criar(admin, "Novo", "novo", null, "Senha@123".toCharArray()), "Selecione o perfil.");
      assertValidacao(() -> servico.criar(admin, "N".repeat(101), "novo", Perfil.AUTOR, "Senha@123".toCharArray()),
         "O nome deve ter no máximo 100 caracteres.");
   }

   @Test
   void loginComFormatoInvalido()
   {
      String mensagem = "O login deve ter de 3 a 30 caracteres: letras, números, ponto, hífen ou sublinhado.";
      assertValidacao(() -> servico.criar(admin, "Novo", "ab", Perfil.AUTOR, "Senha@123".toCharArray()), mensagem);
      assertValidacao(() -> servico.criar(admin, "Novo", "com espaço", Perfil.AUTOR, "Senha@123".toCharArray()), mensagem);
      assertValidacao(() -> servico.criar(admin, "Novo", "x".repeat(31), Perfil.AUTOR, "Senha@123".toCharArray()), mensagem);
      assertValidacao(() -> servico.criar(admin, "Novo", "' OR 1=1 --", Perfil.AUTOR, "Senha@123".toCharArray()), mensagem);
   }

   @Test
   void senhaNoLimiteDeOitoCaracteres()
   {
      assertValidacao(() -> servico.criar(admin, "Novo", "novo", Perfil.AUTOR, "1234567".toCharArray()),
         "A senha deve ter pelo menos 8 caracteres.");

      Usuario criado = servico.criar(admin, "Novo", "novo", Perfil.AUTOR, "12345678".toCharArray());
      assertThat(criado.getSenhaHash()).startsWith("pbkdf2$");
   }

   @Test
   void senhaZeradaAposCriar()
   {
      char senha[] = "Senha@123".toCharArray();

      servico.criar(admin, "Novo", "novo", Perfil.AUTOR, senha);

      assertThat(senha).containsOnly('\0');
   }

   @Test
   void naoExcluiNemDesativaASiMesmo()
   {
      assertRegra(() -> servico.excluir(admin, 1), "Você não pode excluir a sua própria conta.");
      assertRegra(() -> servico.alterarSituacao(admin, 1, false), "Você não pode desativar a sua própria conta.");
      verify(usuarios, never()).excluir(anyInt());
   }

   @Test
   void naoRemoveOUltimoAdministradorAtivo()
   {
      Usuario outroAdmin = usuario(3, "Outro Admin", "admin2", Perfil.ADMINISTRADOR);
      when(usuarios.buscarPorId(3)).thenReturn(Optional.of(outroAdmin));
      when(usuarios.contarAdministradoresAtivos()).thenReturn(1);
      String mensagem = "É preciso manter pelo menos um administrador ativo.";

      assertRegra(() -> servico.excluir(admin, 3), mensagem);
      assertRegra(() -> servico.alterarSituacao(admin, 3, false), mensagem);
      assertRegra(() -> servico.atualizar(admin, 3, "Outro Admin", "admin2", Perfil.AUTOR), mensagem);

      when(usuarios.contarAdministradoresAtivos()).thenReturn(2);
      servico.excluir(admin, 3);
      verify(usuarios).excluir(3);
   }

   @Test
   void regraDoUltimoAdministradorConferidaDentroDaTransacao()
   {
      Usuario outroAdmin = usuario(3, "Outro Admin", "admin2", Perfil.ADMINISTRADOR);
      when(usuarios.buscarPorId(3)).thenReturn(Optional.of(outroAdmin));
      when(usuarios.contarAdministradoresAtivos()).thenAnswer(chamada ->
      {
         assertThat(transacao.isAtiva()).as("contagem dentro da transação").isTrue();
         return 2;
      });

      servico.alterarSituacao(admin, 3, false);
      servico.atualizar(admin, 3, "Outro Admin", "admin2", Perfil.AUTOR);
      outroAdmin.setPerfil(Perfil.ADMINISTRADOR);
      outroAdmin.setAtivo(true);
      servico.excluir(admin, 3);

      verify(usuarios).excluir(3);
   }

   @Test
   void naoAlteraOProprioPerfil()
   {
      assertRegra(() -> servico.atualizar(admin, 1, "Administrador", "admin", Perfil.AUTOR),
         "Você não pode alterar o seu próprio perfil.");
   }

   @Test
   void autorComEventosNaoPodeSerExcluido()
   {
      when(eventos.contarDoAutor(2)).thenReturn(3);

      assertRegra(() -> servico.excluir(admin, 2),
         "Este autor possui eventos cadastrados. Desative a conta em vez de excluí-la.");
      verify(usuarios, never()).excluir(anyInt());
   }

   @Test
   void visualizadorExcluidoEAutorSemEventosTambem()
   {
      when(eventos.contarDoAutor(2)).thenReturn(0);

      servico.excluir(admin, 4);
      servico.excluir(admin, 2);

      verify(usuarios).excluir(4);
      verify(usuarios).excluir(2);
   }

   @Test
   void usuarioInexistente()
   {
      assertThatThrownBy(() -> servico.excluir(admin, 99))
         .isInstanceOf(NaoEncontradoException.class)
         .hasMessage("Usuário não encontrado.");
   }

   @Test
   void atualizarComLoginDeOutroRejeitado()
   {
      when(usuarios.existeLogin("autor1", 4)).thenReturn(true);

      assertValidacao(() -> servico.atualizar(admin, 4, "Carla", "autor1", Perfil.VISUALIZADOR),
         "Já existe um usuário com este login.");
   }

   /** Revisão final: trocar o perfil de um autor com eventos deixaria os eventos órfãos (guia 7.3). */
   @Test
   void autorComEventosNaoMudaDePerfil()
   {
      when(eventos.contarDoAutor(2)).thenReturn(3);

      assertThatThrownBy(() -> servico.atualizar(admin, 2, "Ana Autora", "autor1", Perfil.VISUALIZADOR))
         .isInstanceOf(RegraNegocioException.class)
         .hasMessage(UsuarioService.AUTOR_COM_EVENTOS_PERFIL);
      verify(usuarios, never()).atualizar(any());
   }

   @Test
   void autorSemEventosPodeMudarDePerfil()
   {
      when(eventos.contarDoAutor(2)).thenReturn(0);

      servico.atualizar(admin, 2, "Ana Autora", "autor1", Perfil.VISUALIZADOR);

      verify(usuarios).atualizar(autor1);
      assertThat(autor1.getPerfil()).isEqualTo(Perfil.VISUALIZADOR);
      verify(compartilhamentos, never()).removerDoVisualizador(anyInt());
   }

   /** Quem deixa de ser visualizador perde o acesso; voltar ao perfil não o devolve. */
   @Test
   void visualizadorQueMudaDePerfilPerdeOsCompartilhamentos()
   {
      servico.atualizar(admin, 4, "Carla", "visu1", Perfil.AUTOR);

      verify(compartilhamentos).removerDoVisualizador(4);
   }

   @Test
   void visualizadorQueContinuaVisualizadorMantemOsCompartilhamentos()
   {
      servico.atualizar(admin, 4, "Carla Mendes", "visu1", Perfil.VISUALIZADOR);

      verify(compartilhamentos, never()).removerDoVisualizador(anyInt());
   }

   @Test
   void usuarioComEventosNaoEhExcluidoQualquerQueSejaOPerfil()
   {
      when(eventos.contarDoAutor(4)).thenReturn(1);

      assertThatThrownBy(() -> servico.excluir(admin, 4)).isInstanceOf(RegraNegocioException.class);
      verify(usuarios, never()).excluir(anyInt());
   }

   @Test
   void atualizarGravaDadosNovos()
   {
      servico.atualizar(admin, 4, " Carla Souza ", "carla", Perfil.AUTOR);

      ArgumentCaptor<Usuario> gravado = ArgumentCaptor.forClass(Usuario.class);
      verify(usuarios).atualizar(gravado.capture());
      assertThat(gravado.getValue().getNome()).isEqualTo("Carla Souza");
      assertThat(gravado.getValue().getLogin()).isEqualTo("carla");
      assertThat(gravado.getValue().getPerfil()).isEqualTo(Perfil.AUTOR);
   }

   @Test
   void desativarEReativar()
   {
      servico.alterarSituacao(admin, 4, false);
      assertThat(visu1.isAtivo()).isFalse();

      servico.alterarSituacao(admin, 4, true);
      assertThat(visu1.isAtivo()).isTrue();
   }

   @Test
   void redefinirSenhaDeOutro()
   {
      servico.redefinirSenha(admin, 4, "NovaSenha1".toCharArray());

      ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
      verify(usuarios).atualizarSenha(eq(4), hash.capture());
      assertThat(gerador.verificar("NovaSenha1".toCharArray(), hash.getValue())).isTrue();
   }

   @Test
   void alterarPropriaSenhaExigeASenhaAtual()
   {
      assertValidacao(() -> servico.alterarPropriaSenha(admin, "errada123".toCharArray(), "NovaSenha1".toCharArray()),
         "Senha atual incorreta.");
      verify(usuarios, never()).atualizarSenha(anyInt(), anyString());

      servico.alterarPropriaSenha(admin, "Demo@2026".toCharArray(), "NovaSenha1".toCharArray());
      verify(usuarios).atualizarSenha(eq(1), anyString());
   }

   @Test
   void qualquerPerfilAlteraAPropriaSenha()
   {
      when(usuarios.buscarSenhaHash(4)).thenReturn(Optional.of(gerador.gerarHash("Demo@2026".toCharArray())));

      servico.alterarPropriaSenha(visu1, "Demo@2026".toCharArray(), "OutraSenha9".toCharArray());

      verify(usuarios).atualizarSenha(eq(4), anyString());
   }

   @Test
   void novaSenhaCurtaRejeitada()
   {
      assertValidacao(() -> servico.alterarPropriaSenha(admin, "Demo@2026".toCharArray(), "curta".toCharArray()),
         "A senha deve ter pelo menos 8 caracteres.");
   }

   @Test
   void alterarProprioNome()
   {
      Usuario atualizado = servico.alterarProprioNome(visu1, "  Carla Lima ");

      assertThat(atualizado.getNome()).isEqualTo("Carla Lima");
      assertThat(visu1.getNome()).isEqualTo("Carla Lima");
      assertThat(visu1.getPerfil()).isEqualTo(Perfil.VISUALIZADOR);
      verify(usuarios).atualizar(visu1);
   }

   @Test
   void listarRepassaOFiltro()
   {
      FiltroUsuario filtro = new FiltroUsuario("ana", null, Perfil.AUTOR);

      servico.listar(admin, filtro);

      verify(usuarios).listar(filtro);
      verifyNoInteractions(eventos);
   }

   private static Usuario usuario(int id, String nome, String login, Perfil perfil)
   {
      Usuario usuario = new Usuario(nome, login, perfil);
      usuario.setId(id);
      return usuario;
   }

   private static void assertNegado(Executable chamada)
   {
      assertThatThrownBy(chamada::execute).isInstanceOf(AcessoNegadoException.class);
   }

   private static void assertValidacao(Executable chamada, String mensagem)
   {
      assertThatThrownBy(chamada::execute).isInstanceOf(ValidacaoException.class).hasMessage(mensagem);
   }

   private static void assertRegra(Executable chamada, String mensagem)
   {
      assertThatThrownBy(chamada::execute).isInstanceOf(RegraNegocioException.class).hasMessage(mensagem);
   }
}
