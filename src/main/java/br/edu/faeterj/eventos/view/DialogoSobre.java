package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Imagens;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Tela Sobre: nome, versão (lida do pom.xml), integrantes, disciplina,
 * professor e tecnologias, vindos de sobre.properties.
 */
public class DialogoSobre extends JDialog
{
   private static final long serialVersionUID = 1L;

   private int linha;

   public DialogoSobre(Window dono)
   {
      super(dono, "Sobre o Gerenciador de Eventos", ModalityType.APPLICATION_MODAL);
      setName("dialogoSobre");
      Properties sobre = carregar();

      JPanel conteudo = new JPanel(new BorderLayout(0, 16));
      conteudo.setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));

      JPanel cabecalho = new JPanel(new BorderLayout(18, 0));
      cabecalho.add(new JLabel(Imagens.getLogo(88)), BorderLayout.WEST);
      JPanel titulos = new JPanel(new GridBagLayout());
      JLabel nome = new JLabel(sobre.getProperty("aplicacao", "Gerenciador de Eventos"));
      nome.setName("rotuloNomeAplicacao");
      nome.setFont(Tema.fonte(Font.BOLD, 22f));
      JLabel versao = new JLabel("Versão " + Configuracao.getVersao());
      versao.setName("rotuloVersao");
      versao.setForeground(Tema.COR_PRIMARIA);
      versao.setFont(Tema.fonte(Font.BOLD, 13f));
      JLabel descricao = new JLabel("<html><div style='width:300px'>" + sobre.getProperty("descricao", "") + "</div></html>");
      descricao.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.anchor = GridBagConstraints.WEST;
      titulos.add(nome, c);
      titulos.add(versao, c);
      c.insets = new Insets(6, 0, 0, 0);
      titulos.add(descricao, c);
      cabecalho.add(titulos, BorderLayout.CENTER);

      JPanel dados = new JPanel(new GridBagLayout());
      adicionar(dados, "Integrante", sobre.getProperty("integrantes", ""), "rotuloIntegrantes");
      adicionar(dados, "Disciplina", sobre.getProperty("disciplina", ""), "rotuloDisciplina");
      adicionar(dados, "Professor", sobre.getProperty("professor", ""), "rotuloProfessor");
      adicionar(dados, "Instituição", sobre.getProperty("instituicao", ""), "rotuloInstituicao");
      adicionar(dados, "Ano", sobre.getProperty("ano", ""), "rotuloAno");
      adicionar(dados, "Tecnologias", "<html><div style='width:330px'>" + sobre.getProperty("tecnologias", "")
         + "</div></html>", "rotuloTecnologias");
      adicionar(dados, "Ícones", "<html><div style='width:330px'>Material Design Icons (Apache 2.0) via Ikonli; "
         + "logo e ilustrações criados para o projeto.</div></html>", "rotuloCreditos");

      JPanel centro = new JPanel(new BorderLayout(0, 12));
      centro.add(new JSeparator(), BorderLayout.NORTH);
      centro.add(dados, BorderLayout.CENTER);

      JButton fechar = Botoes.primario("Fechar", Icones.CANCELAR, "botaoFecharSobre");
      fechar.addActionListener(evento -> dispose());
      JPanel rodape = new JPanel(new BorderLayout());
      rodape.add(fechar, BorderLayout.EAST);

      conteudo.add(cabecalho, BorderLayout.NORTH);
      conteudo.add(centro, BorderLayout.CENTER);
      conteudo.add(rodape, BorderLayout.SOUTH);
      setContentPane(conteudo);
      getRootPane().setDefaultButton(fechar);
      Janelas.configurar(this);
      pack();
      setResizable(false);
      setLocationRelativeTo(dono);
   }

   private void adicionar(JPanel painel, String rotulo, String valor, String nome)
   {
      JLabel etiqueta = new JLabel(rotulo + ":");
      etiqueta.setFont(Tema.fonte(Font.BOLD, 13f));
      JLabel texto = new JLabel(valor);
      texto.setName(nome);

      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = linha;
      c.anchor = GridBagConstraints.NORTHWEST;
      c.insets = new Insets(4, 0, 4, 14);
      painel.add(etiqueta, c);
      c.gridx = 1;
      c.weightx = 1;
      c.fill = GridBagConstraints.HORIZONTAL;
      c.insets = new Insets(4, 0, 4, 0);
      painel.add(texto, c);
      linha++;
   }

   private static Properties carregar()
   {
      Properties propriedades = new Properties();
      try (InputStream entrada = DialogoSobre.class.getResourceAsStream("/sobre.properties"))
      {
         if (entrada != null)
            propriedades.load(new InputStreamReader(entrada, StandardCharsets.UTF_8));
      }
      catch (IOException e)
      {
         // sem o arquivo, a tela mostra só nome e versão
      }
      return propriedades;
   }
}
