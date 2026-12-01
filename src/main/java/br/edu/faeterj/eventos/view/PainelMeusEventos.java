package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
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
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.service.exportacao.Exportador;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.CampoData;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Tela Meus eventos (Autor): tabela com filtros e ordenação, cadastro, alteração,
 * exclusão, mídias, compartilhamento, detalhes, exportação e importação.
 * Só monta componentes e chama os controllers; as regras estão nos services.
 */
public class PainelMeusEventos extends JPanel
{
   private static final long serialVersionUID = 1L;

   private static final String CARTAO_TABELA = "tabela";
   private static final String CARTAO_VAZIO = "vazio";

   private ContextoAplicacao contexto;
   private ModeloTabelaEventos modelo;
   private JTable tabela;
   private JTextField filtroNome;
   private CampoData filtroDataInicio;
   private CampoData filtroDataFim;
   private JTextField filtroLocal;
   private JPanel cartoes;
   private JLabel rotuloContagem;
   private JLabel rotuloVazio;
   private JButton botaoEditar;
   private JButton botaoExcluir;
   private JButton botaoMidias;
   private JButton botaoCompartilhar;
   private JButton botaoDetalhes;

   public PainelMeusEventos(ContextoAplicacao contexto)
   {
      super(new BorderLayout(0, 8));
      this.contexto = contexto;
      setName("painelMeusEventos");
      setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
      add(criarFiltros(), BorderLayout.NORTH);
      add(criarCentro(), BorderLayout.CENTER);
      add(criarRodape(), BorderLayout.SOUTH);
      atualizarBotoes();
      atualizar();
   }

   /** Recarrega a lista com os filtros atuais. */
   public void atualizar()
   {
      List<Evento> eventos;
      try
      {
         eventos = contexto.getEventoController().listarMeusEventos(filtroNome.getText(),
            filtroDataInicio.getTextoData(), filtroDataFim.getTextoData(), filtroLocal.getText());
      }
      catch (RuntimeException e)
      {
         Mensagens.erro(this, e);
         return;
      }
      List<Integer> selecionados = idsSelecionados();
      modelo.setLinhas(eventos);
      reselecionar(selecionados);
      rotuloContagem.setText(eventos.size() == 1 ? "1 evento" : eventos.size() + " eventos");
      boolean filtrando = !filtroNome.getText().isBlank() || !filtroLocal.getText().isBlank()
         || !filtroDataInicio.getTextoData().isEmpty() || !filtroDataFim.getTextoData().isEmpty();
      rotuloVazio.setText(filtrando
         ? "Nenhum evento encontrado com esses filtros."
         : "Nenhum evento encontrado. Clique em Novo evento para começar.");
      ((CardLayout) cartoes.getLayout()).show(cartoes, eventos.isEmpty() ? CARTAO_VAZIO : CARTAO_TABELA);
      atualizarBotoes();
   }

   // ---------- montagem ----------

   private JPanel criarFiltros()
   {
      filtroNome = new JTextField(14);
      filtroNome.setName("filtroNomeEvento");
      filtroDataInicio = new CampoData();
      filtroDataInicio.setName("filtroDataInicio");
      filtroDataFim = new CampoData();
      filtroDataFim.setName("filtroDataFim");
      filtroLocal = new JTextField(14);
      filtroLocal.setName("filtroLocalEvento");
      JTextField campos[] = { filtroNome, filtroDataInicio, filtroDataFim, filtroLocal };
      for (JTextField campo : campos)
         campo.addActionListener(evento -> atualizar());

      JButton buscar = Botoes.primario("Buscar", Icones.BUSCAR, "botaoBuscar");
      buscar.addActionListener(evento -> atualizar());
      JButton limpar = Botoes.criar("Limpar filtros", Icones.LIMPAR, "botaoLimparFiltros");
      limpar.addActionListener(evento ->
      {
         filtroNome.setText("");
         filtroLocal.setText("");
         filtroDataInicio.limpar();
         filtroDataFim.limpar();
         atualizar();
      });

      JPanel linha = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
      linha.setOpaque(false);
      linha.add(rotulo("Nome:", filtroNome, 'N'));
      linha.add(filtroNome);
      linha.add(rotulo("De:", filtroDataInicio, 'D'));
      linha.add(filtroDataInicio);
      linha.add(rotulo("Até:", filtroDataFim, 'A'));
      linha.add(filtroDataFim);
      linha.add(rotulo("Local:", filtroLocal, 'L'));
      linha.add(filtroLocal);
      linha.add(buscar);
      linha.add(limpar);

      JPanel painel = new JPanel(new BorderLayout());
      painel.setBorder(BorderFactory.createTitledBorder("Filtros"));
      painel.add(linha, BorderLayout.CENTER);
      return painel;
   }

   private static JLabel rotulo(String texto, Component campo, char mnemonico)
   {
      JLabel rotulo = new JLabel(texto);
      rotulo.setLabelFor(campo);
      rotulo.setDisplayedMnemonic(mnemonico);
      return rotulo;
   }

   private JPanel criarCentro()
   {
      modelo = new ModeloTabelaEventos();
      tabela = new JTable(modelo);
      tabela.setName("tabelaEventos");
      tabela.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
      tabela.setRowHeight(28);
      tabela.setFillsViewportHeight(true);
      tabela.setShowHorizontalLines(true);
      tabela.setShowVerticalLines(false);

      TableRowSorter<ModeloTabelaEventos> ordenador = new TableRowSorter<>(modelo);
      ordenador.setSortKeys(List.of(new RowSorter.SortKey(ModeloTabelaEventos.COLUNA_DATA, SortOrder.ASCENDING)));
      tabela.setRowSorter(ordenador);

      tabela.setDefaultRenderer(LocalDate.class, new DefaultTableCellRenderer()
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected void setValue(Object valor)
         {
            setText(valor instanceof LocalDate data ? Formatos.data(data) : "");
         }
      });
      tabela.getColumnModel().getColumn(ModeloTabelaEventos.COLUNA_NOME).setPreferredWidth(240);
      tabela.getColumnModel().getColumn(ModeloTabelaEventos.COLUNA_DATA).setPreferredWidth(100);
      tabela.getColumnModel().getColumn(ModeloTabelaEventos.COLUNA_LOCAL).setPreferredWidth(200);
      tabela.getColumnModel().getColumn(ModeloTabelaEventos.COLUNA_DESCRICAO).setPreferredWidth(380);

      tabela.getSelectionModel().addListSelectionListener(evento ->
      {
         if (!evento.getValueIsAdjusting())
            atualizarBotoes();
      });
      tabela.addMouseListener(new MouseAdapter()
      {
         @Override
         public void mouseClicked(MouseEvent evento)
         {
            if (SwingUtilities.isLeftMouseButton(evento) && evento.getClickCount() == 2
               && tabela.rowAtPoint(evento.getPoint()) >= 0)
               detalhes();
         }
      });

      rotuloVazio = new JLabel("", SwingConstants.CENTER);
      rotuloVazio.setName("rotuloListaVazia");
      rotuloVazio.setFont(Tema.fonte(Font.PLAIN, 14f));
      rotuloVazio.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      rotuloVazio.setIcon(Icones.criar(Icones.EVENTOS, 40, Tema.COR_TEXTO_SECUNDARIO));
      rotuloVazio.setVerticalTextPosition(SwingConstants.BOTTOM);
      rotuloVazio.setHorizontalTextPosition(SwingConstants.CENTER);
      rotuloVazio.setIconTextGap(10);

      cartoes = new JPanel(new CardLayout());
      cartoes.add(new JScrollPane(tabela), CARTAO_TABELA);
      cartoes.add(rotuloVazio, CARTAO_VAZIO);
      return cartoes;
   }

   private JPanel criarRodape()
   {
      rotuloContagem = new JLabel("0 eventos");
      rotuloContagem.setName("rotuloContagemEventos");
      rotuloContagem.setForeground(Tema.COR_TEXTO_SECUNDARIO);

      JButton novo = Botoes.primario("Novo evento", Icones.NOVO, "botaoNovoEvento");
      novo.addActionListener(evento -> novoEvento());
      botaoEditar = Botoes.criar("Editar", Icones.EDITAR, "botaoEditarEvento");
      botaoEditar.addActionListener(evento -> editar());
      botaoExcluir = Botoes.perigo("Excluir", Icones.EXCLUIR, "botaoExcluirEvento");
      botaoExcluir.addActionListener(evento -> excluir());
      botaoMidias = Botoes.criar("Mídias", Icones.MIDIAS, "botaoMidias");
      botaoMidias.addActionListener(evento -> midias());
      botaoCompartilhar = Botoes.criar("Compartilhar", Icones.COMPARTILHAR, "botaoCompartilhar");
      botaoCompartilhar.addActionListener(evento -> compartilhar());
      botaoDetalhes = Botoes.criar("Detalhes", Icones.DETALHES, "botaoDetalhes");
      botaoDetalhes.addActionListener(evento -> detalhes());
      JButton exportar = Botoes.criar("Exportar", Icones.EXPORTAR, "botaoExportar");
      exportar.addActionListener(evento -> exportar(exportar));
      JButton importar = Botoes.criar("Importar", Icones.IMPORTAR, "botaoImportar");
      importar.addActionListener(evento -> importar(importar));

      JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
      acoes.setOpaque(false);
      acoes.add(novo);
      acoes.add(botaoEditar);
      acoes.add(botaoExcluir);
      acoes.add(botaoMidias);
      acoes.add(botaoCompartilhar);
      acoes.add(botaoDetalhes);

      JPanel arquivos = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
      arquivos.setOpaque(false);
      arquivos.add(exportar);
      arquivos.add(importar);

      JPanel botoes = new JPanel(new BorderLayout());
      botoes.setOpaque(false);
      botoes.add(acoes, BorderLayout.WEST);
      botoes.add(arquivos, BorderLayout.EAST);

      JPanel rodape = new JPanel(new BorderLayout(0, 6));
      rodape.setOpaque(false);
      rodape.add(rotuloContagem, BorderLayout.NORTH);
      rodape.add(botoes, BorderLayout.CENTER);
      return rodape;
   }

   // ---------- seleção ----------

   private void atualizarBotoes()
   {
      boolean umaLinha = tabela.getSelectedRowCount() == 1;
      botaoEditar.setEnabled(umaLinha);
      botaoExcluir.setEnabled(umaLinha);
      botaoMidias.setEnabled(umaLinha);
      botaoCompartilhar.setEnabled(umaLinha);
      botaoDetalhes.setEnabled(umaLinha);
   }

   /** Evento da única linha selecionada, ou null se não houver exatamente uma. */
   private Evento getSelecionado()
   {
      if (tabela.getSelectedRowCount() != 1)
         return null;
      return modelo.getLinha(tabela.convertRowIndexToModel(tabela.getSelectedRow()));
   }

   private List<Integer> idsSelecionados()
   {
      List<Integer> ids = new ArrayList<>();
      for (int linha : tabela.getSelectedRows())
         ids.add(modelo.getLinha(tabela.convertRowIndexToModel(linha)).getId());
      return ids;
   }

   private void reselecionar(List<Integer> ids)
   {
      tabela.clearSelection();
      for (int i = 0; i < tabela.getRowCount(); i++)
      {
         int id = modelo.getLinha(tabela.convertRowIndexToModel(i)).getId();
         if (ids.contains(id))
            tabela.addRowSelectionInterval(i, i);
      }
   }

   private Window janela()
   {
      return SwingUtilities.getWindowAncestor(this);
   }

   // ---------- ações do evento ----------

   private void novoEvento()
   {
      DialogoEvento dialogo = new DialogoEvento(janela(), contexto, null);
      dialogo.setVisible(true);
      if (dialogo.isSalvo())
         atualizar();
   }

   private void editar()
   {
      Evento selecionado = getSelecionado();
      if (selecionado == null)
         return;
      Evento atual;
      try
      {
         atual = contexto.getEventoController().buscarParaAlteracao(selecionado.getId());
      }
      catch (RuntimeException e)
      {
         Mensagens.erro(this, e);
         atualizar();
         return;
      }
      DialogoEvento dialogo = new DialogoEvento(janela(), contexto, atual);
      dialogo.setVisible(true);
      if (dialogo.isSalvo())
         atualizar();
   }

   private void excluir()
   {
      Evento selecionado = getSelecionado();
      if (selecionado == null)
         return;
      if (!Mensagens.confirmar(this, "Excluir o evento \"" + selecionado.getNome()
         + "\"? As mídias e os compartilhamentos dele também serão apagados."))
         return;
      try
      {
         contexto.getEventoController().excluir(selecionado.getId());
      }
      catch (RuntimeException e)
      {
         Mensagens.erro(this, e);
      }
      atualizar();
   }

   private void midias()
   {
      Evento selecionado = getSelecionado();
      if (selecionado == null)
         return;
      new DialogoMidias(janela(), contexto, selecionado).setVisible(true);
      atualizar();
   }

   private void compartilhar()
   {
      Evento selecionado = getSelecionado();
      if (selecionado == null)
         return;
      new DialogoCompartilhamento(janela(), contexto, selecionado).setVisible(true);
      atualizar();
   }

   private void detalhes()
   {
      Evento selecionado = getSelecionado();
      if (selecionado == null)
         return;
      new DialogoDetalhesEvento(janela(), contexto, selecionado.getId()).setVisible(true);
      atualizar();
   }

   // ---------- exportar e importar ----------

   private void exportar(JButton origem)
   {
      List<Exportador> formatos = contexto.getExportacaoController().getFormatos();
      JFileChooser seletor = new JFileChooser();
      seletor.setDialogTitle("Exportar eventos");
      seletor.setAcceptAllFileFilterUsed(false);
      FileNameExtensionFilter filtros[] = filtrosDosFormatos(formatos);
      for (FileNameExtensionFilter filtro : filtros)
         seletor.addChoosableFileFilter(filtro);
      seletor.setFileFilter(filtros[0]);
      seletor.setSelectedFile(new File("meus-eventos." + formatos.get(0).getExtensao()));
      if (seletor.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
         return;

      Path destino = comExtensao(seletor.getSelectedFile().toPath(), seletor.getFileFilter(), formatos);
      if (Files.exists(destino) && !Mensagens.confirmar(this,
         "O arquivo \"" + destino.getFileName() + "\" já existe. Deseja substituí-lo?"))
         return;

      List<Integer> ids = idsSelecionados();
      Tarefa.executar(origem, () ->
      {
         contexto.getExportacaoController().exportar(ids, destino);
         return ids.isEmpty() ? contexto.getEventoController().listarMeusEventos("", "", "", "").size() : ids.size();
      }, quantidade ->
      {
         String escopo = ids.isEmpty() ? " Nenhum evento estava selecionado, então todos foram exportados." : "";
         Mensagens.info(this, "Exportação concluída: " + quantidade + " evento(s) em " + destino + "." + escopo);
      });
   }

   private void importar(JButton origem)
   {
      List<Exportador> formatos = contexto.getExportacaoController().getFormatos();
      JFileChooser seletor = new JFileChooser();
      seletor.setDialogTitle("Importar eventos");
      seletor.setAcceptAllFileFilterUsed(false);
      FileNameExtensionFilter filtros[] = filtrosDosFormatos(formatos);
      String extensoes[] = new String[formatos.size()];
      for (int i = 0; i < extensoes.length; i++)
         extensoes[i] = formatos.get(i).getExtensao();
      FileNameExtensionFilter todos = new FileNameExtensionFilter("Todos os formatos suportados", extensoes);
      seletor.addChoosableFileFilter(todos);
      for (FileNameExtensionFilter filtro : filtros)
         seletor.addChoosableFileFilter(filtro);
      seletor.setFileFilter(todos);
      if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
         return;

      Path arquivo = seletor.getSelectedFile().toPath();
      Tarefa.executar(origem, () -> contexto.getExportacaoController().importar(arquivo), relatorio ->
      {
         Mensagens.info(this, relatorio.resumo());
         atualizar();
      });
   }

   private static FileNameExtensionFilter[] filtrosDosFormatos(List<Exportador> formatos)
   {
      FileNameExtensionFilter filtros[] = new FileNameExtensionFilter[formatos.size()];
      for (int i = 0; i < filtros.length; i++)
      {
         Exportador formato = formatos.get(i);
         filtros[i] = new FileNameExtensionFilter(formato.getDescricao() + " (*." + formato.getExtensao() + ")",
            formato.getExtensao());
      }
      return filtros;
   }

   /** Acrescenta a extensão do filtro escolhido se o nome não termina em nenhum formato conhecido. */
   private static Path comExtensao(Path arquivo, FileFilter filtro, List<Exportador> formatos)
   {
      Path nomeArquivo = arquivo.getFileName();
      String nome = nomeArquivo == null ? "" : nomeArquivo.toString().toLowerCase(Locale.ROOT);
      for (Exportador formato : formatos)
      {
         if (nome.endsWith("." + formato.getExtensao()))
            return arquivo;
      }
      String extensao = formatos.get(0).getExtensao();
      if (filtro instanceof FileNameExtensionFilter escolhido)
         extensao = escolhido.getExtensions()[0];
      return arquivo.resolveSibling(arquivo.getFileName() + "." + extensao);
   }
}
