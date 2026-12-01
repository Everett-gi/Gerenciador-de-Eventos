package br.edu.faeterj.eventos.view.componentes;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.Icon;

import org.junit.jupiter.api.Test;

import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.PersistenciaException;
import br.edu.faeterj.eventos.exception.ValidacaoException;

/**
 * Partes da interface que não dependem de tela (rodam com java.awt.headless=true).
 */
class ComponentesTest
{
   @Test
   void erroDeNegocioMostraAPropriaMensagem()
   {
      ValidacaoException erro = new ValidacaoException("Informe o nome do evento.");

      assertThat(Mensagens.mensagemPara(erro)).isEqualTo("Informe o nome do evento.");
      assertThat(Mensagens.tituloPara(erro)).isEqualTo("Verifique os dados");
      assertThat(Mensagens.tituloPara(new AcessoNegadoException("x"))).isEqualTo("Acesso negado");
      assertThat(Mensagens.tituloPara(new NaoEncontradoException("x"))).isEqualTo("Não encontrado");
   }

   @Test
   void botaoPrimarioEhReconhecido()
   {
      assertThat(Botoes.ehPrimario(Botoes.primario("Buscar", Icones.BUSCAR, "b1"))).isTrue();
      assertThat(Botoes.ehPrimario(Botoes.criar("Limpar", Icones.LIMPAR, "b2"))).isFalse();
      assertThat(Botoes.ehPrimario(Botoes.perigo("Excluir", Icones.EXCLUIR, "b3"))).isFalse();
   }

   @Test
   void erroInesperadoNaoVazaDetalheTecnico()
   {
      PersistenciaException erro = new PersistenciaException("Erro ao gravar", new SQLException("SQLITE_CONSTRAINT tabela usuario"));

      String mensagem = Mensagens.mensagemPara(erro);

      assertThat(mensagem).isEqualTo(Mensagens.ERRO_INESPERADO);
      assertThat(mensagem).doesNotContain("SQLITE").doesNotContain("usuario");
      assertThat(Mensagens.mensagemPara(new NullPointerException("campo x"))).isEqualTo(Mensagens.ERRO_INESPERADO);
   }

   @Test
   void erroDentroDeTarefaEmSegundoPlanoEDesembrulhado()
   {
      ExecutionException embrulhado = new ExecutionException(new ValidacaoException("O arquivo está vazio."));

      assertThat(Mensagens.mensagemPara(embrulhado)).isEqualTo("O arquivo está vazio.");
   }

   @Test
   void campoDataVazioOuSoComMascaraDevolveTextoVazio()
   {
      CampoData campo = new CampoData();
      assertThat(campo.getTextoData()).isEmpty();

      campo.setText("__/__/____");
      assertThat(campo.getTextoData()).isEmpty();

      campo.setData(LocalDate.of(2026, 3, 5));
      assertThat(campo.getTextoData()).isEqualTo("05/03/2026");

      campo.limpar();
      assertThat(campo.getTextoData()).isEmpty();
   }

   @Test
   void formatosEmPortugues()
   {
      assertThat(Formatos.data(LocalDate.of(2026, 12, 20))).isEqualTo("20/12/2026");
      assertThat(Formatos.data(null)).isEmpty();
      assertThat(Formatos.dataHora(LocalDateTime.of(2026, 11, 30, 9, 5))).isEqualTo("30/11/2026 09:05");
      assertThat(Formatos.tamanho(512)).isEqualTo("512 bytes");
      assertThat(Formatos.tamanho(1536)).isEqualTo("1,5 KB");
      assertThat(Formatos.tamanho(10L * 1024 * 1024)).isEqualTo("10,0 MB");
   }

   @Test
   void modeloDeTabelaGenerico()
   {
      ModeloTabela<String> modelo = new ModeloTabela<String>("Texto", "Tamanho")
      {
         private static final long serialVersionUID = 1L;

         @Override
         protected Object valor(String linha, int coluna)
         {
            return coluna == 0 ? linha : linha.length();
         }
      };

      modelo.setLinhas(List.of("abc", "de"));

      assertThat(modelo.getRowCount()).isEqualTo(2);
      assertThat(modelo.getColumnCount()).isEqualTo(2);
      assertThat(modelo.getColumnName(1)).isEqualTo("Tamanho");
      assertThat(modelo.getValueAt(1, 1)).isEqualTo(2);
      assertThat(modelo.getLinha(0)).isEqualTo("abc");
      assertThat(modelo.isCellEditable(0, 0)).isFalse();
   }

   @Test
   void iconesDosBotoesCarregam()
   {
      Icon icone = Icones.criar(Icones.NOVO);

      assertThat(icone.getIconWidth()).isEqualTo(Icones.TAMANHO_PADRAO);
      assertThat(Icones.criar(Icones.REPRODUZIR, 32, Tema.COR_PRIMARIA).getIconHeight()).isEqualTo(32);
   }

   @Test
   void tarefaJaNaoContaComoEmAndamentoQuandoOCallbackRoda() throws Exception
   {
      java.util.concurrent.CountDownLatch fim = new java.util.concurrent.CountDownLatch(1);
      int contagemNoCallback[] = { -1 };

      Tarefa.executar(null, () -> "pronto", resultado ->
      {
         // o callback pode abrir um diálogo modal; a tarefa em segundo plano já terminou
         contagemNoCallback[0] = Tarefa.emAndamento();
         fim.countDown();
      });

      assertThat(fim.await(10, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
      assertThat(contagemNoCallback[0]).isZero();
   }

   @Test
   void imagensDaAplicacaoCarregam()
   {
      assertThat(Imagens.getIconesAplicacao()).hasSize(7);
      assertThat(Imagens.getSplash().getWidth()).isEqualTo(600);
      assertThat(Imagens.getLogo(96).getIconWidth()).isEqualTo(96);
   }
}
