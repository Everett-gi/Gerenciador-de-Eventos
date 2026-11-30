package br.edu.faeterj.eventos.repository;

import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Usuario;

/**
 * Persistência de usuários. Não aplica regras de negócio nem permissões:
 * isso é papel do UsuarioService.
 *
 * O hash da senha só é lido em buscarPorLogin (autenticação) e em
 * buscarSenhaHash (troca de senha); as demais consultas devolvem o usuário sem ele.
 */
public interface UsuarioRepository
{
   /** Hash da senha gravado para o usuário, usado só para conferir a senha atual. */
   Optional<String> buscarSenhaHash(int id);

   /** Grava um novo usuário e devolve-o com id e data de criação. */
   Usuario inserir(Usuario usuario);

   /** Atualiza nome, login, perfil e situação (não altera a senha). */
   void atualizar(Usuario usuario);

   void atualizarSenha(int id, String senhaHash);

   void excluir(int id);

   Optional<Usuario> buscarPorId(int id);

   /** Busca pelo login sem diferenciar maiúsculas de minúsculas. */
   Optional<Usuario> buscarPorLogin(String login);

   /** Lista por nome, aplicando os filtros preenchidos. */
   List<Usuario> listar(FiltroUsuario filtro);

   /** Verdadeiro se outro usuário (id diferente de ignorarId) já usa o login. */
   boolean existeLogin(String login, int ignorarId);

   int contarAdministradoresAtivos();

   List<Usuario> listarVisualizadoresAtivos();

   int contar();
}
