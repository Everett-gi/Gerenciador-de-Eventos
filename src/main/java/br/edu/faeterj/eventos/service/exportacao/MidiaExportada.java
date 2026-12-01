package br.edu.faeterj.eventos.service.exportacao;

import br.edu.faeterj.eventos.entity.TipoMidia;

/**
 * Mídia no formato de troca. Na importação já vem com o conteúdo lido do arquivo; na
 * exportação o conteúdo é buscado no banco só quando o exportador vai gravá-lo, para não
 * manter na memória as mídias de todos os eventos ao mesmo tempo.
 */
public class MidiaExportada
{
   /** Busca o conteúdo binário da mídia quando ele é pedido. */
   public interface Conteudo
   {
      byte[] carregar();
   }

   private TipoMidia tipo;
   private String nomeOriginal;
   private String tipoMime;
   private Conteudo conteudo;

   public MidiaExportada(TipoMidia tipo, String nomeOriginal, String tipoMime, byte conteudo[])
   {
      this(tipo, nomeOriginal, tipoMime, () -> conteudo);
   }

   public MidiaExportada(TipoMidia tipo, String nomeOriginal, String tipoMime, Conteudo conteudo)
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

   /** Conteúdo binário; na exportação, cada chamada lê do banco (guarde numa variável). */
   public byte[] getConteudo()
   {
      return conteudo.carregar();
   }
}
