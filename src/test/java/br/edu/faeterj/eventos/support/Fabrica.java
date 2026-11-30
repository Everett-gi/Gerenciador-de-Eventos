package br.edu.faeterj.eventos.support;

import java.time.LocalDate;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;

/**
 * Cria registros de apoio direto pelos repositórios (sem regras de serviço),
 * para os testes de integração montarem cenários com pouco código.
 */
public final class Fabrica
{
   private Fabrica()
   {
   }

   public static Usuario usuario(UsuarioRepository repositorio, String nome, String login, Perfil perfil)
   {
      Usuario usuario = new Usuario(nome, login, perfil);
      usuario.setSenhaHash("pbkdf2$1$AAAA$AAAA");
      return repositorio.inserir(usuario);
   }

   public static Evento evento(EventoRepository repositorio, int autorId, String nome, String dataIso, String local)
   {
      return repositorio.inserir(new Evento(nome, LocalDate.parse(dataIso), local, "Descrição de " + nome, autorId));
   }
}
