package br.edu.faeterj.eventos.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.swing.finder.WindowFinder;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.config.DadosDemo;

/**
 * Detalhes do evento pelo Visualizador (achados do teste do instalador): ao abrir,
 * o primeiro vídeo já vem selecionado (Reproduzir habilitado) e o foco fica no
 * botão Fechar, então Enter ou Esc fecham sem reproduzir nada por engano.
 *
 * Executar com: mvn verify -Pe2e (precisa de tela; o mouse é usado pelo teste).
 */
class DetalhesEventoE2E extends BaseE2E
{
   @Test
   void detalhesAbremComPrimeiroVideoSelecionadoEFocoEmFechar()
   {
      FrameFixture principal = entrar("visu1");
      principal.table("tabelaCompartilhados").selectRows(
         linhaCom(principal.table("tabelaCompartilhados"), 0, DadosDemo.EVENTO_PRINCIPAL));
      principal.button("botaoDetalhesCompartilhado").click();

      DialogFixture detalhes = WindowFinder.findDialog("dialogoDetalhes").withTimeout(10000).using(robo);
      detalhes.label("rotuloNomeDetalhes").requireText(DadosDemo.EVENTO_PRINCIPAL);
      assertThat(detalhes.list("listaVideos").contents()).isNotEmpty();
      detalhes.list("listaVideos").requireSelection(0);
      detalhes.button("botaoReproduzir").requireEnabled();
      detalhes.button("botaoFecharDetalhes").requireFocused();

      detalhes.button("botaoFecharDetalhes").click();
      sair(principal);
   }
}
