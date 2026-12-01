package br.edu.faeterj.eventos.view.componentes;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

/**
 * Modelo de tabela somente leitura para uma lista de objetos. Cada tela define
 * as colunas e o valor de cada célula.
 */
public abstract class ModeloTabela<T> extends AbstractTableModel
{
   private static final long serialVersionUID = 1L;

   private String colunas[];
   private List<T> linhas;

   protected ModeloTabela(String... colunas)
   {
      this.colunas = colunas.clone();
      this.linhas = new ArrayList<>();
   }

   /** Valor exibido na coluna para a linha. */
   protected abstract Object valor(T linha, int coluna);

   public void setLinhas(List<T> novasLinhas)
   {
      this.linhas = new ArrayList<>(novasLinhas);
      fireTableDataChanged();
   }

   public List<T> getLinhas()
   {
      return new ArrayList<>(linhas);
   }

   public T getLinha(int indice)
   {
      return linhas.get(indice);
   }

   @Override
   public int getRowCount()
   {
      return linhas.size();
   }

   @Override
   public int getColumnCount()
   {
      return colunas.length;
   }

   @Override
   public String getColumnName(int coluna)
   {
      return colunas[coluna];
   }

   @Override
   public Object getValueAt(int linha, int coluna)
   {
      Object valor = valor(linhas.get(linha), coluna);
      // texto digitado por usuários nunca é interpretado como HTML pelo Swing
      return valor instanceof String texto ? Formatos.seguro(texto) : valor;
   }

   @Override
   public boolean isCellEditable(int linha, int coluna)
   {
      return false;
   }
}
