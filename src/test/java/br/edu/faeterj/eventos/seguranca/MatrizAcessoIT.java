package br.edu.faeterj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Midia;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.TipoMidia;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.support.BancoTeste;

/**
 * Verificação forte de autorização (PDF 3.4: "usuários não autorizados não poderão obter dados ou mídias de
 * eventos privados, mesmo tentando acionar funções diretamente"). Cada intruso chama, sem passar pela tela,
 * TODAS as operações de evento, mídia, compartilhamento e exportação sobre o evento principal de autor1
 * (compartilhado só com visu1). Para cada uma:
 * <ul>
 * <li>a chamada é recusada com NaoEncontrado ou AcessoNegado;</li>
 * <li>a resposta é idêntica (classe e mensagem) à de um identificador que não existe, então o intruso não
 * descobre nem que o evento ou a mídia existem;</li>
 * <li>no fim, nada mudou: nome, mídias e compartilhamentos do evento continuam iguais e nenhum arquivo foi gerado.</li>
 * </ul>
 */
class MatrizAcessoIT
{
   private static final int INEXISTENTE = 999999;

   @TempDir
   Path pasta;

   private ContextoAplicacao app;
   private Evento principal;
   private int imagemId;
   private int videoId;
   private int visu1Id;
   private int visu2Id;
   private Path png;

   /** Uma operação chamada direto no controller, sobre um evento e uma mídia. */
   private interface Operacao
   {
      void executar(int eventoId, int midiaId, int videoId) throws Exception;
   }

   private record Caso(String nome, Operacao operacao)
   {
   }

   @BeforeEach
   void preparar() throws Exception
   {
      app = BancoTeste.criarContexto(pasta.resolve("dados"));
      entrar("autor1");
      principal = app.getEventoController().listarMeusEventos(DadosDemo.EVENTO_PRINCIPAL, null, null, null).get(0);
      for (Midia midia : app.getMidiaController().listar(principal.getId()))
      {
         if (midia.getTipo() == TipoMidia.VIDEO)
            videoId = midia.getId();
         else
            imagemId = midia.getId();
      }
      sair();
      entrar("admin");
      visu1Id = idDe("visu1");
      visu2Id = idDe("visu2");
      sair();

      png = pasta.resolve("intruso.png");
      ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", png.toFile());
   }

   @ParameterizedTest(name = "intruso {0}")
   @ValueSource(strings = { "admin", "autor2", "visu2", "visu1-revogado" })
   void intrusoNaoObtemNemAlteraNadaENaoDescobreQueOEventoExiste(String intruso) throws Exception
   {
      String login = intruso;
      if ("visu1-revogado".equals(intruso))
      {
         entrar("autor1");
         app.getCompartilhamentoController().revogar(principal.getId(), visu1Id);
         sair();
         login = "visu1";
      }
      List<Compartilhamento> acessosAntes = acessosDoPrincipal();

      entrar(login);
      List<String> falhas = new ArrayList<>();
      for (Caso caso : casos())
      {
         Throwable alvo = capturar(caso.operacao(), principal.getId(), imagemId, videoId);
         Throwable inexistente = capturar(caso.operacao(), INEXISTENTE, INEXISTENTE, INEXISTENTE);
         if (!(alvo instanceof NaoEncontradoException) && !(alvo instanceof AcessoNegadoException))
            falhas.add(caso.nome() + ": esperava recusa, veio " + descrever(alvo));
         else if (inexistente == null || alvo.getClass() != inexistente.getClass()
            || !Objects.equals(alvo.getMessage(), inexistente.getMessage()))
            falhas.add(caso.nome() + ": resposta diferente da de um id inexistente (" + descrever(alvo) + " x "
               + descrever(inexistente) + ")");
      }
      sair();

      assertThat(falhas).as("operações indevidas de " + intruso).isEmpty();
      entrar("autor1");
      Evento depois = app.getEventoController().buscarParaAlteracao(principal.getId());
      assertThat(depois.getNome()).isEqualTo(DadosDemo.EVENTO_PRINCIPAL);
      assertThat(depois.getLocal()).isEqualTo(principal.getLocal());
      assertThat(app.getMidiaController().listar(principal.getId())).hasSize(3);
      assertThat(acessosDoPrincipal()).extracting(Compartilhamento::getVisualizadorId)
         .containsExactlyElementsOf(acessosAntes.stream().map(Compartilhamento::getVisualizadorId).toList());
      assertThat(pasta.resolve("vazamento.json")).doesNotExist();
   }

   private List<Caso> casos()
   {
      List<Caso> casos = new ArrayList<>();
      casos.add(new Caso("buscarParaVisualizacao", (e, m, v) -> app.getEventoController().buscarParaVisualizacao(e)));
      casos.add(new Caso("buscarParaAlteracao", (e, m, v) -> app.getEventoController().buscarParaAlteracao(e)));
      casos.add(new Caso("atualizar", (e, m, v) ->
         app.getEventoController().atualizar(e, "Invadido", "01/01/2027", "Outro lugar", "alterado")));
      casos.add(new Caso("excluir", (e, m, v) -> app.getEventoController().excluir(e)));
      casos.add(new Caso("listarMidias", (e, m, v) -> app.getMidiaController().listar(e)));
      casos.add(new Caso("obterConteudo", (e, m, v) -> app.getMidiaController().obterConteudo(m)));
      casos.add(new Caso("prepararReproducao", (e, m, v) -> app.getMidiaController().prepararReproducao(v)));
      casos.add(new Caso("adicionarMidia", (e, m, v) -> app.getMidiaController().adicionar(e, png)));
      casos.add(new Caso("removerMidia", (e, m, v) -> app.getMidiaController().remover(m)));
      casos.add(new Caso("listarAcessos", (e, m, v) -> app.getCompartilhamentoController().listar(e)));
      casos.add(new Caso("listarDisponiveis", (e, m, v) -> app.getCompartilhamentoController().listarDisponiveis(e)));
      casos.add(new Caso("compartilhar", (e, m, v) -> app.getCompartilhamentoController().compartilhar(e, visu2Id)));
      casos.add(new Caso("revogar", (e, m, v) -> app.getCompartilhamentoController().revogar(e, visu1Id)));
      casos.add(new Caso("exportar", (e, m, v) ->
         app.getExportacaoController().exportar(List.of(e), pasta.resolve("vazamento.json"))));
      return casos;
   }

   private static Throwable capturar(Operacao operacao, int evento, int midia, int video)
   {
      try
      {
         operacao.executar(evento, midia, video);
         return null;
      }
      catch (Throwable erro)
      {
         return erro;
      }
   }

   private static String descrever(Throwable erro)
   {
      return erro == null ? "sucesso" : erro.getClass().getSimpleName() + "(\"" + erro.getMessage() + "\")";
   }

   private List<Compartilhamento> acessosDoPrincipal()
   {
      entrar("autor1");
      List<Compartilhamento> acessos = app.getCompartilhamentoController().listar(principal.getId());
      sair();
      return acessos;
   }

   private int idDe(String login)
   {
      for (Usuario usuario : app.getUsuarioController().listar(null, login, Perfil.VISUALIZADOR))
      {
         if (usuario.getLogin().equals(login))
            return usuario.getId();
      }
      throw new AssertionError("usuário não encontrado: " + login);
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
