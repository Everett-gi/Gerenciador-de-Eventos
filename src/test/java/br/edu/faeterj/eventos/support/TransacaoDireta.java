package br.edu.faeterj.eventos.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.config.OperacaoTransacional;

/**
 * Conexão simulada para testes unitários de services: emTransacao apenas
 * executa a operação (sem banco) e registra se há uma transação aberta, para o
 * teste conferir que uma leitura aconteceu dentro dela.
 */
public final class TransacaoDireta
{
   private Conexao conexao;
   private boolean ativa;

   public TransacaoDireta()
   {
      conexao = mock(Conexao.class);
      when(conexao.emTransacao(any())).thenAnswer(chamada ->
      {
         OperacaoTransacional<?> operacao = chamada.getArgument(0);
         ativa = true;
         try
         {
            return operacao.executar();
         }
         finally
         {
            ativa = false;
         }
      });
   }

   public Conexao getConexao()
   {
      return conexao;
   }

   public boolean isAtiva()
   {
      return ativa;
   }
}
