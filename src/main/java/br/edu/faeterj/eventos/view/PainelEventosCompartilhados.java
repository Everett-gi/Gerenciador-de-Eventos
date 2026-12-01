package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.CampoData;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.ModeloTabela;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Eventos compartilhados (Visualizador): lista só de consulta dos eventos que
 * outros usuários compartilharam, com filtros e acesso aos detalhes.
 */
public class PainelEventosCompartilhados extends JPanel
{
   private static final long serialVersionUID = 1L;
   private static final String CARTAO_TABELA = "tabela";
   private static final String CARTAO_VAZIO = "vazio";

   private ContextoAplicacao contexto;
   private JTextField filtroNome;
   private CampoData filtroDataInicio;
   private CampoData filtroDataFim;
   private JTextField filtroLocal;
   private JTextField filtroAutor;
   private JButton botaoBuscar;
   private JButton botaoDetalhes;
   private ModeloEventos modelo;
   private JTable tabela;
   private JPanel areaLista;
   private JLabel rotuloVazio;
   private JLabel rotuloContagem;

   public PainelEventosCompartilhados(ContextoAplicacao contexto)
   {
      super(new BorderLayout(0, Tema.ESPACO));
      this.contexto = contexto;
      setName("painelEventosCompartilhados");
      setBorder(BorderFactory.createEmptyBorder(Tema.ESPACO, Tema.ESPACO, Tema.ESPACO, Tema.ESPACO));

      add(criarFiltros(), BorderLayout.NORTH);
      add(criarLista(), BorderLayout.CENTER);
      add(criarRodape(), BorderLayout.SOUTH);
      atualizar();
   }

   private JPanel criarFiltros()
   {
      filtroNome = new JTextField(14);
      filtroNome.setName("filtroNomeCompartilhado");
      filtroDataInicio = new CampoData();
      filtroDataInicio.setName("filtroDataInicioCompartilhado");
      filtroDataFim = new CampoData();
      filtroDataFim.setName("filtroDataFimCompartilhado");
      filtroLocal = new JTextField(14);
      filtroLocal.setName("filtroLocalCompartilhado");
      filtroAutor = new JTextField(14);
      filtroAutor.setName("filtroAutor");

      botaoBuscar = Botoes.primario("Buscar", Icones.BUSCAR, "botaoBuscarCompartilhados");
      botaoBuscar.addActionListener(evento -> atualizar());
      JButton limpar = Botoes.criar("Limpar filtros", Icones.LIMPAR, "botaoLimparFiltrosCompartilhados");
      limpar.addActionListener(evento -> limparFiltros());
      filtroNome.addActionListener(evento -> atualizar());
      filtroLocal.addActionListener(evento -> atualizar());
      filtroAutor.addActionListener(evento -> atualizar());
      filtroDataInicio.addActionListener(evento -> atualizar());
      filtroDataFim.addActionListener(evento -> atualizar());

      JPanel painel = new JPanel(new GridBagLayout());
      painel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder("Filtros"),
         BorderFactory.createEmptyBorder(2, 8, 6, 8)));
      adicionarCampo(painel, 0, 0, "Nome:", filtroNome, 'N');
      adicionarCampo(painel, 2, 0, "De:", filtroDataInicio, 'D');
      adicionarCampo(painel, 4, 0, "Até:", filtroDataFim, 'A');
      adicionarCampo(painel, 0, 1, "Local:", filtroLocal, 'L');
      adicionarCampo(painel, 2, 1, "Autor:", filtroAutor, 'u');

      JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
      botoes.setOpaque(false);
      botoes.add(botaoBuscar);
      botoes.add(limpar);
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 4;
      c.gridy = 1;
      c.gridwidth = 2;
      c.anchor = GridBagConstraints.EAST;
      c.weightx = 1;
      c.insets = new Insets(4, 12, 4, 0);
      painel.add(botoes, c);
      return painel;
   }

   private void adicionarCampo(JPanel painel, int coluna, int linha, String texto, javax.swing.JComponent campo,
                               char mnemonico)
   {
      JLabel rotulo = new JLabel(texto);
      rotulo.setLabelFor(campo);
      rotulo.setDisplayedMnemonic(mnemonico);
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = coluna;
      c.gridy = linha;
      c.anchor = GridBagConstraints.WEST;
      c.insets = new Insets(4, coluna == 0 ? 0 : 16, 4, 6);
      painel.add(rotulo, c);

      c = new GridBagConstraints();
      c.gridx = coluna + 1;
      c.gridy = linha;
      c.anchor = GridBagConstraints.WEST;
      c.fill = campo instanceof CampoData ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
      c.weightx = campo instanceof CampoData ? 0 : 1;
      c.insets = new Insets(4, 0, 4, 0);
      painel.add(campo, c);
   }

   private JPanel criarLista()
   {
      modelo = new ModeloEventos();
      tabela = new JTable(modelo);
      tabela.setName("tabelaCompartilhados");
      tabela.setRowHeight(28);
      tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      tabela.setShowVerticalLines(false);
      tabela.getAccessibleContext().setAccessibleName("Eventos compartilhados comigo");
      tabela.getTableHeader().setReorderingAllowed(false);

      TableRowSorter<ModeloEventos> ordenador = new TableRowSorter<>(modelo);
      ordenador.setSortKeys(List.of(new RowSorter.SortKey(1, SortOrder.ASCENDING)));
      tabela.setRowSorter(ordenador);

      DefaultTableCellRenderer renderizadorData = new DefaultTableCellRenderer()
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected void setValue(Object valor)
         {
            setText(valor instanceof LocalDate data ? Formatos.data(data) : "");
         }
      };
      tabela.getColumnModel().getColumn(1).setCellRenderer(renderizadorData);
      tabela.getColumnModel().getColumn(0).setPreferredWidth(280);
      tabela.getColumnModel().getColumn(1).setPreferredWidth(100);
      tabela.getColumnModel().getColumn(2).setPreferredWidth(200);
      tabela.getColumnModel().getColumn(3).setPreferredWidth(160);

      tabela.getSelectionModel().addListSelectionListener(evento ->
      {
         if (!evento.getValueIsAdjusting())
            botaoDetalhes.setEnabled(tabela.getSelectedRow() >= 0);
      });
      tabela.addMouseListener(new MouseAdapter()
      {
         @Override
         public void mouseClicked(MouseEvent evento)
         {
            if (evento.getClickCount() == 2 && tabela.rowAtPoint(evento.getPoint()) >= 0)
               verDetalhes();
         }
      });

      rotuloVazio = new JLabel("", SwingConstants.CENTER);
      rotuloVazio.setName("rotuloVazioCompartilhados");
      rotuloVazio.setFont(Tema.fonte(Font.PLAIN, 15f));
      rotuloVazio.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      rotuloVazio.setIcon(Icones.criar(Icones.EVENTOS_RECEBIDOS, 48, Tema.COR_TEXTO_SECUNDARIO));
      rotuloVazio.setVerticalTextPosition(SwingConstants.BOTTOM);
      rotuloVazio.setHorizontalTextPosition(SwingConstants.CENTER);
      rotuloVazio.setIconTextGap(12);

      areaLista = new JPanel(new CardLayout());
      areaLista.add(new JScrollPane(tabela), CARTAO_TABELA);
      areaLista.add(rotuloVazio, CARTAO_VAZIO);
      return areaLista;
   }

   private JPanel criarRodape()
   {
      rotuloContagem = new JLabel(" ");
      rotuloContagem.setName("rotuloContagemCompartilhados");
      rotuloContagem.setForeground(Tema.COR_TEXTO_SECUNDARIO);

      botaoDetalhes = Botoes.primario("Ver detalhes", Icones.DETALHES, "botaoDetalhesCompartilhado");
      botaoDetalhes.setEnabled(false);
      botaoDetalhes.addActionListener(evento -> verDetalhes());

      JPanel rodape = new JPanel(new BorderLayout());
      rodape.setOpaque(false);
      rodape.add(rotuloContagem, BorderLayout.WEST);
      rodape.add(botaoDetalhes, BorderLayout.EAST);
      return rodape;
   }

   /** Recarrega a lista com os filtros atuais. */
   public void atualizar()
   {
      String nome = filtroNome.getText();
      String dataInicio = filtroDataInicio.getTextoData();
      String dataFim = filtroDataFim.getTextoData();
      String local = filtroLocal.getText();
      String autor = filtroAutor.getText();
      boolean comFiltro = !nome.isBlank() || !dataInicio.isEmpty() || !dataFim.isEmpty() || !local.isBlank()
         || !autor.isBlank();

      Tarefa.executar(botaoBuscar,
         () -> contexto.getEventoController().listarCompartilhados(nome, dataInicio, dataFim, local, autor),
         eventos -> mostrar(eventos, comFiltro));
   }

   private void mostrar(List<Evento> eventos, boolean comFiltro)
   {
      modelo.setLinhas(eventos);
      botaoDetalhes.setEnabled(false);
      rotuloContagem.setText(eventos.size() == 1 ? "1 evento" : eventos.size() + " eventos");
      CardLayout cartoes = (CardLayout) areaLista.getLayout();
      if (eventos.isEmpty())
      {
         rotuloVazio.setText(comFiltro ? "Nenhum evento encontrado com esses filtros."
            : "Nenhum evento foi compartilhado com você ainda.");
         cartoes.show(areaLista, CARTAO_VAZIO);
      }
      else
      {
         cartoes.show(areaLista, CARTAO_TABELA);
      }
   }

   private void limparFiltros()
   {
      filtroNome.setText("");
      filtroDataInicio.limpar();
      filtroDataFim.limpar();
      filtroLocal.setText("");
      filtroAutor.setText("");
      atualizar();
   }

   private void verDetalhes()
   {
      int linha = tabela.getSelectedRow();
      if (linha < 0)
         return;
      Evento evento = modelo.getLinha(tabela.convertRowIndexToModel(linha));
      DialogoDetalhesEvento dialogo = new DialogoDetalhesEvento(SwingUtilities.getWindowAncestor(this), contexto,
         evento.getId());
      dialogo.setVisible(true);
      atualizar();
   }

   /** Colunas da tabela: Nome, Data, Local e Autor. */
   private static class ModeloEventos extends ModeloTabela<Evento>
   {
      private static final long serialVersionUID = 1L;

      ModeloEventos()
      {
         super("Nome", "Data", "Local", "Autor");
      }

      @Override
      protected Object valor(Evento evento, int coluna)
      {
         return switch (coluna)
         {
            case 0 -> evento.getNome();
            case 1 -> evento.getData();
            case 2 -> evento.getLocal();
            default -> evento.getAutorNome();
         };
      }

      @Override
      public Class<?> getColumnClass(int coluna)
      {
         return coluna == 1 ? LocalDate.class : String.class;
      }
   }
}
