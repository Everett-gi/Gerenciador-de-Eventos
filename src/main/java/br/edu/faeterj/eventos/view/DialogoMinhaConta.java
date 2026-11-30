package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Formulario;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Minha conta (todos os perfis): alterar o próprio nome e a própria senha.
 * Login e perfil aparecem só para leitura (ninguém altera o próprio perfil).
 */
public class DialogoMinhaConta extends JDialog
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;
   private Runnable aoAlterarNome;
   private JTextField campoNome;
   private JPasswordField campoSenhaAtual;
   private JPasswordField campoNovaSenha;
   private JPasswordField campoConfirmarSenha;

   public DialogoMinhaConta(Window dono, ContextoAplicacao contexto, Runnable aoAlterarNome)
   {
      super(dono, "Minha conta", ModalityType.APPLICATION_MODAL);
      this.contexto = contexto;
      this.aoAlterarNome = aoAlterarNome;
      setName("dialogoMinhaConta");
      Usuario usuario = contexto.getLoginController().getUsuarioLogado();

      JPanel conteudo = new JPanel();
      conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
      conteudo.setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

      Formulario dados = new Formulario();
      dados.setBorder(BorderFactory.createTitledBorder("Dados da conta"));
      JLabel login = new JLabel(usuario.getLogin());
      login.setName("rotuloLoginConta");
      login.setFont(Tema.fonte(Font.BOLD, 13f));
      JLabel perfil = new JLabel(usuario.getPerfil().getDescricao());
      perfil.setName("rotuloPerfilConta");
      campoNome = new JTextField(usuario.getNome(), 24);
      campoNome.setName("campoNomeConta");
      JButton salvarNome = Botoes.criar("Salvar nome", Icones.SALVAR, "botaoSalvarNome");
      salvarNome.addActionListener(evento -> salvarNome(salvarNome));
      dados.adicionar("Login:", login, (char) 0);
      dados.adicionar("Perfil:", perfil, (char) 0);
      dados.adicionar("Nome:", campoNome, 'N');
      dados.adicionar("", alinharDireita(salvarNome), (char) 0);

      Formulario senha = new Formulario();
      senha.setBorder(BorderFactory.createTitledBorder("Alterar senha"));
      campoSenhaAtual = new JPasswordField(24);
      campoSenhaAtual.setName("campoSenhaAtual");
      campoNovaSenha = new JPasswordField(24);
      campoNovaSenha.setName("campoNovaSenha");
      campoConfirmarSenha = new JPasswordField(24);
      campoConfirmarSenha.setName("campoConfirmarSenha");
      JButton alterarSenha = Botoes.primario("Alterar senha", Icones.SENHA, "botaoAlterarSenha");
      alterarSenha.addActionListener(evento -> alterarSenha(alterarSenha));
      JLabel dica = new JLabel("Mínimo de 8 caracteres.");
      dica.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      senha.adicionar("Senha atual:", campoSenhaAtual, 'A');
      senha.adicionar("Nova senha:", campoNovaSenha, 'v');
      senha.adicionar("Confirmar:", campoConfirmarSenha, 'C');
      senha.adicionar("", dica, (char) 0);
      senha.adicionar("", alinharDireita(alterarSenha), (char) 0);

      JButton fechar = Botoes.criar("Fechar", Icones.CANCELAR, "botaoFecharConta");
      fechar.addActionListener(evento -> dispose());

      conteudo.add(dados);
      conteudo.add(javax.swing.Box.createVerticalStrut(12));
      conteudo.add(senha);
      conteudo.add(javax.swing.Box.createVerticalStrut(12));
      conteudo.add(alinharDireita(fechar));
      setContentPane(conteudo);
      Janelas.configurar(this);
      pack();
      setResizable(false);
      setLocationRelativeTo(dono);
   }

   private static JPanel alinharDireita(JButton botao)
   {
      JPanel painel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
      painel.setOpaque(false);
      painel.add(botao);
      return painel;
   }

   private void salvarNome(JButton origem)
   {
      String nome = campoNome.getText();
      Tarefa.executar(origem, () -> contexto.getUsuarioController().alterarProprioNome(nome), usuario ->
      {
         campoNome.setText(usuario.getNome());
         if (aoAlterarNome != null)
            aoAlterarNome.run();
         Mensagens.info(this, "Nome atualizado.");
      });
   }

   private void alterarSenha(JButton origem)
   {
      char atual[] = campoSenhaAtual.getPassword();
      char nova[] = campoNovaSenha.getPassword();
      char confirmacao[] = campoConfirmarSenha.getPassword();
      boolean confere = Arrays.equals(nova, confirmacao);
      Arrays.fill(confirmacao, '\0');
      if (!confere)
      {
         Arrays.fill(atual, '\0');
         Arrays.fill(nova, '\0');
         Mensagens.erro(this, new ValidacaoException(
            "A confirmação não confere com a nova senha."));
         return;
      }
      Tarefa.executar(origem, () ->
      {
         contexto.getUsuarioController().alterarPropriaSenha(atual, nova);
         return null;
      }, resultado ->
      {
         campoSenhaAtual.setText("");
         campoNovaSenha.setText("");
         campoConfirmarSenha.setText("");
         Mensagens.info(this, "Senha alterada com sucesso.");
      });
   }
}
