package br.edu.faeterj.eventos.entity;

/**
 * Imagem JPEG ou PNG, até 10 MB.
 */
public class Imagem extends Midia
{
   public static final long TAMANHO_MAXIMO = 10L * 1024 * 1024;
   public static final String MIME_JPEG = "image/jpeg";
   public static final String MIME_PNG = "image/png";

   private static final byte ASSINATURA_JPEG[] = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
   private static final byte ASSINATURA_PNG[] = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A };
   private static final String EXTENSOES[] = { "jpg", "jpeg", "png" };

   @Override
   public long getTamanhoMaximo()
   {
      return TAMANHO_MAXIMO;
   }

   @Override
   public boolean formatoValido(byte cabecalho[])
   {
      return mimePara(cabecalho) != null;
   }

   @Override
   public String mimePara(byte cabecalho[])
   {
      if (contemAssinatura(cabecalho, 0, ASSINATURA_JPEG))
         return MIME_JPEG;
      if (contemAssinatura(cabecalho, 0, ASSINATURA_PNG))
         return MIME_PNG;
      return null;
   }

   @Override
   public String getDescricaoTipo()
   {
      return "Imagem";
   }

   @Override
   public TipoMidia getTipo()
   {
      return TipoMidia.IMAGEM;
   }

   @Override
   public String[] getExtensoesPermitidas()
   {
      return EXTENSOES.clone();
   }
}
