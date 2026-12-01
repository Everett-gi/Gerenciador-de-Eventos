package br.edu.faeterj.eventos.support;

import java.util.Arrays;
import java.util.Random;

/**
 * Gera versões corrompidas de um arquivo para os testes de fuzzing: troca de bits e de bytes,
 * corte, remoção, inserção de lixo e duplicação de trechos. A semente é fixa por iteração, então
 * qualquer falha pode ser reproduzida pelo número da iteração.
 */
public final class Mutacoes
{
   private Mutacoes()
   {
   }

   public static byte[] mutar(byte original[], long semente)
   {
      Random sorteio = new Random(semente);
      byte dados[] = original.clone();
      int operacoes = 1 + sorteio.nextInt(4);
      for (int i = 0; i < operacoes && dados.length > 0; i++)
         dados = mutarUmaVez(dados, sorteio);
      return dados;
   }

   private static byte[] mutarUmaVez(byte dados[], Random sorteio)
   {
      int posicao = sorteio.nextInt(dados.length);
      switch (sorteio.nextInt(7))
      {
         case 0:
            dados[posicao] ^= (byte) (1 << sorteio.nextInt(8));
            return dados;
         case 1:
            dados[posicao] = (byte) sorteio.nextInt(256);
            return dados;
         case 2:
            return Arrays.copyOf(dados, posicao);
         case 3:
         {
            int fim = Math.min(dados.length, posicao + 1 + sorteio.nextInt(64));
            byte menor[] = new byte[dados.length - (fim - posicao)];
            System.arraycopy(dados, 0, menor, 0, posicao);
            System.arraycopy(dados, fim, menor, posicao, dados.length - fim);
            return menor;
         }
         case 4:
         {
            byte lixo[] = new byte[1 + sorteio.nextInt(32)];
            sorteio.nextBytes(lixo);
            return inserir(dados, posicao, lixo);
         }
         case 5:
         {
            int tamanho = Math.min(dados.length - posicao, 1 + sorteio.nextInt(128));
            return inserir(dados, posicao, Arrays.copyOfRange(dados, posicao, posicao + tamanho));
         }
         default:
         {
            // valores extremos onde costuma haver contadores e tamanhos
            byte extremo = sorteio.nextBoolean() ? (byte) 0xFF : (byte) 0x7F;
            for (int i = posicao; i < Math.min(dados.length, posicao + 4); i++)
               dados[i] = extremo;
            return dados;
         }
      }
   }

   private static byte[] inserir(byte dados[], int posicao, byte trecho[])
   {
      byte maior[] = new byte[dados.length + trecho.length];
      System.arraycopy(dados, 0, maior, 0, posicao);
      System.arraycopy(trecho, 0, maior, posicao, trecho.length);
      System.arraycopy(dados, posicao, maior, posicao + trecho.length, dados.length - posicao);
      return maior;
   }
}
