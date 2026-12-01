package br.edu.faeterj.eventos.service;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.FiltroUsuario;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.AcessoNegadoException;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.security.GeradorHashSenha;

/**
 * Regras de contas de usuário (guia 7.3). Operações administrativas exigem o
 * perfil Administrador; troca de senha e de nome próprios valem para todos.
 * As senhas chegam como char[] e são zeradas ao final de cada operação.
 *
 * Operações que verificam uma condição e depois gravam (manter um administrador
 * ativo) rodam numa transação IMMEDIATE, sem corrida com outra instância do programa.
 */
public class UsuarioService
{
   public static final int TAMANHO_MINIMO_SENHA = 8;
   public static final int TAMANHO_MAXIMO_SENHA = 128;
   public static final int TAMANHO_MAXIMO_NOME = 100;
   public static final Pattern PADRAO_LOGIN = Pattern.compile("^[A-Za-z0-9._-]{3,30}$");

   static final String LOGIN_DUPLICADO = "Já existe um usuário com este login.";
   public static final String AUTOR_COM_EVENTOS_PERFIL =
      "Este autor possui eventos cadastrados e não pode mudar de perfil. Desative a conta se ele não deve mais usá-la.";
   static final String ULTIMO_ADMINISTRADOR = "É preciso manter pelo menos um administrador ativo.";

   private UsuarioRepository usuarios;
   private EventoRepository eventos;
   private CompartilhamentoRepository compartilhamentos;
   private GeradorHashSenha gerador;
   private AutorizacaoService autorizacao;
   private Conexao conexao;

   public UsuarioService(UsuarioRepository usuarios, EventoRepository eventos,
                         CompartilhamentoRepository compartilhamentos, GeradorHashSenha gerador,
                         AutorizacaoService autorizacao, Conexao conexao)
   {
      this.usuarios = usuarios;
      this.eventos = eventos;
      this.compartilhamentos = compartilhamentos;
      this.gerador = gerador;
      this.autorizacao = autorizacao;
      this.conexao = conexao;
   }

   public List<Usuario> listar(Usuario atual, FiltroUsuario filtro)
   {
      autorizacao.exigirGerenciarUsuarios(atual);
      return usuarios.listar(filtro == null ? new FiltroUsuario() : filtro);
   }

   public Usuario buscar(Usuario atual, int id)
   {
      autorizacao.exigirGerenciarUsuarios(atual);
      return obter(id);
   }

   public Usuario criar(Usuario atual, String nome, String login, Perfil perfil, char senha[])
   {
      try
      {
         autorizacao.exigirGerenciarUsuarios(atual);
         String nomeValido = validarNome(nome);
         String loginValido = validarLogin(login);
         validarPerfil(perfil);
         validarSenha(senha);
         if (usuarios.existeLogin(loginValido, 0))
            throw new ValidacaoException(LOGIN_DUPLICADO);

         Usuario novo = new Usuario(nomeValido, loginValido, perfil);
         novo.setSenhaHash(gerador.gerarHash(senha));
         return usuarios.inserir(novo);
      }
      finally
      {
         limpar(senha);
      }
   }

   public Usuario atualizar(Usuario atual, int id, String nome, String login, Perfil perfil)
   {
      autorizacao.exigirGerenciarUsuarios(atual);
      return conexao.emTransacao(() -> atualizarNaTransacao(atual, id, nome, login, perfil));
   }

   private Usuario atualizarNaTransacao(Usuario atual, int id, String nome, String login, Perfil perfil)
   {
      Usuario usuario = obter(id);
      String nomeValido = validarNome(nome);
      String loginValido = validarLogin(login);
      validarPerfil(perfil);

      if (id == atual.getId() && perfil != usuario.getPerfil())
         throw new RegraNegocioException("Você não pode alterar o seu próprio perfil.");
      if (perfil != Perfil.ADMINISTRADOR)
         garantirOutroAdministrador(usuario);
      if (usuarios.existeLogin(loginValido, id))
         throw new ValidacaoException(LOGIN_DUPLICADO);
      // eventos de um ex-autor ficariam sem dono que os possa gerenciar (guia 7.3)
      if (usuario.getPerfil() == Perfil.AUTOR && perfil != Perfil.AUTOR && eventos.contarDoAutor(id) > 0)
         throw new RegraNegocioException(AUTOR_COM_EVENTOS_PERFIL);
      boolean deixaDeSerVisualizador = usuario.getPerfil() == Perfil.VISUALIZADOR && perfil != Perfil.VISUALIZADOR;

      usuario.setNome(nomeValido);
      usuario.setLogin(loginValido);
      usuario.setPerfil(perfil);
      usuarios.atualizar(usuario);
      // quem deixa de ser visualizador perde os acessos (e não os recupera se voltar ao perfil)
      if (deixaDeSerVisualizador)
         compartilhamentos.removerDoVisualizador(id);
      if (id == atual.getId())
      {
         atual.setNome(nomeValido);
         atual.setLogin(loginValido);
      }
      return usuario;
   }

   public void excluir(Usuario atual, int id)
   {
      autorizacao.exigirGerenciarUsuarios(atual);
      conexao.emTransacao(() ->
      {
         excluirNaTransacao(atual, id);
         return null;
      });
   }

   private void excluirNaTransacao(Usuario atual, int id)
   {
      Usuario usuario = obter(id);
      if (id == atual.getId())
         throw new RegraNegocioException("Você não pode excluir a sua própria conta.");
      garantirOutroAdministrador(usuario);
      // vale para qualquer perfil: um banco antigo pode ter eventos de quem já não é autor
      if (eventos.contarDoAutor(id) > 0)
         throw new RegraNegocioException("Este autor possui eventos cadastrados. Desative a conta em vez de excluí-la.");

      // compartilhamentos de um visualizador saem em cascata no banco
      usuarios.excluir(id);
   }

   public void alterarSituacao(Usuario atual, int id, boolean ativo)
   {
      autorizacao.exigirGerenciarUsuarios(atual);
      conexao.emTransacao(() ->
      {
         alterarSituacaoNaTransacao(atual, id, ativo);
         return null;
      });
   }

   private void alterarSituacaoNaTransacao(Usuario atual, int id, boolean ativo)
   {
      Usuario usuario = obter(id);
      if (!ativo)
      {
         if (id == atual.getId())
            throw new RegraNegocioException("Você não pode desativar a sua própria conta.");
         garantirOutroAdministrador(usuario);
      }
      usuario.setAtivo(ativo);
      usuarios.atualizar(usuario);
   }

   public void redefinirSenha(Usuario atual, int id, char novaSenha[])
   {
      try
      {
         autorizacao.exigirGerenciarUsuarios(atual);
         obter(id);
         validarSenha(novaSenha);
         usuarios.atualizarSenha(id, gerador.gerarHash(novaSenha));
      }
      finally
      {
         limpar(novaSenha);
      }
   }

   public void alterarPropriaSenha(Usuario atual, char senhaAtual[], char novaSenha[])
   {
      try
      {
         if (!autorizacao.podeAlterarPropriaSenha(atual))
            throw new AcessoNegadoException(AutorizacaoService.MENSAGEM_NEGADO);
         String hashGravado = usuarios.buscarSenhaHash(atual.getId())
            .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado."));
         if (!gerador.verificar(senhaAtual, hashGravado))
            throw new ValidacaoException("Senha atual incorreta.");
         validarSenha(novaSenha);
         usuarios.atualizarSenha(atual.getId(), gerador.gerarHash(novaSenha));
      }
      finally
      {
         limpar(senhaAtual);
         limpar(novaSenha);
      }
   }

   public Usuario alterarProprioNome(Usuario atual, String nome)
   {
      if (!autorizacao.podeAlterarPropriaSenha(atual))
         throw new AcessoNegadoException(AutorizacaoService.MENSAGEM_NEGADO);
      String nomeValido = validarNome(nome);
      Usuario gravado = obter(atual.getId());
      gravado.setNome(nomeValido);
      usuarios.atualizar(gravado);
      atual.setNome(nomeValido);
      return gravado;
   }

   /** Impede que a operação deixe o sistema sem nenhum administrador ativo. */
   private void garantirOutroAdministrador(Usuario alvo)
   {
      if (alvo.getPerfil() == Perfil.ADMINISTRADOR && alvo.isAtivo() && usuarios.contarAdministradoresAtivos() <= 1)
         throw new RegraNegocioException(ULTIMO_ADMINISTRADOR);
   }

   private Usuario obter(int id)
   {
      return usuarios.buscarPorId(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado."));
   }

   static String validarNome(String nome)
   {
      String limpo = nome == null ? "" : nome.trim();
      if (limpo.isEmpty())
         throw new ValidacaoException("Informe o nome.");
      if (limpo.length() > TAMANHO_MAXIMO_NOME)
         throw new ValidacaoException("O nome deve ter no máximo " + TAMANHO_MAXIMO_NOME + " caracteres.");
      return limpo;
   }

   static String validarLogin(String login)
   {
      String limpo = login == null ? "" : login.trim();
      if (limpo.isEmpty())
         throw new ValidacaoException("Informe o login.");
      if (!PADRAO_LOGIN.matcher(limpo).matches())
         throw new ValidacaoException("O login deve ter de 3 a 30 caracteres: letras, números, ponto, hífen ou sublinhado.");
      return limpo;
   }

   private static void validarPerfil(Perfil perfil)
   {
      if (perfil == null)
         throw new ValidacaoException("Selecione o perfil.");
   }

   static void validarSenha(char senha[])
   {
      if (senha == null || senha.length < TAMANHO_MINIMO_SENHA)
         throw new ValidacaoException("A senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
      if (senha.length > TAMANHO_MAXIMO_SENHA)
         throw new ValidacaoException("A senha deve ter no máximo " + TAMANHO_MAXIMO_SENHA + " caracteres.");
   }

   private static void limpar(char senha[])
   {
      if (senha != null)
         Arrays.fill(senha, '\0');
   }
}
