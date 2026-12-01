package br.edu.faeterj.eventos.security;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Gera e confere hashes de senha com PBKDF2-HMAC-SHA256 e salt aleatório
 * (recomendação OWASP: 600.000 iterações). Formato gravado no banco:
 * {@code pbkdf2$iteracoes$saltBase64$hashBase64}. A senha nunca é gravada.
 */
public final class GeradorHashSenha
{
   public static final String ALGORITMO = "PBKDF2WithHmacSHA256";
   public static final String PREFIXO = "pbkdf2";
   public static final int TAMANHO_SALT = 16;
   public static final int TAMANHO_HASH_BITS = 256;
   public static final int ITERACOES_PADRAO = 600000;

   /** Teto de iterações aceito na verificação, contra valores absurdos no banco. */
   private static final int ITERACOES_MAXIMAS = 10000000;
   private static final String SEPARADOR = "$";

   private int iteracoes;
   private SecureRandom aleatorio;

   public GeradorHashSenha(int iteracoes)
   {
      if (iteracoes < 1)
         throw new IllegalArgumentException("Número de iterações deve ser positivo.");
      this.iteracoes = iteracoes;
      this.aleatorio = new SecureRandom();
   }

   public int getIteracoes()
   {
      return iteracoes;
   }

   /** Gera o hash de uma senha não vazia, com salt novo a cada chamada. */
   public String gerarHash(char senha[])
   {
      if (senha == null || senha.length == 0)
         throw new IllegalArgumentException("Senha vazia.");

      byte salt[] = new byte[TAMANHO_SALT];
      aleatorio.nextBytes(salt);
      byte hash[] = derivar(senha, salt, iteracoes, TAMANHO_HASH_BITS);
      return PREFIXO + SEPARADOR + iteracoes + SEPARADOR + codificar(salt) + SEPARADOR + codificar(hash);
   }

   /**
    * Confere a senha contra o valor armazenado, usando as iterações e o salt
    * gravados nele. Valores malformados resultam em false, nunca em exceção.
    * A comparação é feita em tempo constante.
    */
   public boolean verificar(char senha[], String armazenado)
   {
      if (senha == null || senha.length == 0 || armazenado == null)
         return false;

      String partes[] = armazenado.split("\\$");
      if (partes.length != 4 || !PREFIXO.equals(partes[0]))
         return false;

      try
      {
         int iteracoesGravadas = Integer.parseInt(partes[1]);
         if (iteracoesGravadas < 1 || iteracoesGravadas > ITERACOES_MAXIMAS)
            return false;

         byte salt[] = Base64.getDecoder().decode(partes[2]);
         byte esperado[] = Base64.getDecoder().decode(partes[3]);
         if (salt.length == 0 || esperado.length == 0)
            return false;

         byte obtido[] = derivar(senha, salt, iteracoesGravadas, esperado.length * 8);
         return MessageDigest.isEqual(esperado, obtido);
      }
      catch (IllegalArgumentException e)
      {
         // número ou Base64 inválido: tratado como senha incorreta
         return false;
      }
   }

   private byte[] derivar(char senha[], byte salt[], int quantidadeIteracoes, int tamanhoBits)
   {
      PBEKeySpec especificacao = new PBEKeySpec(senha, salt, quantidadeIteracoes, tamanhoBits);
      try
      {
         SecretKeyFactory fabrica = SecretKeyFactory.getInstance(ALGORITMO);
         return fabrica.generateSecret(especificacao).getEncoded();
      }
      catch (NoSuchAlgorithmException | InvalidKeySpecException e)
      {
         throw new IllegalStateException("Algoritmo de hash de senha indisponível na JVM.", e);
      }
      finally
      {
         especificacao.clearPassword();
      }
   }

   private static String codificar(byte dados[])
   {
      return Base64.getEncoder().encodeToString(dados);
   }
}
