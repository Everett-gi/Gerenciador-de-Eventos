---
name: diagnostico-falhas
description: Diagnostica e corrige falhas de build e de teste do Gerenciador de Eventos lendo os relatórios do Surefire e do Failsafe (*.txt e TEST-*.xml), achando a causa (não o sintoma), reproduzindo com um teste que falha, corrigindo e rodando a suíte inteira. Use sempre que mvn test/verify falhar, um teste ficar instável, o E2E travar ou o build empacotar errado, antes de mexer no código.
---

# Diagnóstico de falhas

Regra do projeto: corrigir a **causa**, com um teste que a reproduz, e só declarar pronto com a suíte inteira verde (`mvn verify`).
Não "consertar" o teste para passar nem aumentar timeout sem entender.

## Tarefas
1. Reproduzir: rodar o comando que falhou e guardar a saída (`mvn verify 2>&1 | tee saida.txt`).
2. Localizar a falha nos relatórios, do mais legível ao mais detalhado:
   - resumo: `target/surefire-reports/*.txt` (unitários), `target/failsafe-reports/*.txt` (integração), `target/failsafe-reports-e2e/*.txt` (E2E);
   - detalhe por método (tempo, stack completo, saída padrão): `TEST-*.xml` na mesma pasta; totais em `failsafe-summary.xml`.
   ```
   grep -lE "FAILURE|ERROR" target/surefire-reports/*.txt target/failsafe-reports/*.txt target/failsafe-reports-e2e/*.txt
   grep -nE "<testcase|<failure|<error" target/failsafe-reports/TEST-*.xml | grep -B1 -E "<failure|<error"
   ```
3. Ler a **primeira** exceção e a primeira linha do stack em `br.edu.faeterj.eventos` (as seguintes costumam ser consequência). Distinguir:
   falha de asserção (comportamento), erro (exceção inesperada), erro de ambiente (tela, porta, arquivo preso), erro de build (plugin).
4. Formular a hipótese de causa e confirmar com um **teste mínimo que falha** (unitário se possível; senão IT).
5. Corrigir na causa; ver o teste mínimo passar.
6. Rodar a suíte inteira (`mvn verify`; e `mvn verify -Pe2e` se mexeu em tela ou em `Tarefa`) para garantir que não quebrou outra coisa.
7. Registrar causa e correção em `docs/uso-ia/registro.md`.

## Pré-condições
- Saída completa do comando que falhou (não só a última linha) e os relatórios de `target/` **da execução que falhou** (não rodar `mvn clean` antes de ler).
- Árvore git limpa ou conhecida (`git status`, `git diff`) para saber o que mudou desde o último verde.
- Para falhas de tela: ninguém usando o mouse; para falhas de empacotamento: JDK 21 e Maven (`mvn -v`).

## Comandos
```
mvn -q compile                                  # erro de compilação aparece sem ruído
mvn test -Dtest=NomeDaClasse#metodo             # reproduz um unitário
mvn verify -Dit.test=NomeDaClasseIT#metodo      # reproduz um de integração (NUNCA junto de -Pe2e)
mvn verify -Pe2e                                # E2E (tela)
mvn -X verify 2>&1 | tee debug.txt              # depuração do Maven (plugin/classpath)
git log --oneline -10 ; git diff HEAD~1 --stat  # o que mudou desde o verde anterior
```

## Critérios de sucesso
- Existe um teste que falhava pela causa real e agora passa.
- `mvn verify` completo termina com `BUILD SUCCESS` (e `-Pe2e` quando tela/`Tarefa` foram tocadas).
- Nenhum teste foi desabilitado, relaxado ou teve timeout aumentado sem explicação.
- Causa, sintoma e correção estão no registro de IA.

## Coleta de resultados
- Saída antes/depois (`Tests run: ... Failures: ...`).
- Arquivos `target/surefire-reports`, `target/failsafe-reports`, `target/failsafe-reports-e2e` da falha original (copiar trecho para o registro).
- Commit com mensagem `fix: <causa>` e o teste que a prova.

## Diagnóstico de falhas (problemas reais já vistos neste projeto)
| Sintoma | Causa | Como foi resolvido |
|---|---|---|
| `LogTest` falhava ao comparar o nível do log com "SEVERE" | A JVM traduz o nome do nível conforme o idioma (**"GRAVE"** no pt-BR) | Teste passou a comparar `Level`, não texto; o `argLine` de teste fixa `-Duser.language=pt -Duser.country=BR` para ser determinístico |
| `HeadlessException` num teste que "só devia ser de integração" | `-Dit.test=...` com `-Pe2e` vale também para a execução headless do Failsafe, que então tentou rodar o `*E2E` sem tela | Nunca combinar `-Dit.test` com `-Pe2e`; para só integração usar o padrão `*IT`; E2E só pelo perfil `e2e` (execução própria, `failsafe-reports-e2e`) |
| E2E esperava `Tarefa.emAndamento() == 0` e estourava o tempo | `Tarefa` ainda contava a tarefa como em andamento enquanto um diálogo modal aberto pelo callback de conclusão esperava o "OK" | Em `Tarefa.executarComErro`, `done()` reabilita a tela e **decrementa** a contagem antes de chamar `aoConcluir`/`aoFalhar` |
| Aviso de classes sobrepostas / JAR enorme ao empacotar | O `maven-shade-plugin` reprocessava o JAR já sombreado de uma execução anterior | `forceCreation` no `maven-jar-plugin` (o JAR é recriado limpo antes do shade) |
| `UnknownStyleException` ao abrir a tela (FlatLaf) | Chave de estilo inexistente em `putClientProperty(FlatClientProperties.STYLE, "...") (ver `Botoes`)` (ex.: propriedade que a versão do FlatLaf não conhece) | Usar só chaves da versão do FlatLaf do `pom.xml`; confirmar na documentação da versão; o `ComponentesTest`/E2E abrem a tela e pegam o erro |

Outras causas frequentes:
- **Falha só no Windows ao limpar `@TempDir`:** arquivo (banco, vídeo temporário) ainda aberto; fechar streams/conexão.
- **`ComponentLookupException` no E2E:** faltou `setName` (skill `testes-e2e`).
- **`UnnecessaryStubbingException` do Mockito:** stub não usado; ver skill `testes-unitarios`.
- **Teste passa sozinho e falha na suíte:** estado estático (`Mensagens`, `Log`) ou ordem; isolar e resetar.
- **Erro de compilação após edição:** o hook `.claude/hooks/compilar-apos-edicao.sh` já mostra o arquivo e a linha; corrigir antes de rodar testes.

## Orientações de correção
- Ir da **causa** ao código: o stack aponta onde estourou, não necessariamente onde nasceu o erro (ex.: regra de permissão ausente no service, não na tela).
- Primeiro o teste vermelho que reproduz, depois a correção mínima, depois a suíte inteira.
- Teste instável: eliminar a causa da corrida (esperar condição com `Pause.pause`, relógio injetado), não repetir até passar.
- Falha de ambiente (tela, porta, arquivo): documentar a pré-condição na skill correspondente em vez de contornar no código.
- Se a causa for uma dependência/plugin, conferir a versão real no Maven Central antes de trocar; não inventar versão.
