package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Perfil;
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
 * Incluir ou editar um usuário (Administrador). Na inclusão pede a senha
 * inicial; na edição só nome, login e perfil (a senha tem ação própria).
 */
public class DialogoUsuario extends JDialog
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;
   private Usuario existente;
   private boolean salvo;
   private JTextField campoNome;
   private JTextField campoLogin;
   private JComboBox<Perfil> comboPerfil;
   private JPasswordField campoSenha;
   private JPasswordField campoConfirmarSenha;
   private JButton botaoSalvar;

   public DialogoUsuario(Window dono, ContextoAplicacao contexto, Usuario existente)
   {
      super(dono, existente == null ? "Novo usuário" : "Editar usuário", ModalityType.APPLICATION_MODAL);
      this.contexto = contexto;
      this.existente = existente;
      setName("dialogoUsuario");

      campoNome = new JTextField(existente == null ? "" : existente.getNome(), 26);
      campoNome.setName("campoNomeUsuario");
      campoLogin = new JTextField(existente == null ? "" : existente.getLogin(), 26);
      campoLogin.setName("campoLoginUsuario");
      comboPerfil = new JComboBox<>(Perfil.values());
      comboPerfil.setName("comboPerfilUsuario");
      comboPerfil.setRenderer(new DefaultListCellRenderer()
      {
         private static final long serialVersionUID = 1L;

         @Override
         public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                       boolean selecionado, boolean foco)
         {
            Object texto = valor instanceof Perfil perfil ? perfil.getDescricao() : valor;
            return super.getListCellRendererComponent(lista, texto, indice, selecionado, foco);
         }
      });
      comboPerfil.setSelectedItem(existente == null ? Perfil.AUTOR : existente.getPerfil());

      Formulario formulario = new Formulario();
      formulario.adicionar("Nome:", campoNome, 'N');
      formulario.adicionar("Login:", campoLogin, 'L');
      formulario.adicionar("Perfil:", comboPerfil, 'P');
      if (existente == null)
      {
         campoSenha = new JPasswordField(26);
         campoSenha.setName("campoSenhaUsuario");
         campoConfirmarSenha = new JPasswordField(26);
         campoConfirmarSenha.setName("campoConfirmarSenhaUsuario");
         formulario.adicionar("Senha:", campoSenha, 'S');
         formulario.adicionar("Confirmar senha:", campoConfirmarSenha, 'C');
         JLabel dica = new JLabel("Mínimo de 8 caracteres.");
         dica.setForeground(Tema.COR_TEXTO_SECUNDARIO);
         formulario.adicionar("", dica, (char) 0);
      }

      botaoSalvar = Botoes.primario("Salvar", Icones.SALVAR, "botaoSalvarUsuario");
      botaoSalvar.addActionListener(evento -> salvar());
      JButton cancelar = Botoes.criar("Cancelar", Icones.CANCELAR, "botaoCancelarUsuario");
      cancelar.addActionListener(evento -> dispose());
      JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tema.ESPACO / 2, 0));
      botoes.setOpaque(false);
      botoes.setBorder(BorderFactory.createEmptyBorder(Tema.ESPACO, 0, 0, 0));
      botoes.add(botaoSalvar);
      botoes.add(cancelar);

      JPanel conteudo = new JPanel(new BorderLayout());
      conteudo.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
      conteudo.add(formulario, BorderLayout.CENTER);
      conteudo.add(botoes, BorderLayout.SOUTH);
      setContentPane(conteudo);
      getRootPane().setDefaultButton(botaoSalvar);
      Janelas.configurar(this);
      pack();
      setResizable(false);
      setLocationRelativeTo(dono);
   }

   public boolean isSalvo()
   {
      return salvo;
   }

   private void salvar()
   {
      String nome = campoNome.getText();
      String login = campoLogin.getText();
      Perfil perfil = (Perfil) comboPerfil.getSelectedItem();

      if (existente != null)
      {
         int id = existente.getId();
         Tarefa.executar(botaoSalvar, () -> contexto.getUsuarioController().atualizar(id, nome, login, perfil),
            usuario -> concluir());
         return;
      }

      char senha[] = campoSenha.getPassword();
      char confirmacao[] = campoConfirmarSenha.getPassword();
      boolean confere = Arrays.equals(senha, confirmacao);
      Arrays.fill(confirmacao, '\0');
      if (!confere)
      {
         Arrays.fill(senha, '\0');
         Mensagens.erro(this, new ValidacaoException("A confirmação não confere com a senha."));
         return;
      }
      Tarefa.executar(botaoSalvar, () -> contexto.getUsuarioController().criar(nome, login, perfil, senha),
         usuario -> concluir());
   }

   private void concluir()
   {
      salvo = true;
      dispose();
   }
}
