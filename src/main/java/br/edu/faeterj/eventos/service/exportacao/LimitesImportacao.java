package br.edu.faeterj.eventos.service.exportacao;

import br.edu.faeterj.eventos.exception.ValidacaoException;

/**
 * Totais de uma importação, conferidos à medida que o arquivo é lido: soma dos bytes das mídias,
 * quantidade de mídias e de compartilhamentos no arquivo inteiro, e tamanho de cada texto. Assim um
 * arquivo hostil é recusado antes de acumular objetos demais na memória.
 */
final class LimitesImportacao
{
   private long maximoBytesMidias;
   private long bytesMidias;
   private int midias;
   private int compartilhamentos;

   LimitesImportacao(long maximoBytesMidias)
   {
      this.maximoBytesMidias = maximoBytesMidias;
   }

   /** Conta uma mídia de tamanho já conhecido; chamar antes de alocar o conteúdo. */
   void somarMidia(long tamanho)
   {
      midias++;
      if (midias > Exportador.MAXIMO_MIDIAS)
         throw invalido();
      bytesMidias += tamanho;
      if (bytesMidias > maximoBytesMidias)
         throw new ValidacaoException(Exportador.MIDIAS_DEMAIS);
   }

   void somarCompartilhamento()
   {
      compartilhamentos++;
      if (compartilhamentos > Exportador.MAXIMO_COMPARTILHAMENTOS)
         throw invalido();
   }

   /** Devolve o texto se couber no limite; senão o arquivo é inválido. */
   static String texto(String texto, int maximo)
   {
      if (texto != null && texto.length() > maximo)
         throw invalido();
      return texto;
   }

   static ValidacaoException invalido()
   {
      return new ValidacaoException(Exportador.ARQUIVO_INVALIDO);
   }
}
