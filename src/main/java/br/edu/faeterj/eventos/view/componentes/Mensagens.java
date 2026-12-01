package br.edu.faeterj.eventos.view.componentes;

import java.awt.Component;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;

import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.AplicacaoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.exception.ValidacaoException;

/**
 * Mensagens ao usuário. Erros de negócio mostram a própria mensagem (já
 * amigável); erros inesperados mostram um texto genérico e o detalhe técnico vai
 * só para o log, nunca para a tela (sem stack trace para o usuário).
 */
public final class Mensagens
{
   public static final String ERRO_INESPERADO =
      "Não foi possível concluir a operação. Os detalhes técnicos foram registrados no log.";

   private static final Logger LOG = Logger.getLogger(Mensagens.class.getName());
   private static final Object TRAVA = new Object();
   private static Runnable aoPerderAcesso;

   private Mensagens()
   {
   }

   /** Ação executada depois de mostrar um AcessoNegadoException (ex.: voltar ao login se a sessão caiu). */
   public static void setAoPerderAcesso(Runnable acao)
   {
      synchronized (TRAVA)
      {
         aoPerderAcesso = acao;
      }
   }

   public static void erro(Component pai, Throwable erro)
   {
      Throwable causa = desembrulhar(erro);
      if (!(causa instanceof AplicacaoException))
         LOG.log(Level.SEVERE, "Erro inesperado na interface", causa);

      int tipo = causa instanceof ValidacaoException ? JOptionPane.WARNING_MESSAGE : JOptionPane.ERROR_MESSAGE;
      JOptionPane.showMessageDialog(pai, mensagemPara(causa), tituloPara(causa), tipo);

      Runnable acao;
      synchronized (TRAVA)
      {
         acao = aoPerderAcesso;
      }
      if (causa instanceof AcessoNegadoException && acao != null)
         acao.run();
   }

   public static void info(Component pai, String mensagem)
   {
      JOptionPane.showMessageDialog(pai, mensagem, "Informação", JOptionPane.INFORMATION_MESSAGE);
   }

   /** Pergunta de confirmação; o botão "Não" vem selecionado, por segurança. */
   public static boolean confirmar(Component pai, String mensagem)
   {
      Object opcoes[] = { "Sim", "Não" };
      int escolha = JOptionPane.showOptionDialog(pai, mensagem, "Confirmação", JOptionPane.YES_NO_OPTION,
         JOptionPane.WARNING_MESSAGE, null, opcoes, opcoes[1]);
      return escolha == 0;
   }

   static String mensagemPara(Throwable erro)
   {
      Throwable causa = desembrulhar(erro);
      if (causa instanceof AplicacaoException)
         return causa.getMessage();
      return ERRO_INESPERADO;
   }

   static String tituloPara(Throwable erro)
   {
      Throwable causa = desembrulhar(erro);
      if (causa instanceof ValidacaoException)
         return "Verifique os dados";
      if (causa instanceof AcessoNegadoException)
         return "Acesso negado";
      if (causa instanceof NaoEncontradoException)
         return "Não encontrado";
      if (causa instanceof RegraNegocioException)
         return "Operação não permitida";
      return "Erro";
   }

   /** Tira os embrulhos de execução em segundo plano para chegar à exceção real. */
   private static Throwable desembrulhar(Throwable erro)
   {
      Throwable atual = erro;
      while ((atual instanceof ExecutionException || atual instanceof InvocationTargetException) && atual.getCause() != null)
         atual = atual.getCause();
      return atual;
   }
}
