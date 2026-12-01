package br.edu.faeterj.eventos.view.componentes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.plaf.basic.BasicHTML;

/**
 * Formatação de valores para exibição (datas no padrão brasileiro e tamanhos).
 */
public final class Formatos
{
   private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
   private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
   private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

   private Formatos()
   {
   }

   public static String data(LocalDate data)
   {
      return data == null ? "" : data.format(DATA);
   }

   public static String dataHora(LocalDateTime dataHora)
   {
      return dataHora == null ? "" : dataHora.format(DATA_HORA);
   }

   /** Tamanho legível: "512 bytes", "1,5 KB", "10,0 MB". */
   public static String tamanho(long bytes)
   {
      if (bytes < 1024)
         return bytes + " bytes";
      double kilobytes = bytes / 1024.0;
      if (kilobytes < 1024)
         return String.format(BRASIL, "%.1f KB", kilobytes);
      return String.format(BRASIL, "%.1f MB", kilobytes / 1024.0);
   }

   /**
    * Texto vindo de usuário (nome, local, descrição, nome de arquivo) pronto para rótulo,
    * célula ou dica. O Swing interpreta como HTML todo texto que começa com "&lt;html&gt;"
    * (e carregaria imagens da rede); nesse caso o texto é exibido literalmente.
    */
   public static String seguro(String texto)
   {
      if (texto == null)
         return "";
      if (!BasicHTML.isHTMLString(texto))
         return texto;
      return "<html>" + texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</html>";
   }
}
