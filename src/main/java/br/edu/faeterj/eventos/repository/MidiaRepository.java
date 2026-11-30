package br.edu.faeterj.eventos.repository;

import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.entity.Midia;

/**
 * Persistência de mídias. Os dados descritivos ficam na tabela midia e o
 * conteúdo binário em midia_conteudo, lido só quando pedido.
 */
public interface MidiaRepository
{
   /** Grava os dados e o conteúdo na mesma transação; devolve a mídia com id. */
   Midia inserir(Midia midia, byte conteudo[]);

   /** Mídias do evento com miniatura, sem o conteúdo binário. */
   List<Midia> listarDoEvento(int eventoId);

   Optional<Midia> buscarPorId(int id);

   Optional<byte[]> buscarConteudo(int midiaId);

   void excluir(int id);
}
