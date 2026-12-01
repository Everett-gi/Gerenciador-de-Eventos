package br.edu.faeterj.eventos.caixapreta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Imagem;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.entity.Video;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.service.RelatorioImportacao;
import br.edu.faeterj.eventos.service.exportacao.EventoExportado;
import br.edu.faeterj.eventos.service.exportacao.ExportadorBinario;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * Testes de caixa-preta (guia 13.5). Os cenários foram derivados SÓ dos
 * requisitos, sem olhar o código, pelo modelo Grok 4.7 (via OmniRoute) e
 * revisados; a tabela com o mapeamento está em docs/testes/caixa-preta.md.
 * Cada método corresponde a uma linha (CB-NN) e roda pela pilha real
 * (controller → service → repository → SQLite), com os dados de demonstração.
 */
class CaixaPretaIT
{
   private static final String INVALIDOS = "Login ou senha inválidos.";

   @TempDir
   Path pasta;

   private ContextoAplicacao app;

   @BeforeEach
   void preparar()
   {
      app = BancoTeste.criarContexto(pasta);
   }

   // ---------- Login (9.2, 7.3) ----------

   @Test
   @DisplayName("CB-01 admin entra com a senha correta e recebe o perfil Administrador")
   void cb01()
   {
      assertThat(entrar("admin").getPerfil()).isEqualTo(Perfil.ADMINISTRADOR);
   }

   @Test
   @DisplayName("CB-02 senha incorreta: mensagem genérica")
   void cb02()
   {
      assertThatThrownBy(() -> app.getLoginController().entrar("admin", "errada1234".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage(INVALIDOS);
      assertThat(app.getLoginController().isAutenticado()).isFalse();
   }

   @Test
   @DisplayName("CB-03 usuário inativo: mesma mensagem genérica")
   void cb03()
   {
      entrar("admin");
      app.getUsuarioController().alterarSituacao(idDe("visu2"), false);
      sair();

      assertThatThrownBy(() -> entrar("visu2")).isInstanceOf(ValidacaoException.class).hasMessage(INVALIDOS);
   }

   @Test
   @DisplayName("CB-04 login inexistente: mesma mensagem genérica")
   void cb04()
   {
      assertThatThrownBy(() -> app.getLoginController().entrar("fantasma", "qualquer123".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage(INVALIDOS);
   }

   // ---------- Usuários (7.3) ----------

   @Test
   @DisplayName("CB-05 login duplicado sem diferenciar maiúsculas")
   void cb05()
   {
      entrar("admin");
      assertThatThrownBy(() -> app.getUsuarioController().criar("Outro", "ADMIN", Perfil.AUTOR, "12345678".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage("Já existe um usuário com este login.");
   }

   @Test
   @DisplayName("CB-06 nome vazio ou só espaços")
   void cb06()
   {
      entrar("admin");
      assertThatThrownBy(() -> app.getUsuarioController().criar("   ", "novo1", Perfil.AUTOR, "12345678".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage("Informe o nome.");
   }

   @Test
   @DisplayName("CB-07 login vazio")
   void cb07()
   {
      entrar("admin");
      assertThatThrownBy(() -> app.getUsuarioController().criar("Novo", "", Perfil.AUTOR, "12345678".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage("Informe o login.");
   }

   @Test
   @DisplayName("CB-08 senha de 7 caracteres (limite inferior - 1)")
   void cb08()
   {
      entrar("admin");
      assertThatThrownBy(() -> app.getUsuarioController().criar("Novo", "novo1", Perfil.AUTOR, "1234567".toCharArray()))
         .isInstanceOf(ValidacaoException.class).hasMessage("A senha deve ter pelo menos 8 caracteres.");
   }

   @Test
   @DisplayName("CB-09 senha de 8 caracteres (limite) é aceita e permite entrar")
   void cb09()
   {
      entrar("admin");
      app.getUsuarioController().criar("Novo", "novo1", Perfil.AUTOR, "12345678".toCharArray());
      sair();

      assertThat(app.getLoginController().entrar("novo1", "12345678".toCharArray()).getLogin()).isEqualTo("novo1");
   }

   @Test
   @DisplayName("CB-10 único administrador não desativa nem exclui a própria conta")
   void cb10()
   {
      Usuario admin = entrar("admin");
      assertThatThrownBy(() -> app.getUsuarioController().alterarSituacao(admin.getId(), false))
         .isInstanceOf(RegraNegocioException.class);
      assertThatThrownBy(() -> app.getUsuarioController().excluir(admin.getId()))
         .isInstanceOf(RegraNegocioException.class);
      assertThat(app.getUsuarioController().buscar(admin.getId()).isAtivo()).isTrue();
   }

   // ---------- Eventos (7.4) ----------

   @Test
   @DisplayName("CB-11 nome do evento só com espaços")
   void cb11()
   {
      entrar("autor1");
      assertThatThrownBy(() -> app.getEventoController().criar("   ", "15/06/2026", "Rio", null))
         .isInstanceOf(ValidacaoException.class).hasMessage("Informe o nome do evento.");
   }

   @Test
   @DisplayName("CB-12 local do evento só com espaços")
   void cb12()
   {
      entrar("autor1");
      assertThatThrownBy(() -> app.getEventoController().criar("Festa", "15/06/2026", "   ", null))
         .isInstanceOf(ValidacaoException.class).hasMessage("Informe o local do evento.");
   }

   @Test
   @DisplayName("CB-13 data 31/02/2026 rejeitada")
   void cb13()
   {
      entrar("autor1");
      int antes = meusEventos().size();
      assertThatThrownBy(() -> app.getEventoController().criar("Festa", "31/02/2026", "Rio", null))
         .isInstanceOf(ValidacaoException.class).hasMessage("Data inválida. Use o formato dd/mm/aaaa.");
      assertThat(meusEventos()).hasSize(antes);
   }

   @Test
   @DisplayName("CB-14 29/02/2024 (bissexto) aceita, com autor da sessão")
   void cb14()
   {
      Usuario autor1 = entrar("autor1");
      Evento criado = app.getEventoController().criar("Festa bissexta", "29/02/2024", "Rio", null);

      assertThat(criado.getData()).isEqualTo(LocalDate.of(2024, 2, 29));
      assertThat(criado.getAutorId()).isEqualTo(autor1.getId());
   }

   @Test
   @DisplayName("CB-15 29/02/2026 (não bissexto) rejeitada")
   void cb15()
   {
      entrar("autor1");
      assertThatThrownBy(() -> app.getEventoController().criar("Festa", "29/02/2026", "Rio", null))
         .isInstanceOf(ValidacaoException.class);
   }

   @Test
   @DisplayName("CB-16 autor2 não edita nem exclui evento de autor1")
   void cb16()
   {
      int principal = idEventoPrincipal();
      entrar("autor2");
      assertThatThrownBy(() -> app.getEventoController().atualizar(principal, "Invadido", "01/01/2027", "X", null))
         .isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> app.getEventoController().excluir(principal)).isInstanceOf(NaoEncontradoException.class);
      sair();

      entrar("autor1");
      assertThat(app.getEventoController().buscarParaVisualizacao(principal).getNome()).isEqualTo(DadosDemo.EVENTO_PRINCIPAL);
   }

   // ---------- Mídias (9.4) ----------

   @Test
   @DisplayName("CB-17 .jpg sem assinatura de imagem recusado")
   void cb17() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      int antes = app.getMidiaController().listar(principal).size();
      Path falso = arquivo("foto.jpg", "isto não é uma imagem".getBytes());

      assertThatThrownBy(() -> app.getMidiaController().adicionar(principal, falso)).isInstanceOf(ValidacaoException.class);
      assertThat(app.getMidiaController().listar(principal)).hasSize(antes);
   }

   @Test
   @DisplayName("CB-18 PNG válido aceito, com miniatura")
   void cb18() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      Midia midia = app.getMidiaController().adicionar(principal, arquivo("nova.png", png()));

      assertThat(midia.getMiniatura()).isNotEmpty();
      assertThat(app.getMidiaController().obterConteudo(midia.getId())).isEqualTo(png());
   }

   @Test
   @DisplayName("CB-19 imagem de exatamente 10 MB aceita (valor limite)")
   void cb19() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      byte exato[] = Arrays.copyOf(png(), (int) Imagem.TAMANHO_MAXIMO);

      assertThat(app.getMidiaController().adicionar(principal, arquivo("dez.png", exato)).getTamanho())
         .isEqualTo(Imagem.TAMANHO_MAXIMO);
   }

   @Test
   @DisplayName("CB-20 imagem de 10 MB + 1 byte recusada")
   void cb20() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      byte acima[] = Arrays.copyOf(png(), (int) Imagem.TAMANHO_MAXIMO + 1);

      assertThatThrownBy(() -> app.getMidiaController().adicionar(principal, arquivo("grande.png", acima)))
         .isInstanceOf(ValidacaoException.class).hasMessage("Arquivo acima do limite de 10 MB para imagens.");
   }

   @Test
   @DisplayName("CB-21 vídeo de exatamente 100 MB aceito (valor limite)")
   void cb21() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      byte exato[] = Arrays.copyOf(mp4(), (int) Video.TAMANHO_MAXIMO);

      assertThat(app.getMidiaController().adicionar(principal, arquivo("cem.mp4", exato)).getTamanho())
         .isEqualTo(Video.TAMANHO_MAXIMO);
   }

   @Test
   @DisplayName("CB-22 vídeo de 100 MB + 1 byte recusado")
   void cb22() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      byte acima[] = Arrays.copyOf(mp4(), (int) Video.TAMANHO_MAXIMO + 1);

      assertThatThrownBy(() -> app.getMidiaController().adicionar(principal, arquivo("grande.mp4", acima)))
         .isInstanceOf(ValidacaoException.class).hasMessage("Arquivo acima do limite de 100 MB para vídeos.");
   }

   @Test
   @DisplayName("CB-23 arquivo de 0 byte recusado")
   void cb23() throws Exception
   {
      int principal = idEventoPrincipal();
      entrar("autor1");

      assertThatThrownBy(() -> app.getMidiaController().adicionar(principal, arquivo("vazio.png", new byte[0])))
         .isInstanceOf(ValidacaoException.class).hasMessage("O arquivo está vazio.");
      assertThatThrownBy(() -> app.getMidiaController().adicionar(principal, arquivo("vazio.mp4", new byte[0])))
         .isInstanceOf(ValidacaoException.class).hasMessage("O arquivo está vazio.");
   }

   // ---------- Compartilhamento (7.5) ----------

   @Test
   @DisplayName("CB-24 compartilhar de novo com visu1 é impedido")
   void cb24()
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      assertThatThrownBy(() -> app.getCompartilhamentoController().compartilhar(principal, idDe("visu1")))
         .isInstanceOf(ValidacaoException.class).hasMessage("Este evento já está compartilhado com esse usuário.");
      assertThat(app.getCompartilhamentoController().listar(principal)).hasSize(1);
   }

   @Test
   @DisplayName("CB-25 destinatário com perfil Autor recusado")
   void cb25()
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      assertThatThrownBy(() -> app.getCompartilhamentoController().compartilhar(principal, idDe("autor2")))
         .isInstanceOf(ValidacaoException.class).hasMessage("Só é possível compartilhar com visualizadores ativos.");
   }

   @Test
   @DisplayName("CB-26 destinatário Administrador recusado")
   void cb26()
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      assertThatThrownBy(() -> app.getCompartilhamentoController().compartilhar(principal, idDe("admin")))
         .isInstanceOf(ValidacaoException.class);
   }

   @Test
   @DisplayName("CB-27 visualizador inativo não recebe compartilhamento")
   void cb27()
   {
      int principal = idEventoPrincipal();
      entrar("admin");
      app.getUsuarioController().alterarSituacao(idDe("visu2"), false);
      sair();

      entrar("autor1");
      assertThatThrownBy(() -> app.getCompartilhamentoController().compartilhar(principal, idDe("visu2")))
         .isInstanceOf(ValidacaoException.class);
   }

   @Test
   @DisplayName("CB-28 revogação remove visu1 da lista de acesso")
   void cb28()
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      app.getCompartilhamentoController().revogar(principal, idDe("visu1"));

      assertThat(app.getCompartilhamentoController().listar(principal)).extracting(Compartilhamento::getVisualizadorLogin)
         .doesNotContain("visu1");
   }

   @Test
   @DisplayName("CB-29 após revogar, visu1 não lista nem abre o evento")
   void cb29()
   {
      int principal = idEventoPrincipal();
      entrar("autor1");
      app.getCompartilhamentoController().revogar(principal, idDe("visu1"));
      sair();

      entrar("visu1");
      assertThat(nomesCompartilhados()).doesNotContain(DadosDemo.EVENTO_PRINCIPAL);
      assertThatThrownBy(() -> app.getEventoController().buscarParaVisualizacao(principal)).isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> app.getMidiaController().listar(principal)).isInstanceOf(NaoEncontradoException.class);
   }

   // ---------- Permissões por perfil (7.1, 7.2) ----------

   @Test
   @DisplayName("CB-30 administrador não abre, não lista mídias nem exporta eventos")
   void cb30()
   {
      int principal = idEventoPrincipal();
      entrar("admin");
      assertThatThrownBy(() -> app.getEventoController().buscarParaVisualizacao(principal)).isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> app.getMidiaController().listar(principal)).isInstanceOf(NaoEncontradoException.class);
      assertThatThrownBy(() -> app.getExportacaoController().exportar(List.of(principal), pasta.resolve("x.json")))
         .isInstanceOf(AcessoNegadoException.class);
   }

   @Test
   @DisplayName("CB-31 visu2 não lista nem abre o evento principal")
   void cb31()
   {
      int principal = idEventoPrincipal();
      entrar("visu2");
      assertThat(nomesCompartilhados()).doesNotContain(DadosDemo.EVENTO_PRINCIPAL);
      assertThatThrownBy(() -> app.getEventoController().buscarParaVisualizacao(principal)).isInstanceOf(NaoEncontradoException.class);
   }

   @Test
   @DisplayName("CB-32 visu1 vê o evento principal com as mídias")
   void cb32()
   {
      int principal = idEventoPrincipal();
      entrar("visu1");
      assertThat(nomesCompartilhados()).contains(DadosDemo.EVENTO_PRINCIPAL);
      assertThat(app.getMidiaController().listar(principal)).hasSize(3);
   }

   @Test
   @DisplayName("CB-33 evento criado com o autor da sessão (sem campo de autor)")
   void cb33()
   {
      Usuario autor1 = entrar("autor1");
      assertThat(app.getEventoController().criar("Churrasco", "10/10/2026", "Niterói", null).getAutorId())
         .isEqualTo(autor1.getId());
   }

   @Test
   @DisplayName("CB-34 visualizador não cria evento por chamada direta")
   void cb34()
   {
      entrar("visu1");
      assertThatThrownBy(() -> app.getEventoController().criar("Intruso", "10/10/2026", "Rio", null))
         .isInstanceOf(AcessoNegadoException.class);
   }

   // ---------- SQL (9.3) ----------

   @Test
   @DisplayName("CB-35 filtro ' OR '1'='1 tratado como texto literal")
   void cb35()
   {
      entrar("autor1");
      assertThat(app.getEventoController().listarMeusEventos("' OR '1'='1", null, null, null)).isEmpty();
   }

   @Test
   @DisplayName("CB-36 filtro % não devolve todos os eventos")
   void cb36()
   {
      entrar("autor1");
      assertThat(app.getEventoController().listarMeusEventos("%", null, null, null)).isEmpty();
      assertThat(app.getEventoController().listarMeusEventos(null, null, null, "%")).isEmpty();
   }

   // ---------- Importação e exportação (9.6, 11) ----------

   @Test
   @DisplayName("CB-37 arquivo truncado: mensagem clara e nada importado")
   void cb37() throws Exception
   {
      Path completo = exportarDoAutor1("completo.gevt");
      byte bytes[] = Files.readAllBytes(completo);
      Path truncado = arquivo("truncado.gevt", Arrays.copyOf(bytes, bytes.length / 2));

      entrar("autor2");
      int antes = meusEventos().size();
      assertThatThrownBy(() -> app.getExportacaoController().importar(truncado))
         .isInstanceOf(ValidacaoException.class).hasMessage("Arquivo de importação inválido ou corrompido.");
      assertThat(meusEventos()).hasSize(antes);
   }

   @Test
   @DisplayName("CB-38 assinatura diferente de GEVT rejeitada")
   void cb38() throws Exception
   {
      Path completo = exportarDoAutor1("completo.gevt");
      byte bytes[] = Files.readAllBytes(completo);
      bytes[0] = 'Z';
      Path adulterado = arquivo("adulterado.gevt", bytes);

      entrar("autor2");
      int antes = meusEventos().size();
      assertThatThrownBy(() -> app.getExportacaoController().importar(adulterado)).isInstanceOf(ValidacaoException.class);
      assertThat(meusEventos()).hasSize(antes);
   }

   @Test
   @DisplayName("CB-39 login fantasma ignorado e listado no relatório")
   void cb39() throws Exception
   {
      EventoExportado evento = new EventoExportado("Evento importado", "2026-08-15", "Rio", null);
      evento.getLoginsCompartilhados().add("fantasma");
      evento.getLoginsCompartilhados().add("visu1");
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      new ExportadorBinario().exportar(List.of(evento), saida);
      Path arquivo = arquivo("fantasma.gevt", saida.toByteArray());

      Usuario autor2 = entrar("autor2");
      RelatorioImportacao relatorio = app.getExportacaoController().importar(arquivo);

      assertThat(relatorio.getEventos()).isEqualTo(1);
      assertThat(relatorio.getCompartilhamentos()).isEqualTo(1);
      assertThat(relatorio.getAvisos()).containsExactly("Login 'fantasma' ignorado: não é um visualizador ativo.");
      Evento importado = app.getEventoController().listarMeusEventos("Evento importado", null, null, null).get(0);
      assertThat(importado.getAutorId()).isEqualTo(autor2.getId());
   }

   @Test
   @DisplayName("CB-40 exportação binária do autor1 tem GEVT, mídias e visu1, e nada de terceiros")
   void cb40() throws Exception
   {
      Path arquivo = exportarDoAutor1("autor1.gevt");
      byte bytes[] = Files.readAllBytes(arquivo);
      String conteudo = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);

      assertThat(new String(bytes, 0, 4, "US-ASCII")).isEqualTo("GEVT");
      assertThat(conteudo).contains(DadosDemo.EVENTO_PRINCIPAL.substring(0, 10)).contains("visu1")
         .contains("formatura-video.mp4")
         .doesNotContain("Aniversário".substring(0, 6)).doesNotContain("Workshop de Java");
   }

   // ---------- Acrescentados na revisão (não estavam na lista gerada) ----------

   @Test
   @DisplayName("CB-41 (revisão) login com espaços e maiúsculas autentica a conta certa")
   void cb41()
   {
      assertThat(app.getLoginController().entrar("  AUTOR1 ", DadosDemo.SENHA_DEMO.toCharArray()).getLogin())
         .isEqualTo("autor1");
   }

   @Test
   @DisplayName("CB-42 (revisão) 5 falhas seguidas bloqueiam o login temporariamente")
   void cb42()
   {
      for (int i = 0; i < 5; i++)
         assertThatThrownBy(() -> app.getLoginController().entrar("visu1", "errada1234".toCharArray()));

      assertThatThrownBy(() -> entrar("visu1")).isInstanceOf(RegraNegocioException.class)
         .hasMessageContaining("Muitas tentativas");
   }

   // ---------- apoio ----------

   private Usuario entrar(String login)
   {
      return app.getLoginController().entrar(login, DadosDemo.SENHA_DEMO.toCharArray());
   }

   private void sair()
   {
      app.getLoginController().sair();
   }

   private int idDe(String login)
   {
      return app.getUsuarioRepository().buscarPorLogin(login).orElseThrow().getId();
   }

   private int idEventoPrincipal()
   {
      boolean estavaLogado = app.getLoginController().isAutenticado();
      if (estavaLogado)
         throw new IllegalStateException("chame antes de entrar");
      entrar("autor1");
      int id = app.getEventoController().listarMeusEventos(DadosDemo.EVENTO_PRINCIPAL, null, null, null).get(0).getId();
      sair();
      return id;
   }

   private List<Evento> meusEventos()
   {
      return app.getEventoController().listarMeusEventos(null, null, null, null);
   }

   private List<String> nomesCompartilhados()
   {
      return app.getEventoController().listarCompartilhados(null, null, null, null, null).stream().map(Evento::getNome).toList();
   }

   private Path exportarDoAutor1(String nome)
   {
      entrar("autor1");
      Path destino = pasta.resolve(nome);
      app.getExportacaoController().exportar(List.of(), destino);
      sair();
      return destino;
   }

   private Path arquivo(String nome, byte conteudo[]) throws IOException
   {
      Path caminho = pasta.resolve(nome);
      Files.write(caminho, conteudo);
      return caminho;
   }

   private static byte[] png() throws IOException
   {
      ByteArrayOutputStream saida = new ByteArrayOutputStream();
      ImageIO.write(new BufferedImage(64, 48, BufferedImage.TYPE_INT_RGB), "png", saida);
      return saida.toByteArray();
   }

   private static byte[] mp4() throws IOException
   {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      DataOutputStream saida = new DataOutputStream(bytes);
      saida.writeInt(24);
      saida.writeBytes("ftypisom");
      saida.flush();
      return bytes.toByteArray();
   }
}
