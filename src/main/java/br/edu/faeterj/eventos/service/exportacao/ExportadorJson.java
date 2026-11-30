package br.edu.faeterj.eventos.service.exportacao;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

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
 */
public class ExportadorJson implements Exportador
{
   public static final String FORMATO = "gerenciador-eventos";
   public static final int VERSAO = 1;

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
         escritor.name("tamanho").value(midia.getConteudo().length);
         escritor.name("sha256").value(sha256(midia.getConteudo()));
         escritor.name("conteudoBase64").value(Base64.getEncoder().encodeToString(midia.getConteudo()));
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
      Reader leitor = new InputStreamReader(new EntradaLimitada(entrada, TAMANHO_MAXIMO_ARQUIVO), StandardCharsets.UTF_8);
      try
      {
         JsonReader leitorJson = new JsonReader(leitor);
         leitorJson.setStrictness(Strictness.STRICT);
         JsonElement raiz = JsonParser.parseReader(leitorJson);
         if (leitorJson.peek() != JsonToken.END_DOCUMENT)
            throw invalido();
         return lerRaiz(raiz);
      }
      catch (JsonParseException e)
      {
         if (e.getCause() instanceof EntradaLimitada.LimiteExcedidoException)
            throw new ValidacaoException(ARQUIVO_GRANDE);
         throw invalido();
      }
      catch (EntradaLimitada.LimiteExcedidoException e)
      {
         throw new ValidacaoException(ARQUIVO_GRANDE);
      }
      catch (IllegalStateException | IllegalArgumentException | UnsupportedOperationException | ClassCastException e)
      {
         // tipos errados (número no lugar de texto, Base64 inválido, enum desconhecido...)
         throw invalido();
      }
   }

   private static List<EventoExportado> lerRaiz(JsonElement raiz)
   {
      if (!raiz.isJsonObject())
         throw invalido();
      JsonObject objeto = raiz.getAsJsonObject();
      if (!FORMATO.equals(texto(objeto, "formato", true)) || inteiro(objeto, "versao") != VERSAO)
         throw invalido();

      JsonArray lista = lista(objeto, "eventos", true, MAXIMO_EVENTOS);
      List<EventoExportado> eventos = new ArrayList<>();
      for (JsonElement elemento : lista)
         eventos.add(lerEvento(objetoDe(elemento)));
      return eventos;
   }

   private static EventoExportado lerEvento(JsonObject objeto)
   {
      EventoExportado evento = new EventoExportado(texto(objeto, "nome", true), texto(objeto, "data", true),
         texto(objeto, "local", true), texto(objeto, "descricao", false));

      JsonArray midias = lista(objeto, "midias", false, MAXIMO_MIDIAS_POR_EVENTO);
      if (midias != null)
      {
         for (JsonElement elemento : midias)
            evento.getMidias().add(lerMidia(objetoDe(elemento)));
      }

      JsonArray logins = lista(objeto, "compartilhadoCom", false, MAXIMO_COMPARTILHAMENTOS);
      if (logins != null)
      {
         for (JsonElement elemento : logins)
         {
            if (!elemento.isJsonPrimitive() || !elemento.getAsJsonPrimitive().isString())
               throw invalido();
            evento.getLoginsCompartilhados().add(elemento.getAsString());
         }
      }
      return evento;
   }

   private static MidiaExportada lerMidia(JsonObject objeto)
   {
      TipoMidia tipo = TipoMidia.valueOf(texto(objeto, "tipo", true));
      String nome = texto(objeto, "nomeOriginal", true);
      String mime = texto(objeto, "tipoMime", true);
      JsonElement tamanhoJson = objeto.get("tamanho");
      if (tamanhoJson == null || !tamanhoJson.isJsonPrimitive() || !tamanhoJson.getAsJsonPrimitive().isNumber())
         throw invalido();
      long tamanho = tamanhoJson.getAsLong();
      if (tamanho <= 0 || tamanho > Video.TAMANHO_MAXIMO)
         throw invalido();

      byte conteudo[] = Base64.getDecoder().decode(texto(objeto, "conteudoBase64", true));
      if (conteudo.length != tamanho || !sha256(conteudo).equals(texto(objeto, "sha256", true)))
         throw invalido();
      return new MidiaExportada(tipo, nome, mime, conteudo);
   }

   private static String texto(JsonObject objeto, String campo, boolean obrigatorio)
   {
      JsonElement elemento = objeto.get(campo);
      if (elemento == null || elemento.isJsonNull())
      {
         if (obrigatorio)
            throw invalido();
         return null;
      }
      if (!elemento.isJsonPrimitive() || !elemento.getAsJsonPrimitive().isString())
         throw invalido();
      return elemento.getAsString();
   }

   private static int inteiro(JsonObject objeto, String campo)
   {
      JsonElement elemento = objeto.get(campo);
      if (elemento == null || !elemento.isJsonPrimitive())
         throw invalido();
      JsonPrimitive primitivo = elemento.getAsJsonPrimitive();
      if (!primitivo.isNumber())
         throw invalido();
      return primitivo.getAsInt();
   }

   private static JsonArray lista(JsonObject objeto, String campo, boolean obrigatorio, int maximo)
   {
      JsonElement elemento = objeto.get(campo);
      if (elemento == null || elemento.isJsonNull())
      {
         if (obrigatorio)
            throw invalido();
         return null;
      }
      if (!elemento.isJsonArray() || elemento.getAsJsonArray().size() > maximo)
         throw invalido();
      return elemento.getAsJsonArray();
   }

   private static JsonObject objetoDe(JsonElement elemento)
   {
      if (!elemento.isJsonObject())
         throw invalido();
      return elemento.getAsJsonObject();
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
