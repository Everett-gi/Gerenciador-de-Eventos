package br.edu.faeterj.eventos.entity;

/**
 * Critérios de busca de usuários. Campo nulo ou vazio significa "sem filtro".
 */
public class FiltroUsuario
{
   private String nome;
   private String login;
   private Perfil perfil;

   public FiltroUsuario()
   {
   }

   public FiltroUsuario(String nome, String login, Perfil perfil)
   {
      this.nome = nome;
      this.login = login;
      this.perfil = perfil;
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

   public Perfil getPerfil()
   {
      return perfil;
   }

   public void setPerfil(Perfil perfil)
   {
      this.perfil = perfil;
   }
}
