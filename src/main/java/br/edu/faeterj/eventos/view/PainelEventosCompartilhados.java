package br.edu.faeterj.eventos.view;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import br.edu.faeterj.eventos.config.ContextoAplicacao;

/**
 * Esboço provisório: tela Eventos compartilhados (Visualizador), substituída na implementação das telas.
 * Contrato: construtor (ContextoAplicacao) e atualizar() para recarregar a lista.
 */
public class PainelEventosCompartilhados extends JPanel
{
   private static final long serialVersionUID = 1L;

   private ContextoAplicacao contexto;

   public PainelEventosCompartilhados(ContextoAplicacao contexto)
   {
      super(new BorderLayout());
      this.contexto = contexto;
      setName("painelEventosCompartilhados");
      add(new JLabel("Eventos compartilhados (Visualizador) — em construção", SwingConstants.CENTER), BorderLayout.CENTER);
   }

   /** Recarrega os dados da tela. */
   public void atualizar()
   {
      contexto.getSessao().isAutenticado();
   }
}
