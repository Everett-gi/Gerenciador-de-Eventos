package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.CampoData;
import br.edu.faeterj.eventos.view.componentes.Formulario;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Cadastro e alteração de evento. Com existente == null é um evento novo.
 * Toda validação (inclusive da data) é do service; erro mantém o diálogo aberto.
 */
public class DialogoEvento extends JDialog
{
   private static final long serialVersionUID = 1L;

   private static final int MAXIMO_DESCRICAO = 2000;

   private ContextoAplicacao contexto;
   private Evento existente;
   private Evento salvo;
   private JTextField campoNome;
   private CampoData campoData;
   private JTextField campoLocal;
   private JTextArea campoDescricao;
   private JLabel contador;

   public DialogoEvento(Window dono, ContextoAplicacao contexto, Evento existente)
   {
      super(dono, existente == null ? "Novo evento" : "Editar evento", ModalityType.APPLICATION_MODAL);
      this.contexto = contexto;
      this.existente = existente;
      setName("dialogoEvento");

      JPanel conteudo = new JPanel(new BorderLayout(0, 12));
      conteudo.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
      conteudo.add(criarTitulo(), BorderLayout.NORTH);
      conteudo.add(criarFormulario(), BorderLayout.CENTER);
      conteudo.add(criarBotoes(), BorderLayout.SOUTH);
      setContentPane(conteudo);

      preencher();
      Janelas.configurar(this);
      setMinimumSize(new Dimension(460, 420));
      setSize(520, 470);
      setLocationRelativeTo(dono);
   }

   /** True se o evento foi salvo. */
   public boolean isSalvo()
   {
      return salvo != null;
   }

   /** O evento salvo (null se o usuário cancelou). */
   public Evento getEvento()
   {
      return salvo;
   }

   private JLabel criarTitulo()
   {
      JLabel titulo = new JLabel(existente == null ? "Cadastrar evento" : "Alterar evento");
      titulo.setFont(Tema.fonte(Font.BOLD, 16f));
      titulo.setIcon(Icones.criar(existente == null ? Icones.NOVO : Icones.EDITAR, 20, Tema.COR_PRIMARIA));
      titulo.setIconTextGap(8);
      return titulo;
   }

   private JPanel criarFormulario()
   {
      campoNome = new JTextField(28);
      campoNome.setName("campoNomeEvento");
      campoData = new CampoData();
      campoData.setName("campoDataEvento");
      campoLocal = new JTextField(28);
      campoLocal.setName("campoLocalEvento");
      campoDescricao = new JTextArea(6, 28);
      campoDescricao.setName("campoDescricaoEvento");
      campoDescricao.setLineWrap(true);
      campoDescricao.setWrapStyleWord(true);
      JScrollPane rolagem = new JScrollPane(campoDescricao);
      rolagem.setName("rolagemDescricaoEvento");
      rolagem.setPreferredSize(new Dimension(300, 130));

      contador = new JLabel();
      contador.setName("rotuloContadorDescricao");
      contador.setFont(Tema.fonte(Font.PLAIN, 11f));
      campoDescricao.getDocument().addDocumentListener(new DocumentListener()
      {
         @Override
         public void insertUpdate(DocumentEvent evento)
         {
            atualizarContador();
         }

         @Override
         public void removeUpdate(DocumentEvent evento)
         {
            atualizarContador();
         }

         @Override
         public void changedUpdate(DocumentEvent evento)
         {
            atualizarContador();
         }
      });

      JPanel descricao = new JPanel(new BorderLayout(0, 2));
      descricao.setOpaque(false);
      descricao.add(rolagem, BorderLayout.CENTER);
      JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
      rodape.setOpaque(false);
      rodape.add(contador);
      descricao.add(rodape, BorderLayout.SOUTH);

      Formulario formulario = new Formulario();
      formulario.adicionar("Nome:", campoNome, 'N');
      formulario.adicionar("Data:", campoData, 'D');
      formulario.adicionar("Local:", campoLocal, 'L');
      formulario.adicionarExpansivel("Descrição:", descricao, 'c');
      JPanel painel = new JPanel(new BorderLayout());
      painel.setOpaque(false);
      painel.add(formulario, BorderLayout.CENTER);
      return painel;
   }

   private JPanel criarBotoes()
   {
      JButton salvar = Botoes.primario("Salvar", Icones.SALVAR, "botaoSalvarEvento");
      salvar.addActionListener(evento -> salvar());
      JButton cancelar = Botoes.criar("Cancelar", Icones.CANCELAR, "botaoCancelarEvento");
      cancelar.addActionListener(evento -> dispose());
      getRootPane().setDefaultButton(salvar);

      JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
      botoes.setOpaque(false);
      botoes.add(salvar);
      botoes.add(cancelar);
      return botoes;
   }

   private void preencher()
   {
      if (existente != null)
      {
         campoNome.setText(existente.getNome());
         campoData.setData(existente.getData());
         campoLocal.setText(existente.getLocal());
         campoDescricao.setText(existente.getDescricao() == null ? "" : existente.getDescricao());
         campoDescricao.setCaretPosition(0);
      }
      atualizarContador();
   }

   private void atualizarContador()
   {
      int tamanho = campoDescricao.getText().length();
      contador.setText(tamanho + "/" + MAXIMO_DESCRICAO);
      contador.setForeground(tamanho > MAXIMO_DESCRICAO ? Tema.COR_PERIGO : Tema.COR_TEXTO_SECUNDARIO);
   }

   private void salvar()
   {
      String nome = campoNome.getText();
      String data = campoData.getTextoData();
      String local = campoLocal.getText();
      String descricao = campoDescricao.getText();
      try
      {
         if (existente == null)
            salvo = contexto.getEventoController().criar(nome, data, local, descricao);
         else
            salvo = contexto.getEventoController().atualizar(existente.getId(), nome, data, local, descricao);
      }
      catch (RuntimeException e)
      {
         salvo = null;
         Mensagens.erro(this, e);
         return;
      }
      dispose();
   }
}
