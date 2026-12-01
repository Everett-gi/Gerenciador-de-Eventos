package br.edu.faeterj.eventos.roteiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.service.RelatorioImportacao;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * O roteiro de verificação do professor (PDF 11.2), passo a passo, pela pilha real (controllers → services →
 * SQLite), incluindo o que o E2E não faz: vídeo junto com a imagem, conteúdo íntegro byte a byte, reprodução,
 * fechar e reabrir a aplicação (um contexto novo sobre a mesma pasta) e a importação dos arquivos de exemplo
 * que vão no pacote de entrega.
 */
class RoteiroProfessorIT
{
   private static final String EVENTO = "Passeio do roteiro";

   @TempDir
   Path pasta;

   private ContextoAplicacao app;

   @Test
   void roteiroCompletoDoProfessorComReaberturaDaAplicacao() throws Exception
   {
      Path dados = pasta.resolve("dados");
      // 1-2. compila e executa com os dados de teste: banco criado e demonstração carregada sozinha
      app = BancoTeste.criarContexto(dados);

      // 3. administrador consulta e gerencia usuários
      entrar("admin");
      assertThat(app.getUsuarioController().listar(null, null, null)).hasSize(5);
      assertThat(app.getUsuarioController().listar(null, null, Perfil.VISUALIZADOR)).extracting(Usuario::getLogin)
         .containsExactlyInAnyOrder("visu1", "visu2");
      assertThat(app.getUsuarioController().listar("Carla", null, null)).extracting(Usuario::getLogin)
         .containsExactly("visu1");
      Usuario novo = app.getUsuarioController().criar("Eva Nunes", "visu3", Perfil.VISUALIZADOR,
         "Senha@123".toCharArray());
      assertThatThrownBy(() -> app.getUsuarioController().criar("Outra", "VISU3", Perfil.AUTOR,
         "Senha@123".toCharArray())).isInstanceOf(ValidacaoException.class);
      app.getUsuarioController().alterarSituacao(novo.getId(), false);
      int visu1 = idDe("visu1");
      sair();
      assertThatThrownBy(() -> app.getLoginController().entrar("visu3", "Senha@123".toCharArray()))
         .isInstanceOf(ValidacaoException.class);

      // 4. autor cria um evento e associa imagens e vídeos
      entrar("autor1");
      Evento evento = app.getEventoController().criar(EVENTO, "20/12/2026", "Paraty, RJ", "Roteiro do professor");
      Path imagem = recurso("/demo/paraty-1.jpg", "paraty.jpg");
      Path video = recurso("/demo/formatura-video.mp4", "passeio.mp4");
      app.getMidiaController().adicionar(evento.getId(), imagem);
      app.getMidiaController().adicionar(evento.getId(), video);
      assertThat(app.getMidiaController().listar(evento.getId())).extracting(Midia::getTipo)
         .containsExactlyInAnyOrder(TipoMidia.IMAGEM, TipoMidia.VIDEO);

      // 5. compartilha com visu1, deixando visu2 sem acesso
      app.getCompartilhamentoController().compartilhar(evento.getId(), visu1);
      sair();

      // 6. visualizador autorizado consulta o evento e as mídias e reproduz o vídeo
      entrar("visu1");
      assertThat(nomesCompartilhados()).contains(EVENTO);
      assertThat(app.getEventoController().buscarParaVisualizacao(evento.getId()).getLocal()).isEqualTo("Paraty, RJ");
      for (Midia midia : app.getMidiaController().listar(evento.getId()))
      {
         Path original = midia.getTipo() == TipoMidia.VIDEO ? video : imagem;
         assertThat(sha256(app.getMidiaController().obterConteudo(midia.getId()))).isEqualTo(sha256(original));
         if (midia.getTipo() == TipoMidia.VIDEO)
         {
            Path reproducao = app.getMidiaController().prepararReproducao(midia.getId());
            assertThat(sha256(Files.readAllBytes(reproducao))).isEqualTo(sha256(original));
            assertThat(reproducao.getParent()).isEqualTo(app.getConfiguracao().getDiretorioTemporario());
         }
      }
      sair();

      // 7. o outro visualizador não obtém acesso, nem chamando direto
      entrar("visu2");
      assertThat(nomesCompartilhados()).doesNotContain(EVENTO);
      assertThatThrownBy(() -> app.getEventoController().buscarParaVisualizacao(evento.getId()))
         .isInstanceOf(NaoEncontradoException.class).hasMessage("Evento não encontrado.");
      sair();

      // 8. revoga e confere a perda do acesso
      entrar("autor1");
      app.getCompartilhamentoController().revogar(evento.getId(), visu1);
      sair();
      entrar("visu1");
      assertThat(nomesCompartilhados()).doesNotContain(EVENTO);
      sair();

      // 9. fecha e reabre a aplicação: tudo persiste e a demonstração não é recarregada
      String shaImagem = sha256(imagem);
      app = BancoTeste.criarContexto(dados);
      entrar("admin");
      assertThat(app.getUsuarioController().listar(null, null, null)).hasSize(6);
      sair();
      entrar("autor1");
      Evento reaberto = app.getEventoController().listarMeusEventos(EVENTO, null, null, null).get(0);
      assertThat(reaberto.getDescricao()).isEqualTo("Roteiro do professor");
      List<Midia> midias = app.getMidiaController().listar(reaberto.getId());
      assertThat(midias).hasSize(2);
      Midia imagemReaberta = midias.stream().filter(m -> m.getTipo() == TipoMidia.IMAGEM).findFirst().orElseThrow();
      assertThat(sha256(app.getMidiaController().obterConteudo(imagemReaberta.getId()))).isEqualTo(shaImagem);
      assertThat(app.getCompartilhamentoController().listar(reaberto.getId())).isEmpty();
      sair();
   }

   /** Os arquivos de exemplo do pacote (exemplos/exportacao) são importados por outro autor sem erro. */
   @Test
   void arquivosDeExemploDoPacoteSaoImportados() throws Exception
   {
      app = BancoTeste.criarContexto(pasta.resolve("dados"));
      entrar("autor2");
      int antes = app.getEventoController().listarMeusEventos(null, null, null, null).size();
      for (String arquivo : new String[] { "eventos-exemplo.json", "eventos-exemplo.gevt" })
      {
         RelatorioImportacao relatorio = app.getExportacaoController().importar(Path.of("exemplos/exportacao", arquivo));
         assertThat(relatorio.getEventos()).as(arquivo).isEqualTo(3);
         assertThat(relatorio.getMidias()).as(arquivo).isEqualTo(5);
         assertThat(relatorio.getAvisos()).as(arquivo).isEmpty();
      }
      assertThat(app.getEventoController().listarMeusEventos(null, null, null, null)).hasSize(antes + 6);
      sair();
      entrar("visu1");
      assertThat(nomesCompartilhados()).filteredOn(DadosDemo.EVENTO_PRINCIPAL::equals).hasSize(3);
      sair();
   }

   private List<String> nomesCompartilhados()
   {
      return app.getEventoController().listarCompartilhados(null, null, null, null, null).stream()
         .map(Evento::getNome).toList();
   }

   private int idDe(String login)
   {
      return app.getUsuarioController().listar(null, login, null).stream()
         .filter(u -> u.getLogin().equals(login)).findFirst().orElseThrow().getId();
   }

   private Path recurso(String caminho, String nome) throws Exception
   {
      try (InputStream entrada = getClass().getResourceAsStream(caminho))
      {
         Path arquivo = pasta.resolve(nome);
         Files.write(arquivo, entrada.readAllBytes());
         return arquivo;
      }
   }

   private static String sha256(Path arquivo) throws Exception
   {
      return sha256(Files.readAllBytes(arquivo));
   }

   private static String sha256(byte dados[]) throws Exception
   {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
   }

   private void entrar(String login)
   {
      app.getLoginController().entrar(login, DadosDemo.SENHA_DEMO.toCharArray());
   }

   private void sair()
   {
      app.getLoginController().sair();
   }
}
