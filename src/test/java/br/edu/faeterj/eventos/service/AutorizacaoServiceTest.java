package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;

/**
 * Matriz de permissões do PDF (seção 2.4 / guia 7.1), linha a linha, para os três perfis.
 */
class AutorizacaoServiceTest
{
   private static final int ID_USUARIO = 7;
   private static final int ID_OUTRO_AUTOR = 99;
   private static final int ID_EVENTO_PROPRIO = 10;
   private static final int ID_EVENTO_TERCEIRO = 20;

   enum Operacao
   {
      GERENCIAR_USUARIOS,
      CRIAR_EVENTO,
      ALTERAR_EVENTO_PROPRIO,
      ALTERAR_EVENTO_DE_TERCEIRO,
      VER_EVENTO_PROPRIO,
      VER_EVENTO_RECEBIDO,
      VER_EVENTO_NAO_COMPARTILHADO,
      ALTERAR_PROPRIA_SENHA
   }

   private CompartilhamentoRepository compartilhamentos;
   private AutorizacaoService autorizacao;

   @BeforeEach
   void preparar()
   {
      compartilhamentos = mock(CompartilhamentoRepository.class);
      // o evento de terceiro "recebido" está compartilhado com o usuário de teste
      when(compartilhamentos.existe(ID_EVENTO_TERCEIRO, ID_USUARIO)).thenReturn(true);
      autorizacao = new AutorizacaoService(compartilhamentos);
   }

   static Stream<Arguments> matriz()
   {
      return Stream.of(
         Arguments.of(Perfil.ADMINISTRADOR, Operacao.GERENCIAR_USUARIOS, true),
         Arguments.of(Perfil.AUTOR, Operacao.GERENCIAR_USUARIOS, false),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.GERENCIAR_USUARIOS, false),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.CRIAR_EVENTO, false),
         Arguments.of(Perfil.AUTOR, Operacao.CRIAR_EVENTO, true),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.CRIAR_EVENTO, false),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.ALTERAR_EVENTO_PROPRIO, false),
         Arguments.of(Perfil.AUTOR, Operacao.ALTERAR_EVENTO_PROPRIO, true),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.ALTERAR_EVENTO_PROPRIO, false),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.ALTERAR_EVENTO_DE_TERCEIRO, false),
         Arguments.of(Perfil.AUTOR, Operacao.ALTERAR_EVENTO_DE_TERCEIRO, false),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.ALTERAR_EVENTO_DE_TERCEIRO, false),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.VER_EVENTO_PROPRIO, false),
         Arguments.of(Perfil.AUTOR, Operacao.VER_EVENTO_PROPRIO, true),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.VER_EVENTO_PROPRIO, false),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.VER_EVENTO_RECEBIDO, false),
         Arguments.of(Perfil.AUTOR, Operacao.VER_EVENTO_RECEBIDO, false),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.VER_EVENTO_RECEBIDO, true),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.VER_EVENTO_NAO_COMPARTILHADO, false),
         Arguments.of(Perfil.AUTOR, Operacao.VER_EVENTO_NAO_COMPARTILHADO, false),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.VER_EVENTO_NAO_COMPARTILHADO, false),

         Arguments.of(Perfil.ADMINISTRADOR, Operacao.ALTERAR_PROPRIA_SENHA, true),
         Arguments.of(Perfil.AUTOR, Operacao.ALTERAR_PROPRIA_SENHA, true),
         Arguments.of(Perfil.VISUALIZADOR, Operacao.ALTERAR_PROPRIA_SENHA, true));
   }

   @ParameterizedTest(name = "{0} / {1} -> {2}")
   @MethodSource("matriz")
   void matrizDePermissoes(Perfil perfil, Operacao operacao, boolean esperado)
   {
      Usuario usuario = usuario(perfil, true);

      assertThat(permite(usuario, operacao)).isEqualTo(esperado);
   }

   @ParameterizedTest(name = "inativo {0} / {1}")
   @MethodSource("matriz")
   void usuarioInativoNadaPode(Perfil perfil, Operacao operacao, boolean ignorado)
   {
      Usuario usuario = usuario(perfil, false);

      assertThat(permite(usuario, operacao)).isFalse();
   }

   @Test
   void usuarioNuloNadaPode()
   {
      Evento evento = evento(ID_EVENTO_PROPRIO, ID_USUARIO);
      assertThat(autorizacao.podeGerenciarUsuarios(null)).isFalse();
      assertThat(autorizacao.podeCriarEvento(null)).isFalse();
      assertThat(autorizacao.podeAlterarEvento(null, evento)).isFalse();
      assertThat(autorizacao.podeVerEvento(null, evento)).isFalse();
      assertThat(autorizacao.podeAlterarPropriaSenha(null)).isFalse();
   }

   @Test
   void eventoNuloNuncaPermitido()
   {
      when(compartilhamentos.existe(anyInt(), anyInt())).thenReturn(true);
      Usuario autor = usuario(Perfil.AUTOR, true);

      assertThat(autorizacao.podeAlterarEvento(autor, null)).isFalse();
      assertThat(autorizacao.podeVerEvento(autor, null)).isFalse();
   }

   @Test
   void exigirLancaAcessoNegadoComMensagemClara()
   {
      Usuario autor = usuario(Perfil.AUTOR, true);
      Usuario admin = usuario(Perfil.ADMINISTRADOR, true);

      assertThatThrownBy(() -> autorizacao.exigirGerenciarUsuarios(autor))
         .isInstanceOf(AcessoNegadoException.class)
         .hasMessage("Operação não permitida para o seu perfil.");
      assertThatThrownBy(() -> autorizacao.exigirCriarEvento(admin))
         .isInstanceOf(AcessoNegadoException.class);
      assertThatThrownBy(() -> autorizacao.exigirPerfil(admin, Perfil.VISUALIZADOR))
         .isInstanceOf(AcessoNegadoException.class);

      autorizacao.exigirGerenciarUsuarios(admin);
      autorizacao.exigirCriarEvento(autor);
      autorizacao.exigirPerfil(autor, Perfil.AUTOR);
   }

   private boolean permite(Usuario usuario, Operacao operacao)
   {
      Evento proprio = evento(ID_EVENTO_PROPRIO, ID_USUARIO);
      Evento deTerceiro = evento(ID_EVENTO_TERCEIRO, ID_OUTRO_AUTOR);
      Evento naoCompartilhado = evento(30, ID_OUTRO_AUTOR);

      return switch (operacao)
      {
         case GERENCIAR_USUARIOS -> autorizacao.podeGerenciarUsuarios(usuario);
         case CRIAR_EVENTO -> autorizacao.podeCriarEvento(usuario);
         case ALTERAR_EVENTO_PROPRIO -> autorizacao.podeAlterarEvento(usuario, proprio);
         case ALTERAR_EVENTO_DE_TERCEIRO -> autorizacao.podeAlterarEvento(usuario, deTerceiro);
         case VER_EVENTO_PROPRIO -> autorizacao.podeVerEvento(usuario, proprio);
         case VER_EVENTO_RECEBIDO -> autorizacao.podeVerEvento(usuario, deTerceiro);
         case VER_EVENTO_NAO_COMPARTILHADO -> autorizacao.podeVerEvento(usuario, naoCompartilhado);
         case ALTERAR_PROPRIA_SENHA -> autorizacao.podeAlterarPropriaSenha(usuario);
      };
   }

   private static Usuario usuario(Perfil perfil, boolean ativo)
   {
      Usuario usuario = new Usuario("Teste", "teste", perfil);
      usuario.setId(ID_USUARIO);
      usuario.setAtivo(ativo);
      return usuario;
   }

   private static Evento evento(int id, int autorId)
   {
      Evento evento = new Evento("Evento", LocalDate.of(2026, 12, 20), "Rio", null, autorId);
      evento.setId(id);
      return evento;
   }
}
