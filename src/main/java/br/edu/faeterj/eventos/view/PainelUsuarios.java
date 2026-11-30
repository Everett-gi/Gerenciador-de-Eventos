package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;

/**
 * Esboço provisório: tela Usuários (Administrador), substituída na implementação das telas.
 * Contrato: construtor (ContextoAplicacao) e atualizar() para recarregar a lista.
 */
public class PainelUsuarios extends JPanel
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;

   public PainelUsuarios(ContextoAplicacao contexto)
   {
      super(new BorderLayout());
      this.contexto = contexto;
      setName("painelUsuarios");
      add(new JLabel("Usuários (Administrador) — em construção", SwingConstants.CENTER), BorderLayout.CENTER);
   }

   /** Recarrega os dados da tela. */
   public void atualizar()
   {
      contexto.getSessao().isAutenticado();
   }
}
