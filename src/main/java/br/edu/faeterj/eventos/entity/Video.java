package br.edu.faeterj.eventos.entity;

/**
 * Vídeo MP4 (recomendado H.264/AAC), até 100 MB. A assinatura do contêiner
 * MP4 é a caixa "ftyp" a partir do 5º byte.
 */
public class Video extends Midia
{
   public static final long TAMANHO_MAXIMO = 100L * 1024 * 1024;
   public static final String MIME_MP4 = "video/mp4";

   private static final byte ASSINATURA_FTYP[] = { 0x66, 0x74, 0x79, 0x70 };
   private static final int DESLOCAMENTO_FTYP = 4;
   private static final String EXTENSOES[] = { "mp4" };

   @Override
   public long getTamanhoMaximo()
   {
      return TAMANHO_MAXIMO;
   }

   @Override
   public boolean formatoValido(byte cabecalho[])
   {
      return contemAssinatura(cabecalho, DESLOCAMENTO_FTYP, ASSINATURA_FTYP);
   }

   @Override
   public String mimePara(byte cabecalho[])
   {
      return formatoValido(cabecalho) ? MIME_MP4 : null;
   }

   @Override
   public String getDescricaoTipo()
   {
      return "Vídeo";
   }

   @Override
   public TipoMidia getTipo()
   {
      return TipoMidia.VIDEO;
   }

   @Override
   public String[] getExtensoesPermitidas()
   {
      return EXTENSOES.clone();
   }
}
