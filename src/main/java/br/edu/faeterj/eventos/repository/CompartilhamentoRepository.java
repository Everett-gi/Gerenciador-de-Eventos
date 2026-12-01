package br.edu.faeterj.eventos.repository;

import java.util.List;

import br.edu.faeterj.eventos.entity.Compartilhamento;

/**
 * Persistência dos compartilhamentos (evento, visualizador). A chave composta
 * no banco impede duplicidade mesmo que uma checagem falhe.
 */
public interface CompartilhamentoRepository
{
   void inserir(int eventoId, int visualizadorId);

   /** Remove o compartilhamento; devolve false se ele não existia. */
   boolean remover(int eventoId, int visualizadorId);

   boolean existe(int eventoId, int visualizadorId);

   /** Remove todos os acessos recebidos pelo visualizador; devolve quantos eram. */
   int removerDoVisualizador(int visualizadorId);

   /** Visualizadores com acesso ao evento, com nome e login, ordenados por nome. */
   List<Compartilhamento> listarDoEvento(int eventoId);
}
