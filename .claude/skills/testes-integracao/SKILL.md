---
name: testes-integracao
description: Cria e executa testes de integração (*IT.java, Failsafe) do Gerenciador de Eventos com SQLite real em pasta temporária (@TempDir), cobrindo repositórios JDBC, cascatas, BLOB de mídia íntegro por SHA-256, controllers e exportação/importação. Use quando o teste precisar de banco real, SQL novo, transação, cascata ou fluxo service+repository.
---

# Testes de integração (SQLite temporário)

Banco sempre em `@TempDir`, nunca em `~/.gerenciador-eventos`. Apoio em `src/test/java/.../support/`:
`BancoTeste.criarConexao(pasta)` (conexão com schema aplicado), `BancoTeste.criarContexto(pasta)`
(aplicação completa sem tela, já com os dados de demonstração) e `BancoTeste.ITERACOES_TESTE` (1000 iterações de PBKDF2 para ser rápido).
Exemplos: `JdbcEventoRepositoryIT`, `JdbcMidiaRepositoryIT`, `JdbcUsuarioRepositoryIT`, `JdbcCompartilhamentoRepositoryIT`,
`ConexaoIT`, `InicializadorBancoIT`, `DadosDemoIT`, `ControllersIT`, `ExportacaoServiceIT`, `CaixaPretaIT`.

## Tarefas
1. Decidir o nível: repository isolado (`BancoTeste.criarConexao`) ou pilha completa por controllers (`BancoTeste.criarContexto`).
2. Criar a classe `XxxIT` (o sufixo `IT` é o que o Failsafe executa) com `@TempDir Path pasta;` e `@BeforeEach`.
3. Para repository: inserir dados pelas próprias interfaces (ex.: `JdbcUsuarioRepository` -> `JdbcEventoRepository`), pois a chave estrangeira está ligada (`ConexaoIT#foreignKeysLigadas`).
4. Testar: CRUD com persistência real; filtros (`filtrosPorNomeDatasELocal`, curinga literal em `filtroComCuringasELiteral`);
   **cascata** (`excluirEventoApagaMidiasECompartilhamentos`); chave composta de compartilhamento (duplicado rejeitado);
   transação (commit persiste, erro desfaz: `ConexaoIT#commitPersiste`, `ExportacaoServiceIT#erroEmQualquerEventoDesfazAImportacaoInteira`).
5. Mídia: gravar bytes conhecidos (ex.: 5 MB em `JdbcMidiaRepositoryIT#blobIntegroDeCincoMegabytes`), ler de volta e comparar o **SHA-256**
   (`MessageDigest.getInstance("SHA-256")`; padrão de `DadosDemoIT#sha256`) além do tamanho.
6. Exportação/importação: exportar de um contexto e importar noutro `@TempDir` (`jsonExportadoEImportadoNoutroBanco`, `binarioExportadoEImportadoNoutroBanco`) e comparar registros e hashes.
7. Fluxos por controller: `app.getLoginController().entrar("autor1", "Demo@2026".toCharArray())`, depois `getEventoController()`, `getCompartilhamentoController()` etc.
8. Rodar vermelho -> verde -> suíte inteira.

## Pré-condições
- `mvn -q compile` verde; `mvn test` verde (unitários antes dos de integração).
- Não precisa de tela: o Failsafe padrão roda com `-Djava.awt.headless=true`.
- Dados de demonstração (`config/DadosDemo`): contas `admin`, `autor1`, `autor2`, `visu1`, `visu2`, senha `Demo@2026`; evento
  "Formatura de Engenharia 2026" compartilhado só com `visu1`. Um teste que precisa de banco "limpo" deve usar `criarConexao` (sem demo).
- Nenhum teste usa o banco real do usuário nem a rede.

## Comandos
```
mvn verify                                           # unitários + integração (padrão *IT) + JaCoCo
mvn verify -Dit.test=JdbcEventoRepositoryIT          # uma classe de integração
mvn verify -Dit.test=JdbcEventoRepositoryIT#excluirEventoApagaMidiasECompartilhamentos
mvn verify -Dit.test='Jdbc*IT'                       # padrão
```
Atenção: `-Dit.test` vale para **todas** as execuções do Failsafe. Sem `-Pe2e` só existe a execução `integracao` (headless), então
é seguro. **Nunca combine `-Dit.test=...` com `-Pe2e`**: a execução headless passaria a rodar o `*E2E` e falharia com `HeadlessException`
(já aconteceu neste projeto). Para só integração use o padrão `*IT` (por exemplo `-Dit.test='*IT'`), que não casa com `FluxoCompartilhamentoE2E`.

## Critérios de sucesso
- `BUILD SUCCESS`; relatório do Failsafe com `Failures: 0, Errors: 0`.
- Cascata comprovada (contagem de mídias e compartilhamentos zerada após excluir o evento).
- SHA-256 do BLOB lido igual ao do arquivo gravado; tamanho igual.
- Após falha numa transação, o banco volta ao estado anterior (contagem igual à inicial).
- Cada teste é independente (nada depende da ordem) e termina sem deixar arquivos fora do `@TempDir`.

## Coleta de resultados
- `target/failsafe-reports/*.txt` e `TEST-*.xml` (por método); `target/failsafe-reports/failsafe-summary.xml` (totais).
- Cobertura do repository no `target/site/jacoco/` (pacote `repository.jdbc`).
- `scripts/verificar-tudo.*` copia para `docs/relatorios/testes/`.

## Diagnóstico de falhas
- **`SQLITE_CONSTRAINT_FOREIGNKEY`:** inseriu filho antes do pai (evento sem autor); criar o usuário primeiro.
- **`SQLITE_BUSY`/`database is locked`:** conexão anterior não fechada no mesmo `@TempDir`; usar `try-with-resources` ou o `Conexao.emTransacao`.
- **`AccessDeniedException`/`DirectoryNotEmptyException` ao limpar o `@TempDir` (Windows):** arquivo do banco ou temporário de vídeo ainda aberto; fechar streams e conexão antes do fim do teste.
- **Hash diferente:** algum passo reencodou o conteúdo (Base64, imagem); comparar bytes brutos e conferir onde a mídia foi tocada (`GeradorMiniatura` só gera a miniatura).
- **Teste lento (segundos):** usou `new GeradorHashSenha()` padrão em vez das 1000 iterações de `BancoTeste`.
- **`NaoEncontradoException` inesperada:** o usuário logado não tem acesso (regra de visibilidade); entrar com o autor dono do evento.
- **`HeadlessException` num `*IT`:** classe de interface foi apanhada pelo padrão; ver aviso do `-Dit.test` acima.

## Orientações de correção
- Bug de SQL: corrigir no `repository/jdbc` com `PreparedStatement` e `UtilSql`; nunca concatenar valor. Manter o teste que o provou.
- Bug de cascata: ajustar `ON DELETE CASCADE` no `schema.sql` e testar com banco novo (`InicializadorBancoIT`).
- Transação: leitura e escrita dependentes devem estar na mesma `conexao.emTransacao` (ver `CompartilhamentoService.compartilhar`).
- Depois de corrigir, rodar `mvn verify` completo (a suíte inteira, não só a classe).
