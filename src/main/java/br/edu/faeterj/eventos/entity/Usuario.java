package br.edu.faeterj.eventos.entity;

import java.time.LocalDateTime;

/**
 * Conta de acesso ao sistema. Não conhece banco nem tela.
 */
public class Usuario
{
   private int id;
   private String nome;
   private String login;
   private String senhaHash;
   private Perfil perfil;
   private boolean ativo;
   private LocalDateTime criadoEm;

   public Usuario()
   {
      this.ativo = true;
   }

   public Usuario(String nome, String login, Perfil perfil)
   {
      this.nome = nome;
      this.login = login;
      this.perfil = perfil;
      this.ativo = true;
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

   public String getLogin()
   {
      return login;
   }

   public void setLogin(String login)
   {
      this.login = login;
   }

   public String getSenhaHash()
   {
      return senhaHash;
   }

   public void setSenhaHash(String senhaHash)
   {
      this.senhaHash = senhaHash;
   }

   public Perfil getPerfil()
   {
      return perfil;
   }

   public void setPerfil(Perfil perfil)
   {
      this.perfil = perfil;
   }

   public boolean isAtivo()
   {
      return ativo;
   }

   public void setAtivo(boolean ativo)
   {
      this.ativo = ativo;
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
      return nome + " (" + login + ")";
   }
}
