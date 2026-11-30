package br.edu.faeterj.eventos.exception;

/**
 * Operação válida no formato, mas proibida por uma regra do sistema.
 */
public class RegraNegocioException extends AplicacaoException
{
   private static final long serialVersionUID = 1L;

   public RegraNegocioException(String mensagem)
   {
      super(mensagem);
   }
}
