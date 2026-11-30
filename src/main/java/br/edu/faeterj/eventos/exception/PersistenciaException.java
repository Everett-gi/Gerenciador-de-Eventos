package br.edu.faeterj.eventos.exception;

/**
 * Falha técnica de acesso ao banco de dados. A mensagem não é mostrada ao
 * usuário; o detalhe vai para o log.
 */
public class PersistenciaException extends RuntimeException
{
   private static final long serialVersionUID = 1L;

   public PersistenciaException(String mensagem, Throwable causa)
   {
      super(mensagem, causa);
   }
}
