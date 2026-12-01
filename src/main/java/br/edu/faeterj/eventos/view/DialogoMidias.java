package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.view.componentes.Botoes;
import br.edu.faeterj.eventos.view.componentes.Formatos;
import br.edu.faeterj.eventos.view.componentes.Icones;
import br.edu.faeterj.eventos.view.componentes.Janelas;
import br.edu.faeterj.eventos.view.componentes.Mensagens;
import br.edu.faeterj.eventos.view.componentes.PainelMiniaturas;
import br.edu.faeterj.eventos.view.componentes.Tarefa;
import br.edu.faeterj.eventos.view.componentes.Tema;

/**
 * Mídias de um evento: miniaturas, envio de imagens e vídeos, visualização,
 * reprodução pelo player do sistema e remoção. A validação (formato, tamanho e
 * assinatura) e as permissões ficam no service.
 */
public class DialogoMidias extends JDialog
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;
   private Evento evento;
   private PainelMiniaturas painel;
   private JLabel rotuloDetalhes;
   private JButton botaoAdicionar;
   private JButton botaoAbrir;
   private JButton botaoReproduzir;
   private JButton botaoRemover;

   public DialogoMidias(Window dono, ContextoAplicacao contexto, Evento evento)
   {
      super(dono, "Mídias — " + evento.getNome(), ModalityType.APPLICATION_MODAL);
      this.contexto = contexto;
      this.evento = evento;
      setName("dialogoMidias");

      JLabel ajuda = new JLabel("Imagens JPEG ou PNG até 10 MB; vídeos MP4 até 100 MB.");
      ajuda.setName("rotuloAjudaMidias");
      ajuda.setForeground(Tema.COR_TEXTO_SECUNDARIO);
      ajuda.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

      painel = new PainelMiniaturas();
      painel.setAoAbrir(midia -> abrir(midia));
      painel.setAoSelecionar(midia -> atualizarEstado());

      rotuloDetalhes = new JLabel(" ");
      rotuloDetalhes.setName("rotuloDetalhesMidia");
      rotuloDetalhes.setFont(Tema.fonte(Font.PLAIN, 13f));
      rotuloDetalhes.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 0));

      JPanel centro = new JPanel(new BorderLayout());
      centro.setBorder(BorderFactory.createEmptyBorder(14, 16, 4, 16));
      centro.add(ajuda, BorderLayout.NORTH);
      centro.add(painel, BorderLayout.CENTER);
      centro.add(rotuloDetalhes, BorderLayout.SOUTH);

      botaoAdicionar = Botoes.primario("Adicionar mídias", Icones.ADICIONAR_MIDIA, "botaoAdicionarMidia");
      botaoAdicionar.setMnemonic('A');
      botaoAdicionar.addActionListener(acao -> adicionar());
      botaoAbrir = Botoes.criar("Abrir", Icones.AMPLIAR, "botaoAbrirMidia");
      botaoAbrir.setMnemonic('b');
      botaoAbrir.addActionListener(acao -> abrir(painel.getSelecionada()));
      botaoReproduzir = Botoes.criar("Reproduzir vídeo", Icones.REPRODUZIR, "botaoReproduzirVideo");
      botaoReproduzir.setMnemonic('R');
      botaoReproduzir.addActionListener(acao -> reproduzir(painel.getSelecionada()));
      botaoRemover = Botoes.perigo("Remover", Icones.EXCLUIR, "botaoRemoverMidia");
      botaoRemover.setMnemonic('m');
      botaoRemover.addActionListener(acao -> remover());
      JButton fechar = Botoes.criar("Fechar", Icones.CANCELAR, "botaoFecharMidias");
      fechar.addActionListener(acao -> dispose());

      JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
      esquerda.add(botaoAdicionar);
      esquerda.add(botaoAbrir);
      esquerda.add(botaoReproduzir);
      esquerda.add(botaoRemover);
      JPanel rodape = new JPanel(new BorderLayout());
      rodape.setBorder(BorderFactory.createEmptyBorder(8, 8, 12, 16));
      rodape.add(esquerda, BorderLayout.WEST);
      rodape.add(fechar, BorderLayout.EAST);

      add(centro, BorderLayout.CENTER);
      add(rodape, BorderLayout.SOUTH);
      Janelas.configurar(this);
      getRootPane().setDefaultButton(botaoAdicionar);
      setSize(860, 600);
      setLocationRelativeTo(dono);

      atualizarEstado();
      recarregar();
   }

   private void recarregar()
   {
      Tarefa.executar(botaoAdicionar, () -> contexto.getMidiaController().listar(evento.getId()), midias ->
      {
         painel.setMidias(midias);
         atualizarEstado();
      });
   }

   private void atualizarEstado()
   {
      Midia midia = painel.getSelecionada();
      botaoAbrir.setEnabled(midia != null);
      botaoRemover.setEnabled(midia != null);
      botaoReproduzir.setEnabled(midia != null && midia.getTipo() == TipoMidia.VIDEO);
      if (midia == null)
      {
         rotuloDetalhes.setText(" ");
         return;
      }
      rotuloDetalhes.setText(Formatos.seguro(midia.getNomeOriginal() + " · " + midia.getDescricaoTipo() + " · "
         + Formatos.tamanho(midia.getTamanho()) + " · enviada em " + Formatos.dataHora(midia.getCriadoEm())));
   }

   private void adicionar()
   {
      JFileChooser seletor = new JFileChooser();
      seletor.setDialogTitle("Adicionar mídias");
      seletor.setMultiSelectionEnabled(true);
      seletor.setAcceptAllFileFilterUsed(false);
      seletor.setFileFilter(new FileNameExtensionFilter("Imagens e vídeos (*.jpg, *.jpeg, *.png, *.mp4)",
         "jpg", "jpeg", "png", "mp4"));
      if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
         return;
      File arquivos[] = seletor.getSelectedFiles();
      if (arquivos.length == 0)
         return;

      Tarefa.executar(botaoAdicionar, () ->
      {
         ResumoEnvio resumo = new ResumoEnvio();
         for (File arquivo : arquivos)
         {
            try
            {
               contexto.getMidiaController().adicionar(evento.getId(), arquivo.toPath());
               resumo.adicionadas++;
            }
            catch (ValidacaoException e)
            {
               resumo.recusados.add(Formatos.seguro(arquivo.getName() + ": " + e.getMessage()));
            }
         }
         return resumo;
      }, resumo ->
      {
         recarregar();
         mostrarResumo(resumo);
      });
   }

   private void mostrarResumo(ResumoEnvio resumo)
   {
      StringBuilder texto = new StringBuilder();
      if (resumo.adicionadas > 0)
         texto.append(resumo.adicionadas == 1 ? "1 mídia adicionada." : resumo.adicionadas + " mídias adicionadas.");
      if (!resumo.recusados.isEmpty())
      {
         if (texto.length() > 0)
            texto.append("\n\n");
         texto.append("Arquivos recusados:");
         for (String linha : resumo.recusados)
            texto.append("\n").append(linha);
      }
      if (texto.length() == 0)
         return;
      if (resumo.adicionadas == 0)
         Mensagens.erro(this, new ValidacaoException(texto.toString()));
      else
         Mensagens.info(this, texto.toString());
   }

   private void abrir(Midia midia)
   {
      if (midia == null)
         return;
      if (midia.getTipo() == TipoMidia.VIDEO)
      {
         reproduzir(midia);
         return;
      }
      Tarefa.executar(botaoAbrir, () -> contexto.getMidiaController().obterConteudo(midia.getId()), conteudo ->
         new DialogoImagemAmpliada(this, midia.getNomeOriginal(), conteudo).setVisible(true));
   }

   private void reproduzir(Midia midia)
   {
      if (midia == null || midia.getTipo() != TipoMidia.VIDEO)
         return;
      Tarefa.executar(botaoReproduzir, () ->
      {
         Path caminho = contexto.getMidiaController().prepararReproducao(midia.getId());
         return new Reproducao(caminho, abrirNoSistema(caminho));
      }, reproducao ->
      {
         if (!reproducao.aberto)
            Mensagens.info(this, "Não foi possível abrir o reprodutor de vídeo do sistema. O arquivo foi salvo em: "
               + reproducao.caminho);
      });
   }

   /** Pede ao sistema para abrir o arquivo; false se não houver suporte ou se falhar. */
   private static boolean abrirNoSistema(Path caminho)
   {
      try
      {
         if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN))
            return false;
         Desktop.getDesktop().open(caminho.toFile());
         return true;
      }
      catch (IOException | RuntimeException e)
      {
         return false;
      }
   }

   private void remover()
   {
      Midia midia = painel.getSelecionada();
      if (midia == null)
         return;
      if (!Mensagens.confirmar(this, "Remover a mídia \"" + midia.getNomeOriginal() + "\" do evento?"))
         return;
      Tarefa.executar(botaoRemover, () ->
      {
         contexto.getMidiaController().remover(midia.getId());
         return null;
      }, resultado -> recarregar());
   }

   /** Resultado de uma rodada de envio: quantas entraram e os motivos das recusas. */
   private static class ResumoEnvio
   {
      private int adicionadas;
      private List<String> recusados = new ArrayList<>();
   }

   /** Resultado da tentativa de abrir o vídeo no player do sistema. */
   private static class Reproducao
   {
      private Path caminho;
      private boolean aberto;

      private Reproducao(Path caminho, boolean aberto)
      {
         this.caminho = caminho;
         this.aberto = aberto;
      }
   }
}
