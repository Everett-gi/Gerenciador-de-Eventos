package br.edu.faeterj.eventos.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import br.edu.faeterj.eventos.config.ArquivosTemporarios;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Imagem;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.MidiaRepository;

/**
 * Regras de mídias (guia 9.4 e 10). O arquivo é tratado como entrada não
 * confiável: tipo pela extensão, tamanho antes de ler, assinatura (magic bytes),
 * dimensões lidas do cabeçalho antes de decodificar e decodificação com
 * subamostragem. Leitura e remoção conferem a permissão no evento dono da mídia.
 */
public class MidiaService
{
   public static final int DIMENSAO_MAXIMA_IMAGEM = 12000;
   public static final long MAXIMO_PIXELS = 40000000L;
   public static final int TAMANHO_MAXIMO_NOME = 255;

   static final String MIDIA_NAO_ENCONTRADA = "Mídia não encontrada.";
   static final String CONTEUDO_INVALIDO = "O conteúdo do arquivo não corresponde a uma imagem JPEG/PNG ou a um vídeo MP4.";
   static final String IMAGEM_ILEGIVEL = "Não foi possível ler a imagem: o arquivo está corrompido ou incompleto.";

   private static final Logger LOG = Logger.getLogger(MidiaService.class.getName());

   private MidiaRepository midias;
   private EventoRepository eventos;
   private AutorizacaoService autorizacao;
   private GeradorMiniatura geradorMiniatura;
   private ArquivosTemporarios temporarios;

   public MidiaService(MidiaRepository midias, EventoRepository eventos, AutorizacaoService autorizacao,
                       GeradorMiniatura geradorMiniatura, ArquivosTemporarios temporarios)
   {
      this.midias = midias;
      this.eventos = eventos;
      this.autorizacao = autorizacao;
      this.geradorMiniatura = geradorMiniatura;
      this.temporarios = temporarios;
   }

   /**
    * Valida o arquivo e monta a mídia (tipo, MIME, tamanho, SHA-256 e miniatura),
    * sem gravar nada. Também usado pela importação.
    */
   public Midia preparar(String nomeArquivo, byte conteudo[])
   {
      Midia midia = tipoPara(nomeArquivo);
      if (conteudo == null || conteudo.length == 0)
         throw new ValidacaoException("O arquivo está vazio.");
      validarTamanho(midia, conteudo.length);
      if (!midia.formatoValido(conteudo))
         throw new ValidacaoException(CONTEUDO_INVALIDO);

      if (midia.getTipo() == TipoMidia.IMAGEM)
         midia.setMiniatura(geradorMiniatura.gerar(lerImagem(conteudo)));

      midia.setNomeOriginal(nomeDeExibicao(nomeArquivo));
      midia.setTipoMime(midia.mimePara(conteudo));
      midia.setTamanho(conteudo.length);
      midia.setSha256(sha256(conteudo));
      return midia;
   }

   /** Lê o arquivo do disco conferindo o tamanho antes, para não carregar arquivos enormes. */
   public Midia adicionar(Usuario atual, int eventoId, Path arquivo)
   {
      exigirAlteracao(atual, eventoId);
      Path nomeArquivo = arquivo.getFileName();
      String nome = nomeArquivo == null ? "" : nomeArquivo.toString();
      Midia tipo = tipoPara(nome);
      byte conteudo[];
      try
      {
         long tamanho = Files.size(arquivo);
         if (tamanho == 0)
            throw new ValidacaoException("O arquivo está vazio.");
         validarTamanho(tipo, tamanho);
         conteudo = Files.readAllBytes(arquivo);
      }
      catch (IOException e)
      {
         LOG.log(Level.WARNING, "Falha ao ler o arquivo de mídia selecionado", e);
         throw new ValidacaoException("Não foi possível ler o arquivo selecionado.");
      }
      return adicionar(atual, eventoId, nome, conteudo);
   }

   public Midia adicionar(Usuario atual, int eventoId, String nomeArquivo, byte conteudo[])
   {
      exigirAlteracao(atual, eventoId);
      Midia midia = preparar(nomeArquivo, conteudo);
      midia.setEventoId(eventoId);
      return midias.inserir(midia, conteudo);
   }

   public List<Midia> listar(Usuario atual, int eventoId)
   {
      Evento evento = eventos.buscarPorId(eventoId).orElse(null);
      if (!autorizacao.podeVerEvento(atual, evento))
         throw new NaoEncontradoException(EventoService.NAO_ENCONTRADO);
      return midias.listarDoEvento(eventoId);
   }

   public byte[] obterConteudo(Usuario atual, int midiaId)
   {
      obterVisivel(atual, midiaId);
      return midias.buscarConteudo(midiaId).orElseThrow(() -> new NaoEncontradoException(MIDIA_NAO_ENCONTRADA));
   }

   public void remover(Usuario atual, int midiaId)
   {
      Midia midia = midias.buscarPorId(midiaId).orElseThrow(() -> new NaoEncontradoException(MIDIA_NAO_ENCONTRADA));
      Evento evento = eventos.buscarPorId(midia.getEventoId()).orElse(null);
      if (!autorizacao.podeAlterarEvento(atual, evento))
         throw new NaoEncontradoException(MIDIA_NAO_ENCONTRADA);
      midias.excluir(midiaId);
   }

   /**
    * Grava o conteúdo num arquivo temporário com nome gerado pela aplicação
    * (nunca o nome original), para abrir no player do sistema.
    */
   public Path extrairParaArquivoTemporario(Usuario atual, int midiaId)
   {
      Midia midia = obterVisivel(atual, midiaId);
      byte conteudo[] = midias.buscarConteudo(midiaId).orElseThrow(() -> new NaoEncontradoException(MIDIA_NAO_ENCONTRADA));
      String extensao = midia.getTipo() == TipoMidia.VIDEO ? "mp4"
         : (Imagem.MIME_PNG.equals(midia.getTipoMime()) ? "png" : "jpg");
      try
      {
         Path destino = temporarios.criar(extensao);
         Files.write(destino, conteudo, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
         destino.toFile().deleteOnExit();
         return destino;
      }
      catch (IOException e)
      {
         LOG.log(Level.WARNING, "Falha ao gravar o arquivo temporário da mídia", e);
         throw new ValidacaoException("Não foi possível preparar o arquivo para reprodução.");
      }
   }

   private Midia obterVisivel(Usuario atual, int midiaId)
   {
      Midia midia = midias.buscarPorId(midiaId).orElseThrow(() -> new NaoEncontradoException(MIDIA_NAO_ENCONTRADA));
      Evento evento = eventos.buscarPorId(midia.getEventoId()).orElse(null);
      if (!autorizacao.podeVerEvento(atual, evento))
         throw new NaoEncontradoException(MIDIA_NAO_ENCONTRADA);
      return midia;
   }

   private Evento exigirAlteracao(Usuario atual, int eventoId)
   {
      Evento evento = eventos.buscarPorId(eventoId).orElse(null);
      if (!autorizacao.podeAlterarEvento(atual, evento))
         throw new NaoEncontradoException(EventoService.NAO_ENCONTRADO);
      return evento;
   }

   private static Midia tipoPara(String nomeArquivo)
   {
      Midia midia = Midia.paraArquivo(nomeArquivo);
      if (midia == null)
         throw new ValidacaoException("Formato não suportado. Use JPEG, PNG ou MP4.");
      return midia;
   }

   private static void validarTamanho(Midia midia, long tamanho)
   {
      if (tamanho > midia.getTamanhoMaximo())
      {
         long megabytes = midia.getTamanhoMaximo() / (1024 * 1024);
         String tipo = midia instanceof Video ? "vídeos" : "imagens";
         throw new ValidacaoException("Arquivo acima do limite de " + megabytes + " MB para " + tipo + ".");
      }
   }

   /**
    * Decodifica a imagem (o ImageIO valida o arquivo de verdade, não só a
    * assinatura). Confere as dimensões no cabeçalho antes e lê com
    * subamostragem, já que só a miniatura é necessária aqui.
    */
   private static BufferedImage lerImagem(byte conteudo[])
   {
      try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(conteudo)))
      {
         Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
         if (!leitores.hasNext())
            throw new ValidacaoException(IMAGEM_ILEGIVEL);
         ImageReader leitor = leitores.next();
         try
         {
            leitor.setInput(entrada, true, true);
            int largura = leitor.getWidth(0);
            int altura = leitor.getHeight(0);
            if (largura > DIMENSAO_MAXIMA_IMAGEM || altura > DIMENSAO_MAXIMA_IMAGEM
               || (long) largura * altura > MAXIMO_PIXELS)
               throw new ValidacaoException("A imagem tem dimensões acima do permitido (até "
                  + DIMENSAO_MAXIMA_IMAGEM + " pixels por lado e 40 megapixels).");

            ImageReadParam parametros = leitor.getDefaultReadParam();
            int periodo = Math.max(1, Math.max(largura, altura) / (GeradorMiniatura.LADO_MAXIMO * 2));
            parametros.setSourceSubsampling(periodo, periodo, 0, 0);
            BufferedImage imagem = leitor.read(0, parametros);
            if (imagem == null)
               throw new ValidacaoException(IMAGEM_ILEGIVEL);
            return imagem;
         }
         finally
         {
            leitor.dispose();
         }
      }
      catch (IOException | IllegalArgumentException | IllegalStateException | IndexOutOfBoundsException e)
      {
         LOG.log(Level.FINE, "Imagem rejeitada na decodificação", e);
         throw new ValidacaoException(IMAGEM_ILEGIVEL);
      }
   }

   /** Guarda só o nome do arquivo (sem pastas e sem caracteres de controle), apenas para exibição. */
   static String nomeDeExibicao(String nomeArquivo)
   {
      String nome = nomeArquivo == null ? "" : nomeArquivo;
      int barra = Math.max(nome.lastIndexOf('/'), nome.lastIndexOf('\\'));
      nome = nome.substring(barra + 1).replaceAll("\\p{Cntrl}", "").trim();
      if (nome.length() > TAMANHO_MAXIMO_NOME)
         nome = nome.substring(nome.length() - TAMANHO_MAXIMO_NOME);
      return nome.isEmpty() ? "arquivo" : nome;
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
