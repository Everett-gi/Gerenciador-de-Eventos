package br.edu.faeterj.eventos.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.swing.finder.JOptionPaneFinder;
import org.assertj.swing.finder.WindowFinder;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.assertj.swing.fixture.JOptionPaneFixture;
import org.assertj.swing.fixture.JTableFixture;
import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.view.componentes.Botoes;

/**
 * Teste de ponta a ponta do administrador (roteiro do professor, passo 3):
 * só a aba de usuários aparece; inclui, desativa, redefine a senha e exclui uma
 * conta; confere a tela Sobre e a Minha conta.
 *
 * Executar com: mvn verify -Pe2e (precisa de tela; o mouse é usado pelo teste).
 */
class GestaoUsuariosE2E extends BaseE2E
{
   private static final int COLUNA_LOGIN = 1;
   private static final int COLUNA_SITUACAO = 3;

   @Test
   void administradorGerenciaUsuariosPelaInterface()
   {
      FrameFixture principal = entrar("admin");
      principal.tabbedPane("abas").requireTabTitles("Usuários");
      // Buscar é a ação principal do filtro, como nas telas de eventos
      assertThat(Botoes.ehPrimario(principal.button("botaoBuscarUsuarios").target())).isTrue();

      // inclusão
      principal.button("botaoNovoUsuario").click();
      DialogFixture dialogo = WindowFinder.findDialog("dialogoUsuario").withTimeout(10000).using(robo);
      dialogo.textBox("campoNomeUsuario").setText("Eva Nunes");
      dialogo.textBox("campoLoginUsuario").setText("visu3");
      dialogo.comboBox("comboPerfilUsuario").selectItem("Visualizador");
      preencher("campoSenhaUsuario", "Senha@123");
      preencher("campoConfirmarSenhaUsuario", "Senha@123");
      dialogo.button("botaoSalvarUsuario").click();
      esperarTarefas();
      JTableFixture tabela = principal.table("tabelaUsuarios");
      assertThat(coluna(tabela, COLUNA_LOGIN)).contains("visu3");

      // desativação com confirmação
      tabela.selectRows(linhaCom(tabela, COLUNA_LOGIN, "visu3"));
      principal.button("botaoAtivarDesativar").click();
      JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo).buttonWithText("Sim").click();
      esperarTarefas();
      assertThat(tabela.contents()[linhaCom(tabela, COLUNA_LOGIN, "visu3")][COLUNA_SITUACAO]).isEqualTo("Inativo");

      // redefinição de senha: senha nova e confirmação, depois a pergunta de confirmação
      tabela.selectRows(linhaCom(tabela, COLUNA_LOGIN, "visu3"));
      principal.button("botaoRedefinirSenha").click();
      JOptionPaneFixture pedido = JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo);
      preencher("campoNovaSenhaUsuario", "NovaSenha#1");
      preencher("campoConfirmacaoNovaSenha", "NovaSenha#1");
      pedido.okButton().click();
      JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo).buttonWithText("Sim").click();
      esperarTarefas();
      JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo).okButton().click();

      // exclusão com confirmação
      tabela.selectRows(linhaCom(tabela, COLUNA_LOGIN, "visu3"));
      principal.button("botaoExcluirUsuario").click();
      JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo).buttonWithText("Sim").click();
      esperarTarefas();
      assertThat(coluna(tabela, COLUNA_LOGIN)).doesNotContain("visu3");

      // Sobre e Minha conta
      principal.button("botaoSobre").click();
      DialogFixture sobre = WindowFinder.findDialog("dialogoSobre").withTimeout(10000).using(robo);
      assertThat(sobre.label("rotuloIntegrantes").text()).contains("Gildean Monteiro Do Nascimento");
      assertThat(sobre.label("rotuloProfessor").text()).contains("Mozar");
      sobre.button("botaoFecharSobre").click();

      principal.button("botaoMinhaConta").click();
      DialogFixture conta = WindowFinder.findDialog("dialogoMinhaConta").withTimeout(10000).using(robo);
      conta.label("rotuloLoginConta").requireText("admin");
      conta.label("rotuloPerfilConta").requireText("Administrador");
      conta.button("botaoFecharConta").click();

      sair(principal);
      WindowFinder.findFrame("telaLogin").withTimeout(10000).using(robo).requireVisible();
   }
}
