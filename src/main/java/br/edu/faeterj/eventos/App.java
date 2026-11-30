package br.edu.faeterj.eventos;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Ponto de entrada da aplicação (equivale ao JogoVelha do professor):
 * cria os objetos e orquestra, sem regra de negócio.
 */
public class App
{
   public static void main(String args[])
   {
      SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Gerenciador de Eventos"));
   }
}
