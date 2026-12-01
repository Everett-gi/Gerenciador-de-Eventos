---
name: caixa-preta
description: Deriva cenários de teste de caixa-preta do Gerenciador de Eventos a partir apenas dos requisitos (partição de equivalência e valor limite), inclusive pedindo a lista a outro modelo sem enviar código, revisa, mapeia cada linha para CaixaPretaIT#cbNN e atualiza docs/testes/caixa-preta.md. Use quando pedirem cenários de teste dos requisitos, novo requisito, "caixa-preta" ou rastreabilidade requisito-teste.
---

# Testes de caixa-preta

Caixa-preta = o cenário nasce do **requisito** (PDF/`docs/GUIA-PROJETO.md`, seções 1 e 6 a 11), nunca da leitura do código.
Isso evita testar só o que o código já faz. Hoje existem 42 cenários (`CB-01` a `CB-42`) em
`src/test/java/br/edu/faeterj/eventos/caixapreta/CaixaPretaIT.java` (métodos `cb01` ... `cb42`), documentados em `docs/testes/caixa-preta.md`.

## Tarefas
1. Separar os requisitos novos ou alterados (número da seção do PDF, texto literal).
2. Para cada requisito, aplicar as técnicas:
   - **Partição de equivalência**: classes válidas e inválidas (login existente/inexistente/inativo; perfil Admin/Autor/Visualizador).
   - **Valor limite**: abaixo, no limite e acima (senha de 7 e de 8 caracteres; mídia de 10 MB e 10 MB + 1 byte; vídeo de 100 MB e + 1; data 29/02 em ano bissexto e não bissexto).
3. **Opcional, recomendado: segunda opinião de outro modelo**, só com os requisitos, **sem nenhum código nem nome de classe**:
   ```
   python scripts/ia/consultar-modelo.py gc/grok-4.7 docs/uso-ia/omniroute/respostas/AAAA-MM-DD-caixa-preta-prompt.txt docs/uso-ia/omniroute/respostas/AAAA-MM-DD-caixa-preta-resposta.json 12000 "caixa-preta"
   ```
   O prompt pede uma tabela (ID, requisito, técnica, pré-condição, entrada, resultado esperado). Guardar prompt e resposta bruta em
   `docs/uso-ia/omniroute/respostas/` (ver `2026-11-30-caixa-preta-prompt.txt` e `2026-11-30-caixa-preta-grok-4.7.md`). O script
   registra o modelo efetivo em `docs/uso-ia/omniroute/chamadas.jsonl` (sem chaves).
4. **Revisar a lista** com critério humano/agente: remover duplicatas, acrescentar o que o modelo não cobriu (CB-41 e CB-42 foram acrescentadas assim), conferir cada resultado esperado contra o requisito (não contra o código) e anotar divergências na seção "Observações da revisão".
5. Implementar cada linha como `@Test @DisplayName("CB-NN descrição") void cbNN()` em `CaixaPretaIT`, usando só a API pública dos controllers
   (`app.getLoginController()`, `getUsuarioController()`, `getEventoController()`, `getMidiaController()`, `getCompartilhamentoController()`, `getExportacaoController()`), com `app = BancoTeste.criarContexto(pasta)`.
6. Se o teste falhar, decidir pelo requisito: o código está errado (corrigir com TDD) ou o cenário estava errado (corrigir e anotar na revisão).
7. Atualizar `docs/testes/caixa-preta.md`: tabela com `ID | Requisito | Técnica | Pré-condição | Entrada | Resultado esperado | Teste automatizado`, contagem e data da última execução.
8. Registrar em `docs/uso-ia/registro.md` (modelo usado, o que foi revisado).

## Pré-condições
- `mvn -q compile` verde.
- Requisitos à mão (`docs/GUIA-PROJETO.md`); **não abrir o código de produção** ao derivar os cenários.
- Para a consulta ao outro modelo: variáveis `OMNIROUTE_BASE_URL` e `OMNIROUTE_API_KEY` definidas no ambiente (nunca gravadas no repositório). Sem elas, derivar manualmente; o build não depende do OmniRoute.
- Dados de demonstração (`DadosDemo`): `admin`, `autor1`, `autor2`, `visu1`, `visu2`, senha `Demo@2026`.

## Comandos
```
mvn verify -Dit.test=CaixaPretaIT                   # só a classe de caixa-preta (sem -Pe2e)
mvn verify -Dit.test=CaixaPretaIT#cb19              # um cenário
python scripts/ia/consultar-modelo.py <modelo> <prompt.txt> <saida.json> [max_tokens] [rotulo]
git grep -nE "void cb[0-9]{2}\(" -- src/test/java/br/edu/faeterj/eventos/caixapreta   # lista os métodos
git grep -c "CaixaPretaIT#cb" -- docs/testes/caixa-preta.md                            # linhas mapeadas
```

## Critérios de sucesso
- Cada linha da tabela tem um método `cbNN` correspondente e vice-versa (mesma contagem nos dois greps acima).
- `CaixaPretaIT`: `Tests run: N, Failures: 0, Errors: 0` (`target/failsafe-reports/TEST-br.edu.faeterj.eventos.caixapreta.CaixaPretaIT.xml`).
- Há ao menos um caso de valor limite para cada regra numérica (tamanho, tamanho de senha, datas, tentativas de login).
- Há casos negativos de permissão para cada perfil e de "evento que não pode ver" com a mesma mensagem de "inexistente".
- Prompt enviado ao outro modelo comprovadamente sem código (conferir o `.txt`).

## Coleta de resultados
- `target/failsafe-reports/*CaixaPretaIT*.txt`/`.xml` e o total em `docs/testes/caixa-preta.md` ("Resultado da execução de ...").
- Prompt, resposta bruta e linha em `docs/uso-ia/omniroute/chamadas.jsonl` como prova do processo.
- Seção "Observações da revisão" do documento com o que mudou em relação à lista do modelo.

## Diagnóstico de falhas
- **Cenário falha e o código parece certo:** reler o requisito; se o cenário supôs comportamento não escrito, ajustar o cenário e registrar.
- **`ValidacaoException` com mensagem diferente:** comparar com a constante do service; mensagens de login são genéricas de propósito ("Login ou senha inválidos.").
- **`cb42` (bloqueio) interfere em outros testes:** `ControleTentativas` guarda estado por contexto; cada teste cria o seu (`@TempDir` + `criarContexto`).
- **Teste de 100 MB lento ou sem memória:** o arquivo é gerado em `@TempDir` com bytes de preenchimento, nunca em memória duplicada; conferir o helper `arquivo(...)`.
- **Resposta do modelo veio vazia/truncada:** aumentar `max_tokens`; modelo indisponível no OmniRoute: trocar por outro e registrar o modelo efetivo.

## Orientações de correção
- Defeito confirmado por cenário: criar/usar o teste vermelho (`cbNN`), corrigir no service/repository, rodar `mvn verify` completo.
- Cenário mal escrito: corrigir o cenário e a tabela juntos, sem enfraquecer o resultado esperado só para passar.
- Nunca copiar o resultado do código para o "esperado": o esperado vem do requisito.
- Terminar atualizando `docs/testes/caixa-preta.md` e `docs/uso-ia/registro.md`.
