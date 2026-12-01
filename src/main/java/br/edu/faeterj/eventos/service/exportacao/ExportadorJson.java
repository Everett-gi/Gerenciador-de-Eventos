package br.edu.faeterj.eventos.service.exportacao;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.google.gson.stream.MalformedJsonException;

import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.ValidacaoException;

/**
 * Exportação em texto (JSON, UTF-8), legível e versionado. As mídias vão em
 * Base64 com tamanho e SHA-256, conferidos na importação.
 *
 * <pre>
 * { "formato": "gerenciador-eventos", "versao": 1, "eventos": [
 *    { "nome": ..., "data": "2026-12-20", "local": ..., "descricao": ...,
 *      "midias": [ { "tipo": "IMAGEM", "nomeOriginal": ..., "tipoMime": ...,
 *                    "tamanho": 123, "sha256": ..., "conteudoBase64": ... } ],
 *      "compartilhadoCom": [ "visu1" ] } ] }
 * </pre>
 *
 * A importação lê o arquivo em fluxo (JsonReader), sem montar a árvore inteira na
 * memória: cada mídia é decodificada assim que lida. O cabeçalho (formato e
 * versão) precisa vir antes dos eventos; campos desconhecidos são ignorados.
 */
public class ExportadorJson implements Exportador
{
   public static final String FORMATO = "gerenciador-eventos";
   public static final int VERSAO = 1;

   private long maximoBytesMidias;

   public ExportadorJson()
   {
      this(MAXIMO_BYTES_MIDIAS);
   }

   /** Teto da soma das mídias ajustável (usado nos testes). */
   ExportadorJson(long maximoBytesMidias)
   {
      this.maximoBytesMidias = maximoBytesMidias;
   }

   @Override
   public String getExtensao()
   {
      return "json";
   }

   @Override
   public String getDescricao()
   {
      return "Texto JSON (*.json)";
   }

   @Override
   public void exportar(List<EventoExportado> eventos, OutputStream saida) throws IOException
   {
      JsonWriter escritor = new JsonWriter(new OutputStreamWriter(saida, StandardCharsets.UTF_8));
      escritor.setIndent("  ");
      escritor.setHtmlSafe(false);
      escritor.beginObject();
      escritor.name("formato").value(FORMATO);
      escritor.name("versao").value(VERSAO);
      escritor.name("eventos").beginArray();
      for (EventoExportado evento : eventos)
         escreverEvento(escritor, evento);
      escritor.endArray();
      escritor.endObject();
      escritor.flush();
   }

   private static void escreverEvento(JsonWriter escritor, EventoExportado evento) throws IOException
   {
      escritor.beginObject();
      escritor.name("nome").value(evento.getNome());
      escritor.name("data").value(evento.getData());
      escritor.name("local").value(evento.getLocal());
      if (evento.getDescricao() != null)
         escritor.name("descricao").value(evento.getDescricao());
      escritor.name("midias").beginArray();
      for (MidiaExportada midia : evento.getMidias())
      {
         escritor.beginObject();
         escritor.name("tipo").value(midia.getTipo().name());
         escritor.name("nomeOriginal").value(midia.getNomeOriginal());
         escritor.name("tipoMime").value(midia.getTipoMime());
         byte conteudo[] = midia.getConteudo();
         escritor.name("tamanho").value(conteudo.length);
         escritor.name("sha256").value(sha256(conteudo));
         escritor.name("conteudoBase64").value(Base64.getEncoder().encodeToString(conteudo));
         escritor.endObject();
      }
      escritor.endArray();
      escritor.name("compartilhadoCom").beginArray();
      for (String login : evento.getLoginsCompartilhados())
         escritor.value(login);
      escritor.endArray();
      escritor.endObject();
   }

   @Override
   public List<EventoExportado> importar(InputStream entrada) throws IOException
   {
      JsonReader leitor = new JsonReader(new InputStreamReader(new EntradaLimitada(entrada, TAMANHO_MAXIMO_ARQUIVO),
         StandardCharsets.UTF_8));
      leitor.setStrictness(Strictness.STRICT);
      try
      {
         List<EventoExportado> eventos = lerRaiz(leitor);
         if (leitor.peek() != JsonToken.END_DOCUMENT)
            throw invalido();
         return eventos;
      }
      catch (EntradaLimitada.LimiteExcedidoException e)
      {
         throw new ValidacaoException(ARQUIVO_GRANDE);
      }
      catch (MalformedJsonException | EOFException e)
      {
         throw invalido();
      }
      catch (IllegalStateException | IllegalArgumentException e)
      {
         // tipo de token inesperado, número inválido, Base64 inválido, tipo de mídia desconhecido
         throw invalido();
      }
   }

   private List<EventoExportado> lerRaiz(JsonReader leitor) throws IOException
   {
      String formato = null;
      Integer versao = null;
      List<EventoExportado> eventos = null;
      LimitesImportacao limites = new LimitesImportacao(maximoBytesMidias);

      leitor.beginObject();
      while (leitor.hasNext())
      {
         String campo = leitor.nextName();
         switch (campo)
         {
            case "formato" -> formato = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "versao" -> versao = leitor.nextInt();
            case "eventos" ->
            {
               // o cabeçalho é conferido antes de qualquer evento ser lido
               if (!FORMATO.equals(formato) || versao == null || versao != VERSAO || eventos != null)
                  throw invalido();
               eventos = lerEventos(leitor, limites);
            }
            default -> leitor.skipValue();
         }
      }
      leitor.endObject();
      if (eventos == null)
         throw invalido();
      return eventos;
   }

   private List<EventoExportado> lerEventos(JsonReader leitor, LimitesImportacao limites) throws IOException
   {
      List<EventoExportado> eventos = new ArrayList<>();
      leitor.beginArray();
      while (leitor.hasNext())
      {
         if (eventos.size() == MAXIMO_EVENTOS)
            throw invalido();
         eventos.add(lerEvento(leitor, limites));
      }
      leitor.endArray();
      return eventos;
   }

   private EventoExportado lerEvento(JsonReader leitor, LimitesImportacao limites) throws IOException
   {
      String nome = null;
      String data = null;
      String local = null;
      String descricao = null;
      List<MidiaExportada> midias = new ArrayList<>();
      List<String> logins = new ArrayList<>();

      leitor.beginObject();
      while (leitor.hasNext())
      {
         String campo = leitor.nextName();
         switch (campo)
         {
            case "nome" -> nome = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "data" -> data = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "local" -> local = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "descricao" -> descricao = LimitesImportacao.texto(textoOpcional(leitor), MAXIMO_DESCRICAO);
            case "midias" ->
            {
               leitor.beginArray();
               while (leitor.hasNext())
               {
                  if (midias.size() == MAXIMO_MIDIAS_POR_EVENTO)
                     throw invalido();
                  midias.add(lerMidia(leitor, limites));
               }
               leitor.endArray();
            }
            case "compartilhadoCom" ->
            {
               leitor.beginArray();
               while (leitor.hasNext())
               {
                  limites.somarCompartilhamento();
                  logins.add(LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO));
               }
               leitor.endArray();
            }
            default -> leitor.skipValue();
         }
      }
      leitor.endObject();

      if (nome == null || data == null || local == null)
         throw invalido();
      EventoExportado evento = new EventoExportado(nome, data, local, descricao);
      evento.getMidias().addAll(midias);
      evento.getLoginsCompartilhados().addAll(logins);
      return evento;
   }

   private MidiaExportada lerMidia(JsonReader leitor, LimitesImportacao limites) throws IOException
   {
      TipoMidia tipo = null;
      String nome = null;
      String mime = null;
      long tamanho = -1;
      String sha = null;
      byte conteudo[] = null;

      leitor.beginObject();
      while (leitor.hasNext())
      {
         String campo = leitor.nextName();
         switch (campo)
         {
            case "tipo" -> tipo = TipoMidia.valueOf(LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO));
            case "nomeOriginal" -> nome = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "tipoMime" -> mime = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "tamanho" -> tamanho = leitor.nextLong();
            case "sha256" -> sha = LimitesImportacao.texto(texto(leitor), MAXIMO_TEXTO);
            case "conteudoBase64" -> conteudo = decodificar(texto(leitor), limites);
            default -> leitor.skipValue();
         }
      }
      leitor.endObject();

      if (tipo == null || nome == null || mime == null || sha == null || conteudo == null
         || tamanho <= 0 || conteudo.length != tamanho
         || !MessageDigest.isEqual(sha256(conteudo).getBytes(StandardCharsets.US_ASCII), sha.getBytes(StandardCharsets.US_ASCII)))
         throw invalido();
      return new MidiaExportada(tipo, nome, mime, conteudo);
   }

   /** Confere os limites pelo tamanho do texto Base64 antes de decodificar. */
   private byte[] decodificar(String base64, LimitesImportacao limites)
   {
      long estimado = (long) base64.length() / 4 * 3;
      if (estimado > Video.TAMANHO_MAXIMO + 3)
         throw invalido();
      byte conteudo[] = Base64.getDecoder().decode(base64);
      limites.somarMidia(conteudo.length);
      return conteudo;
   }

   private static String texto(JsonReader leitor) throws IOException
   {
      if (leitor.peek() != JsonToken.STRING)
         throw invalido();
      return leitor.nextString();
   }

   private static String textoOpcional(JsonReader leitor) throws IOException
   {
      if (leitor.peek() == JsonToken.NULL)
      {
         leitor.nextNull();
         return null;
      }
      return texto(leitor);
   }

   private static ValidacaoException invalido()
   {
      return new ValidacaoException(ARQUIVO_INVALIDO);
   }

   static String sha256(byte conteudo[])
   {
      try
      {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
      }
      catch (NoSuchAlgorithmException e)
      {
         throw new IllegalStateException("SHA-256 indisponível na JVM.", e);
      }
   }
}
