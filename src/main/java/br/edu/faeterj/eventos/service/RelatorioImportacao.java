package br.edu.faeterj.eventos.service;

import java.util.ArrayList;
import java.util.List;

/**
 * Resumo mostrado ao final da importação: o que entrou e o que foi ignorado.
 */
public class RelatorioImportacao
{
   private int eventos;
   private int midias;
   private int compartilhamentos;
   private List<String> avisos;

   public RelatorioImportacao()
   {
      this.avisos = new ArrayList<>();
   }

   public void contarEvento()
   {
      eventos++;
   }

   public void contarMidia()
   {
      midias++;
   }

   public void contarCompartilhamento()
   {
      compartilhamentos++;
   }

   public void avisar(String aviso)
   {
      avisos.add(aviso);
   }

   public int getEventos()
   {
      return eventos;
   }

   public int getMidias()
   {
      return midias;
   }

   public int getCompartilhamentos()
   {
      return compartilhamentos;
   }

   public List<String> getAvisos()
   {
      return avisos;
   }

   /** Texto para o diálogo final, por exemplo "Importação concluída: 2 eventos, 3 mídias e 1 compartilhamento." */
   public String resumo()
   {
      StringBuilder texto = new StringBuilder("Importação concluída: ");
      texto.append(plural(eventos, "evento", "eventos")).append(", ");
      texto.append(plural(midias, "mídia", "mídias")).append(" e ");
      texto.append(plural(compartilhamentos, "compartilhamento", "compartilhamentos")).append('.');
      if (!avisos.isEmpty())
      {
         texto.append("\n\nAvisos:");
         for (String aviso : avisos)
            texto.append("\n- ").append(aviso);
      }
      return texto.toString();
   }

   private static String plural(int quantidade, String singular, String plural)
   {
      return quantidade + " " + (quantidade == 1 ? singular : plural);
   }
}
