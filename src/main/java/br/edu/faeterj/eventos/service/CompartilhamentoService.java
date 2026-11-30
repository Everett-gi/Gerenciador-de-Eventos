package br.edu.faeterj.eventos.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.edu.faeterj.eventos.config.Conexao;
import br.edu.faeterj.eventos.entity.Compartilhamento;
import br.edu.faeterj.eventos.entity.Evento;
import br.edu.faeterj.eventos.entity.Perfil;
import br.edu.faeterj.eventos.entity.Usuario;
import br.edu.faeterj.eventos.exception.NaoEncontradoException;
import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.repository.CompartilhamentoRepository;
import br.edu.faeterj.eventos.repository.EventoRepository;
import br.edu.faeterj.eventos.repository.UsuarioRepository;

/**
 * Compartilhamento e revogação (guia 7.5). Só o autor dono do evento concede ou
 * revoga acesso, e só para visualizadores ativos. A duplicidade é barrada aqui
 * e também pela chave primária composta no banco. A conferência do destinatário e
 * a gravação ficam na mesma transação IMMEDIATE (sem corrida com outra instância).
 */
public class CompartilhamentoService
{
   static final String SO_VISUALIZADORES = "Só é possível compartilhar com visualizadores ativos.";

   private CompartilhamentoRepository compartilhamentos;
   private EventoRepository eventos;
   private UsuarioRepository usuarios;
   private AutorizacaoService autorizacao;
   private Conexao conexao;

   public CompartilhamentoService(CompartilhamentoRepository compartilhamentos, EventoRepository eventos,
                                  UsuarioRepository usuarios, AutorizacaoService autorizacao, Conexao conexao)
   {
      this.compartilhamentos = compartilhamentos;
      this.eventos = eventos;
      this.usuarios = usuarios;
      this.autorizacao = autorizacao;
      this.conexao = conexao;
   }

   public void compartilhar(Usuario atual, int eventoId, int visualizadorId)
   {
      conexao.emTransacao(() ->
      {
         compartilharNaTransacao(atual, eventoId, visualizadorId);
         return null;
      });
   }

   private void compartilharNaTransacao(Usuario atual, int eventoId, int visualizadorId)
   {
      exigirDono(atual, eventoId);
      Usuario destino = usuarios.buscarPorId(visualizadorId).orElse(null);
      if (destino == null || destino.getPerfil() != Perfil.VISUALIZADOR || !destino.isAtivo())
         throw new ValidacaoException(SO_VISUALIZADORES);
      if (compartilhamentos.existe(eventoId, visualizadorId))
         throw new ValidacaoException("Este evento já está compartilhado com esse usuário.");
      compartilhamentos.inserir(eventoId, visualizadorId);
   }

   /** Remove o acesso; como nada é guardado em cache, vale na próxima consulta do visualizador. */
   public void revogar(Usuario atual, int eventoId, int visualizadorId)
   {
      exigirDono(atual, eventoId);
      if (!compartilhamentos.remover(eventoId, visualizadorId))
         throw new NaoEncontradoException("Compartilhamento não encontrado.");
   }

   /** Quem tem acesso ao evento (consulta do autor, guia 7.5). */
   public List<Compartilhamento> listar(Usuario atual, int eventoId)
   {
      exigirDono(atual, eventoId);
      return compartilhamentos.listarDoEvento(eventoId);
   }

   /** Visualizadores ativos que ainda não receberam o evento. */
   public List<Usuario> listarDisponiveis(Usuario atual, int eventoId)
   {
      exigirDono(atual, eventoId);
      Set<Integer> comAcesso = new HashSet<>();
      for (Compartilhamento compartilhamento : compartilhamentos.listarDoEvento(eventoId))
         comAcesso.add(compartilhamento.getVisualizadorId());

      List<Usuario> disponiveis = new ArrayList<>();
      for (Usuario visualizador : usuarios.listarVisualizadoresAtivos())
      {
         if (!comAcesso.contains(visualizador.getId()))
            disponiveis.add(visualizador);
      }
      return disponiveis;
   }

   private Evento exigirDono(Usuario atual, int eventoId)
   {
      Evento evento = eventos.buscarPorId(eventoId).orElse(null);
      if (!autorizacao.podeAlterarEvento(atual, evento))
         throw new NaoEncontradoException(EventoService.NAO_ENCONTRADO);
      return evento;
   }
}
