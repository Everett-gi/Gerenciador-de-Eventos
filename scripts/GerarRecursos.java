import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Gera logo, icones, splash, icone .ico e imagens de demonstracao do projeto.
 * Executar da raiz do repositorio: java scripts/GerarRecursos.java
 * Todo o desenho e procedural (java.awt), sem material de terceiros.
 */
public class GerarRecursos
{
   private static final String INDIGO = "#4F46E5";
   private static final String VIOLETA = "#7C3AED";
   private static final String AMBAR = "#F59E0B";

   private static final Path PASTA_IMAGENS = Paths.get("src/main/resources/imagens");
   private static final Path PASTA_DEMO = Paths.get("src/main/resources/demo");
   private static final Path PASTA_INSTALADOR = Paths.get("src/main/instalador");

   private static final int LARGURA_DEMO = 1280;
   private static final int ALTURA_DEMO = 800;

   public static void main(String args[]) throws IOException
   {
      Files.createDirectories(PASTA_IMAGENS);
      Files.createDirectories(PASTA_DEMO);
      Files.createDirectories(PASTA_INSTALADOR);

      gravarPng(renderizarLogo(512, false), PASTA_IMAGENS.resolve("logo.png"));

      int tamanhos[] = {16, 24, 32, 48, 64, 128, 256};
      byte pngs[][] = new byte[tamanhos.length][];
      for (int i = 0; i < tamanhos.length; i++)
      {
         BufferedImage icone = renderizarLogo(tamanhos[i], tamanhos[i] <= 24);
         gravarPng(icone, PASTA_IMAGENS.resolve("icone-" + tamanhos[i] + ".png"));
         pngs[i] = bytesPng(icone);
      }
      Files.write(PASTA_INSTALADOR.resolve("icone.ico"), montarIco(tamanhos, pngs));
      gravarPng(renderizarLogo(256, false), PASTA_INSTALADOR.resolve("icone.png"));

      gravarPng(desenharSplash(), PASTA_IMAGENS.resolve("splash.png"));

      gravarJpeg(desenharFormatura1(), PASTA_DEMO.resolve("formatura-1.jpg"), 0.85f);
      gravarPng(desenharFormatura2(), PASTA_DEMO.resolve("formatura-2.png"));
      gravarJpeg(desenharParaty1(), PASTA_DEMO.resolve("paraty-1.jpg"), 0.85f);
      gravarJpeg(desenharParaty2(), PASTA_DEMO.resolve("paraty-2.jpg"), 0.85f);
      gravarPng(desenharAniversario(), PASTA_DEMO.resolve("aniversario-1.png"));

      System.out.println("Recursos gerados com sucesso.");
   }

   // ------------------------------------------------------------------
   // Utilitarios
   // ------------------------------------------------------------------

   private static Color cor(String hex)
   {
      return Color.decode(hex);
   }

   private static Color cor(String hex, int alfa)
   {
      Color c = Color.decode(hex);
      return new Color(c.getRed(), c.getGreen(), c.getBlue(), alfa);
   }

   private static BufferedImage criar(int largura, int altura, boolean opaca)
   {
      return new BufferedImage(largura, altura, opaca ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
   }

   private static Graphics2D preparar(BufferedImage imagem)
   {
      Graphics2D g = imagem.createGraphics();
      configurar(g);
      return g;
   }

   private static void configurar(Graphics2D g)
   {
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
   }

   private static byte[] bytesPng(BufferedImage imagem) throws IOException
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      ImageIO.write(imagem, "png", saida);
      return saida.toByteArray();
   }

   private static void gravarPng(BufferedImage imagem, Path destino) throws IOException
   {
      Files.write(destino, bytesPng(imagem));
   }

   private static void gravarJpeg(BufferedImage imagem, Path destino, float qualidade) throws IOException
   {
      ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
      ImageWriteParam parametros = escritor.getDefaultWriteParam();
      parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
      parametros.setCompressionQuality(qualidade);
      try (ImageOutputStream saida = ImageIO.createImageOutputStream(Files.newOutputStream(destino)))
      {
         escritor.setOutput(saida);
         escritor.write(null, new IIOImage(imagem, null, null), parametros);
      }
      finally
      {
         escritor.dispose();
      }
   }

   private static byte[] montarIco(int tamanhos[], byte pngs[][])
   {
      int quantidade = tamanhos.length;
      int deslocamento = 6 + 16 * quantidade;
      int total = deslocamento;
      for (int i = 0; i < quantidade; i++)
      {
         total += pngs[i].length;
      }
      ByteBuffer b = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
      b.putShort((short) 0);
      b.putShort((short) 1);
      b.putShort((short) quantidade);
      int posicao = deslocamento;
      for (int i = 0; i < quantidade; i++)
      {
         int lado = tamanhos[i] >= 256 ? 0 : tamanhos[i];
         b.put((byte) lado);
         b.put((byte) lado);
         b.put((byte) 0);
         b.put((byte) 0);
         b.putShort((short) 1);
         b.putShort((short) 32);
         b.putInt(pngs[i].length);
         b.putInt(posicao);
         posicao += pngs[i].length;
      }
      for (int i = 0; i < quantidade; i++)
      {
         b.put(pngs[i]);
      }
      return b.array();
   }

   /** Sombra suave feita com camadas de contorno translucido. */
   private static void sombra(Graphics2D g, Shape forma, double dx, double dy, int camadas, double espessura, int alfa)
   {
      Graphics2D s = (Graphics2D) g.create();
      s.translate(dx, dy);
      for (int i = camadas; i >= 1; i--)
      {
         s.setColor(new Color(0, 0, 0, Math.max(1, alfa / camadas)));
         s.setStroke(new BasicStroke((float) (espessura * i / camadas) * 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
         s.draw(forma);
         s.fill(forma);
      }
      s.dispose();
   }

   private static void rotulo(Graphics2D g, String texto)
   {
      Font fonte = new Font("SansSerif", Font.PLAIN, 20);
      g.setFont(fonte);
      FontMetrics fm = g.getFontMetrics();
      int largura = fm.stringWidth(texto) + 28;
      int altura = fm.getHeight() + 10;
      int x = 28;
      int y = ALTURA_DEMO - 28 - altura;
      g.setColor(new Color(0, 0, 0, 105));
      g.fill(new RoundRectangle2D.Double(x, y, largura, altura, altura, altura));
      g.setColor(new Color(255, 255, 255, 235));
      g.drawString(texto, x + 14, y + 5 + fm.getAscent());
   }

   private static void estrela4(Graphics2D g, double cx, double cy, double r, Color preenchimento, Color contorno, float espessura)
   {
      double k = r * 0.14;
      Path2D p = new Path2D.Double();
      p.moveTo(cx, cy - r);
      p.quadTo(cx + k, cy - k, cx + r, cy);
      p.quadTo(cx + k, cy + k, cx, cy + r);
      p.quadTo(cx - k, cy + k, cx - r, cy);
      p.quadTo(cx - k, cy - k, cx, cy - r);
      p.closePath();
      g.setColor(preenchimento);
      g.fill(p);
      if (contorno != null)
      {
         g.setStroke(new BasicStroke(espessura, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
         g.setColor(contorno);
         g.draw(p);
      }
   }

   // ------------------------------------------------------------------
   // Logo e icones
   // ------------------------------------------------------------------

   private static BufferedImage renderizarLogo(int lado, boolean simples)
   {
      BufferedImage imagem = criar(lado, lado, false);
      Graphics2D g = preparar(imagem);
      desenharLogo(g, 0, 0, lado, simples);
      g.dispose();
      return imagem;
   }

   /** Desenha o logo num quadrado de lado "lado" a partir de (x, y). Coordenadas internas: 0..100. */
   private static void desenharLogo(Graphics2D base, double x, double y, double lado, boolean simples)
   {
      Graphics2D g = (Graphics2D) base.create();
      g.translate(x, y);
      g.scale(lado / 100.0, lado / 100.0);

      RoundRectangle2D fundo = new RoundRectangle2D.Double(0, 0, 100, 100, 44, 44);
      g.setPaint(new GradientPaint(0, 0, cor(INDIGO), 100, 100, cor(VIOLETA)));
      g.fill(fundo);
      g.setClip(fundo);
      g.setPaint(new RadialGradientPaint(new Point2D.Double(22, 8), 80f, new float[] {0f, 1f},
            new Color[] {new Color(255, 255, 255, 60), new Color(255, 255, 255, 0)}));
      g.fill(new Rectangle2D.Double(0, 0, 100, 100));
      g.setClip(null);

      double cx0 = simples ? 12 : 20;
      double cy0 = simples ? 24 : 27;
      double larg = simples ? 76 : 60;
      double alt = simples ? 64 : 53;
      double raio = simples ? 12 : 9;
      double faixa = simples ? 22 : 17;

      RoundRectangle2D corpo = new RoundRectangle2D.Double(cx0, cy0, larg, alt, raio * 2, raio * 2);
      if (!simples)
      {
         sombra(g, corpo, 0, 2.2, 6, 3.2, 70);
      }
      g.setColor(Color.WHITE);
      g.fill(corpo);

      Graphics2D gb = (Graphics2D) g.create();
      gb.clip(corpo);
      gb.setPaint(new GradientPaint(0, (float) cy0, cor("#C7D2FE"), 0, (float) (cy0 + faixa), cor("#DDD6FE")));
      gb.fill(new Rectangle2D.Double(cx0, cy0, larg, faixa));
      gb.dispose();

      // argolas
      double argolaLarg = simples ? 10 : 7;
      double argolaAlt = simples ? 20 : 17;
      double argolaTopo = simples ? 13 : 17.5;
      double argolas[] = {cx0 + larg * 0.28, cx0 + larg * 0.72};
      for (int i = 0; i < argolas.length; i++)
      {
         RoundRectangle2D argola = new RoundRectangle2D.Double(argolas[i] - argolaLarg / 2, argolaTopo, argolaLarg, argolaAlt,
               argolaLarg, argolaLarg);
         g.setColor(Color.WHITE);
         g.fill(argola);
         g.setColor(cor("#312E81"));
         g.setStroke(new BasicStroke(simples ? 2.6f : 1.7f));
         g.draw(argola);
      }

      // grade de pontos
      if (!simples)
      {
         double colunas[] = {30, 43.34, 56.67, 70};
         double linhas[] = {53, 62.5, 72};
         for (int r = 0; r < linhas.length; r++)
         {
            for (int c = 0; c < colunas.length; c++)
            {
               boolean destaque = (r == 1 && c == 2);
               g.setColor(destaque ? cor(VIOLETA) : cor("#818CF8"));
               double raioPonto = destaque ? 4.6 : 3.2;
               g.fill(new Ellipse2D.Double(colunas[c] - raioPonto, linhas[r] - raioPonto, raioPonto * 2, raioPonto * 2));
            }
         }
      }
      else
      {
         // traco unico para dar leitura de "dia marcado" em 16 e 24 px
         g.setColor(cor(VIOLETA));
         g.fill(new RoundRectangle2D.Double(cx0 + 16, cy0 + faixa + 11, larg - 32, 8, 8, 8));
      }

      // brilho ambar no canto superior direito do calendario
      double ex = cx0 + larg - 1;
      double ey = cy0 + 1;
      if (simples)
      {
         estrela4(g, ex, ey, 17, cor(AMBAR), Color.WHITE, 2.6f);
      }
      else
      {
         estrela4(g, ex, ey, 14.5, cor(AMBAR), Color.WHITE, 1.8f);
         estrela4(g, ex + 7.5, ey + 14, 4.6, cor("#FCD34D"), Color.WHITE, 0.9f);
      }
      g.dispose();
   }

   // ------------------------------------------------------------------
   // Splash
   // ------------------------------------------------------------------

   private static BufferedImage desenharSplash()
   {
      int largura = 600;
      int altura = 340;
      BufferedImage imagem = criar(largura, altura, true);
      Graphics2D g = preparar(imagem);

      g.setPaint(new GradientPaint(0, 0, cor(INDIGO), largura, altura, cor(VIOLETA)));
      g.fillRect(0, 0, largura, altura);

      // formas decorativas translucidas
      g.setColor(new Color(255, 255, 255, 18));
      g.fill(new Ellipse2D.Double(380, -120, 340, 340));
      g.setColor(new Color(255, 255, 255, 14));
      g.fill(new Ellipse2D.Double(-110, 170, 300, 300));
      g.setColor(new Color(245, 158, 11, 30));
      g.fill(new Ellipse2D.Double(500, 190, 150, 150));

      double logo = 140;
      double lx = 44;
      double ly = (280 - logo) / 2;
      RoundRectangle2D quadro = new RoundRectangle2D.Double(lx, ly, logo, logo, logo * 0.44, logo * 0.44);
      sombra(g, quadro, 0, 6, 8, 10, 90);
      desenharLogo(g, lx, ly, logo, false);
      g.setColor(new Color(255, 255, 255, 80));
      g.setStroke(new BasicStroke(1.4f));
      g.draw(quadro);

      double tx = lx + logo + 32;
      double larguraTexto = largura - tx - 24;

      Font titulo = new Font("SansSerif", Font.BOLD, 34);
      g.setFont(titulo);
      g.setColor(Color.WHITE);
      List<String> linhasTitulo = List.of("Gerenciador", "de Eventos");
      FontMetrics fm = g.getFontMetrics();
      Font subtitulo = new Font("SansSerif", Font.PLAIN, 15);
      FontMetrics fmSub = g.getFontMetrics(subtitulo);
      List<String> linhasSub = quebrar(g, subtitulo, "Organize, consulte e compartilhe seus eventos", larguraTexto);

      double alturaBloco = linhasTitulo.size() * fm.getHeight() + 10 + linhasSub.size() * (fmSub.getHeight() + 2);
      double topoBloco = (280 - alturaBloco) / 2;
      g.setFont(titulo);
      g.setColor(Color.WHITE);
      double yAtual = topoBloco + fm.getAscent();
      for (String linha : linhasTitulo)
      {
         g.drawString(linha, (float) tx, (float) yAtual);
         yAtual += fm.getHeight();
      }
      yAtual = topoBloco + linhasTitulo.size() * fm.getHeight() + 10 + fmSub.getAscent();
      g.setFont(subtitulo);
      g.setColor(new Color(255, 255, 255, 217));
      for (String linha : linhasSub)
      {
         g.drawString(linha, (float) tx, (float) yAtual);
         yAtual += fmSub.getHeight() + 2;
      }

      g.dispose();
      return imagem;
   }

   private static List<String> quebrar(Graphics2D g, String texto, double maximo)
   {
      return quebrar(g, g.getFont(), texto, maximo);
   }

   private static List<String> quebrar(Graphics2D g, Font fonte, String texto, double maximo)
   {
      FontMetrics fm = g.getFontMetrics(fonte);
      List<String> linhas = new ArrayList<>();
      String atual = "";
      for (String palavra : texto.split(" "))
      {
         String tentativa = atual.isEmpty() ? palavra : atual + " " + palavra;
         if (fm.stringWidth(tentativa) <= maximo || atual.isEmpty())
         {
            atual = tentativa;
         }
         else
         {
            linhas.add(atual);
            atual = palavra;
         }
      }
      if (!atual.isEmpty())
      {
         linhas.add(atual);
      }
      return linhas;
   }

   // ------------------------------------------------------------------
   // Demonstracao 1: formatura (palco)
   // ------------------------------------------------------------------

   private static void capelo(Graphics2D base, double cx, double cy, double t, double angulo)
   {
      Graphics2D g = (Graphics2D) base.create();
      g.translate(cx, cy);
      g.rotate(Math.toRadians(angulo));
      g.scale(t, t);

      Path2D copa = new Path2D.Double();
      copa.moveTo(-0.5, 0.05);
      copa.lineTo(-0.5, 0.36);
      copa.quadTo(0, 0.66, 0.5, 0.36);
      copa.lineTo(0.5, 0.05);
      copa.closePath();
      g.setPaint(new GradientPaint(0f, 0f, cor("#1E293B"), 0f, 0.6f, cor("#0B1120")));
      g.fill(copa);

      Path2D tabuleiro = new Path2D.Double();
      tabuleiro.moveTo(-1.15, 0);
      tabuleiro.lineTo(0, -0.5);
      tabuleiro.lineTo(1.15, 0);
      tabuleiro.lineTo(0, 0.5);
      tabuleiro.closePath();
      g.setPaint(new GradientPaint(-1f, -0.4f, cor("#334155"), 1f, 0.4f, cor("#0B1120")));
      g.fill(tabuleiro);
      g.setStroke(new BasicStroke(0.035f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g.setColor(cor("#64748B", 200));
      g.draw(new Line2D.Double(-1.15, 0, 0, -0.5));
      g.draw(new Line2D.Double(0, -0.5, 1.15, 0));
      g.setColor(cor("#020617", 220));
      g.draw(new Line2D.Double(-1.15, 0, 0, 0.5));
      g.draw(new Line2D.Double(0, 0.5, 1.15, 0));

      // fio e pingente dourados
      g.setColor(cor("#FBBF24"));
      g.setStroke(new BasicStroke(0.04f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      Path2D fio = new Path2D.Double();
      fio.moveTo(0, 0);
      fio.quadTo(0.6, -0.12, 0.9, 0.08);
      fio.lineTo(0.92, 0.5);
      g.draw(fio);
      g.fill(new RoundRectangle2D.Double(0.86, 0.48, 0.12, 0.24, 0.05, 0.05));
      g.fill(new Ellipse2D.Double(-0.07, -0.07, 0.14, 0.14));
      g.dispose();
   }

   private static BufferedImage desenharFormatura1()
   {
      BufferedImage imagem = criar(LARGURA_DEMO, ALTURA_DEMO, true);
      Graphics2D g = preparar(imagem);
      Random sorteio = new Random(11);

      g.setPaint(new GradientPaint(0, 0, cor("#050A22"), 0, ALTURA_DEMO, cor("#1F2F7D")));
      g.fillRect(0, 0, LARGURA_DEMO, ALTURA_DEMO);

      // brilho de fundo
      g.setPaint(new RadialGradientPaint(new Point2D.Double(640, 330), 620f, new float[] {0f, 1f},
            new Color[] {cor("#3B4FC4", 120), cor("#3B4FC4", 0)}));
      g.fillRect(0, 0, LARGURA_DEMO, ALTURA_DEMO);

      // holofotes
      double focos[] = {250, 640, 1030};
      for (int i = 0; i < focos.length; i++)
      {
         Path2D cone = new Path2D.Double();
         cone.moveTo(focos[i] - 16, 0);
         cone.lineTo(focos[i] + 16, 0);
         cone.lineTo(focos[i] + 230, 650);
         cone.lineTo(focos[i] - 230, 650);
         cone.closePath();
         g.setPaint(new GradientPaint(0f, 0f, cor("#FFD966", 120), 0f, 650f, cor("#FFD966", 0)));
         g.fill(cone);
      }

      // piso do palco
      g.setPaint(new GradientPaint(0, 600, cor("#5B3D17"), 0, ALTURA_DEMO, cor("#1C1409")));
      g.fill(new Rectangle2D.Double(0, 600, LARGURA_DEMO, 200));
      g.setColor(cor("#F5C451"));
      g.fill(new Rectangle2D.Double(0, 598, LARGURA_DEMO, 5));
      g.setColor(cor("#FFFFFF", 22));
      for (int i = 0; i < 9; i++)
      {
         g.draw(new Line2D.Double(640 + (i - 4) * 40, 603, 640 + (i - 4) * 230, ALTURA_DEMO));
      }
      // poca de luz no piso
      g.setPaint(new RadialGradientPaint(new Point2D.Double(640, 650), 380f, new float[] {0f, 1f},
            new Color[] {cor("#FFD966", 90), cor("#FFD966", 0)}));
      g.fill(new Ellipse2D.Double(260, 610, 760, 90));

      // cortinas
      double cortinas[] = {0, 1120};
      for (int i = 0; i < cortinas.length; i++)
      {
         double cx = cortinas[i];
         g.setPaint(new GradientPaint((float) cx, 0f, cor("#0B1450"), (float) (cx + 160), 0f, cor("#233591")));
         g.fill(new Rectangle2D.Double(cx, 0, 160, 600));
         for (int k = 0; k < 8; k++)
         {
            g.setColor(new Color(0, 0, 0, k % 2 == 0 ? 55 : 0));
            g.fill(new Rectangle2D.Double(cx + k * 20, 0, 20, 600));
            g.setColor(new Color(255, 255, 255, k % 2 == 0 ? 0 : 14));
            g.fill(new Rectangle2D.Double(cx + k * 20, 0, 20, 600));
         }
         g.setColor(cor("#F5C451"));
         g.fill(new Rectangle2D.Double(cx, 580, 160, 20));
      }
      g.setPaint(new GradientPaint(0, 0, cor("#F5C451"), 0, 40, cor("#B8862B")));
      g.fill(new Rectangle2D.Double(0, 0, LARGURA_DEMO, 34));
      g.setColor(cor("#050A22", 70));
      g.fill(new Rectangle2D.Double(0, 34, LARGURA_DEMO, 8));

      // faixa de titulo
      Font fonteTitulo = new Font("Serif", Font.BOLD, 60);
      g.setFont(fonteTitulo);
      FontMetrics fm = g.getFontMetrics();
      String titulo = "TURMA 2026";
      double tx = (LARGURA_DEMO - fm.stringWidth(titulo)) / 2.0;
      g.setColor(cor("#000000", 90));
      g.drawString(titulo, (float) tx + 3, 143f);
      g.setPaint(new GradientPaint(0, 95, cor("#FFE08A"), 0, 150, cor("#D99A1E")));
      g.drawString(titulo, (float) tx, 140f);
      g.setColor(cor("#F5C451", 160));
      g.setStroke(new BasicStroke(2f));
      g.draw(new Line2D.Double(tx, 162, tx + fm.stringWidth(titulo), 162));

      // capelos no ar
      int quantidade = 15;
      for (int i = 0; i < quantidade; i++)
      {
         double px = 200 + (i + sorteio.nextDouble() * 0.7) * (880.0 / quantidade);
         double py = 215 + sorteio.nextDouble() * 280;
         double tamanho = 44 + sorteio.nextDouble() * 44;
         double angulo = -55 + sorteio.nextDouble() * 110;
         Graphics2D sg = (Graphics2D) g.create();
         sg.setColor(new Color(0, 0, 0, 40));
         sg.fill(new Ellipse2D.Double(px - tamanho * 1.1, py + tamanho * 0.9 + 40, tamanho * 2.2, tamanho * 0.2));
         sg.dispose();
         capelo(g, px, py, tamanho, angulo);
      }

      // confete e brilhos dourados
      String paleta[] = {"#FFD966", "#F5C451", "#FFFFFF", "#9DB4FF", "#E8A92B"};
      for (int i = 0; i < 160; i++)
      {
         double px = sorteio.nextDouble() * LARGURA_DEMO;
         double py = sorteio.nextDouble() * 640;
         double tam = 3 + sorteio.nextDouble() * 7;
         Graphics2D cg = (Graphics2D) g.create();
         cg.translate(px, py);
         cg.rotate(sorteio.nextDouble() * Math.PI);
         cg.setColor(cor(paleta[sorteio.nextInt(paleta.length)], 120 + sorteio.nextInt(120)));
         if (i % 3 == 0)
         {
            cg.fill(new Ellipse2D.Double(-tam / 2, -tam / 2, tam, tam));
         }
         else
         {
            cg.fill(new Rectangle2D.Double(-tam, -tam / 3, tam * 2, tam / 1.5));
         }
         cg.dispose();
      }
      for (int i = 0; i < 12; i++)
      {
         estrela4(g, 160 + sorteio.nextDouble() * 960, 190 + sorteio.nextDouble() * 360, 7 + sorteio.nextDouble() * 9,
               cor("#FFF3C4", 220), null, 1f);
      }

      // plateia em silhueta
      for (int fila = 0; fila < 2; fila++)
      {
         double base = fila == 0 ? 748 : 790;
         double raio = fila == 0 ? 30 : 38;
         Color tom = fila == 0 ? cor("#0A1030") : cor("#050818");
         int passo = fila == 0 ? 78 : 104;
         for (int px = fila == 0 ? 30 : 70; px < LARGURA_DEMO + 40; px += passo)
         {
            double desloc = (sorteio.nextDouble() - 0.5) * 14;
            g.setColor(tom);
            g.fill(new Ellipse2D.Double(px - raio * 1.7, base + raio * 0.8 + desloc, raio * 3.4, raio * 3.0));
            g.fill(new Ellipse2D.Double(px - raio, base - raio + desloc, raio * 2, raio * 2));
            g.setColor(cor("#9DB4FF", fila == 0 ? 40 : 26));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new java.awt.geom.Arc2D.Double(px - raio, base - raio + desloc, raio * 2, raio * 2, 20, 120,
                  java.awt.geom.Arc2D.OPEN));
         }
      }

      rotulo(g, "Formatura – palco");
      g.dispose();
      return imagem;
   }

   // ------------------------------------------------------------------
   // Demonstracao 2: diploma
   // ------------------------------------------------------------------

   private static BufferedImage desenharFormatura2()
   {
      BufferedImage imagem = criar(LARGURA_DEMO, ALTURA_DEMO, false);
      Graphics2D g = preparar(imagem);
      Random sorteio = new Random(23);

      g.setPaint(new GradientPaint(0, 0, cor("#FFF7E3"), LARGURA_DEMO, ALTURA_DEMO, cor("#E2EBFF")));
      g.fillRect(0, 0, LARGURA_DEMO, ALTURA_DEMO);
      g.setColor(cor("#FFFFFF", 110));
      g.fill(new Ellipse2D.Double(-150, -200, 640, 640));
      g.setColor(cor("#C7D2FE", 90));
      g.fill(new Ellipse2D.Double(880, 380, 600, 600));
      g.setColor(cor("#FDE68A", 90));
      g.fill(new Ellipse2D.Double(1000, -120, 380, 380));

      for (int i = 0; i < 26; i++)
      {
         estrela4(g, sorteio.nextDouble() * LARGURA_DEMO, sorteio.nextDouble() * 220 + (i % 2) * 560, 6 + sorteio.nextDouble() * 12,
               cor("#F5C451", 150), null, 1f);
      }

      // sombra no chao
      g.setColor(cor("#1E3A8A", 30));
      g.fill(new Ellipse2D.Double(190, 560, 900, 70));

      // papel
      RoundRectangle2D papel = new RoundRectangle2D.Double(250, 245, 780, 320, 14, 14);
      sombra(g, papel, 0, 12, 10, 16, 80);
      g.setPaint(new GradientPaint(0, 245, cor("#FFFEF8"), 0, 565, cor("#F6EFD9")));
      g.fill(papel);
      g.setColor(cor("#D9C98F"));
      g.setStroke(new BasicStroke(2f));
      g.draw(new RoundRectangle2D.Double(274, 266, 732, 278, 8, 8));
      g.setColor(cor("#E8D9A0"));
      g.setStroke(new BasicStroke(1f));
      g.draw(new RoundRectangle2D.Double(282, 274, 716, 262, 6, 6));

      // rolos nas pontas
      double rolos[] = {212, 1004};
      for (int i = 0; i < rolos.length; i++)
      {
         RoundRectangle2D rolo = new RoundRectangle2D.Double(rolos[i], 232, 64, 346, 64, 64);
         sombra(g, rolo, 0, 8, 6, 8, 60);
         g.setPaint(new LinearGradientPaint((float) rolos[i], 0f, (float) (rolos[i] + 64), 0f, new float[] {0f, 0.35f, 1f},
               new Color[] {cor("#E8DDB8"), cor("#FFFDF3"), cor("#D2C28C")}));
         g.fill(rolo);
         g.setColor(cor("#BFAE70"));
         g.setStroke(new BasicStroke(1.4f));
         g.draw(rolo);
         g.setColor(cor("#C9B87C"));
         g.fill(new Ellipse2D.Double(rolos[i] + 22, 224, 20, 20));
         g.fill(new Ellipse2D.Double(rolos[i] + 22, 566, 20, 20));
      }

      // texto
      g.setFont(new Font("Serif", Font.BOLD, 58));
      FontMetrics fm = g.getFontMetrics();
      String titulo = "DIPLOMA";
      double centro = 640;
      g.setColor(cor("#1E3A8A"));
      g.drawString(titulo, (float) (centro - fm.stringWidth(titulo) / 2.0), 345f);
      g.setColor(cor("#F5C451"));
      g.fill(new Rectangle2D.Double(centro - 110, 366, 220, 4));
      g.setColor(cor("#CBD5E1"));
      double larguras[] = {440, 500, 380};
      for (int i = 0; i < larguras.length; i++)
      {
         g.fill(new RoundRectangle2D.Double(centro - larguras[i] / 2, 400 + i * 30, larguras[i], 10, 10, 10));
      }
      // assinatura
      Path2D assinatura = new Path2D.Double();
      assinatura.moveTo(400, 505);
      assinatura.curveTo(430, 470, 450, 520, 480, 490);
      assinatura.curveTo(500, 470, 505, 512, 540, 495);
      assinatura.curveTo(560, 485, 580, 505, 600, 500);
      g.setColor(cor("#1D4ED8"));
      g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g.draw(assinatura);
      g.setColor(cor("#94A3B8"));
      g.setStroke(new BasicStroke(1.5f));
      g.draw(new Line2D.Double(385, 520, 625, 520));

      // fita vermelha amarrada no rolo esquerdo
      Path2D fita = new Path2D.Double();
      fita.moveTo(206, 372);
      fita.lineTo(282, 372);
      fita.lineTo(282, 440);
      fita.lineTo(206, 440);
      fita.closePath();
      g.setPaint(new GradientPaint(0, 372, cor("#B91C1C"), 0, 440, cor("#7F1D1D")));
      g.fill(fita);
      g.setColor(cor("#FFFFFF", 60));
      g.fill(new Rectangle2D.Double(206, 378, 76, 5));
      Path2D lacoE = new Path2D.Double();
      lacoE.moveTo(244, 406);
      lacoE.curveTo(180, 350, 150, 420, 170, 450);
      lacoE.curveTo(190, 470, 230, 430, 244, 406);
      Path2D lacoD = new Path2D.Double();
      lacoD.moveTo(244, 406);
      lacoD.curveTo(250, 360, 190, 330, 175, 350);
      lacoD.curveTo(160, 380, 215, 410, 244, 406);
      g.setColor(cor("#DC2626"));
      g.fill(lacoE);
      g.fill(lacoD);
      g.setColor(cor("#7F1D1D"));
      g.setStroke(new BasicStroke(2f));
      g.draw(lacoE);
      g.draw(lacoD);
      Path2D cauda1 = new Path2D.Double();
      cauda1.moveTo(240, 410);
      cauda1.lineTo(206, 500);
      cauda1.lineTo(230, 488);
      cauda1.lineTo(246, 512);
      cauda1.lineTo(262, 416);
      cauda1.closePath();
      g.setColor(cor("#B91C1C"));
      g.fill(cauda1);
      g.setColor(cor("#7F1D1D"));
      g.draw(cauda1);
      g.setColor(cor("#991B1B"));
      g.fill(new Ellipse2D.Double(232, 396, 24, 24));
      g.setColor(cor("#FCA5A5", 160));
      g.fill(new Ellipse2D.Double(237, 400, 9, 7));

      // selo dourado
      double sx = 890;
      double sy = 470;
      Path2D tails = new Path2D.Double();
      tails.moveTo(sx - 38, sy + 24);
      tails.lineTo(sx - 62, sy + 110);
      tails.lineTo(sx - 38, sy + 94);
      tails.lineTo(sx - 20, sy + 116);
      tails.lineTo(sx - 6, sy + 30);
      tails.closePath();
      g.setColor(cor("#1D4ED8"));
      g.fill(tails);
      AffineTransform espelho = AffineTransform.getTranslateInstance(2 * sx, 0);
      espelho.scale(-1, 1);
      Shape tails2 = espelho.createTransformedShape(tails);
      g.setColor(cor("#2563EB"));
      g.fill(tails2);
      Path2D dentes = new Path2D.Double();
      int pontas = 28;
      for (int i = 0; i < pontas * 2; i++)
      {
         double ang = Math.PI * i / pontas;
         double r = (i % 2 == 0) ? 64 : 56;
         double px = sx + Math.cos(ang) * r;
         double py = sy + Math.sin(ang) * r;
         if (i == 0)
         {
            dentes.moveTo(px, py);
         }
         else
         {
            dentes.lineTo(px, py);
         }
      }
      dentes.closePath();
      sombra(g, dentes, 0, 4, 5, 6, 60);
      g.setPaint(new GradientPaint((float) (sx - 60), (float) (sy - 60), cor("#FDE68A"), (float) (sx + 60), (float) (sy + 60), cor("#B45309")));
      g.fill(dentes);
      g.setColor(cor("#92400E", 200));
      g.setStroke(new BasicStroke(2f));
      g.draw(new Ellipse2D.Double(sx - 44, sy - 44, 88, 88));
      g.setPaint(new GradientPaint((float) (sx - 40), (float) (sy - 40), cor("#FEF3C7"), (float) (sx + 40), (float) (sy + 40), cor("#D97706")));
      g.fill(new Ellipse2D.Double(sx - 41, sy - 41, 82, 82));
      Path2D estrela = new Path2D.Double();
      for (int i = 0; i < 10; i++)
      {
         double ang = -Math.PI / 2 + Math.PI * i / 5;
         double r = (i % 2 == 0) ? 28 : 12;
         double px = sx + Math.cos(ang) * r;
         double py = sy + Math.sin(ang) * r;
         if (i == 0)
         {
            estrela.moveTo(px, py);
         }
         else
         {
            estrela.lineTo(px, py);
         }
      }
      estrela.closePath();
      g.setColor(cor("#B45309"));
      g.fill(estrela);
      g.setColor(cor("#FFFFFF", 120));
      g.fill(new Ellipse2D.Double(sx - 34, sy - 36, 26, 12));

      rotulo(g, "Formatura – diploma");
      g.dispose();
      return imagem;
   }

   // ------------------------------------------------------------------
   // Demonstracao 3: casario de Paraty
   // ------------------------------------------------------------------

   private static BufferedImage desenharParaty1()
   {
      BufferedImage imagem = criar(LARGURA_DEMO, ALTURA_DEMO, true);
      Graphics2D g = preparar(imagem);
      Random sorteio = new Random(37);

      g.setPaint(new GradientPaint(0, 0, cor("#5FB6F2"), 0, 420, cor("#DDF1FF")));
      g.fillRect(0, 0, LARGURA_DEMO, ALTURA_DEMO);

      // nuvens
      g.setColor(cor("#FFFFFF", 200));
      double nuvens[][] = {{140, 90, 1.0}, {620, 60, 1.3}, {1040, 120, 0.9}};
      for (int i = 0; i < nuvens.length; i++)
      {
         double nx = nuvens[i][0];
         double ny = nuvens[i][1];
         double e = nuvens[i][2];
         g.fill(new Ellipse2D.Double(nx, ny, 170 * e, 46 * e));
         g.fill(new Ellipse2D.Double(nx + 30 * e, ny - 22 * e, 90 * e, 60 * e));
         g.fill(new Ellipse2D.Double(nx + 80 * e, ny - 12 * e, 80 * e, 50 * e));
      }

      // morros ao fundo
      for (int camada = 0; camada < 2; camada++)
      {
         Path2D morro = new Path2D.Double();
         morro.moveTo(0, 420);
         for (int px = 0; px <= LARGURA_DEMO; px += 20)
         {
            double h = 250 + camada * 40 + Math.sin(px / 170.0 + camada * 1.7) * 38 + Math.sin(px / 61.0 + camada) * 9;
            morro.lineTo(px, h);
         }
         morro.lineTo(LARGURA_DEMO, 460);
         morro.lineTo(0, 460);
         morro.closePath();
         g.setPaint(new GradientPaint(0, 230, cor(camada == 0 ? "#5E9C7B" : "#3F7F5C"), 0, 460,
               cor(camada == 0 ? "#3E7F63" : "#2B6249")));
         g.fill(morro);
      }

      // casario
      String portas[] = {"#2563EB", "#EAB308", "#DC2626", "#16A34A", "#9333EA"};
      String paredes[] = {"#FBFBF6", "#F6F4EA", "#FFFFFF", "#F8F5EC", "#FBFBF6"};
      int baseRua = 590;
      for (int i = 0; i < 5; i++)
      {
         double hx = i * 256;
         double topo = 340 + (i % 2) * 26 - (i == 2 ? 14 : 0);
         double larg = 256;

         // telhado
         Path2D telhado = new Path2D.Double();
         telhado.moveTo(hx - 4, topo + 4);
         telhado.lineTo(hx + 26, topo - 54);
         telhado.lineTo(hx + larg - 26, topo - 54);
         telhado.lineTo(hx + larg + 4, topo + 4);
         telhado.closePath();
         g.setPaint(new GradientPaint(0, (float) (topo - 54), cor("#D2561F"), 0, (float) topo, cor("#9A3412")));
         g.fill(telhado);
         g.setColor(cor("#7C2D12", 110));
         g.setStroke(new BasicStroke(1.4f));
         for (int t = 1; t < 8; t++)
         {
            double yy = topo - 54 + t * 7;
            g.draw(new Line2D.Double(hx + 26 - t * 3.4, yy, hx + larg - 26 + t * 3.4, yy));
         }
         // beiral
         g.setColor(cor("#E7E2D3"));
         g.fill(new Rectangle2D.Double(hx - 4, topo + 4, larg + 8, 12));

         // parede
         g.setColor(cor(paredes[i]));
         g.fill(new Rectangle2D.Double(hx, topo + 16, larg, baseRua - topo - 16));
         g.setPaint(new GradientPaint((float) hx, 0f, cor("#000000", 0), (float) (hx + larg), 0f, cor("#000000", 34)));
         g.fill(new Rectangle2D.Double(hx, topo + 16, larg, baseRua - topo - 16));
         // cunhal
         g.setColor(cor("#E5E7EB"));
         g.fill(new Rectangle2D.Double(hx, topo + 16, 7, baseRua - topo - 16));
         // rodape de pedra
         g.setColor(cor("#9CA3AF"));
         g.fill(new Rectangle2D.Double(hx, baseRua - 26, larg, 26));
         g.setColor(cor("#6B7280", 150));
         g.fill(new Rectangle2D.Double(hx, baseRua - 28, larg, 3));

         Color corPorta = cor(portas[i]);
         // porta
         double pw = 66;
         double ph = 138;
         double px = hx + larg / 2 - pw / 2;
         double py = baseRua - ph;
         g.setColor(cor("#FFFFFF"));
         g.fill(new RoundRectangle2D.Double(px - 8, py - 8, pw + 16, ph + 8, 6, 6));
         g.setColor(cor("#CBD5E1"));
         g.setStroke(new BasicStroke(1.4f));
         g.draw(new RoundRectangle2D.Double(px - 8, py - 8, pw + 16, ph + 8, 6, 6));
         g.setPaint(new GradientPaint((float) px, 0f, corPorta.brighter(), (float) (px + pw), 0f, corPorta.darker()));
         g.fill(new Rectangle2D.Double(px, py, pw, ph - 26));
         g.setColor(cor("#000000", 45));
         g.setStroke(new BasicStroke(2f));
         g.draw(new Rectangle2D.Double(px + 9, py + 10, pw / 2 - 12, 40));
         g.draw(new Rectangle2D.Double(px + pw / 2 + 3, py + 10, pw / 2 - 12, 40));
         g.draw(new Rectangle2D.Double(px + 9, py + 62, pw / 2 - 12, 34));
         g.draw(new Rectangle2D.Double(px + pw / 2 + 3, py + 62, pw / 2 - 12, 34));
         g.setColor(cor("#FDE68A"));
         g.fill(new Ellipse2D.Double(px + pw - 14, py + 62, 6, 6));
         // degrau
         g.setColor(cor("#D1D5DB"));
         g.fill(new Rectangle2D.Double(px - 12, baseRua - 8, pw + 24, 8));

         // janelas
         double janelas[] = {hx + 34, hx + larg - 34 - 48};
         for (int w = 0; w < janelas.length; w++)
         {
            double wx = janelas[w];
            double wy = topo + 58;
            g.setColor(cor("#FFFFFF"));
            g.fill(new Rectangle2D.Double(wx - 6, wy - 6, 60, 80));
            g.setColor(corPorta);
            g.fill(new Rectangle2D.Double(wx, wy, 48, 68));
            g.setPaint(new GradientPaint((float) wx, (float) wy, cor("#1E293B"), (float) (wx + 48), (float) (wy + 68), cor("#334155")));
            g.fill(new Rectangle2D.Double(wx + 5, wy + 5, 38, 58));
            g.setColor(cor("#93C5FD", 90));
            g.fill(new Rectangle2D.Double(wx + 8, wy + 8, 12, 50));
            g.setColor(corPorta);
            g.setStroke(new BasicStroke(3f));
            g.draw(new Line2D.Double(wx + 24, wy + 5, wx + 24, wy + 63));
            g.draw(new Line2D.Double(wx + 5, wy + 34, wx + 43, wy + 34));
            // peitoril
            g.setColor(cor("#E5E7EB"));
            g.fill(new Rectangle2D.Double(wx - 9, wy + 68, 66, 8));
            g.setColor(cor("#9CA3AF"));
            g.fill(new Rectangle2D.Double(wx - 9, wy + 76, 66, 3));
         }
      }

      // calcamento de pedra em perspectiva
      g.setPaint(new GradientPaint(0, baseRua, cor("#8F877B"), 0, ALTURA_DEMO, cor("#5B5348")));
      g.fill(new Rectangle2D.Double(0, baseRua, LARGURA_DEMO, ALTURA_DEMO - baseRua));
      int linhas = 13;
      double topoRua = baseRua;
      double alturaRua = ALTURA_DEMO - baseRua;
      for (int r = 0; r < linhas; r++)
      {
         double t0 = Math.pow(r / (double) linhas, 1.7);
         double t1 = Math.pow((r + 1) / (double) linhas, 1.7);
         double y0 = topoRua + alturaRua * t0;
         double y1 = topoRua + alturaRua * t1;
         double h = y1 - y0;
         double w = 34 + (r * r) * 0.62 + r * 6;
         double inicio = -sorteio.nextDouble() * w;
         for (double px = inicio; px < LARGURA_DEMO; px += w)
         {
            double ww = w * (0.85 + sorteio.nextDouble() * 0.3);
            int tom = 120 + sorteio.nextInt(60);
            int quente = sorteio.nextInt(14);
            g.setColor(new Color(Math.min(255, tom + quente), tom - 4, Math.max(0, tom - 22 - quente)));
            RoundRectangle2D pedra = new RoundRectangle2D.Double(px + 1.5, y0 + 1.5, ww - 3, h - 2, Math.min(16, h * 0.6), Math.min(16, h * 0.6));
            g.fill(pedra);
            g.setColor(new Color(255, 255, 255, 38));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new Line2D.Double(px + 5, y0 + 3, px + ww - 8, y0 + 3));
            g.setColor(new Color(40, 34, 28, 70));
            g.draw(pedra);
         }
      }
      // sombra das casas na rua
      g.setPaint(new GradientPaint(0, baseRua, cor("#000000", 70), 0, baseRua + 60, cor("#000000", 0)));
      g.fill(new Rectangle2D.Double(0, baseRua, LARGURA_DEMO, 60));

      rotulo(g, "Paraty – casario colonial");
      g.dispose();
      return imagem;
   }

   // ------------------------------------------------------------------
   // Demonstracao 4: baia de Paraty ao entardecer
   // ------------------------------------------------------------------

   private static void barco(Graphics2D base, double x, double y, double escala, String casco, String cabine, String faixa)
   {
      // reflexo
      Graphics2D r = (Graphics2D) base.create();
      r.translate(x, y + 2 * escala);
      r.scale(escala, -escala * 0.7);
      r.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.22f));
      corpoBarco(r, casco, cabine, faixa);
      r.dispose();

      Graphics2D g = (Graphics2D) base.create();
      g.translate(x, y);
      g.scale(escala, escala);
      corpoBarco(g, casco, cabine, faixa);
      g.dispose();
   }

   private static void corpoBarco(Graphics2D g, String casco, String cabine, String faixa)
   {
      // mastro e bandeira
      g.setColor(cor("#1F2937"));
      g.setStroke(new BasicStroke(1.8f));
      g.draw(new Line2D.Double(0, -6, 0, -64));
      Path2D bandeira = new Path2D.Double();
      bandeira.moveTo(0, -64);
      bandeira.lineTo(18, -58);
      bandeira.lineTo(0, -52);
      bandeira.closePath();
      g.setColor(cor("#FACC15"));
      g.fill(bandeira);
      // cabine
      g.setColor(cor(cabine));
      g.fill(new RoundRectangle2D.Double(-18, -30, 38, 26, 6, 6));
      g.setColor(cor("#0F172A", 190));
      g.fill(new Rectangle2D.Double(-12, -25, 12, 10));
      g.fill(new Rectangle2D.Double(4, -25, 12, 10));
      g.setColor(cor("#FFFFFF"));
      g.fill(new Rectangle2D.Double(-20, -33, 42, 4));
      // casco
      Path2D c = new Path2D.Double();
      c.moveTo(-62, -8);
      c.lineTo(62, -8);
      c.curveTo(56, 16, 40, 26, 24, 26);
      c.lineTo(-24, 26);
      c.curveTo(-44, 24, -58, 14, -62, -8);
      c.closePath();
      g.setColor(cor(casco));
      g.fill(c);
      g.setColor(cor(faixa));
      g.fill(new Rectangle2D.Double(-60, -8, 120, 7));
      g.setColor(cor("#000000", 40));
      g.fill(new Rectangle2D.Double(-50, 14, 100, 12));
   }

   private static BufferedImage desenharParaty2()
   {
      BufferedImage imagem = criar(LARGURA_DEMO, ALTURA_DEMO, true);
      Graphics2D g = preparar(imagem);
      Random sorteio = new Random(53);
      int horizonte = 470;

      g.setPaint(new LinearGradientPaint(0f, 0f, 0f, horizonte, new float[] {0f, 0.4f, 0.75f, 1f},
            new Color[] {cor("#2A2A72"), cor("#A8477E"), cor("#F7803C"), cor("#FFD58A")}));
      g.fillRect(0, 0, LARGURA_DEMO, horizonte);

      // nuvens alongadas
      for (int i = 0; i < 9; i++)
      {
         double cy = 120 + sorteio.nextDouble() * 270;
         double cx = sorteio.nextDouble() * LARGURA_DEMO;
         double cw = 220 + sorteio.nextDouble() * 320;
         g.setColor(cor(i % 2 == 0 ? "#FFB27A" : "#E0699A", 70));
         g.fill(new Ellipse2D.Double(cx - cw / 2, cy, cw, 12 + sorteio.nextDouble() * 14));
      }

      // sol e brilho
      double solX = 820;
      double solY = 438;
      g.setPaint(new RadialGradientPaint(new Point2D.Double(solX, solY), 360f, new float[] {0f, 0.25f, 1f},
            new Color[] {cor("#FFF3C4", 230), cor("#FFC066", 110), cor("#FF9A4D", 0)}));
      g.fill(new Rectangle2D.Double(0, 0, LARGURA_DEMO, horizonte));
      g.setColor(cor("#FFF7D6"));
      g.fill(new Ellipse2D.Double(solX - 52, solY - 52, 104, 104));

      // montanhas em camadas
      String tons[] = {"#6B4A8C", "#42407E", "#2C3A6A", "#1E3354"};
      for (int camada = 0; camada < tons.length; camada++)
      {
         Path2D m = new Path2D.Double();
         m.moveTo(0, horizonte + 4);
         double base = 330 + camada * 36;
         for (int px = 0; px <= LARGURA_DEMO; px += 16)
         {
            double h = base + Math.sin(px / (210.0 - camada * 25) + camada * 2.1) * (46 - camada * 5)
                  + Math.sin(px / 53.0 + camada * 3) * 7 + Math.cos(px / 330.0 + camada) * 20;
            m.lineTo(px, Math.min(h, horizonte));
         }
         m.lineTo(LARGURA_DEMO, horizonte + 4);
         m.closePath();
         g.setColor(cor(tons[camada]));
         g.fill(m);
      }
      // bruma no pe das montanhas
      g.setPaint(new GradientPaint(0, horizonte - 70, cor("#FFC27A", 0), 0, horizonte, cor("#FFC27A", 110)));
      g.fill(new Rectangle2D.Double(0, horizonte - 70, LARGURA_DEMO, 70));

      // agua
      g.setPaint(new LinearGradientPaint(0f, horizonte, 0f, ALTURA_DEMO, new float[] {0f, 0.2f, 0.65f, 1f},
            new Color[] {cor("#F8A25B"), cor("#C8627E"), cor("#3B3F8F"), cor("#17205C")}));
      g.fill(new Rectangle2D.Double(0, horizonte, LARGURA_DEMO, ALTURA_DEMO - horizonte));

      // reflexo do sol
      for (int i = 0; i < 70; i++)
      {
         double yy = horizonte + 4 + i * 4.4 + sorteio.nextDouble() * 2;
         double ww = 24 + i * 3.4 + sorteio.nextDouble() * 24;
         double off = (sorteio.nextDouble() - 0.5) * (10 + i * 0.6);
         g.setColor(cor("#FFE6A3", Math.max(25, 190 - i * 2)));
         g.fill(new RoundRectangle2D.Double(solX - ww / 2 + off, yy, ww, 2.2 + i * 0.05, 3, 3));
      }
      // ondulacoes
      for (int i = 0; i < 110; i++)
      {
         double yy = horizonte + 10 + sorteio.nextDouble() * (ALTURA_DEMO - horizonte - 20);
         double ww = 20 + (yy - horizonte) * 0.3 * sorteio.nextDouble();
         g.setColor(cor("#FFFFFF", 14 + sorteio.nextInt(22)));
         g.fill(new RoundRectangle2D.Double(sorteio.nextDouble() * LARGURA_DEMO, yy, ww, 1.8, 2, 2));
      }

      // barcos (do fundo para a frente)
      Object barcos[][] = {
         {470.0, 508.0, 0.55, "#F59E0B", "#FFFFFF", "#DC2626"},
         {1110.0, 520.0, 0.65, "#2563EB", "#FDE68A", "#FFFFFF"},
         {300.0, 560.0, 0.9, "#DC2626", "#FFFFFF", "#FACC15"},
         {980.0, 585.0, 1.1, "#16A34A", "#FFFFFF", "#FFFFFF"},
         {640.0, 625.0, 1.5, "#FACC15", "#2563EB", "#DC2626"},
         {170.0, 690.0, 1.9, "#0EA5E9", "#FFFFFF", "#F97316"},
         {1030.0, 710.0, 2.1, "#EC4899", "#FEF3C7", "#FFFFFF"}
      };
      for (int i = 0; i < barcos.length; i++)
      {
         barco(g, (Double) barcos[i][0], (Double) barcos[i][1], (Double) barcos[i][2], (String) barcos[i][3],
               (String) barcos[i][4], (String) barcos[i][5]);
      }

      rotulo(g, "Paraty – baía ao entardecer");
      g.dispose();
      return imagem;
   }

   // ------------------------------------------------------------------
   // Demonstracao 5: aniversario
   // ------------------------------------------------------------------

   private static void balao(Graphics2D g, double cx, double cy, double rx, double ry, String corBalao, double fimX, double fimY)
   {
      // fio
      Path2D fio = new Path2D.Double();
      fio.moveTo(cx, cy + ry + 8);
      fio.curveTo(cx - 20, cy + ry + 80, cx + 25, fimY - 120, fimX, fimY);
      g.setColor(cor("#64748B", 170));
      g.setStroke(new BasicStroke(1.6f));
      g.draw(fio);
      // nozinho
      Path2D no = new Path2D.Double();
      no.moveTo(cx, cy + ry - 1);
      no.lineTo(cx - 7, cy + ry + 11);
      no.lineTo(cx + 7, cy + ry + 11);
      no.closePath();
      Color c = cor(corBalao);
      g.setColor(c.darker());
      g.fill(no);
      // corpo
      Ellipse2D corpo = new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2);
      g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - rx * 0.35, cy - ry * 0.4), (float) (rx * 1.5),
            new float[] {0f, 0.55f, 1f}, new Color[] {c.brighter(), c, c.darker()}));
      g.fill(corpo);
      g.setColor(cor("#FFFFFF", 150));
      g.fill(new Ellipse2D.Double(cx - rx * 0.62, cy - ry * 0.72, rx * 0.34, ry * 0.5));
   }

   private static BufferedImage desenharAniversario()
   {
      BufferedImage imagem = criar(LARGURA_DEMO, ALTURA_DEMO, false);
      Graphics2D g = preparar(imagem);
      Random sorteio = new Random(71);

      g.setPaint(new GradientPaint(0, 0, cor("#FFE4F1"), LARGURA_DEMO, ALTURA_DEMO, cor("#E3E1FF")));
      g.fillRect(0, 0, LARGURA_DEMO, ALTURA_DEMO);

      // bokeh
      for (int i = 0; i < 22; i++)
      {
         double r = 30 + sorteio.nextDouble() * 70;
         g.setColor(cor(i % 2 == 0 ? "#FFFFFF" : "#FBCFE8", 55));
         g.fill(new Ellipse2D.Double(sorteio.nextDouble() * LARGURA_DEMO, sorteio.nextDouble() * 520, r, r));
      }

      // bandeirolas
      Path2D curva = new Path2D.Double();
      curva.moveTo(-20, 40);
      curva.quadTo(640, 230, 1300, 40);
      g.setColor(cor("#94A3B8", 200));
      g.setStroke(new BasicStroke(2f));
      g.draw(curva);
      String bandeiras[] = {"#F43F5E", "#F59E0B", "#22C55E", "#3B82F6", "#A855F7", "#EC4899"};
      for (int i = 1; i < 22; i++)
      {
         double t = i / 22.0;
         double px = (1 - t) * (1 - t) * -20 + 2 * (1 - t) * t * 640 + t * t * 1300;
         double py = (1 - t) * (1 - t) * 40 + 2 * (1 - t) * t * 230 + t * t * 40;
         Path2D fl = new Path2D.Double();
         fl.moveTo(px - 26, py - 2);
         fl.lineTo(px + 26, py - 2);
         fl.lineTo(px, py + 56);
         fl.closePath();
         g.setColor(cor(bandeiras[i % bandeiras.length]));
         g.fill(fl);
         g.setColor(cor("#FFFFFF", 70));
         g.fill(new Rectangle2D.Double(px - 26, py - 2, 52, 5));
      }

      // baloes
      Object baloes[][] = {
         {150.0, 330.0, 62.0, 78.0, "#F43F5E"}, {265.0, 250.0, 58.0, 72.0, "#3B82F6"},
         {350.0, 390.0, 56.0, 70.0, "#FACC15"}, {70.0, 460.0, 54.0, 68.0, "#A855F7"},
         {1130.0, 320.0, 62.0, 78.0, "#22C55E"}, {1020.0, 260.0, 58.0, 72.0, "#F97316"},
         {935.0, 400.0, 56.0, 70.0, "#EC4899"}, {1215.0, 470.0, 54.0, 68.0, "#06B6D4"}
      };
      for (int i = 0; i < baloes.length; i++)
      {
         double bx = (Double) baloes[i][0];
         double fx = bx < 640 ? 250 + i * 14 : 1030 - (i - 4) * 14;
         balao(g, bx, (Double) baloes[i][1], (Double) baloes[i][2], (Double) baloes[i][3], (String) baloes[i][4], fx, 700);
      }

      // mesa
      g.setPaint(new GradientPaint(0, 690, cor("#FFFFFF"), 0, ALTURA_DEMO, cor("#F5D0FE")));
      g.fill(new Rectangle2D.Double(0, 690, LARGURA_DEMO, 110));
      g.setColor(cor("#E9D5FF"));
      g.fill(new Rectangle2D.Double(0, 686, LARGURA_DEMO, 6));

      // prato
      g.setColor(cor("#000000", 36));
      g.fill(new Ellipse2D.Double(330, 660, 620, 54));
      g.setPaint(new GradientPaint(0, 640, cor("#FFFFFF"), 0, 700, cor("#E2E8F0")));
      g.fill(new Ellipse2D.Double(350, 640, 580, 56));

      // bolo: camada inferior (chocolate)
      bolo(g, 400, 560, 480, 100, "#8A5A3C", "#6B3F25", "#FFFFFF", 32);
      // camada do meio (morango)
      bolo(g, 450, 460, 380, 100, "#F9A8D4", "#EC4899", "#FFFFFF", 26);
      // camada de cima (baunilha)
      bolo(g, 510, 360, 260, 100, "#FEF3C7", "#F6D77A", "#FFFFFF", 20);

      // moranguinhos
      double moranguinhos[] = {548, 610, 672, 734};
      for (int i = 0; i < moranguinhos.length; i++)
      {
         double mx = moranguinhos[i];
         double my = 352 + (i % 2) * 6;
         g.setPaint(new RadialGradientPaint(new Point2D.Double(mx - 4, my - 4), 18f, new float[] {0f, 1f},
               new Color[] {cor("#FB7185"), cor("#BE123C")}));
         g.fill(new Ellipse2D.Double(mx - 14, my - 12, 28, 26));
         g.setColor(cor("#16A34A"));
         g.fill(new Ellipse2D.Double(mx - 9, my - 15, 18, 7));
      }

      // velas
      double velas[] = {560, 600, 640, 680, 720};
      String listras[] = {"#38BDF8", "#F472B6", "#FACC15", "#34D399", "#A78BFA"};
      for (int i = 0; i < velas.length; i++)
      {
         double vx = velas[i];
         double base = 346 - Math.abs(i - 2) * 1.0;
         double alturaVela = 66;
         g.setColor(cor(listras[i]));
         g.fill(new RoundRectangle2D.Double(vx - 7, base - alturaVela, 14, alturaVela, 5, 5));
         g.setColor(cor("#FFFFFF", 170));
         for (int s = 0; s < 4; s++)
         {
            g.fill(new Rectangle2D.Double(vx - 7, base - alturaVela + 8 + s * 15, 14, 6));
         }
         // chama
         double fy = base - alturaVela - 6;
         g.setPaint(new RadialGradientPaint(new Point2D.Double(vx, fy - 12), 52f, new float[] {0f, 1f},
               new Color[] {cor("#FFD54A", 120), cor("#FFD54A", 0)}));
         g.fill(new Ellipse2D.Double(vx - 52, fy - 64, 104, 104));
         Path2D chama = new Path2D.Double();
         chama.moveTo(vx, fy - 30);
         chama.curveTo(vx + 14, fy - 12, vx + 12, fy + 2, vx, fy + 3);
         chama.curveTo(vx - 12, fy + 2, vx - 14, fy - 12, vx, fy - 30);
         chama.closePath();
         g.setPaint(new GradientPaint(0, (float) (fy - 30), cor("#F59E0B"), 0, (float) fy, cor("#FDE047")));
         g.fill(chama);
         g.setColor(cor("#FFFFFF", 220));
         g.fill(new Ellipse2D.Double(vx - 3.5, fy - 10, 7, 12));
      }

      // confete
      String confetes[] = {"#F43F5E", "#F59E0B", "#22C55E", "#3B82F6", "#A855F7", "#EC4899", "#FACC15"};
      for (int i = 0; i < 190; i++)
      {
         double px = sorteio.nextDouble() * LARGURA_DEMO;
         double py = 60 + sorteio.nextDouble() * 700;
         double tam = 5 + sorteio.nextDouble() * 9;
         Graphics2D cg = (Graphics2D) g.create();
         cg.translate(px, py);
         cg.rotate(sorteio.nextDouble() * Math.PI * 2);
         cg.setColor(cor(confetes[sorteio.nextInt(confetes.length)], 200));
         if (i % 4 == 0)
         {
            cg.fill(new Ellipse2D.Double(-tam / 2, -tam / 2, tam, tam));
         }
         else
         {
            cg.fill(new RoundRectangle2D.Double(-tam, -tam / 3, tam * 2, tam / 1.5, 2, 2));
         }
         cg.dispose();
      }

      rotulo(g, "Aniversário – bolo");
      g.dispose();
      return imagem;
   }

   /** Camada de bolo com topo elipsoidal e cobertura escorrendo. */
   private static void bolo(Graphics2D g, double x, double y, double largura, double altura, String corCorpo, String corSombra,
         String corCobertura, double elipse)
   {
      Path2D corpo = new Path2D.Double();
      corpo.moveTo(x, y + elipse / 2);
      corpo.lineTo(x, y + altura);
      corpo.append(new java.awt.geom.Arc2D.Double(x, y + altura - elipse / 2, largura, elipse, 180, 180,
            java.awt.geom.Arc2D.OPEN), true);
      corpo.lineTo(x + largura, y + elipse / 2);
      corpo.closePath();
      g.setPaint(new GradientPaint((float) x, 0f, cor(corCorpo), (float) (x + largura), 0f, cor(corSombra)));
      g.fill(corpo);

      // topo
      Ellipse2D topo = new Ellipse2D.Double(x, y - elipse / 2 + elipse / 2 - elipse / 2, largura, elipse);
      g.setColor(cor(corCobertura));
      g.fill(topo);
      g.setColor(cor("#000000", 22));
      g.setStroke(new BasicStroke(1.5f));
      g.draw(topo);

      // cobertura escorrendo
      double passo = largura / 9.0;
      for (int i = 0; i < 9; i++)
      {
         double gx = x + passo * i + passo * 0.5;
         double gl = 18 + ((i * 37) % 22);
         g.setColor(cor(corCobertura));
         g.fill(new RoundRectangle2D.Double(gx - passo * 0.32, y + elipse / 2 - 6, passo * 0.64, gl + 6, passo * 0.64, passo * 0.64));
      }
      g.setColor(cor("#000000", 18));
      g.setStroke(new BasicStroke(1.2f));
      for (int i = 0; i < 9; i++)
      {
         double gx = x + passo * i + passo * 0.5;
         double gl = 18 + ((i * 37) % 22);
         g.draw(new RoundRectangle2D.Double(gx - passo * 0.32, y + elipse / 2 - 6, passo * 0.64, gl + 6, passo * 0.64, passo * 0.64));
      }
      // enfeite de bolinhas
      g.setColor(cor("#FFFFFF", 170));
      for (int i = 0; i < 12; i++)
      {
         g.fill(new Ellipse2D.Double(x + 20 + i * (largura - 40) / 11.0 - 4, y + altura - 26 + (i % 2) * 8, 8, 8));
      }
   }
}
