package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.ModeloTabela;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Compartilhamento de um evento com visualizadores: conceder e revogar acesso.
 * As regras (só visualizador ativo, só o dono do evento) ficam no service.
 */
public class DialogoCompartilhamento extends JDialog
{
   private static final long serialVersionUID = 1L;
   private static final String TEXTO_SEM_DISPONIVEIS = "Nenhum visualizador disponível";
   private static final String CARTAO_TABELA = "tabela";
   private static final String CARTAO_VAZIO = "vazio";

   private ContextoAplicacao contexto;
   private Evento evento;
   private JComboBox<Object> comboDisponiveis;
   private JButton botaoConceder;
   private JButton botaoRevogar;
   private JTable tabela;
   private ModeloAcessos modelo;
   private JPanel areaTabela;
   private CardLayout cartoes;

   public DialogoCompartilhamento(Window dono, ContextoAplicacao contexto, Evento evento)
   {
      super(dono, "Compartilhar — " + evento.getNome(), ModalityType.APPLICATION_MODAL);
      this.contexto = contexto;
      this.evento = evento;
      setName("dialogoCompartilhamento");

      JLabel explicacao = new JLabel("<html>Apenas visualizadores ativos podem receber o evento. "
         + "Eles veem o evento e as mídias, sem poder alterar.</html>");
      explicacao.setName("rotuloExplicacaoCompartilhar");
      explicacao.setForeground(Tema.COR_TEXTO_SECUNDARIO);

      comboDisponiveis = new JComboBox<>();
      comboDisponiveis.setName("comboDisponiveis");
      comboDisponiveis.setRenderer(new DefaultListCellRenderer()
      {
         private static final long serialVersionUID = 1L;

         @Override
         public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean selecionado,
                                                       boolean comFoco)
         {
            String texto = valor instanceof Usuario usuario
               ? Formatos.seguro(usuario.getNome() + " (" + usuario.getLogin() + ")") : String.valueOf(valor);
            return super.getListCellRendererComponent(lista, texto, indice, selecionado, comFoco);
         }
      });
      botaoConceder = Botoes.primario("Conceder acesso", Icones.COMPARTILHAR, "botaoConceder");
      botaoConceder.setMnemonic('C');
      botaoConceder.addActionListener(acao -> conceder());

      JPanel linhaCombo = new JPanel(new BorderLayout(10, 0));
      linhaCombo.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
      linhaCombo.add(comboDisponiveis, BorderLayout.CENTER);
      linhaCombo.add(botaoConceder, BorderLayout.EAST);

      JPanel topo = new JPanel(new BorderLayout());
      topo.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
      topo.add(explicacao, BorderLayout.NORTH);
      topo.add(linhaCombo, BorderLayout.CENTER);

      modelo = new ModeloAcessos();
      tabela = new JTable(modelo);
      tabela.setName("tabelaComAcesso");
      tabela.setAutoCreateRowSorter(true);
      tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      tabela.setRowHeight(26);
      tabela.setFillsViewportHeight(true);
      tabela.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer()
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected void setValue(Object valor)
         {
            setText(valor instanceof LocalDateTime data ? Formatos.dataHora(data) : "");
         }
      });
      tabela.getColumnModel().getColumn(2).setPreferredWidth(150);
      tabela.getSelectionModel().addListSelectionListener(evt -> atualizarEstado());

      JLabel vazio = new JLabel("Ninguém tem acesso a este evento ainda.", SwingConstants.CENTER);
      vazio.setName("rotuloSemAcessos");
      vazio.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      cartoes = new CardLayout();
      areaTabela = new JPanel(cartoes);
      areaTabela.add(new JScrollPane(tabela), CARTAO_TABELA);
      areaTabela.add(vazio, CARTAO_VAZIO);
      JLabel titulo = new JLabel("Pessoas com acesso");
      titulo.setFont(Tema.fonte(Font.BOLD, 13f));
      titulo.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
      JPanel centro = new JPanel(new BorderLayout());
      centro.setBorder(BorderFactory.createEmptyBorder(4, 16, 4, 16));
      centro.add(titulo, BorderLayout.NORTH);
      centro.add(areaTabela, BorderLayout.CENTER);

      botaoRevogar = Botoes.perigo("Revogar acesso", Icones.REVOGAR, "botaoRevogar");
      botaoRevogar.setMnemonic('R');
      botaoRevogar.addActionListener(acao -> revogar());
      JButton fechar = Botoes.criar("Fechar", Icones.CANCELAR, "botaoFecharCompartilhamento");
      fechar.addActionListener(acao -> dispose());
      JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
      esquerda.add(botaoRevogar);
      JPanel rodape = new JPanel(new BorderLayout());
      rodape.setBorder(BorderFactory.createEmptyBorder(8, 16, 12, 16));
      rodape.add(esquerda, BorderLayout.WEST);
      rodape.add(fechar, BorderLayout.EAST);

      add(topo, BorderLayout.NORTH);
      add(centro, BorderLayout.CENTER);
      add(rodape, BorderLayout.SOUTH);
      Janelas.configurar(this);
      setSize(640, 480);
      setLocationRelativeTo(dono);

      atualizarEstado();
      recarregar();
   }

   private void recarregar()
   {
      Tarefa.executar(botaoConceder, () ->
      {
         List<Usuario> disponiveis = contexto.getCompartilhamentoController().listarDisponiveis(evento.getId());
         List<Compartilhamento> acessos = contexto.getCompartilhamentoController().listar(evento.getId());
         return new Dados(disponiveis, acessos);
      }, dados ->
      {
         mostrarDisponiveis(dados.disponiveis);
         modelo.setLinhas(dados.acessos);
         cartoes.show(areaTabela, dados.acessos.isEmpty() ? CARTAO_VAZIO : CARTAO_TABELA);
         atualizarEstado();
      });
   }

   private void mostrarDisponiveis(List<Usuario> disponiveis)
   {
      DefaultComboBoxModel<Object> itens = new DefaultComboBoxModel<>();
      if (disponiveis.isEmpty())
         itens.addElement(TEXTO_SEM_DISPONIVEIS);
      else
         for (Usuario usuario : disponiveis)
            itens.addElement(usuario);
      comboDisponiveis.setModel(itens);
      comboDisponiveis.setEnabled(!disponiveis.isEmpty());
      botaoConceder.setEnabled(!disponiveis.isEmpty());
   }

   private void atualizarEstado()
   {
      botaoRevogar.setEnabled(tabela.getSelectedRow() >= 0);
   }

   private void conceder()
   {
      if (!(comboDisponiveis.getSelectedItem() instanceof Usuario usuario))
         return;
      Tarefa.executar(botaoConceder, () ->
      {
         contexto.getCompartilhamentoController().compartilhar(evento.getId(), usuario.getId());
         return null;
      }, resultado -> recarregar());
   }

   private void revogar()
   {
      int linha = tabela.getSelectedRow();
      if (linha < 0)
         return;
      Compartilhamento acesso = modelo.getLinha(tabela.convertRowIndexToModel(linha));
      if (!Mensagens.confirmar(this, "Revogar o acesso de \"" + acesso.getVisualizadorNome()
         + "\"? O evento deixa de aparecer para essa pessoa imediatamente."))
         return;
      Tarefa.executar(botaoRevogar, () ->
      {
         contexto.getCompartilhamentoController().revogar(evento.getId(), acesso.getVisualizadorId());
         return null;
      }, resultado -> recarregar());
   }

   /** Disponíveis e acessos atuais, lidos juntos fora da thread de eventos. */
   private static class Dados
   {
      private List<Usuario> disponiveis;
      private List<Compartilhamento> acessos;

      private Dados(List<Usuario> disponiveis, List<Compartilhamento> acessos)
      {
         this.disponiveis = disponiveis;
         this.acessos = acessos;
      }
   }

   /** Colunas: Nome, Login e Desde (data e hora, ordenável pelo valor real). */
   private static class ModeloAcessos extends ModeloTabela<Compartilhamento>
   {
      private static final long serialVersionUID = 1L;

      private ModeloAcessos()
      {
         super("Nome", "Login", "Desde");
      }

      @Override
      protected Object valor(Compartilhamento linha, int coluna)
      {
         switch (coluna)
         {
            case 0:
               return linha.getVisualizadorNome();
            case 1:
               return linha.getVisualizadorLogin();
            default:
               return linha.getCriadoEm();
         }
      }

      @Override
      public Class<?> getColumnClass(int coluna)
      {
         return coluna == 2 ? LocalDateTime.class : String.class;
      }
   }
}
