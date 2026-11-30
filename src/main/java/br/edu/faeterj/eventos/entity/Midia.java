package br.edu.faeterj.eventos.entity;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Mídia associada a um evento. Classe abstrata (como Animal/Forma das listas):
 * cada tipo concreto define seu limite de tamanho, os formatos aceitos e como
 * reconhecer a assinatura do arquivo (magic bytes). O conteúdo binário não fica
 * aqui: é gravado e lido à parte, para listar mídias sem carregar vídeos inteiros.
 */
public abstract class Midia
{
   private int id;
   private int eventoId;
   private String nomeOriginal;
   private String tipoMime;
   private long tamanho;
   private String sha256;
   private byte miniatura[];
   private LocalDateTime criadoEm;

   /** Limite de tamanho do arquivo, em bytes. */
   public abstract long getTamanhoMaximo();

   /** Confere a assinatura do arquivo (primeiros bytes), independentemente da extensão. */
   public abstract boolean formatoValido(byte cabecalho[]);

   /** Tipo MIME correspondente ao cabeçalho, ou null se o cabeçalho não for reconhecido. */
   public abstract String mimePara(byte cabecalho[]);

   public abstract String getDescricaoTipo();

   public abstract TipoMidia getTipo();

   /** Extensões aceitas, em minúsculas e sem ponto. */
   public abstract String[] getExtensoesPermitidas();

   /** Cria a mídia concreta correspondente ao tipo gravado no banco. */
   public static Midia nova(TipoMidia tipo)
   {
      return switch (tipo)
      {
         case IMAGEM -> new Imagem();
         case VIDEO -> new Video();
      };
   }

   /**
    * Escolhe o tipo de mídia pela extensão do nome do arquivo (sem diferenciar
    * maiúsculas). Devolve null quando a extensão não é suportada.
    */
   public static Midia paraArquivo(String nomeArquivo)
   {
      String extensao = extensaoDe(nomeArquivo);
      if (extensao.isEmpty())
         return null;

      for (TipoMidia tipo : TipoMidia.values())
      {
         Midia candidata = nova(tipo);
         for (String permitida : candidata.getExtensoesPermitidas())
         {
            if (permitida.equals(extensao))
               return candidata;
         }
      }
      return null;
   }

   /** Extensão do arquivo em minúsculas, sem o ponto; vazio se não houver. */
   public static String extensaoDe(String nomeArquivo)
   {
      if (nomeArquivo == null)
         return "";
      int ponto = nomeArquivo.lastIndexOf('.');
      if (ponto == -1 || ponto == nomeArquivo.length() - 1)
         return "";
      return nomeArquivo.substring(ponto + 1).toLowerCase(Locale.ROOT);
   }

   /** Verdadeiro se os bytes a partir de "deslocamento" forem iguais à assinatura. */
   protected static boolean contemAssinatura(byte dados[], int deslocamento, byte assinatura[])
   {
      if (dados == null || dados.length < deslocamento + assinatura.length)
         return false;

      for (int i = 0; i < assinatura.length; i++)
      {
         if (dados[deslocamento + i] != assinatura[i])
            return false;
      }
      return true;
   }

   public int getId()
   {
      return id;
   }

   public void setId(int id)
   {
      this.id = id;
   }

   public int getEventoId()
   {
      return eventoId;
   }

   public void setEventoId(int eventoId)
   {
      this.eventoId = eventoId;
   }

   public String getNomeOriginal()
   {
      return nomeOriginal;
   }

   public void setNomeOriginal(String nomeOriginal)
   {
      this.nomeOriginal = nomeOriginal;
   }

   public String getTipoMime()
   {
      return tipoMime;
   }

   public void setTipoMime(String tipoMime)
   {
      this.tipoMime = tipoMime;
   }

   public long getTamanho()
   {
      return tamanho;
   }

   public void setTamanho(long tamanho)
   {
      this.tamanho = tamanho;
   }

   public String getSha256()
   {
      return sha256;
   }

   public void setSha256(String sha256)
   {
      this.sha256 = sha256;
   }

   public byte[] getMiniatura()
   {
      return miniatura;
   }

   public void setMiniatura(byte miniatura[])
   {
      this.miniatura = miniatura;
   }

   public LocalDateTime getCriadoEm()
   {
      return criadoEm;
   }

   public void setCriadoEm(LocalDateTime criadoEm)
   {
      this.criadoEm = criadoEm;
   }

   @Override
   public String toString()
   {
      return nomeOriginal;
   }
}
