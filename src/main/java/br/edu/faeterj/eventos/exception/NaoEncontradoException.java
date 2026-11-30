package br.edu.faeterj.eventos.exception;

/**
 * Registro inexistente ou que o usuário não tem permissão para ver.
 */
public class NaoEncontradoException extends AplicacaoException
{
   private static final long serialVersionUID = 1L;

   public NaoEncontradoException(String mensagem)
   {
      super(mensagem);
   }
}
