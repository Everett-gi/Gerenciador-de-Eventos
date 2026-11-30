package br.edu.faeterj.eventos.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Evento cadastrado por um autor (viagem, festa, formatura, reunião...).
 * O nome do autor é preenchido nas consultas, apenas para exibição.
 */
public class Evento
{
   private int id;
   private String nome;
   private LocalDate data;
   private String local;
   private String descricao;
   private int autorId;
   private String autorNome;
   private LocalDateTime criadoEm;

   public Evento()
   {
   }

   public Evento(String nome, LocalDate data, String local, String descricao, int autorId)
   {
      this.nome = nome;
      this.data = data;
      this.local = local;
      this.descricao = descricao;
      this.autorId = autorId;
   }

   public int getId()
   {
      return id;
   }

   public void setId(int id)
   {
      this.id = id;
   }

   public String getNome()
   {
      return nome;
   }

   public void setNome(String nome)
   {
      this.nome = nome;
   }

   public LocalDate getData()
   {
      return data;
   }

   public void setData(LocalDate data)
   {
      this.data = data;
   }

   public String getLocal()
   {
      return local;
   }

   public void setLocal(String local)
   {
      this.local = local;
   }

   public String getDescricao()
   {
      return descricao;
   }

   public void setDescricao(String descricao)
   {
      this.descricao = descricao;
   }

   public int getAutorId()
   {
      return autorId;
   }

   public void setAutorId(int autorId)
   {
      this.autorId = autorId;
   }

   public String getAutorNome()
   {
      return autorNome;
   }

   public void setAutorNome(String autorNome)
   {
      this.autorNome = autorNome;
   }

   public LocalDateTime getCriadoEm()
   {
      return criadoEm;
   }

   public void setCriadoEm(LocalDateTime criadoEm)
   {
      this.criadoEm = criadoEm;
   }

   @Override
   public String toString()
   {
      return nome;
   }
}
