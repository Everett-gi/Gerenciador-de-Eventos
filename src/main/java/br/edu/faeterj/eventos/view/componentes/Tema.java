package br.edu.faeterj.eventos.view.componentes;

import java.awt.Color;
import java.awt.Font;
import java.util.Locale;

import javax.swing.JComponent;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

/**
 * Identidade visual: FlatLaf claro com a paleta própria definida em
 * src/main/resources/tema/FlatLightLaf.properties (índigo e violeta do logo).
 */
public final class Tema
{
   public static final Color COR_PRIMARIA = new Color(0x4F46E5);
   public static final Color COR_SECUNDARIA = new Color(0x7C3AED);
   public static final Color COR_FUNDO = new Color(0xF7F7FB);
   public static final Color COR_SUPERFICIE = Color.WHITE;
   public static final Color COR_TEXTO = new Color(0x1F2937);
   public static final Color COR_TEXTO_SECUNDARIO = new Color(0x6B7280);
   public static final Color COR_SUCESSO = new Color(0x059669);
   public static final Color COR_PERIGO = new Color(0xDC2626);
   public static final Color COR_DESTAQUE = new Color(0xF59E0B);

   public static final int ESPACO = 12;

   private Tema()
   {
   }

   /** Aplica o tema e o idioma da interface; chamar antes de criar qualquer janela. */
   public static void aplicar()
   {
      Locale.setDefault(Locale.forLanguageTag("pt-BR"));
      JComponent.setDefaultLocale(Locale.getDefault());
      FlatLaf.registerCustomDefaultsSource("tema");
      FlatLightLaf.setup();
      UIManager.put("OptionPane.yesButtonText", "Sim");
      UIManager.put("OptionPane.noButtonText", "Não");
      UIManager.put("OptionPane.cancelButtonText", "Cancelar");
      UIManager.put("OptionPane.okButtonText", "OK");
   }

   /** Fonte padrão com outro tamanho e estilo, para títulos. */
   public static Font fonte(int estilo, float tamanho)
   {
      Font base = UIManager.getFont("Label.font");
      if (base == null)
         base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
      return base.deriveFont(estilo, tamanho);
   }
}
