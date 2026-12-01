package br.edu.faeterj.eventos.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Component;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.plaf.basic.BasicHTML;

import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.componentes.Formatos;

/**
 * Achado da revisão final: o Swing interpreta como HTML qualquer texto que começa com
 * "&lt;html&gt;". Um nome de evento como "&lt;html&gt;&lt;img src='http://...'&gt;" fazia a tela
 * de outra pessoa buscar a imagem na rede. Texto vindo de usuário é sempre exibido literalmente.
 * (Roda sem tela: só componentes leves.)
 */
class TextoDeUsuarioTest
{
   private static final String MALICIOSO = "<html><img src='http://127.0.0.1:9/p.png'>Festa";

   @Test
   void textoComumNaoMuda()
   {
      assertThat(Formatos.seguro("Formatura de Engenharia 2026")).isEqualTo("Formatura de Engenharia 2026");
      assertThat(Formatos.seguro("Festa <b>da</b> turma")).isEqualTo("Festa <b>da</b> turma");
      assertThat(Formatos.seguro(null)).isEmpty();
   }

   @Test
   void textoQueComecaComHtmlEhExibidoLiteralmente()
   {
      String seguro = Formatos.seguro(MALICIOSO);

      assertThat(seguro).doesNotContain("<img").contains("&lt;img").contains("Festa");
      assertThat(Formatos.seguro("<HTML><b>x</b>")).doesNotContain("<b>");
   }

   @Test
   void tabelaDeEventosNaoInterpretaHtmlDoNome()
   {
      ModeloTabelaEventos modelo = new ModeloTabelaEventos();
      Evento evento = new Evento(MALICIOSO, LocalDate.of(2026, 12, 20), "<html><u>Local</u>", "<html><i>desc</i>", 1);
      modelo.setLinhas(List.of(evento));
      JTable tabela = new JTable(modelo);

      for (int coluna = 0; coluna < modelo.getColumnCount(); coluna++)
      {
         Component celula = tabela.prepareRenderer(tabela.getCellRenderer(0, coluna), 0, coluna);
         String texto = ((JLabel) celula).getText();
         assertThat(texto).doesNotContain("<img").doesNotContain("<u>").doesNotContain("<i>");
      }
      assertThat(BasicHTML.isHTMLString(String.valueOf(modelo.getValueAt(0, 0)))).isTrue();
      assertThat(String.valueOf(modelo.getValueAt(0, 0))).contains("&lt;img");
   }
}
