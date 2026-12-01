---
name: nova-funcionalidade-camadas
description: Acrescenta uma funcionalidade ao Gerenciador de Eventos passando por todas as camadas (entity, repository, repository/jdbc, service com autorização e validação, controller, view Swing) no estilo do professor e com TDD. Use sempre que o pedido for "criar/adicionar/implementar" uma operação, campo, tela, botão ou regra nova neste projeto, mesmo que o usuário não cite camadas.
---

# Nova funcionalidade em todas as camadas

Fluxo que o projeto exige: `entity` -> `repository` (interface) -> `repository/jdbc` (único lugar com SQL) ->
`service` (validação, regra e autorização) -> `controller` -> `view`. Montagem em `config/ContextoAplicacao`.
O modelo de referência é "compartilhar evento": `CompartilhamentoRepository`, `JdbcCompartilhamentoRepository`,
`CompartilhamentoService`, `CompartilhamentoController`, `DialogoCompartilhamento`.

## Tarefas
1. Escrever em 3 linhas o que muda e **quem pode fazer** (Administrador, Autor, Visualizador; PDF 2.4). Se a regra de
   permissão for nova, ela entra em `AutorizacaoService` (métodos `podeXxx` e `exigirXxx`), nunca na tela.
2. **Teste vermelho antes do código** (TDD): primeiro `XxxServiceTest` (Mockito) com as regras e a autorização;
   depois `JdbcXxxRepositoryIT` ou um cenário em `ControllersIT` quando houver SQL. Rodar e ver FALHAR pelo motivo certo.
3. `entity`: classe com atributos `private` e get/set (sem lógica de persistência).
4. `repository`: acrescentar o método na interface (ex.: `EventoRepository`) e implementar em `repository/jdbc/JdbcXxxRepository`
   com `PreparedStatement`; filtro de texto com `UtilSql.padraoContem(...)` + `UtilSql.LIKE` (`LIKE ? ESCAPE '\'`).
   Se a tabela/coluna for nova, alterar `src/main/resources/db/schema.sql` (aplicado por `InicializadorBanco`) e `DadosDemo` se a demonstração precisar.
5. `service`: método público com o usuário como primeiro parâmetro (`Usuario atual`). Ordem obrigatória:
   **autorização -> validação -> acesso a dados**. Escritas que leem e gravam dependem de `conexao.emTransacao(...)`.
   Evento que o usuário não pode ver -> `NaoEncontradoException` com `EventoService.NAO_ENCONTRADO` ("Evento não encontrado.").
6. `controller`: pega `sessao.getUsuario()` e chama o service; nenhuma regra, nenhum SQL (ver `CompartilhamentoController`).
7. `config/ContextoAplicacao`: criar o repository/service/controller no construtor e expor `getXxxController()`.
8. `view`: componente em `view/` usando `view/componentes` (`Botoes.criar/primario/perigo`, `Icones`, `Mensagens`,
   `Tarefa.executar`, `Formulario`, `CampoData`, `ModeloTabela`, `PainelMiniaturas`). **Todo componente que o E2E usa recebe `setName`.**
9. Se a tela mudou, acrescentar ou ajustar o passo no E2E (skill `testes-e2e`) e a linha no caixa-preta (skill `caixa-preta`).
10. Registrar em `docs/uso-ia/registro.md` (data, modelo, tarefa, resultado, correção).

## Pré-condições
- `mvn -q compile` passando antes de começar (senão não se sabe de quem é o erro).
- Ler `CLAUDE.md` (regras invioláveis) e o plano em `docs/superpowers/plans/`.
- Estilo do professor: 3 espaços, chaves de classe/método/bloco em linha própria (Allman), nomes em português sem
  acento, vetores `tipo nome[]`, strings com `equals`, sem `System.out` nem `printStackTrace` (log por `java.util.logging`).
- Mensagens ao usuário em português, com acento, claras e sem detalhe técnico (ver `Mensagens.ERRO_INESPERADO`).

## Comandos
```
mvn -q compile                                   # compila (o hook .claude/hooks/compilar-apos-edicao.sh também roda após cada edição)
mvn test -Dtest=EventoServiceTest                # vermelho/verde rápido do service
mvn verify -Dit.test=JdbcEventoRepositoryIT      # repository com SQLite temporário (veja a skill testes-integracao)
mvn verify                                       # tudo, com JaCoCo; obrigatório antes de dizer "pronto"
git grep -nE "System\.out|printStackTrace" -- src/main     # deve ficar vazio
git grep -nE "(Statement|executeQuery|executeUpdate)" -- src/main/java/br/edu/faeterj/eventos/view src/main/java/br/edu/faeterj/eventos/controller src/main/java/br/edu/faeterj/eventos/service   # deve ficar vazio (SQL só no repository/jdbc)
```

## Critérios de sucesso
- O teste novo falhou antes e passa depois (guardar a saída das duas execuções).
- `mvn verify` termina com `BUILD SUCCESS`; nenhum teste anterior quebrou.
- Há teste para: caminho feliz, cada validação, e a **negação por perfil** (admin, outro autor, visualizador sem acesso).
- Os greps acima não retornam nada; nenhuma regra de negócio na view.
- `AutorizacaoServiceTest` (matriz) atualizado se surgiu operação nova.

## Coleta de resultados
- Saída de `mvn test -Dtest=...` antes (vermelho) e depois (verde); relatório em `target/surefire-reports/*.txt`.
- `mvn verify` completo: `target/surefire-reports`, `target/failsafe-reports`, `target/site/jacoco/index.html`.
- Linha nova em `docs/uso-ia/registro.md` e, se aplicável, em `docs/testes/caixa-preta.md`.

## Diagnóstico de falhas
- **Teste verde sem ter escrito código:** o teste não testa nada (mock devolve o que o assert espera). Quebrar de propósito a regra e ver falhar.
- **`NullPointerException` num service testado com mock:** faltou `when(repositorio.buscarPorId(...))` ou a `TransacaoDireta` (`new UsuarioService(..., transacao.getConexao())`).
- **Visualizador/admin consegue a operação:** o service não chamou `autorizacao.exigir...` antes do repository, ou o teste só cobre o Autor.
- **`SQLException: no such column` / `no such table`:** `schema.sql` não foi atualizado; os ITs recriam o banco em `@TempDir`, então o erro é real.
- **Tela mostra "Ocorreu um erro inesperado":** exceção que não é `AplicacaoException`; ler `~/.gerenciador-eventos/logs`.
- **E2E não acha o componente:** faltou `setName` ou o nome mudou (`WindowFinder`/`fixture.button("nome")` usam o nome).

## Orientações de correção
- Corrigir na camada certa: permissão no `AutorizacaoService`/service, SQL no `repository/jdbc`, texto/layout na view. Nunca "esconder o botão" como única defesa.
- Para cada defeito, primeiro um teste que reproduz (vermelho), depois a correção (verde), depois `mvn verify`.
- Se o hook de compilação acusar erro, corrigir antes de seguir: ele aponta o arquivo e a linha.
- Mudança de estilo: não reformatar arquivos inteiros; acompanhar o estilo do trecho vizinho.
