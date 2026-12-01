package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Formulario;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Tela Usuários (Administrador): tabela com filtros por nome, login e perfil;
 * incluir, editar, excluir, ativar/desativar e redefinir senha. Toda regra de
 * negócio e permissão está no service; aqui só há componentes e chamadas ao controller.
 */
public class PainelUsuarios extends JPanel
{
   private static final long serialVersionUID = 1L;

   private static final String TODOS = "Todos";

   private ContextoAplicacao contexto;
   private JTextField filtroNome;
   private JTextField filtroLogin;
   private JComboBox<String> filtroPerfil;
   private ModeloTabelaUsuarios modelo;
   private JTable tabela;
   private JLabel rotuloContagem;
   private JButton botaoEditar;
   private JButton botaoAtivarDesativar;
   private JButton botaoRedefinirSenha;
   private JButton botaoExcluir;

   public PainelUsuarios(ContextoAplicacao contexto)
   {
      super(new BorderLayout(0, Tema.ESPACO));
      this.contexto = contexto;
      setName("painelUsuarios");
      setBorder(BorderFactory.createEmptyBorder(Tema.ESPACO, Tema.ESPACO, Tema.ESPACO, Tema.ESPACO));

      add(criarFiltros(), BorderLayout.NORTH);
      add(criarTabela(), BorderLayout.CENTER);
      add(criarRodape(), BorderLayout.SOUTH);
      atualizarBotoes();
      atualizar();
   }

   private JPanel criarFiltros()
   {
      filtroNome = new JTextField(16);
      filtroNome.setName("filtroNomeUsuario");
      filtroLogin = new JTextField(12);
      filtroLogin.setName("filtroLoginUsuario");
      filtroPerfil = new JComboBox<>();
      filtroPerfil.setName("filtroPerfilUsuario");
      filtroPerfil.addItem(TODOS);
      for (Perfil perfil : Perfil.values())
         filtroPerfil.addItem(perfil.getDescricao());

      JButton buscar = Botoes.primario("Buscar", Icones.BUSCAR, "botaoBuscarUsuarios");
      buscar.addActionListener(evento -> atualizar());
      JButton limpar = Botoes.criar("Limpar filtros", Icones.LIMPAR, "botaoLimparFiltrosUsuarios");
      limpar.addActionListener(evento ->
      {
         filtroNome.setText("");
         filtroLogin.setText("");
         filtroPerfil.setSelectedIndex(0);
         atualizar();
      });
      filtroNome.addActionListener(evento -> atualizar());
      filtroLogin.addActionListener(evento -> atualizar());

      JPanel linha = new JPanel(new FlowLayout(FlowLayout.LEFT, Tema.ESPACO, 0));
      linha.add(rotulado("Nome:", filtroNome, 'N'));
      linha.add(rotulado("Login:", filtroLogin, 'L'));
      linha.add(rotulado("Perfil:", filtroPerfil, 'P'));
      linha.add(buscar);
      linha.add(limpar);
      linha.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

      JPanel painel = new JPanel(new BorderLayout());
      painel.setBorder(BorderFactory.createTitledBorder("Filtros"));
      painel.add(linha, BorderLayout.CENTER);
      return painel;
   }

   private static JPanel rotulado(String texto, Component campo, char mnemonico)
   {
      JLabel rotulo = new JLabel(texto);
      rotulo.setDisplayedMnemonic(mnemonico);
      rotulo.setLabelFor(campo);
      JPanel painel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
      painel.add(rotulo);
      painel.add(campo);
      return painel;
   }

   private JScrollPane criarTabela()
   {
      modelo = new ModeloTabelaUsuarios();
      tabela = new JTable(modelo);
      tabela.setName("tabelaUsuarios");
      tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      tabela.setRowHeight(28);
      tabela.setRowSorter(new TableRowSorter<>(modelo));
      tabela.setFillsViewportHeight(true);
      tabela.getColumnModel().getColumn(ModeloTabelaUsuarios.COLUNA_SITUACAO).setCellRenderer(new RenderizadorSituacao());
      tabela.getColumnModel().getColumn(0).setPreferredWidth(260);
      tabela.getColumnModel().getColumn(1).setPreferredWidth(140);
      tabela.getColumnModel().getColumn(2).setPreferredWidth(120);
      tabela.getColumnModel().getColumn(3).setPreferredWidth(90);
      tabela.getColumnModel().getColumn(4).setPreferredWidth(140);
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
               editar();
         }
      });
      return new JScrollPane(tabela);
   }

   private JPanel criarRodape()
   {
      rotuloContagem = new JLabel(" ");
      rotuloContagem.setName("rotuloContagemUsuarios");
      rotuloContagem.setForeground(Tema.COR_TEXTO_SECUNDARIO);

      JButton novo = Botoes.primario("Novo usuário", Icones.NOVO_USUARIO, "botaoNovoUsuario");
      novo.addActionListener(evento -> novo());
      botaoEditar = Botoes.criar("Editar", Icones.EDITAR, "botaoEditarUsuario");
      botaoEditar.addActionListener(evento -> editar());
      botaoAtivarDesativar = Botoes.criar("Desativar", Icones.DESATIVAR, "botaoAtivarDesativar");
      botaoAtivarDesativar.addActionListener(evento -> alterarSituacao());
      botaoRedefinirSenha = Botoes.criar("Redefinir senha", Icones.REDEFINIR_SENHA, "botaoRedefinirSenha");
      botaoRedefinirSenha.addActionListener(evento -> redefinirSenha());
      botaoExcluir = Botoes.perigo("Excluir", Icones.EXCLUIR_USUARIO, "botaoExcluirUsuario");
      botaoExcluir.addActionListener(evento -> excluir());

      JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
      botoes.add(novo);
      botoes.add(botaoEditar);
      botoes.add(botaoAtivarDesativar);
      botoes.add(botaoRedefinirSenha);
      botoes.add(botaoExcluir);

      JPanel rodape = new JPanel(new BorderLayout());
      rodape.add(rotuloContagem, BorderLayout.WEST);
      rodape.add(botoes, BorderLayout.EAST);
      return rodape;
   }

   /** Recarrega a tabela com os filtros atuais, mantendo a seleção quando o usuário ainda aparece. */
   public void atualizar()
   {
      Usuario selecionado = getSelecionado();
      int idSelecionado = selecionado == null ? -1 : selecionado.getId();
      String nome = filtroNome.getText();
      String login = filtroLogin.getText();
      Perfil perfil = filtroPerfil.getSelectedIndex() <= 0 ? null : Perfil.values()[filtroPerfil.getSelectedIndex() - 1];
      try
      {
         List<Usuario> usuarios = contexto.getUsuarioController().listar(nome, login, perfil);
         modelo.setLinhas(usuarios);
         rotuloContagem.setText(usuarios.size() == 1 ? "1 usuário" : usuarios.size() + " usuários");
         selecionarPorId(idSelecionado);
      }
      catch (RuntimeException e)
      {
         Mensagens.erro(this, e);
      }
      atualizarBotoes();
   }

   private void selecionarPorId(int id)
   {
      if (id < 0)
         return;
      for (int i = 0; i < modelo.getRowCount(); i++)
      {
         if (modelo.getLinha(i).getId() == id)
         {
            int visual = tabela.convertRowIndexToView(i);
            if (visual >= 0)
               tabela.setRowSelectionInterval(visual, visual);
            return;
         }
      }
   }

   private Usuario getSelecionado()
   {
      int visual = tabela.getSelectedRow();
      if (visual < 0)
         return null;
      return modelo.getLinha(tabela.convertRowIndexToModel(visual));
   }

   private void atualizarBotoes()
   {
      Usuario usuario = getSelecionado();
      boolean tem = usuario != null;
      botaoEditar.setEnabled(tem);
      botaoAtivarDesativar.setEnabled(tem);
      botaoRedefinirSenha.setEnabled(tem);
      botaoExcluir.setEnabled(tem);
      boolean inativo = tem && !usuario.isAtivo();
      botaoAtivarDesativar.setText(inativo ? "Ativar" : "Desativar");
      botaoAtivarDesativar.setIcon(Icones.criar(inativo ? Icones.ATIVAR : Icones.DESATIVAR));
   }

   private void novo()
   {
      DialogoUsuario dialogo = new DialogoUsuario(SwingUtilities.getWindowAncestor(this), contexto, null);
      dialogo.setVisible(true);
      if (dialogo.isSalvo())
         atualizar();
   }

   private void editar()
   {
      Usuario usuario = getSelecionado();
      if (usuario == null)
         return;
      DialogoUsuario dialogo = new DialogoUsuario(SwingUtilities.getWindowAncestor(this), contexto, usuario);
      dialogo.setVisible(true);
      if (dialogo.isSalvo())
         atualizar();
   }

   private void alterarSituacao()
   {
      Usuario usuario = getSelecionado();
      if (usuario == null)
         return;
      boolean ativar = !usuario.isAtivo();
      if (!ativar && !Mensagens.confirmar(this, "Desativar a conta de \"" + usuario.getNome()
         + "\"? A pessoa não conseguirá mais entrar no sistema."))
         return;
      int id = usuario.getId();
      Tarefa.executar(botaoAtivarDesativar, () ->
      {
         contexto.getUsuarioController().alterarSituacao(id, ativar);
         return null;
      }, resultado -> atualizar());
   }

   private void excluir()
   {
      Usuario usuario = getSelecionado();
      if (usuario == null)
         return;
      if (!Mensagens.confirmar(this, "Excluir o usuário \"" + usuario.getNome() + "\" (" + usuario.getLogin()
         + ")? Esta ação não pode ser desfeita."))
         return;
      int id = usuario.getId();
      Tarefa.executar(botaoExcluir, () ->
      {
         contexto.getUsuarioController().excluir(id);
         return null;
      }, resultado ->
      {
         tabela.clearSelection();
         atualizar();
      });
   }

   private void redefinirSenha()
   {
      Usuario usuario = getSelecionado();
      if (usuario == null)
         return;
      JPasswordField novaSenha = new JPasswordField(22);
      novaSenha.setName("campoNovaSenhaUsuario");
      JPasswordField confirmacao = new JPasswordField(22);
      confirmacao.setName("campoConfirmacaoNovaSenha");
      Formulario formulario = new Formulario();
      JLabel titulo = new JLabel("Nova senha para \"" + usuario.getNome() + "\"");
      titulo.setFont(Tema.fonte(Font.BOLD, 13f));
      formulario.adicionar("", titulo, (char) 0);
      formulario.adicionar("Nova senha:", novaSenha, 'N');
      formulario.adicionar("Confirmar:", confirmacao, 'C');
      JLabel dica = new JLabel("Mínimo de 8 caracteres.");
      dica.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      formulario.adicionar("", dica, (char) 0);

      int escolha = JOptionPane.showConfirmDialog(this, formulario, "Redefinir senha", JOptionPane.OK_CANCEL_OPTION,
         JOptionPane.PLAIN_MESSAGE);
      char nova[] = novaSenha.getPassword();
      char confirmar[] = confirmacao.getPassword();
      boolean confere = Arrays.equals(nova, confirmar);
      Arrays.fill(confirmar, '\0');
      if (escolha != JOptionPane.OK_OPTION)
      {
         Arrays.fill(nova, '\0');
         return;
      }
      if (!confere)
      {
         Arrays.fill(nova, '\0');
         Mensagens.erro(this, new ValidacaoException("A confirmação não confere com a senha."));
         return;
      }
      if (!Mensagens.confirmar(this, "Redefinir a senha de \"" + usuario.getNome() + "\"?"))
      {
         Arrays.fill(nova, '\0');
         return;
      }
      int id = usuario.getId();
      Tarefa.executar(botaoRedefinirSenha, () ->
      {
         contexto.getUsuarioController().redefinirSenha(id, nova);
         return null;
      }, resultado -> Mensagens.info(this, "Senha redefinida com sucesso."));
   }

   /** Situação: "Ativo" em verde, "Inativo" em vermelho. */
   private static class RenderizadorSituacao extends DefaultTableCellRenderer
   {
      private static final long serialVersionUID = 1L;

      @Override
      public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionado, boolean foco,
                                                     int linha, int coluna)
      {
         Component componente = super.getTableCellRendererComponent(tabela, valor, selecionado, foco, linha, coluna);
         setHorizontalAlignment(SwingConstants.LEFT);
         setFont(Tema.fonte(Font.BOLD, 13f));
         if (!selecionado)
         {
            Color cor = "Ativo".equals(valor) ? Tema.COR_SUCESSO : Tema.COR_PERIGO;
            setForeground(cor);
         }
         return componente;
      }
   }
}
