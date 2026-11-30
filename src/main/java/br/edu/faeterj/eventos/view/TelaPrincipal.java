package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import org.kordamp.ikonli.Ikon;

import com.formdev.flatlaf.FlatClientProperties;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Imagens;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Janela principal. O menu (abas) é montado a partir do perfil da sessão:
 * cada perfil vê somente as suas operações. As permissões de verdade são
 * conferidas nos services; esconder abas aqui é só conforto visual.
 */
public class TelaPrincipal extends JFrame
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;
   private JLabel rotuloUsuario;
   private boolean encerrando;

   public TelaPrincipal(ContextoAplicacao contexto)
   {
      super("Gerenciador de Eventos");
      this.contexto = contexto;
      setName("telaPrincipal");
      setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
      Usuario usuario = contexto.getLoginController().getUsuarioLogado();

      JPanel conteudo = new JPanel(new BorderLayout());
      conteudo.add(criarCabecalho(usuario), BorderLayout.NORTH);
      conteudo.add(criarAbas(usuario.getPerfil()), BorderLayout.CENTER);
      conteudo.add(criarRodape(), BorderLayout.SOUTH);
      setContentPane(conteudo);
      atualizarTitulo();

      // se a sessão cair (conta desativada em outra instância), volta ao login
      Mensagens.setAoPerderAcesso(() ->
      {
         if (!contexto.getLoginController().isAutenticado())
            voltarAoLogin();
      });

      Janelas.configurar(this);
      setSize(1200, 760);
      setMinimumSize(new Dimension(980, 620));
      setLocationRelativeTo(null);
   }

   private JPanel criarCabecalho(Usuario usuario)
   {
      JPanel cabecalho = new JPanel(new BorderLayout())
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected void paintComponent(Graphics g)
         {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, Tema.COR_PRIMARIA, getWidth(), 0, Tema.COR_SECUNDARIA));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
         }
      };
      cabecalho.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 12));

      JLabel marca = new JLabel("Gerenciador de Eventos", Imagens.getLogo(34), JLabel.LEFT);
      marca.setIconTextGap(10);
      marca.setForeground(Color.WHITE);
      marca.setFont(Tema.fonte(Font.BOLD, 18f));

      JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
      direita.setOpaque(false);
      rotuloUsuario = new JLabel();
      rotuloUsuario.setName("rotuloUsuarioLogado");
      rotuloUsuario.setForeground(Color.WHITE);
      Ikon iconePerfil = usuario.getPerfil() == Perfil.ADMINISTRADOR ? Icones.ADMINISTRADOR : Icones.USUARIO;
      rotuloUsuario.setIcon(Icones.criar(iconePerfil, 18, Color.WHITE));
      rotuloUsuario.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
      atualizarRotuloUsuario();

      JButton conta = botaoCabecalho("Minha conta", Icones.CONTA, "botaoMinhaConta");
      conta.addActionListener(evento -> new DialogoMinhaConta(this, contexto, this::atualizarRotuloUsuario).setVisible(true));
      JButton sobre = botaoCabecalho("Sobre", Icones.SOBRE, "botaoSobre");
      sobre.addActionListener(evento -> new DialogoSobre(this).setVisible(true));
      JButton sair = botaoCabecalho("Sair", Icones.SAIR, "botaoSair");
      sair.setMnemonic('r');
      sair.addActionListener(evento -> sair());

      direita.add(rotuloUsuario);
      direita.add(conta);
      direita.add(sobre);
      direita.add(sair);
      cabecalho.add(marca, BorderLayout.WEST);
      cabecalho.add(direita, BorderLayout.EAST);
      return cabecalho;
   }

   private static JButton botaoCabecalho(String texto, Ikon icone, String nome)
   {
      JButton botao = new JButton(texto, Icones.criar(icone, 16, Color.WHITE));
      botao.setName(nome);
      botao.setForeground(Color.WHITE);
      botao.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
      botao.putClientProperty(FlatClientProperties.STYLE, "hoverBackground: #FFFFFF33; pressedBackground: #FFFFFF55");
      return botao;
   }

   private JTabbedPane criarAbas(Perfil perfil)
   {
      JTabbedPane abas = new JTabbedPane();
      abas.setName("abas");
      abas.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
      switch (perfil)
      {
         case ADMINISTRADOR -> abas.addTab("Usuários", Icones.criar(Icones.USUARIOS), new PainelUsuarios(contexto),
            "Cadastro e situação das contas");
         case AUTOR -> abas.addTab("Meus eventos", Icones.criar(Icones.EVENTOS), new PainelMeusEventos(contexto),
            "Eventos que você cadastrou");
         case VISUALIZADOR -> abas.addTab("Eventos compartilhados", Icones.criar(Icones.EVENTOS_RECEBIDOS),
            new PainelEventosCompartilhados(contexto), "Eventos que compartilharam com você");
      }
      return abas;
   }

   private JPanel criarRodape()
   {
      JPanel rodape = new JPanel(new BorderLayout());
      rodape.setBorder(BorderFactory.createEmptyBorder(4, 14, 6, 14));
      JLabel banco = new JLabel("Dados em: " + contexto.getConfiguracao().getDiretorioDados());
      banco.setName("rotuloLocalDados");
      banco.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      banco.setFont(Tema.fonte(Font.PLAIN, 11f));
      JLabel versao = new JLabel("Versão " + Configuracao.getVersao());
      versao.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      versao.setFont(Tema.fonte(Font.PLAIN, 11f));
      rodape.add(banco, BorderLayout.WEST);
      rodape.add(versao, BorderLayout.EAST);
      return rodape;
   }

   private void atualizarRotuloUsuario()
   {
      if (!contexto.getLoginController().isAutenticado())
         return;
      Usuario usuario = contexto.getLoginController().getUsuarioLogado();
      rotuloUsuario.setText("<html><b>" + escapar(usuario.getNome()) + "</b> &nbsp;·&nbsp; "
         + usuario.getPerfil().getDescricao() + "</html>");
      atualizarTitulo();
   }

   private void atualizarTitulo()
   {
      if (contexto.getLoginController().isAutenticado())
      {
         Usuario usuario = contexto.getLoginController().getUsuarioLogado();
         setTitle("Gerenciador de Eventos — " + usuario.getNome() + " (" + usuario.getPerfil().getDescricao() + ")");
      }
   }

   private void sair()
   {
      contexto.getLoginController().sair();
      voltarAoLogin();
   }

   private void voltarAoLogin()
   {
      if (encerrando)
         return;
      encerrando = true;
      Mensagens.setAoPerderAcesso(null);
      dispose();
      SwingUtilities.invokeLater(() -> new TelaLogin(contexto).setVisible(true));
   }

   private static String escapar(String texto)
   {
      return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
   }
}
