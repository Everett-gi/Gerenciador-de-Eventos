package br.edu.faeterj.eventos.config;

/**
 * Trecho de código executado dentro de uma transação por Conexao.emTransacao.
 */
@FunctionalInterface
public interface OperacaoTransacional<T>
{
   T executar() throws Exception;
}
