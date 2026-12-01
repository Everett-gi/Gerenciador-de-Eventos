import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import br.edu.faeterj.eventos.config.Configuracao;
import br.edu.faeterj.eventos.config.ContextoAplicacao;
import br.edu.faeterj.eventos.controller.ExportacaoController;

/**
 * Ferramenta de desenvolvimento: gera os arquivos de exemplo de exportação
 * (JSON e binário .gevt) a partir dos dados de demonstração, usando o mesmo
 * caminho da tela "Exportar" do autor (controller -> service -> exportador).
 * Não faz parte do produto.
 *
 * Uso, da raiz do projeto, depois de "mvn package":
 *    java -cp target/gerenciador-eventos.jar scripts/GerarExemplosExportacao.java exemplos/exportacao
 */
public class GerarExemplosExportacao
{
   public static void main(String args[]) throws Exception
   {
      Path destino = Path.of(args.length > 0 ? args[0] : "exemplos/exportacao");
      Files.createDirectories(destino);
      Path dados = Files.createTempDirectory("exemplos-eventos");
      ContextoAplicacao contexto = new ContextoAplicacao(new Configuracao(dados, 1000));
      contexto.inicializarBanco(true);

      char senha[] = "Demo@2026".toCharArray();
      contexto.getLoginController().entrar("autor1", senha);

      ExportacaoController exportacao = contexto.getExportacaoController();
      exportacao.exportar(List.of(), destino.resolve("eventos-exemplo.json"));
      exportacao.exportar(List.of(), destino.resolve("eventos-exemplo.gevt"));
      contexto.getLoginController().sair();

      for (String nome : new String[] { "eventos-exemplo.json", "eventos-exemplo.gevt" })
      {
         Path arquivo = destino.resolve(nome);
         System.out.println(arquivo + " (" + Files.size(arquivo) + " bytes)");
      }
   }
}
