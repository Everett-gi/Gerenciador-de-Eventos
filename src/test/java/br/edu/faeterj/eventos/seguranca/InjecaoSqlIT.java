package br.edu.faeterj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * SEG-05 (injeção de SQL): entradas maliciosas em todos os filtros e no login
 * são tratadas como texto literal; nenhuma tabela é afetada.
 */
class InjecaoSqlIT
{
   @TempDir
   Path pasta;

   private ContextoAplicacao app;

   @BeforeEach
   void preparar()
   {
      app = BancoTeste.criarContexto(pasta);
   }

   @ParameterizedTest(name = "filtro: {0}")
   @ValueSource(strings = { "' OR '1'='1", "%", "_", "\\", "'; DROP TABLE evento; --", "\" OR 1=1 --", "%' --", "1' UNION SELECT login, senha_hash FROM usuario --" })
   void filtrosTratamEntradaComoTexto(String malicioso) throws Exception
   {
      app.getLoginController().entrar("autor1", DadosDemo.SENHA_DEMO.toCharArray());
      assertThat(app.getEventoController().listarMeusEventos(malicioso, null, null, null)).isEmpty();
      assertThat(app.getEventoController().listarMeusEventos(null, null, null, malicioso)).isEmpty();
      app.getLoginController().sair();

      app.getLoginController().entrar("visu1", DadosDemo.SENHA_DEMO.toCharArray());
      assertThat(app.getEventoController().listarCompartilhados(malicioso, null, null, null, null)).isEmpty();
      assertThat(app.getEventoController().listarCompartilhados(null, null, null, null, malicioso)).isEmpty();
      app.getLoginController().sair();

      app.getLoginController().entrar("admin", DadosDemo.SENHA_DEMO.toCharArray());
      assertThat(app.getUsuarioController().listar(malicioso, null, null)).isEmpty();
      assertThat(app.getUsuarioController().listar(null, malicioso, null)).isEmpty();
      app.getLoginController().sair();

      assertThatThrownBy(() -> app.getLoginController().entrar(malicioso, "x".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage("Login ou senha inválidos.");

      assertThat(contar("usuario")).isEqualTo(5);
      assertThat(contar("evento")).isEqualTo(5);
   }

   @Test
   void textoMaliciosoGravadoComoDadoLiteral() throws Exception
   {
      app.getLoginController().entrar("autor1", DadosDemo.SENHA_DEMO.toCharArray());
      String nome = "Robert'); DROP TABLE evento; --";

      Evento criado = app.getEventoController().criar(nome, "01/02/2027", "Rio", "' OR 1=1 --");

      assertThat(app.getEventoController().buscarParaVisualizacao(criado.getId()).getNome()).isEqualTo(nome);
      assertThat(contar("evento")).isEqualTo(6);
   }

   private int contar(String tabela) throws Exception
   {
      // nome de tabela fixo do próprio teste (nunca vem de entrada do usuário)
      try (Connection c = app.getConexao().abrir(); Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabela))
      {
         rs.next();
         return rs.getInt(1);
      }
   }
}
