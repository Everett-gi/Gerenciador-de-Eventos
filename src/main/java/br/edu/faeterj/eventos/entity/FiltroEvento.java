package br.edu.faeterj.eventos.entity;

import java.time.LocalDate;

/**
 * Critérios de busca de eventos. Campo nulo ou vazio significa "sem filtro".
 * O intervalo de datas é inclusivo nas duas pontas. O filtro por autor
 * (parte do nome) só é usado na consulta do visualizador.
 */
public class FiltroEvento
{
   private String nome;
   private LocalDate dataInicio;
   private LocalDate dataFim;
   private String local;
   private String autor;

   public FiltroEvento()
   {
   }

   public FiltroEvento(String nome, LocalDate dataInicio, LocalDate dataFim, String local, String autor)
   {
      this.nome = nome;
      this.dataInicio = dataInicio;
      this.dataFim = dataFim;
      this.local = local;
      this.autor = autor;
   }

   public String getNome()
   {
      return nome;
   }

   public void setNome(String nome)
   {
      this.nome = nome;
   }

   public LocalDate getDataInicio()
   {
      return dataInicio;
   }

   public void setDataInicio(LocalDate dataInicio)
   {
      this.dataInicio = dataInicio;
   }

   public LocalDate getDataFim()
   {
      return dataFim;
   }

   public void setDataFim(LocalDate dataFim)
   {
      this.dataFim = dataFim;
   }

   public String getLocal()
   {
      return local;
   }

   public void setLocal(String local)
   {
      this.local = local;
   }

   public String getAutor()
   {
      return autor;
   }

   public void setAutor(String autor)
   {
      this.autor = autor;
   }
}
