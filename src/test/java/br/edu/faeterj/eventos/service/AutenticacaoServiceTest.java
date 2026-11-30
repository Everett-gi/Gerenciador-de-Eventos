package br.edu.faeterj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.security.ControleTentativas;
import br.edu.faeterj.eventos.security.GeradorHashSenha;

class AutenticacaoServiceTest
{
   private static final String MENSAGEM_INVALIDO = "Login ou senha inválidos.";

   private UsuarioRepository usuarios;
   private GeradorHashSenha gerador;
   private AutenticacaoService autenticacao;
   private Usuario autor1;

   @BeforeEach
   void preparar()
   {
      usuarios = mock(UsuarioRepository.class);
      gerador = new GeradorHashSenha(1000);
      ControleTentativas tentativas = new ControleTentativas(Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));
      autenticacao = new AutenticacaoService(usuarios, gerador, tentativas);

      autor1 = new Usuario("Ana Autora", "autor1", Perfil.AUTOR);
      autor1.setId(2);
      autor1.setSenhaHash(gerador.gerarHash("Demo@2026".toCharArray()));
      when(usuarios.buscarPorLogin(anyString())).thenReturn(Optional.empty());
      when(usuarios.buscarPorLogin("Autor1")).thenReturn(Optional.of(autor1));
      when(usuarios.buscarPorLogin("autor1")).thenReturn(Optional.of(autor1));
   }

   @Test
   void sucessoComLoginComEspacosEMaiusculas()
   {
      Usuario autenticado = autenticacao.autenticar(" Autor1 ", "Demo@2026".toCharArray());

      assertThat(autenticado).isSameAs(autor1);
      verify(usuarios).buscarPorLogin("Autor1");
   }

   @Test
   void senhaErradaComMensagemGenerica()
   {
      assertThatThrownBy(() -> autenticacao.autenticar("autor1", "errada123".toCharArray()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(MENSAGEM_INVALIDO);
   }

   @Test
   void loginInexistenteComMesmaMensagem()
   {
      assertThatThrownBy(() -> autenticacao.autenticar("ninguem", "Demo@2026".toCharArray()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(MENSAGEM_INVALIDO);
   }

   @Test
   void usuarioInativoComMesmaMensagem()
   {
      autor1.setAtivo(false);

      assertThatThrownBy(() -> autenticacao.autenticar("autor1", "Demo@2026".toCharArray()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(MENSAGEM_INVALIDO);
   }

   @Test
   void camposVazios()
   {
      assertThatThrownBy(() -> autenticacao.autenticar("   ", "Demo@2026".toCharArray()))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Informe login e senha.");
      assertThatThrownBy(() -> autenticacao.autenticar("autor1", new char[0]))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Informe login e senha.");
      assertThatThrownBy(() -> autenticacao.autenticar(null, null))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage("Informe login e senha.");
      verify(usuarios, never()).buscarPorLogin("   ");
   }

   @Test
   void bloqueiaAposCincoFalhasMesmoComSenhaCerta()
   {
      for (int i = 0; i < ControleTentativas.MAXIMO_FALHAS; i++)
      {
         assertThatThrownBy(() -> autenticacao.autenticar("autor1", "errada123".toCharArray()))
            .isInstanceOf(ValidacaoException.class);
      }

      assertThatThrownBy(() -> autenticacao.autenticar("autor1", "Demo@2026".toCharArray()))
         .isInstanceOf(RegraNegocioException.class)
         .hasMessage("Muitas tentativas sem sucesso. Aguarde alguns minutos e tente de novo.");
   }

   @Test
   void sucessoZeraAsFalhas()
   {
      for (int i = 0; i < ControleTentativas.MAXIMO_FALHAS - 1; i++)
         assertThatThrownBy(() -> autenticacao.autenticar("autor1", "errada123".toCharArray()));
      autenticacao.autenticar("autor1", "Demo@2026".toCharArray());
      for (int i = 0; i < ControleTentativas.MAXIMO_FALHAS - 1; i++)
         assertThatThrownBy(() -> autenticacao.autenticar("autor1", "errada123".toCharArray()));

      assertThat(autenticacao.autenticar("autor1", "Demo@2026".toCharArray())).isSameAs(autor1);
   }

   @Test
   void logNaoRecebeCaracteresDeControleDoLogin()
   {
      java.util.List<String> mensagens = new java.util.ArrayList<>();
      java.util.logging.Handler captura = new java.util.logging.Handler()
      {
         @Override
         public void publish(java.util.logging.LogRecord registro)
         {
            mensagens.add(registro.getMessage());
         }

         @Override
         public void flush()
         {
         }

         @Override
         public void close()
         {
         }
      };
      java.util.logging.Logger logger = java.util.logging.Logger.getLogger(AutenticacaoService.class.getName());
      logger.addHandler(captura);
      try
      {
         String malicioso = "fulano\u001B[2J\u001B[H\r\nFALSO: login realizado\u0007" + "x".repeat(200);
         assertThatThrownBy(() -> autenticacao.autenticar(malicioso, "qualquer123".toCharArray()));
      }
      finally
      {
         logger.removeHandler(captura);
      }

      assertThat(mensagens).hasSize(1);
      assertThat(mensagens.get(0)).doesNotContainPattern("\\p{Cntrl}");
      assertThat(mensagens.get(0).length()).isLessThan(150);
   }

   @Test
   void senhaZeradaDepoisDaChamada()
   {
      char senha[] = "Demo@2026".toCharArray();
      char senhaErrada[] = "errada123".toCharArray();

      autenticacao.autenticar("autor1", senha);
      assertThatThrownBy(() -> autenticacao.autenticar("autor1", senhaErrada));

      assertThat(senha).containsOnly('\0');
      assertThat(senhaErrada).containsOnly('\0');
   }
}
