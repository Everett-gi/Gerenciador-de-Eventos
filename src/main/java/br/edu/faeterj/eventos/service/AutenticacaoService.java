package br.edu.faeterj.eventos.service;

import java.util.Arrays;
import java.util.Optional;
import java.util.logging.Logger;

import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.RegraNegocioException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.UsuarioRepository;
import br.edu.faeterj.eventos.security.ControleTentativas;
import br.edu.faeterj.eventos.security.GeradorHashSenha;

/**
 * Login. A mensagem de erro é sempre a mesma ("Login ou senha inválidos."),
 * para não revelar se o login existe ou se a conta está inativa. Quando o login
 * não existe, a senha é conferida contra um hash fictício, para o tempo de
 * resposta ficar parecido com o de um login existente.
 */
public class AutenticacaoService
{
   public static final String MENSAGEM_INVALIDO = "Login ou senha inválidos.";
   public static final String MENSAGEM_CAMPOS = "Informe login e senha.";
   public static final String MENSAGEM_BLOQUEIO = "Muitas tentativas sem sucesso. Aguarde alguns minutos e tente de novo.";

   private static final Logger LOG = Logger.getLogger(AutenticacaoService.class.getName());

   private UsuarioRepository usuarios;
   private GeradorHashSenha gerador;
   private ControleTentativas tentativas;
   private String hashFicticio;

   public AutenticacaoService(UsuarioRepository usuarios, GeradorHashSenha gerador, ControleTentativas tentativas)
   {
      this.usuarios = usuarios;
      this.gerador = gerador;
      this.tentativas = tentativas;
   }

   /** Devolve o usuário autenticado; a senha recebida é zerada ao final. */
   public Usuario autenticar(String login, char senha[])
   {
      try
      {
         String loginLimpo = login == null ? "" : login.trim();
         if (loginLimpo.isEmpty() || senha == null || senha.length == 0)
            throw new ValidacaoException(MENSAGEM_CAMPOS);

         if (tentativas.estaBloqueado(loginLimpo))
            throw new RegraNegocioException(MENSAGEM_BLOQUEIO);

         Optional<Usuario> encontrado = usuarios.buscarPorLogin(loginLimpo);
         boolean senhaConfere;
         if (encontrado.isPresent())
            senhaConfere = gerador.verificar(senha, encontrado.get().getSenhaHash());
         else
         {
            gerador.verificar(senha, getHashFicticio());
            senhaConfere = false;
         }

         if (!senhaConfere || !encontrado.get().isAtivo())
         {
            tentativas.registrarFalha(loginLimpo);
            LOG.info("Tentativa de login sem sucesso para o login '" + paraLog(loginLimpo) + "'.");
            throw new ValidacaoException(MENSAGEM_INVALIDO);
         }

         tentativas.registrarSucesso(loginLimpo);
         LOG.info("Login realizado: '" + paraLog(loginLimpo) + "'.");
         return encontrado.get();
      }
      finally
      {
         if (senha != null)
            Arrays.fill(senha, '\0');
      }
   }

   private synchronized String getHashFicticio()
   {
      if (hashFicticio == null)
         hashFicticio = gerador.gerarHash("senha-ficticia-para-tempo-constante".toCharArray());
      return hashFicticio;
   }

   /** Evita quebra de linha no log (injeção de linhas falsas). */
   private static String paraLog(String texto)
   {
      return texto.replaceAll("[\\r\\n\\t]", "_");
   }
}
