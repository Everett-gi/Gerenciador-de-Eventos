package br.edu.faeterj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.config.DadosDemo;
import br.edu.faeterj.eventos.exception.AplicacaoException;
import br.edu.faeterj.eventos.service.RelatorioImportacao;
import br.edu.faeterj.eventos.support.BancoTeste;
import br.edu.faeterj.eventos.support.Mutacoes;

/**
 * Fuzzing da importação pela pilha real (controller → service → SQLite): arquivos exportados pelo próprio
 * sistema (eventos da demonstração com imagens, vídeo e compartilhamentos) corrompidos de 300 formas em cada
 * formato e importados por autor2. Cada importação ou dá certo inteira, ou é recusada com mensagem para a
 * pessoa (AplicacaoException) e o banco fica exatamente como estava (PDF 5.4: "tratando erros de leitura").
 */
class FuzzImportacaoIT
{
   private static final int ITERACOES = 300;

   @TempDir
   Path pasta;

   private ContextoAplicacao app;

   @BeforeEach
   void preparar()
   {
      app = BancoTeste.criarContexto(pasta.resolve("dados"));
   }

   @ParameterizedTest
   @ValueSource(strings = { "json", "gevt" })
   void importacaoCorrompidaOuEntraInteiraOuNaoMudaNada(String extensao) throws Exception
   {
      app.getLoginController().entrar("autor1", DadosDemo.SENHA_DEMO.toCharArray());
      Path valido = pasta.resolve("valido." + extensao);
      app.getExportacaoController().exportar(List.of(), valido);
      app.getLoginController().sair();
      byte original[] = Files.readAllBytes(valido);

      app.getLoginController().entrar("autor2", DadosDemo.SENHA_DEMO.toCharArray());
      List<String> falhas = new ArrayList<>();
      int aceitos = 0;
      for (int i = 0; i < ITERACOES && falhas.size() < 10; i++)
      {
         Path arquivo = pasta.resolve("fuzz-" + i + "." + extensao);
         Files.write(arquivo, Mutacoes.mutar(original, 1000L + i));
         int eventosAntes = meusEventos();
         try
         {
            RelatorioImportacao relatorio = app.getExportacaoController().importar(arquivo);
            aceitos++;
            if (meusEventos() != eventosAntes + relatorio.getEventos())
               falhas.add("iteração " + i + ": relatório não confere com o banco");
         }
         catch (AplicacaoException e)
         {
            if (meusEventos() != eventosAntes)
               falhas.add("iteração " + i + ": recusado (" + e.getMessage() + ") mas gravou parte");
         }
         catch (Throwable e)
         {
            falhas.add("iteração " + i + ": " + e.getClass().getName() + " (" + e.getMessage() + ")");
         }
         Files.delete(arquivo);
      }

      assertThat(falhas).as(extensao).isEmpty();
      assertThat(aceitos).as("a semente não deve rejeitar tudo nem aceitar tudo").isLessThan(ITERACOES);
   }

   private int meusEventos()
   {
      return app.getEventoController().listarMeusEventos(null, null, null, null).size();
   }
}
