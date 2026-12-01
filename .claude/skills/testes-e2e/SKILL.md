---
name: testes-e2e
description: Cria e executa testes de ponta a ponta pela interface Swing do Gerenciador de Eventos com AssertJ Swing (*E2E.java, perfil Maven e2e). Use quando pedirem teste de tela, fluxo completo pela interface, "rodar o E2E", encontrar componentes por nome, lidar com diálogos JOptionPane/JFileChooser ou diagnosticar E2E travado.
---

# Testes E2E (AssertJ Swing)

Teste existente: `src/test/java/br/edu/faeterj/eventos/e2e/FluxoCompartilhamentoE2E.java` — autor1 cria evento e anexa imagem,
compartilha com visu1, visu1 vê e abre detalhes, visu2 não vê, autor1 revoga e visu1 perde o acesso. Banco real do SQLite em
`@TempDir` (`BancoTeste.criarContexto`), então o teste não toca nos dados do usuário.

## Tarefas
1. Descrever o cenário em passos de usuário (login -> ação -> verificação -> sair).
2. Confirmar que **todo componente do passo tem `setName`** na view (`Botoes.criar(texto, icone, "botaoXxx")` já define o nome;
   campos, tabelas, listas e rótulos usam `setName("campoXxx")` etc.). Se faltar, acrescentar na view (com o nome em português, camelCase).
3. Criar `XxxE2E.java` em `e2e/` (o sufixo `E2E` é o que o perfil `e2e` executa; `*IT` não deve conter tela).
4. `@BeforeEach`: `BancoTeste.criarContexto(pasta.resolve("dados"))`, `BasicRobot.robotWithNewAwtHierarchy()`, `robo.settings().delayBetweenEvents(40)`,
   criar `TelaLogin` dentro de `GuiActionRunner.execute(() -> { Tema.aplicar(); return new TelaLogin(contexto); })` e `new FrameFixture(robo, login).show()`.
   `@AfterEach`: `robo.cleanUp()`.
5. Localizar janelas por nome: `WindowFinder.findFrame("telaLogin"|"telaPrincipal")`, `WindowFinder.findDialog("dialogoEvento"|"dialogoMidias"|"dialogoCompartilhamento"|"dialogoDetalhes")`, sempre com `.withTimeout(10000).using(robo)`.
6. Localizar componentes: `fixture.button("botaoNovoEvento")`, `textBox("campoNomeEvento")`, `table("tabelaEventos")`, `list("listaMiniaturas")`, `comboBox("comboDisponiveis")`, `label("rotuloNomeDetalhes")`.
7. **Esperar tarefas em segundo plano**: toda ação que usa `Tarefa.executar` (login, salvar, mídias, compartilhar) roda num `SwingWorker`.
   Após o clique, chamar o helper `esperarTarefas()` do teste existente: `Pause.pause(condição Tarefa.emAndamento() == 0, Timeout.timeout(20000))` seguido de `robo.waitForIdle()`.
8. Diálogos de mensagem: `JOptionPaneFinder.findOptionPane().withTimeout(10000).using(robo).okButton().click()` para informação ("OK") e
   `.buttonWithText("Sim").click()` para confirmações (`Mensagens.confirmar`, ex.: revogar acesso).
9. Escolher arquivo: `JFileChooserFinder.findFileChooser().withTimeout(10000).using(robo)`, depois `setCurrentDirectory(pasta)`, `selectFile(arquivo)`, `approve()`.
10. Campo de data (`CampoData`, `JFormattedTextField`): definir o texto com `GuiActionRunner.execute(() -> campo.setText("20/12/2026"))` (ver `definirTexto` no teste).
11. Verificar com AssertJ: `assertThat(nomes(tabela)).contains(...)`/`doesNotContain(...)`, `requireText`, `requireVisible`.
12. Rodar `mvn verify -Pe2e` e conferir os relatórios.

## Pré-condições
- **Precisa de tela e o mouse real é usado**: não mexer no mouse nem no teclado durante a execução; fechar janelas modais e não deixar a máquina bloquear a sessão.
- Sem outra execução do E2E ao mesmo tempo (uma só instância usa a tela/robô).
- Windows/macOS: sessão de usuário aberta. Linux sem tela: `xvfb-run -a mvn verify -Pe2e`.
- JDK 21. O perfil `e2e` já define `-Djava.awt.headless=false`, `-Dsun.java2d.uiScale=1` e os `--add-opens java.desktop/java.awt`, `java.desktop/javax.swing`, `java.base/java.util` necessários ao AssertJ Swing no Java 21 (não repetir à mão).
- Dados de demonstração: `admin`, `autor1`, `autor2`, `visu1`, `visu2`, senha `DadosDemo.SENHA_DEMO` (`Demo@2026`).

## Comandos
```
mvn verify -Pe2e                                    # unitários + integração (headless) + E2E (com tela)
xvfb-run -a mvn verify -Pe2e                        # Linux/WSL sem monitor
```
Para rodar um único E2E sem refazer tudo, use o filtro do Failsafe só se a execução headless não for afetada; o jeito seguro e
reproduzível é `mvn verify -Pe2e` completo (poucos minutos). **Não use `-Dit.test=...` com `-Pe2e`**: o filtro vale também para a
execução headless `integracao`, que então tenta abrir o E2E sem tela (`HeadlessException`).

## Critérios de sucesso
- `BUILD SUCCESS`; em `target/failsafe-reports-e2e/` o teste aparece com `Failures: 0, Errors: 0`.
- O cenário termina com `visu1` sem ver o evento revogado e `visu2` nunca vendo o evento.
- Nenhum diálogo de erro inesperado ("Ocorreu um erro inesperado") apareceu durante o fluxo.
- Nenhum processo Java preso ao final (a janela do teste fecha em `robo.cleanUp()`).

## Coleta de resultados
- `target/failsafe-reports-e2e/*.txt`, `TEST-*.xml` e `failsafe-summary.xml`.
- Cobertura da interface: o JaCoCo do `mvn verify -Pe2e` inclui `view` (sem E2E ela fica quase sem cobertura; skill `cobertura`).
- Capturas de tela para a documentação: `scripts/CapturarTelas.java` (opcional); relatórios copiados por `scripts/verificar-tudo.*`.

## Diagnóstico de falhas
- **`ComponentLookupException: Unable to find component using matcher ... name='x'`:** nome errado ou faltando `setName`; a mensagem lista os componentes visíveis, comparar.
- **Falha logo depois de um clique, mas a tela estava ocupada:** faltou `esperarTarefas()`; o login usa PBKDF2 e demora.
- **`WaitTimedOutError` esperando `Tarefa.emAndamento() == 0`:** havia um diálogo modal aberto dentro do callback da tarefa (a contagem só caía depois do OK). Foi um bug real: `Tarefa` contava como em andamento enquanto o diálogo do callback estava aberto; corrigido decrementando a contagem **antes** de chamar o callback de conclusão. Se reaparecer, ler `Tarefa.executarComErro`.
- **Clique em lugar errado / janela minúscula (HiDPI do Windows):** foi resolvido com `-Dsun.java2d.uiScale=1` no perfil; conferir que o `argLine` do `pom.xml` ainda o contém.
- **`HeadlessException`:** a execução headless pegou o E2E (uso de `-Dit.test` com `-Pe2e`) ou não há tela (Linux: `xvfb-run`).
- **`InaccessibleObjectException`/`IllegalAccessException` do AssertJ Swing:** faltam `--add-opens`; devem estar no `argLine` do perfil e2e.
- **Teste instável (passa e falha):** o mouse foi movido, o `delayBetweenEvents(40)` foi reduzido, ou a espera foi trocada por `Thread.sleep`; usar sempre `Pause.pause`/`waitForIdle`.
- **`JOptionPane` não encontrado:** a mensagem saiu em outro momento; esperar a tarefa antes de procurar, ou aumentar o `withTimeout`.

## Orientações de correção
- Prefira corrigir a causa (nome do componente, espera da tarefa, regra do service) a aumentar timeouts.
- Falha de regra vista pelo E2E deve virar também um teste menor (service ou controller) que a reproduz: o E2E é lento e caro.
- Não colocar lógica de teste na view; só `setName` (sem efeito visual).
- Depois da correção, rodar `mvn verify -Pe2e` inteiro e `mvn verify` (sem tela) para garantir que nada quebrou.
