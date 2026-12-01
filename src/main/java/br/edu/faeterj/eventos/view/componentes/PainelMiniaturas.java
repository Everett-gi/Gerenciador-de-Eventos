package br.edu.faeterj.eventos.view.componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.TipoMidia;

/**
 * Grade de miniaturas das mídias de um evento (imagens com a miniatura gravada
 * no banco; vídeos com um ícone). Quebra a linha sozinha conforme a largura.
 * Clique seleciona; duplo clique ou Enter "abre" (amplia imagem ou reproduz vídeo).
 */
public class PainelMiniaturas extends JPanel
{
   private static final long serialVersionUID = 1L;
   private static final int LARGURA_CELULA = 176;
   private static final int ALTURA_CELULA = 172;
   private static final Logger LOG = Logger.getLogger(PainelMiniaturas.class.getName());

   private DefaultListModel<Midia> modelo;
   private JList<Midia> lista;
   private Map<Integer, Icon> cacheIcones;
   private Consumer<Midia> aoAbrir;
   private Consumer<Midia> aoSelecionar;

   public PainelMiniaturas()
   {
      super(new BorderLayout());
      cacheIcones = new HashMap<>();
      modelo = new DefaultListModel<>();
      lista = new JList<>(modelo);
      lista.setName("listaMiniaturas");
      lista.setLayoutOrientation(JList.HORIZONTAL_WRAP);
      lista.setVisibleRowCount(-1);
      lista.setFixedCellWidth(LARGURA_CELULA);
      lista.setFixedCellHeight(ALTURA_CELULA);
      lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      lista.setCellRenderer(new Renderizador());
      lista.getAccessibleContext().setAccessibleName("Mídias do evento");

      lista.addMouseListener(new MouseAdapter()
      {
         @Override
         public void mouseClicked(MouseEvent evento)
         {
            if (evento.getClickCount() == 2 && getSelecionada() != null && aoAbrir != null)
               aoAbrir.accept(getSelecionada());
         }
      });
      lista.addKeyListener(new KeyAdapter()
      {
         @Override
         public void keyPressed(KeyEvent evento)
         {
            if (evento.getKeyCode() == KeyEvent.VK_ENTER && getSelecionada() != null && aoAbrir != null)
               aoAbrir.accept(getSelecionada());
         }
      });
      lista.addListSelectionListener(evento ->
      {
         if (!evento.getValueIsAdjusting() && aoSelecionar != null)
            aoSelecionar.accept(getSelecionada());
      });

      JScrollPane rolagem = new JScrollPane(lista);
      rolagem.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xE3E6F2)));
      rolagem.getVerticalScrollBar().setUnitIncrement(24);
      add(rolagem, BorderLayout.CENTER);
   }

   public void setMidias(List<Midia> midias)
   {
      modelo.clear();
      cacheIcones.clear();
      for (Midia midia : midias)
         modelo.addElement(midia);
   }

   public Midia getSelecionada()
   {
      return lista.getSelectedValue();
   }

   public JList<Midia> getLista()
   {
      return lista;
   }

   /** Ação ao abrir uma mídia (duplo clique ou Enter). */
   public void setAoAbrir(Consumer<Midia> acao)
   {
      this.aoAbrir = acao;
   }

   /** Ação quando a seleção muda (recebe null se nada estiver selecionado). */
   public void setAoSelecionar(Consumer<Midia> acao)
   {
      this.aoSelecionar = acao;
   }

   private Icon iconePara(Midia midia)
   {
      return cacheIcones.computeIfAbsent(midia.getId(), id ->
      {
         if (midia.getTipo() == TipoMidia.IMAGEM && midia.getMiniatura() != null)
         {
            try
            {
               return new ImageIcon(ImageIO.read(new ByteArrayInputStream(midia.getMiniatura())));
            }
            catch (IOException | RuntimeException e)
            {
               LOG.log(Level.FINE, "Miniatura ilegível", e);
            }
         }
         if (midia.getTipo() == TipoMidia.VIDEO)
            return Icones.criar(Icones.REPRODUZIR, 72, Tema.COR_PRIMARIA);
         return Icones.criar(Icones.IMAGEM, 72, Tema.COR_TEXTO_SECUNDARIO);
      });
   }

   /** Desenha cada célula: miniatura em cima, nome e tipo/tamanho embaixo. */
   private class Renderizador extends DefaultListCellRenderer
   {
      private static final long serialVersionUID = 1L;

      @Override
      public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean selecionado,
                                                    boolean comFoco)
      {
         JLabel rotulo = (JLabel) super.getListCellRendererComponent(lista, valor, indice, selecionado, comFoco);
         Midia midia = (Midia) valor;
         rotulo.setIcon(iconePara(midia));
         rotulo.setText("<html><div style='text-align:center;width:150px'>" + escapar(abreviar(midia.getNomeOriginal()))
            + "<br><span style='color:#6B7280'>" + midia.getDescricaoTipo() + " · " + Formatos.tamanho(midia.getTamanho())
            + "</span></div></html>");
         rotulo.setHorizontalAlignment(SwingConstants.CENTER);
         rotulo.setVerticalTextPosition(SwingConstants.BOTTOM);
         rotulo.setHorizontalTextPosition(SwingConstants.CENTER);
         rotulo.setFont(rotulo.getFont().deriveFont(Font.PLAIN, 12f));
         rotulo.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
         rotulo.setToolTipText(Formatos.seguro(midia.getNomeOriginal()));
         return rotulo;
      }
   }

   private static String abreviar(String texto)
   {
      if (texto == null)
         return "";
      return texto.length() > 28 ? texto.substring(0, 25) + "..." : texto;
   }

   /** Escapa o nome (vem de arquivo do usuário) antes de pô-lo em HTML do Swing. */
   static String escapar(String texto)
   {
      return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
   }
}
