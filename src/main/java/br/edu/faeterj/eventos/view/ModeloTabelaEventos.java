package br.edu.faeterj.eventos.view;

import java.time.LocalDate;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.view.componentes.ModeloTabela;

/**
 * Modelo da tabela de eventos do autor. A coluna Data guarda o LocalDate (e não
 * o texto), para a ordenação ser por data de verdade; quem formata é o renderizador.
 */
public class ModeloTabelaEventos extends ModeloTabela<Evento>
{
   private static final long serialVersionUID = 1L;

   public static final int COLUNA_NOME = 0;
   public static final int COLUNA_DATA = 1;
   public static final int COLUNA_LOCAL = 2;
   public static final int COLUNA_DESCRICAO = 3;

   private static final int TAMANHO_RESUMO = 60;

   public ModeloTabelaEventos()
   {
      super("Nome", "Data", "Local", "Descrição");
   }

   @Override
   protected Object valor(Evento evento, int coluna)
   {
      return switch (coluna)
      {
         case COLUNA_NOME -> evento.getNome();
         case COLUNA_DATA -> evento.getData();
         case COLUNA_LOCAL -> evento.getLocal();
         default -> resumir(evento.getDescricao());
      };
   }

   @Override
   public Class<?> getColumnClass(int coluna)
   {
      if (coluna == COLUNA_DATA)
         return LocalDate.class;
      return String.class;
   }

   /** Descrição em uma linha só, com no máximo 60 caracteres. */
   static String resumir(String descricao)
   {
      if (descricao == null)
         return "";
      String linha = descricao.replaceAll("\\s+", " ").trim();
      if (linha.length() <= TAMANHO_RESUMO)
         return linha;
      return linha.substring(0, TAMANHO_RESUMO - 1).trim() + "…";
   }
}
