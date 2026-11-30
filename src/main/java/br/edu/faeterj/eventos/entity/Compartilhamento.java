package br.edu.faeterj.eventos.entity;

import java.time.LocalDateTime;

/**
 * Concessão de acesso de leitura de um evento a um visualizador.
 * A chave (evento, visualizador) é única no banco.
 */
public class Compartilhamento
{
   private int eventoId;
   private int visualizadorId;
   private String visualizadorNome;
   private String visualizadorLogin;
   private LocalDateTime criadoEm;

   public Compartilhamento()
   {
   }

   public Compartilhamento(int eventoId, int visualizadorId)
   {
      this.eventoId = eventoId;
      this.visualizadorId = visualizadorId;
   }

   public int getEventoId()
   {
      return eventoId;
   }

   public void setEventoId(int eventoId)
   {
      this.eventoId = eventoId;
   }

   public int getVisualizadorId()
   {
      return visualizadorId;
   }

   public void setVisualizadorId(int visualizadorId)
   {
      this.visualizadorId = visualizadorId;
   }

   public String getVisualizadorNome()
   {
      return visualizadorNome;
   }

   public void setVisualizadorNome(String visualizadorNome)
   {
      this.visualizadorNome = visualizadorNome;
   }

   public String getVisualizadorLogin()
   {
      return visualizadorLogin;
   }

   public void setVisualizadorLogin(String visualizadorLogin)
   {
      this.visualizadorLogin = visualizadorLogin;
   }

   public LocalDateTime getCriadoEm()
   {
      return criadoEm;
   }

   public void setCriadoEm(LocalDateTime criadoEm)
   {
      this.criadoEm = criadoEm;
   }
}
