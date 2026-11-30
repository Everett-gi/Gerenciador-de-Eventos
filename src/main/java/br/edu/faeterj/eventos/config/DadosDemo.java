package br.edu.faeterj.eventos.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.service.CompartilhamentoService;
import br.edu.faeterj.eventos.service.EventoService;
import br.edu.faeterj.eventos.service.MidiaService;
import br.edu.faeterj.eventos.service.UsuarioService;

/**
 * Dados de demonstração criados na primeira execução (banco vazio) ou com
 * --reset-demo. Só o primeiro administrador entra direto pelo repositório; todo o
 * resto passa pelos services, com as mesmas regras e permissões da interface.
 *
 * Contas (senha de demonstração, não é senha real): admin, autor1, autor2, visu1, visu2.
 * O evento principal de autor1 é compartilhado só com visu1, para provar que visu2 não o vê.
 */
public class DadosDemo
{
   public static final String SENHA_DEMO = "Demo@2026";
   public static final String EVENTO_PRINCIPAL = "Formatura de Engenharia 2026";

   private ContextoAplicacao contexto;

   public DadosDemo(ContextoAplicacao contexto)
   {
      this.contexto = contexto;
   }

   /** Cria tudo numa única transação: ou entra tudo, ou nada. */
   public void carregar()
   {
      contexto.getConexao().emTransacao(() ->
      {
         criarTudo();
         return null;
      });
   }

   private void criarTudo()
   {
      Usuario admin = new Usuario("Administrador do Sistema", "admin", Perfil.ADMINISTRADOR);
      admin.setSenhaHash(contexto.getGeradorHashSenha().gerarHash(senha()));
      admin = contexto.getUsuarioRepository().inserir(admin);

      UsuarioService usuarios = contexto.getUsuarioService();
      Usuario autor1 = usuarios.criar(admin, "Ana Paula Souza", "autor1", Perfil.AUTOR, senha());
      Usuario autor2 = usuarios.criar(admin, "Bruno Lima", "autor2", Perfil.AUTOR, senha());
      Usuario visu1 = usuarios.criar(admin, "Carla Mendes", "visu1", Perfil.VISUALIZADOR, senha());
      Usuario visu2 = usuarios.criar(admin, "Diego Rocha", "visu2", Perfil.VISUALIZADOR, senha());

      EventoService eventos = contexto.getEventoService();
      CompartilhamentoService compartilhamentos = contexto.getCompartilhamentoService();

      Evento formatura = eventos.criar(autor1, EVENTO_PRINCIPAL, "19/12/2026", "Theatro Municipal, Rio de Janeiro",
         "Colação de grau da turma de Engenharia de 2026. Traje social; chegar 30 minutos antes.");
      adicionarMidia(autor1, formatura, "formatura-1.jpg");
      adicionarMidia(autor1, formatura, "formatura-2.png");
      adicionarMidia(autor1, formatura, "formatura-video.mp4");
      compartilhamentos.compartilhar(autor1, formatura.getId(), visu1.getId());

      Evento paraty = eventos.criar(autor1, "Viagem a Paraty", "15/01/2027", "Paraty, RJ",
         "Fim de semana no centro histórico, com passeio de barco pela baía.");
      adicionarMidia(autor1, paraty, "paraty-1.jpg");
      adicionarMidia(autor1, paraty, "paraty-2.jpg");
      compartilhamentos.compartilhar(autor1, paraty.getId(), visu1.getId());
      compartilhamentos.compartilhar(autor1, paraty.getId(), visu2.getId());

      eventos.criar(autor1, "Reunião de planejamento", "05/12/2026", "Sala 204, FAETERJ",
         "Pauta: cronograma da formatura e orçamento da viagem.");

      Evento aniversario = eventos.criar(autor2, "Aniversário da Júlia", "28/02/2027", "Salão de festas, Niterói",
         "Festa surpresa de 10 anos. Não contar para a Júlia!");
      adicionarMidia(autor2, aniversario, "aniversario-1.png");
      compartilhamentos.compartilhar(autor2, aniversario.getId(), visu1.getId());

      eventos.criar(autor2, "Workshop de Java", "10/03/2027", "Laboratório 3", "Introdução a Swing e JDBC com SQLite.");
   }

   private void adicionarMidia(Usuario autor, Evento evento, String recurso)
   {
      MidiaService midias = contexto.getMidiaService();
      midias.adicionar(autor, evento.getId(), recurso, lerRecurso("/demo/" + recurso));
   }

   private static byte[] lerRecurso(String caminho)
   {
      try (InputStream entrada = DadosDemo.class.getResourceAsStream(caminho))
      {
         if (entrada == null)
            throw new IllegalStateException("Recurso de demonstração não encontrado: " + caminho);
         return entrada.readAllBytes();
      }
      catch (IOException e)
      {
         throw new UncheckedIOException(e);
      }
   }

   /** Cada chamada cria um vetor novo, pois os services zeram a senha depois de usar. */
   private static char[] senha()
   {
      return SENHA_DEMO.toCharArray();
   }
}
