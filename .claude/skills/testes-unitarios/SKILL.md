---
name: testes-unitarios
description: Cria e executa testes unitários (JUnit 5 + Mockito, sufixo *Test.java, Surefire) dos services, segurança e componentes do Gerenciador de Eventos, com repositórios simulados. Use quando pedirem teste unitário, mock, cobertura de regra de negócio, "testar o service X" ou ao validar uma regra nova antes de implementá-la.
---

# Testes unitários (Service com Mockito)

Os services são testados sem banco: repositórios viram `mock(...)`, e a transação vira `support/TransacaoDireta`.
Exemplos reais: `UsuarioServiceTest`, `EventoServiceTest`, `CompartilhamentoServiceTest`, `MidiaServiceTest`,
`AutenticacaoServiceTest`, `AutorizacaoServiceTest` (matriz parametrizada com `@MethodSource("matriz")`),
`GeradorHashSenhaTest`, `ControleTentativasTest`, `SessaoTest`, `UtilSqlTest`.

## Tarefas
1. Escolher a classe e listar as regras (validação de campo, limite, permissão por perfil, caso de erro).
2. Criar `src/test/java/br/edu/faeterj/eventos/<pacote-espelho>/XxxServiceTest.java` (mesmo pacote da classe testada).
3. No `@BeforeEach`: `mock(XxxRepository.class)`, `new TransacaoDireta()` se o service usa `Conexao.emTransacao`,
   `new GeradorHashSenha(1000)` (poucas iterações) e um `AutorizacaoService` real (`new AutorizacaoService(mock(CompartilhamentoRepository.class))`) — a autorização é regra do projeto e deve ser exercitada de verdade.
4. Montar usuários com um helper (`usuario(id, nome, login, Perfil.AUTOR)`) ou `support/Fabrica`.
5. Um método por regra, nome descritivo em português sem acento (`camposObrigatoriosAposTrim`, `autorNaoAlteraNemExcluiEventoDeOutroAutor`).
6. Cobrir sempre: caminho feliz; cada validação (vazio, só espaços, limite exato e limite + 1); cada perfil sem permissão
   (`assertThatThrownBy(...).isInstanceOf(AcessoNegadoException.class)`); e `verify(repositorio, never()).inserir(any())` quando a regra deve impedir a gravação.
7. Matrizes (perfil x operação) com `@ParameterizedTest` + `@MethodSource`, como em `AutorizacaoServiceTest`.
8. Rodar vermelho, implementar, rodar verde.

## Pré-condições
- `mvn -q compile` sem erro; JDK 21 (`java -version`); Maven no PATH (`mvn -v`).
- Nenhum teste unitário acessa arquivo, rede ou SQLite (isso é integração, skill `testes-integracao`).
- Senhas em teste como `char[]`; o service/gerador zera o vetor após o uso, então não reutilizar o mesmo vetor depois da chamada.
- Relógio: classes com tempo recebem `Clock` (ex.: `ControleTentativas`); usar `Clock.fixed` ou relógio mutável, nunca `Thread.sleep`.

## Comandos
```
mvn test                                                   # todos os *Test.java (Surefire)
mvn test -Dtest=UsuarioServiceTest                         # uma classe
mvn test -Dtest=UsuarioServiceTest#loginDuplicadoRejeitado # um método (use o nome real)
mvn test -Dtest='*ServiceTest'                             # padrão
mvn verify -Dtest=EventoServiceTest -Dsurefire.failIfNoSpecifiedTests=false   # unitário escolhido + integração normal
```

## Critérios de sucesso
- `Tests run: N, Failures: 0, Errors: 0` e `BUILD SUCCESS`.
- Todo teste novo foi visto falhando antes (ou, em caso de teste de regressão, falha ao reverter a correção: validação por mutação).
- Nenhum `@Disabled` sem justificativa no código.
- Mensagens verificadas com `hasMessage(...)` exatamente como o usuário vê (português, com acento).

## Coleta de resultados
- Console: linha `Tests run:` por classe e o total.
- `target/surefire-reports/*.txt` (resumo legível) e `target/surefire-reports/TEST-*.xml` (por método, com tempo e stack).
- Cobertura gerada junto no `mvn verify` (skill `cobertura`).
- Copiados por `scripts/verificar-tudo.ps1`/`.sh` para `docs/relatorios/testes/`.

## Diagnóstico de falhas
- **`UnnecessaryStubbingException`/`PotentialStubbingProblem`:** `when(...)` que o código não usa; remover ou corrigir o argumento (ids diferentes).
- **`NullPointerException` em `conexao.emTransacao`:** `Conexao` é mock sem `TransacaoDireta`; passar `transacao.getConexao()`.
- **Mensagem diferente da esperada:** conferir acento e ponto final; usar a constante do service (`EventoService.NAO_ENCONTRADO`).
- **Teste passa sozinho e falha na suíte:** estado estático compartilhado (`Mensagens`, `Log`); resetar no `@AfterEach`.
- **Depende do idioma da JVM:** nível de log aparece como "GRAVE" no pt-BR e "SEVERE" no inglês (aconteceu em `LogTest`); comparar por `Level`, não por texto.
- **Falha em `AutorizacaoServiceTest`:** a matriz do PDF 2.4 mudou; atualizar a tabela esperada e o `AutorizacaoService` juntos.

## Orientações de correção
- Se o teste revela bug real: corrigir o service (nunca afrouxar o teste), repetir `mvn test -Dtest=...` e depois `mvn verify` inteiro.
- Se o bug é de autorização, conferir se `exigirXxx` vem **antes** de qualquer leitura de dados.
- Se o mock fica complicado demais (muitos `when`), a regra provavelmente pertence a um teste de integração.
- Registrar a correção em `docs/uso-ia/registro.md`.
