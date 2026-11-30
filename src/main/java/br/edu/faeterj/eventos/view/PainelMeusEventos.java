package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;

/**
 * Esboço provisório: tela Meus eventos (Autor), substituída na implementação das telas.
 * Contrato: construtor (ContextoAplicacao) e atualizar() para recarregar a lista.
 */
public class PainelMeusEventos extends JPanel
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;

   public PainelMeusEventos(ContextoAplicacao contexto)
   {
      super(new BorderLayout());
      this.contexto = contexto;
      setName("painelMeusEventos");
      add(new JLabel("Meus eventos (Autor) — em construção", SwingConstants.CENTER), BorderLayout.CENTER);
   }

   /** Recarrega os dados da tela. */
   public void atualizar()
   {
      contexto.getSessao().isAutenticado();
   }
}
