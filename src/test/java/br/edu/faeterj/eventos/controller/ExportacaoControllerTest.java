package br.edu.faeterj.eventos.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.faeterj.eventos.exception.ValidacaoException;
import br.edu.faeterj.eventos.security.Sessao;
import br.edu.faeterj.eventos.service.ExportacaoService;

/**
 * Revisão final (achado Important 3): um arquivo enorme de outra aplicação (ex.: um campo de
 * texto de centenas de MB) esgotava a memória antes de qualquer checagem e a pessoa via só
 * "Não foi possível concluir a operação". A leitura acontece antes da transação, então nada
 * foi gravado; a mensagem precisa dizer isso.
 */
class ExportacaoControllerTest
{
   @TempDir
   Path pasta;

   @Test
   void importacaoSemMemoriaSuficienteViraMensagemClara() throws Exception
   {
      ExportacaoService servico = mock(ExportacaoService.class);
      when(servico.importar(any(), any(), any())).thenThrow(new OutOfMemoryError("Java heap space"));
      Path arquivo = Files.writeString(pasta.resolve("enorme.json"), "{}");
      ExportacaoController controller = new ExportacaoController(servico, mock(Sessao.class));

      assertThatThrownBy(() -> controller.importar(arquivo))
         .isInstanceOf(ValidacaoException.class)
         .hasMessage(ExportacaoController.SEM_MEMORIA);
   }
}
