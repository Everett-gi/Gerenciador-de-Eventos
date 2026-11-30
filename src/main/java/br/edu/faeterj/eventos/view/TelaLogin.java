package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import com.formdev.flatlaf.FlatClientProperties;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AplicacaoException;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Imagens;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Tela de login. Só monta componentes e chama o LoginController; a
 * autenticação (PBKDF2) roda em segundo plano para a tela não travar.
 */
public class TelaLogin extends JFrame
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;
   private JTextField campoLogin;
   private JPasswordField campoSenha;
   private JButton botaoEntrar;
   private JLabel rotuloErro;

   public TelaLogin(ContextoAplicacao contexto)
   {
      super("Gerenciador de Eventos — Entrar");
      this.contexto = contexto;
      setName("telaLogin");
      setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

      JPanel conteudo = new JPanel(new BorderLayout());
      conteudo.add(criarPainelMarca(), BorderLayout.WEST);
      conteudo.add(criarFormulario(), BorderLayout.CENTER);
      setContentPane(conteudo);

      Janelas.configurar(this);
      getRootPane().setDefaultButton(botaoEntrar);
      setSize(860, 520);
      setMinimumSize(new Dimension(760, 480));
      setLocationRelativeTo(null);
   }

   private JPanel criarPainelMarca()
   {
      JPanel painel = new JPanel(new GridBagLayout())
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected void paintComponent(Graphics g)
         {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setPaint(new GradientPaint(0, 0, Tema.COR_PRIMARIA, getWidth(), getHeight(), Tema.COR_SECUNDARIA));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
         }
      };
      painel.setPreferredSize(new Dimension(340, 10));

      JPanel textos = new JPanel();
      textos.setOpaque(false);
      textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

      JLabel logo = new JLabel(Imagens.getLogo(112));
      logo.setAlignmentX(CENTER_ALIGNMENT);
      JLabel nome = new JLabel("Gerenciador de Eventos", SwingConstants.CENTER);
      nome.setFont(Tema.fonte(Font.BOLD, 22f));
      nome.setForeground(Color.WHITE);
      nome.setAlignmentX(CENTER_ALIGNMENT);
      JLabel slogan = new JLabel("<html><div style='text-align:center'>Organize, consulte e compartilhe<br>seus eventos com quem importa.</div></html>",
         SwingConstants.CENTER);
      slogan.setForeground(new Color(255, 255, 255, 215));
      slogan.setFont(Tema.fonte(Font.PLAIN, 13f));
      slogan.setAlignmentX(CENTER_ALIGNMENT);
      JLabel versao = new JLabel("Versão " + Configuracao.getVersao());
      versao.setForeground(new Color(255, 255, 255, 170));
      versao.setFont(Tema.fonte(Font.PLAIN, 11f));
      versao.setAlignmentX(CENTER_ALIGNMENT);

      textos.add(logo);
      textos.add(Box.createVerticalStrut(18));
      textos.add(nome);
      textos.add(Box.createVerticalStrut(8));
      textos.add(slogan);
      textos.add(Box.createVerticalStrut(28));
      textos.add(versao);
      painel.add(textos);
      return painel;
   }

   private JPanel criarFormulario()
   {
      JPanel externo = new JPanel(new GridBagLayout());
      externo.setBackground(Tema.COR_SUPERFICIE);

      JPanel formulario = new JPanel(new GridBagLayout());
      formulario.setOpaque(false);

      JLabel titulo = new JLabel("Bem-vindo(a)!");
      titulo.setFont(Tema.fonte(Font.BOLD, 24f));
      JLabel subtitulo = new JLabel("Entre com seu login e senha para continuar.");
      subtitulo.setForeground(Tema.COR_TEXTO_SECUNDARIO);

      campoLogin = new JTextField(22);
      campoLogin.setName("campoLogin");
      campoLogin.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "seu login");
      campoLogin.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
         Icones.criar(Icones.USUARIO, 16, Tema.COR_TEXTO_SECUNDARIO));
      campoSenha = new JPasswordField(22);
      campoSenha.setName("campoSenha");
      campoSenha.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "sua senha");
      campoSenha.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
         Icones.criar(Icones.SENHA, 16, Tema.COR_TEXTO_SECUNDARIO));
      campoSenha.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");

      JLabel rotuloLogin = new JLabel("Login");
      rotuloLogin.setLabelFor(campoLogin);
      rotuloLogin.setDisplayedMnemonic('L');
      JLabel rotuloSenha = new JLabel("Senha");
      rotuloSenha.setLabelFor(campoSenha);
      rotuloSenha.setDisplayedMnemonic('S');

      rotuloErro = new JLabel(" ");
      rotuloErro.setName("rotuloErroLogin");
      rotuloErro.setForeground(Tema.COR_PERIGO);

      botaoEntrar = Botoes.primario("Entrar", Icones.ENTRAR, "botaoEntrar");
      botaoEntrar.setMnemonic('E');
      botaoEntrar.addActionListener(evento -> entrar());

      JLabel dica = new JLabel("<html>Contas de demonstração: <b>admin</b>, <b>autor1</b>, <b>autor2</b>, "
         + "<b>visu1</b>, <b>visu2</b><br>(senhas no README).</html>");
      dica.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      dica.setFont(Tema.fonte(Font.PLAIN, 11.5f));

      int linha = 0;
      adicionar(formulario, titulo, linha++, 0);
      adicionar(formulario, subtitulo, linha++, 22);
      adicionar(formulario, rotuloLogin, linha++, 4);
      adicionar(formulario, campoLogin, linha++, 14);
      adicionar(formulario, rotuloSenha, linha++, 4);
      adicionar(formulario, campoSenha, linha++, 6);
      adicionar(formulario, rotuloErro, linha++, 10);
      adicionar(formulario, botaoEntrar, linha++, 22);
      adicionar(formulario, dica, linha, 0);

      externo.add(formulario);
      externo.setBorder(BorderFactory.createEmptyBorder(24, 48, 24, 48));
      return externo;
   }

   private static void adicionar(JPanel painel, java.awt.Component componente, int linha, int espacoAbaixo)
   {
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = linha;
      c.fill = GridBagConstraints.HORIZONTAL;
      c.weightx = 1;
      c.insets = new Insets(0, 0, espacoAbaixo, 0);
      painel.add(componente, c);
   }

   private void entrar()
   {
      String login = campoLogin.getText();
      char senha[] = campoSenha.getPassword();
      rotuloErro.setText(" ");
      campoLogin.setEnabled(false);
      campoSenha.setEnabled(false);
      Tarefa.executarComErro(botaoEntrar, () -> contexto.getLoginController().entrar(login, senha),
         this::aoEntrar, this::aoFalhar);
   }

   private void aoEntrar(Usuario usuario)
   {
      dispose();
      new TelaPrincipal(contexto).setVisible(true);
   }

   private void aoFalhar(Throwable erro)
   {
      campoLogin.setEnabled(true);
      campoSenha.setEnabled(true);
      campoSenha.setText("");
      if (erro instanceof AplicacaoException)
      {
         rotuloErro.setText(erro.getMessage());
         campoSenha.requestFocusInWindow();
      }
      else
         Mensagens.erro(this, erro);
   }
}
