package br.edu.faeterj.eventos.service.exportacao;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Fluxo de entrada que falha ao passar de um limite de bytes lidos, para um
 * arquivo de importação enorme não esgotar a memória.
 */
public class EntradaLimitada extends FilterInputStream
{
   /** Lançada quando o arquivo passa do limite. */
   public static class LimiteExcedidoException extends IOException
   {
      private static final long serialVersionUID = 1L;

      public LimiteExcedidoException()
      {
         super("Limite de tamanho do arquivo excedido.");
      }
   }

   private long limite;
   private long lidos;

   public EntradaLimitada(InputStream entrada, long limite)
   {
      super(entrada);
      this.limite = limite;
   }

   @Override
   public int read() throws IOException
   {
      int valor = super.read();
      if (valor != -1)
         contar(1);
      return valor;
   }

   @Override
   public int read(byte destino[], int deslocamento, int quantidade) throws IOException
   {
      int lidosAgora = super.read(destino, deslocamento, quantidade);
      if (lidosAgora > 0)
         contar(lidosAgora);
      return lidosAgora;
   }

   @Override
   public long skip(long quantidade) throws IOException
   {
      long pulados = super.skip(quantidade);
      contar(pulados);
      return pulados;
   }

   private void contar(long quantidade) throws IOException
   {
      lidos += quantidade;
      if (lidos > limite)
         throw new LimiteExcedidoException();
   }
}
