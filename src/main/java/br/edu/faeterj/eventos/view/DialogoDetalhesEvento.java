package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.PainelMiniaturas;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Detalhes do evento, somente leitura: dados, descrição, imagens (ampliação) e
 * vídeos (reprodução no player do sistema). Usado pelo autor e pelo visualizador.
 */
public class DialogoDetalhesEvento extends JDialog
{
   private static final long serialVersionUID = 1L;
   private static final Logger LOG = Logger.getLogger(DialogoDetalhesEvento.class.getName());
   private static final String CARTAO_LISTA = "lista";
   private static final String CARTAO_VAZIO = "vazio";

   private ContextoAplicacao contexto;
   private Window dono;
   private Throwable erroCarga;
   private PainelMiniaturas painelImagens;
   private JList<Midia> listaVideos;
   private JButton botaoAmpliar;
   private JButton botaoReproduzir;

   public DialogoDetalhesEvento(Window dono, ContextoAplicacao contexto, int eventoId)
   {
      super(dono, "Detalhes do evento", ModalityType.APPLICATION_MODAL);
      this.contexto = contexto;
      this.dono = dono;
      setName("dialogoDetalhes");

      Evento evento = null;
      List<Midia> midias = new ArrayList<>();
      try
      {
         evento = contexto.getEventoController().buscarParaVisualizacao(eventoId);
         midias = contexto.getMidiaController().listar(eventoId);
      }
      catch (RuntimeException e)
      {
         erroCarga = e;
      }

      JPanel conteudo = new JPanel(new BorderLayout(0, Tema.ESPACO));
      conteudo.setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));
      if (evento != null)
      {
         conteudo.add(criarCabecalho(evento), BorderLayout.NORTH);
         conteudo.add(criarCorpo(evento, midias), BorderLayout.CENTER);
      }
      conteudo.add(criarRodape(), BorderLayout.SOUTH);
      setContentPane(conteudo);

      Janelas.configurar(this);
      setSize(920, 700);
      setMinimumSize(new Dimension(700, 520));
      setLocationRelativeTo(dono);
   }

   /** Se o evento não pôde ser carregado (ex.: acesso revogado), mostra o erro e não exibe o diálogo vazio. */
   @Override
   public void setVisible(boolean visivel)
   {
      if (visivel && erroCarga != null)
      {
         Mensagens.erro(dono, erroCarga);
         return;
      }
      super.setVisible(visivel);
   }

   private JPanel criarCabecalho(Evento evento)
   {
      JLabel nome = new JLabel(Formatos.seguro(evento.getNome()));
      nome.setName("rotuloNomeDetalhes");
      nome.setFont(Tema.fonte(Font.BOLD, 22f));
      nome.setForeground(Tema.COR_TEXTO);

      JPanel cabecalho = new JPanel(new GridBagLayout());
      cabecalho.setOpaque(false);
      cabecalho.add(nome, restricao(0, 0, 6));
      cabecalho.add(linhaInfo(Icones.DATA, Formatos.data(evento.getData()), "rotuloDataDetalhes"), restricao(0, 1, 2));
      cabecalho.add(linhaInfo(Icones.LOCAL, Formatos.seguro(evento.getLocal()), "rotuloLocalDetalhes"), restricao(0, 2, 2));
      cabecalho.add(linhaInfo(Icones.USUARIO, "Criado por " + evento.getAutorNome(), "rotuloAutorDetalhes"),
         restricao(0, 3, 2));
      return cabecalho;
   }

   private static GridBagConstraints restricao(int coluna, int linha, int espacoAbaixo)
   {
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = coluna;
      c.gridy = linha;
      c.weightx = 1;
      c.fill = GridBagConstraints.HORIZONTAL;
      c.anchor = GridBagConstraints.WEST;
      c.insets = new java.awt.Insets(0, 0, espacoAbaixo, 0);
      return c;
   }

   private static JLabel linhaInfo(org.kordamp.ikonli.Ikon icone, String texto, String nome)
   {
      JLabel rotulo = new JLabel(texto, Icones.criar(icone, 18, Tema.COR_PRIMARIA), SwingConstants.LEADING);
      rotulo.setName(nome);
      rotulo.setIconTextGap(8);
      rotulo.setFont(Tema.fonte(Font.PLAIN, 14f));
      return rotulo;
   }

   private JSplitPane criarCorpo(Evento evento, List<Midia> midias)
   {
      List<Midia> imagens = new ArrayList<>();
      List<Midia> videos = new ArrayList<>();
      for (Midia midia : midias)
      {
         if (midia.getTipo() == TipoMidia.VIDEO)
            videos.add(midia);
         else
            imagens.add(midia);
      }

      JPanel direita = new JPanel(new GridBagLayout());
      direita.setOpaque(false);
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = 0;
      c.weightx = 1;
      c.weighty = 0.6;
      c.fill = GridBagConstraints.BOTH;
      direita.add(criarSecaoImagens(imagens), c);
      c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = 1;
      c.weightx = 1;
      c.weighty = 0.4;
      c.fill = GridBagConstraints.BOTH;
      c.insets = new java.awt.Insets(Tema.ESPACO, 0, 0, 0);
      direita.add(criarSecaoVideos(videos), c);

      JSplitPane divisor = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, criarSecaoDescricao(evento), direita);
      divisor.setName("divisorDetalhes");
      divisor.setResizeWeight(0.38);
      divisor.setDividerLocation(300);
      divisor.setBorder(null);
      divisor.setContinuousLayout(true);
      return divisor;
   }

   private JPanel criarSecaoDescricao(Evento evento)
   {
      String texto = evento.getDescricao();
      boolean vazia = texto == null || texto.isBlank();
      JTextArea area = new JTextArea(vazia ? "Sem descrição." : texto);
      area.setName("campoDescricaoDetalhes");
      area.setEditable(false);
      area.setLineWrap(true);
      area.setWrapStyleWord(true);
      area.setFont(Tema.fonte(Font.PLAIN, 14f));
      area.setMargin(new java.awt.Insets(8, 10, 8, 10));
      if (vazia)
         area.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      area.getAccessibleContext().setAccessibleName("Descrição do evento");

      JPanel secao = new JPanel(new BorderLayout(0, 6));
      secao.setOpaque(false);
      secao.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Tema.ESPACO));
      secao.add(titulo("Descrição", Icones.DESCRICAO, "rotuloDescricaoDetalhes"), BorderLayout.NORTH);
      secao.add(new JScrollPane(area), BorderLayout.CENTER);
      return secao;
   }

   private JPanel criarSecaoImagens(List<Midia> imagens)
   {
      painelImagens = new PainelMiniaturas();
      painelImagens.setMidias(imagens);
      painelImagens.setAoAbrir(midia -> ampliar());
      painelImagens.setAoSelecionar(midia -> botaoAmpliar.setEnabled(midia != null));
      consumirEnter(painelImagens.getLista());

      botaoAmpliar = Botoes.criar("Ampliar imagem", Icones.AMPLIAR, "botaoAmpliarImagem");
      botaoAmpliar.setEnabled(false);
      botaoAmpliar.addActionListener(evento -> ampliar());

      JPanel secao = new JPanel(new BorderLayout(0, 6));
      secao.setOpaque(false);
      secao.setBorder(BorderFactory.createEmptyBorder(0, Tema.ESPACO, 0, 0));
      secao.add(titulo("Imagens (" + imagens.size() + ")", Icones.IMAGEM, "rotuloImagensDetalhes"),
         BorderLayout.NORTH);
      secao.add(comEstadoVazio(painelImagens, imagens.isEmpty(), "Este evento não tem imagens.", Icones.IMAGEM),
         BorderLayout.CENTER);
      secao.add(botaoADireita(botaoAmpliar), BorderLayout.SOUTH);
      return secao;
   }

   private JPanel criarSecaoVideos(List<Midia> videos)
   {
      DefaultListModel<Midia> modeloVideos = new DefaultListModel<>();
      modeloVideos.addAll(videos);
      listaVideos = new JList<>(modeloVideos);
      listaVideos.setName("listaVideos");
      listaVideos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      listaVideos.setFixedCellHeight(34);
      listaVideos.setCellRenderer(new RenderizadorVideo());
      listaVideos.getAccessibleContext().setAccessibleName("Vídeos do evento");
      listaVideos.addListSelectionListener(evento ->
      {
         if (!evento.getValueIsAdjusting())
            botaoReproduzir.setEnabled(listaVideos.getSelectedValue() != null);
      });
      listaVideos.addMouseListener(new MouseAdapter()
      {
         @Override
         public void mouseClicked(MouseEvent evento)
         {
            if (evento.getClickCount() == 2 && listaVideos.locationToIndex(evento.getPoint()) >= 0
               && listaVideos.getSelectedValue() != null)
               reproduzir();
         }
      });
      listaVideos.addKeyListener(new KeyAdapter()
      {
         @Override
         public void keyPressed(KeyEvent evento)
         {
            if (evento.getKeyCode() == KeyEvent.VK_ENTER && listaVideos.getSelectedValue() != null)
            {
               reproduzir();
               evento.consume();
            }
         }
      });

      botaoReproduzir = Botoes.primario("Reproduzir", Icones.REPRODUZIR, "botaoReproduzir");
      botaoReproduzir.setEnabled(false);
      botaoReproduzir.addActionListener(evento -> reproduzir());
      // o primeiro vídeo já vem selecionado: Reproduzir funciona sem clique extra
      if (!videos.isEmpty())
         listaVideos.setSelectedIndex(0);

      JScrollPane rolagem = new JScrollPane(listaVideos);
      rolagem.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xE3E6F2)));

      JPanel secao = new JPanel(new BorderLayout(0, 6));
      secao.setOpaque(false);
      secao.setBorder(BorderFactory.createEmptyBorder(0, Tema.ESPACO, 0, 0));
      secao.add(titulo("Vídeos (" + videos.size() + ")", Icones.VIDEO, "rotuloVideosDetalhes"), BorderLayout.NORTH);
      secao.add(comEstadoVazio(rolagem, videos.isEmpty(), "Este evento não tem vídeos.", Icones.VIDEO),
         BorderLayout.CENTER);
      secao.add(botaoADireita(botaoReproduzir), BorderLayout.SOUTH);
      return secao;
   }

   private JPanel criarRodape()
   {
      JButton fechar = Botoes.criar("Fechar", Icones.CANCELAR, "botaoFecharDetalhes");
      fechar.addActionListener(evento -> dispose());
      getRootPane().setDefaultButton(fechar);
      // foco inicial em Fechar (e não na descrição): Enter fecha, Tab percorre o resto
      addWindowListener(new WindowAdapter()
      {
         @Override
         public void windowOpened(WindowEvent evento)
         {
            fechar.requestFocusInWindow();
         }
      });
      return botaoADireita(fechar);
   }

   private static JLabel titulo(String texto, org.kordamp.ikonli.Ikon icone, String nome)
   {
      JLabel rotulo = new JLabel(texto, Icones.criar(icone, 18, Tema.COR_SECUNDARIA), SwingConstants.LEADING);
      rotulo.setName(nome);
      rotulo.setIconTextGap(8);
      rotulo.setFont(Tema.fonte(Font.BOLD, 15f));
      return rotulo;
   }

   private static JPanel botaoADireita(JButton botao)
   {
      JPanel painel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
      painel.setOpaque(false);
      painel.add(botao);
      return painel;
   }

   /** Mostra o conteúdo ou, se não houver itens, uma mensagem amigável no lugar. */
   private static JPanel comEstadoVazio(Component conteudo, boolean vazio, String mensagem,
                                        org.kordamp.ikonli.Ikon icone)
   {
      JLabel rotulo = new JLabel(mensagem, Icones.criar(icone, 36, Tema.COR_TEXTO_SECUNDARIO),
         SwingConstants.CENTER);
      rotulo.setVerticalTextPosition(SwingConstants.BOTTOM);
      rotulo.setHorizontalTextPosition(SwingConstants.CENTER);
      rotulo.setIconTextGap(8);
      rotulo.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      rotulo.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xE3E6F2)));

      JPanel cartoes = new JPanel(new CardLayout());
      cartoes.setOpaque(false);
      cartoes.add(conteudo, CARTAO_LISTA);
      cartoes.add(rotulo, CARTAO_VAZIO);
      ((CardLayout) cartoes.getLayout()).show(cartoes, vazio ? CARTAO_VAZIO : CARTAO_LISTA);
      return cartoes;
   }

   /** Impede que o Enter da lista também acione o botão padrão (Fechar). */
   private static void consumirEnter(JList<Midia> lista)
   {
      lista.addKeyListener(new KeyAdapter()
      {
         @Override
         public void keyPressed(KeyEvent evento)
         {
            if (evento.getKeyCode() == KeyEvent.VK_ENTER)
               evento.consume();
         }
      });
   }

   private void ampliar()
   {
      Midia midia = painelImagens.getSelecionada();
      if (midia == null)
         return;
      Tarefa.executar(botaoAmpliar, () -> contexto.getMidiaController().obterConteudo(midia.getId()),
         conteudo -> new DialogoImagemAmpliada(this, midia.getNomeOriginal(), conteudo).setVisible(true));
   }

   private void reproduzir()
   {
      Midia video = listaVideos.getSelectedValue();
      if (video == null)
         return;
      Tarefa.executar(botaoReproduzir, () -> contexto.getMidiaController().prepararReproducao(video.getId()),
         this::abrirNoSistema);
   }

   private void abrirNoSistema(Path caminho)
   {
      boolean aberto = false;
      if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN))
      {
         try
         {
            Desktop.getDesktop().open(caminho.toFile());
            aberto = true;
         }
         catch (IOException | RuntimeException e)
         {
            LOG.log(Level.WARNING, "Falha ao abrir o vídeo no reprodutor do sistema", e);
         }
      }
      if (!aberto)
      {
         Mensagens.info(this, "Não foi possível abrir o reprodutor de vídeo do sistema. O arquivo foi salvo em: "
            + caminho);
      }
   }

   /** Linha da lista de vídeos: ícone, nome e tamanho. */
   private static class RenderizadorVideo extends DefaultListCellRenderer
   {
      private static final long serialVersionUID = 1L;

      @Override
      public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean selecionado,
                                                    boolean comFoco)
      {
         JLabel rotulo = (JLabel) super.getListCellRendererComponent(lista, valor, indice, selecionado, comFoco);
         Midia video = (Midia) valor;
         rotulo.setIcon(Icones.criar(Icones.VIDEO, 20, selecionado ? lista.getSelectionForeground() : Tema.COR_PRIMARIA));
         rotulo.setText(Formatos.seguro(video.getNomeOriginal() + "  ·  " + Formatos.tamanho(video.getTamanho())));
         rotulo.setIconTextGap(10);
         rotulo.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
         rotulo.setToolTipText(Formatos.seguro(video.getNomeOriginal()));
         return rotulo;
      }
   }
}
