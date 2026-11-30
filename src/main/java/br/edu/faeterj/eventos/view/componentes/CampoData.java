package br.edu.faeterj.eventos.view.componentes;

import java.text.ParseException;
import java.time.LocalDate;

import javax.swing.JFormattedTextField;
import javax.swing.text.MaskFormatter;

/**
 * Campo de data com máscara dd/mm/aaaa. A validação da data (por exemplo,
 * rejeitar 31/02) é do service; aqui só se ajuda a digitar no formato certo.
 */
public class CampoData extends JFormattedTextField
{
   private static final long serialVersionUID = 1L;

   public CampoData()
   {
      super(criarMascara());
      setColumns(10);
      setFocusLostBehavior(JFormattedTextField.PERSIST);
      setToolTipText("Data no formato dd/mm/aaaa");
   }

   private static MaskFormatter criarMascara()
   {
      try
      {
         MaskFormatter mascara = new MaskFormatter("##/##/####");
         mascara.setPlaceholderCharacter('_');
         return mascara;
      }
      catch (ParseException e)
      {
         throw new IllegalStateException("Máscara de data inválida.", e);
      }
   }

   /** Texto digitado, ou vazio se só houver a máscara. */
   public String getTextoData()
   {
      String texto = getText();
      if (texto == null || texto.replaceAll("[\\s/_]", "").isEmpty())
         return "";
      return texto;
   }

   public void setData(LocalDate data)
   {
      setText(Formatos.data(data));
   }

   public void limpar()
   {
      setValue(null);
      setText("");
   }
}
