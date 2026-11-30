package br.edu.faeterj.eventos.exception;

/**
 * Dado inválido informado pelo usuário (campo vazio, formato errado, duplicado).
 */
public class ValidacaoException extends AplicacaoException
{
   private static final long serialVersionUID = 1L;

   public ValidacaoException(String mensagem)
   {
      super(mensagem);
   }
}
