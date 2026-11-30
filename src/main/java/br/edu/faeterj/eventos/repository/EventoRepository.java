package br.edu.faeterj.eventos.repository;

import java.util.List;
import java.util.Optional;

import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.FiltroEvento;

/**
 * Persistência de eventos. As consultas preenchem o nome do autor e devolvem
 * os eventos ordenados por data e nome.
 */
public interface EventoRepository
{
   Evento inserir(Evento evento);

   /** Atualiza nome, data, local e descrição; o autor nunca muda. */
   void atualizar(Evento evento);

   /** Exclui o evento; mídias e compartilhamentos saem em cascata. */
   void excluir(int id);

   Optional<Evento> buscarPorId(int id);

   List<Evento> listarDoAutor(int autorId, FiltroEvento filtro);

   /** Eventos compartilhados com o visualizador (o filtro "autor" busca no nome do autor). */
   List<Evento> listarCompartilhadosCom(int visualizadorId, FiltroEvento filtro);

   int contarDoAutor(int autorId);
}
