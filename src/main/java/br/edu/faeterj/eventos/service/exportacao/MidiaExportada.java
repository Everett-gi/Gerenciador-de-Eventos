package br.edu.faeterj.eventos.service.exportacao;

import br.edu.faeterj.eventos.entity.TipoMidia;

/**
 * Mídia no formato de troca, com o conteúdo binário completo.
 */
public class MidiaExportada
{
   private TipoMidia tipo;
   private String nomeOriginal;
   private String tipoMime;
   private byte conteudo[];

   public MidiaExportada(TipoMidia tipo, String nomeOriginal, String tipoMime, byte conteudo[])
   {
      this.tipo = tipo;
      this.nomeOriginal = nomeOriginal;
      this.tipoMime = tipoMime;
      this.conteudo = conteudo;
   }

   public TipoMidia getTipo()
   {
      return tipo;
   }

   public String getNomeOriginal()
   {
      return nomeOriginal;
   }

   public String getTipoMime()
   {
      return tipoMime;
   }

   public byte[] getConteudo()
   {
      return conteudo;
   }
}
