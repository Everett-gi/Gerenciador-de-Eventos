package br.edu.faeterj.eventos.view.componentes;

import java.awt.Color;

import javax.swing.JButton;

import org.kordamp.ikonli.Ikon;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * Fábrica de botões com ícone e nome (setName) para os testes de interface
 * encontrarem cada botão.
 */
public final class Botoes
{
   /** Propriedade que marca o botão de ação principal da tela. */
   private static final String PRIMARIO = "eventos.botaoPrimario";

   private Botoes()
   {
   }

   public static JButton criar(String texto, Ikon icone, String nome)
   {
      JButton botao = new JButton(texto, Icones.criar(icone));
      botao.setName(nome);
      botao.setIconTextGap(6);
      return botao;
   }

   /**
    * Botão de ação principal (cor do tema). Quando é o botão padrão da janela
    * (Enter), as cores vêm de Button.default.* em tema/FlatLightLaf.properties.
    */
   public static JButton primario(String texto, Ikon icone, String nome)
   {
      JButton botao = new JButton(texto, Icones.criar(icone, Icones.TAMANHO_PADRAO, Color.WHITE));
      botao.setName(nome);
      botao.setIconTextGap(6);
      botao.putClientProperty(FlatClientProperties.STYLE,
         "background: #4F46E5; foreground: #FFFFFF; hoverBackground: #4338CA; pressedBackground: #3730A3; borderWidth: 0; font: bold");
      botao.putClientProperty(PRIMARIO, Boolean.TRUE);
      return botao;
   }

   /** true se o botão foi criado por {@link #primario}. */
   public static boolean ehPrimario(JButton botao)
   {
      return Boolean.TRUE.equals(botao.getClientProperty(PRIMARIO));
   }

   /** Botão de ação destrutiva (excluir, revogar). */
   public static JButton perigo(String texto, Ikon icone, String nome)
   {
      JButton botao = new JButton(texto, Icones.criar(icone, Icones.TAMANHO_PADRAO, Tema.COR_PERIGO));
      botao.setName(nome);
      botao.setIconTextGap(6);
      botao.putClientProperty(FlatClientProperties.STYLE, "foreground: #B91C1C");
      return botao;
   }
}
