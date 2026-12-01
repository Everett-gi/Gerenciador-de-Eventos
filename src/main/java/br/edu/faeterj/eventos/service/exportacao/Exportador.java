package br.edu.faeterj.eventos.service.exportacao;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Formato de exportação/importação de eventos. O ExportacaoService recebe um
 * Exportador sem saber qual é (como o laço que chamava mostrar() sem saber a
 * forma): JSON em texto ou binário próprio.
 *
 * O arquivo importado é entrada não confiável: qualquer problema de estrutura
 * resulta em ValidacaoException com {@link #ARQUIVO_INVALIDO}.
 */
public interface Exportador
{
   String ARQUIVO_INVALIDO = "Arquivo de importação inválido ou corrompido.";
   String ARQUIVO_GRANDE = "O arquivo de importação passa do limite de 1 GB.";
   String MIDIAS_DEMAIS = "As mídias do arquivo passam do limite total de 512 MB por importação.";
   long TAMANHO_MAXIMO_ARQUIVO = 1L * 1024 * 1024 * 1024;
   /** Teto da soma das mídias de uma importação, para não esgotar a memória (a importação é atômica). */
   long MAXIMO_BYTES_MIDIAS = 512L * 1024 * 1024;
   /** Limites do arquivo inteiro (não por evento), para a memória ficar limitada mesmo com arquivo hostil. */
   int MAXIMO_EVENTOS = 10000;
   int MAXIMO_MIDIAS_POR_EVENTO = 1000;
   int MAXIMO_MIDIAS = 10000;
   int MAXIMO_COMPARTILHAMENTOS = 10000;
   /** Tamanho máximo de cada texto do arquivo (nome, local, data, login, nome de arquivo, MIME, hash). */
   int MAXIMO_TEXTO = 255;
   /** Igual ao limite da descrição no cadastro (EventoService.TAMANHO_MAXIMO_DESCRICAO). */
   int MAXIMO_DESCRICAO = 2000;

   /** Grava os eventos na saída; não fecha a saída. */
   void exportar(List<EventoExportado> eventos, OutputStream saida) throws IOException;

   /** Lê e valida a estrutura do arquivo; as regras de negócio ficam no service. */
   List<EventoExportado> importar(InputStream entrada) throws IOException;

   /** Extensão do arquivo, sem ponto. */
   String getExtensao();

   /** Descrição para o seletor de arquivos. */
   String getDescricao();
}
