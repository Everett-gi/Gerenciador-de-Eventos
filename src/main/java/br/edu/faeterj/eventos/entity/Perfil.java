package br.edu.faeterj.eventos.entity;

/**
 * Perfis de acesso do sistema (PDF 2.1).
 */
public enum Perfil
{
   ADMINISTRADOR("Administrador"),
   AUTOR("Autor"),
   VISUALIZADOR("Visualizador");

   private String descricao;

   Perfil(String descricao)
   {
      this.descricao = descricao;
   }

   public String getDescricao()
   {
      return descricao;
   }

   @Override
   public String toString()
   {
      return descricao;
   }
}
