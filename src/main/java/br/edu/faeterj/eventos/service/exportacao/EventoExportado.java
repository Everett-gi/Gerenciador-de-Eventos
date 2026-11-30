package br.edu.faeterj.eventos.service.exportacao;

import java.util.ArrayList;
import java.util.List;

/**
 * Evento no formato de troca: dados, mídias com conteúdo e os logins dos
 * visualizadores com acesso (religados pelo login na importação).
 */
public class EventoExportado
{
   private String nome;
   private String data;
   private String local;
   private String descricao;
   private List<MidiaExportada> midias;
   private List<String> loginsCompartilhados;

   public EventoExportado(String nome, String data, String local, String descricao)
   {
      this.nome = nome;
      this.data = data;
      this.local = local;
      this.descricao = descricao;
      this.midias = new ArrayList<>();
      this.loginsCompartilhados = new ArrayList<>();
   }

   public String getNome()
   {
      return nome;
   }

   public void setNome(String nome)
   {
      this.nome = nome;
   }

   /** Data em ISO (yyyy-MM-dd). */
   public String getData()
   {
      return data;
   }

   public void setData(String data)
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

   public List<MidiaExportada> getMidias()
   {
      return midias;
   }

   public List<String> getLoginsCompartilhados()
   {
      return loginsCompartilhados;
   }
}
