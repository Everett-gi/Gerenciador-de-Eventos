package br.edu.faeterj.eventos.exception;

/**
 * Base das exceções de negócio: a mensagem é sempre amigável e pode ser
 * mostrada ao usuário como está.
 */
public abstract class AplicacaoException extends RuntimeException
{
   private static final long serialVersionUID = 1L;

   protected AplicacaoException(String mensagem)
   {
      super(mensagem);
   }
}
