# Histórico do OmniRoute

O OmniRoute 3.8.53 (gateway local, licença MIT, `http://localhost:20128/v1`, compatível com a API da OpenAI)
foi usado para chamar modelos de outras empresas. Esta pasta guarda a evidência dessas chamadas, **sem chaves,
contas, identificadores de conexão nem o texto das mensagens**.

| Arquivo | O que é |
|---|---|
| `chamadas.jsonl` | Uma linha por chamada feita pelo script do projeto (`scripts/ia/consultar-modelo.py`): data, tarefa, modelo pedido, **modelo efetivo** devolvido pela API, tempo, tokens e o SHA-256 do prompt |
| `historico-requisicoes.csv` | Exportação do log do próprio OmniRoute (tabela `call_logs` do banco local), filtrada para as requisições `/v1/chat/completions` deste projeto (chave "Environment Key", a partir de 30/11/2026 16h) |
| `respostas/` | Prompts enviados e respostas usadas, com a decisão sobre cada sugestão |

## Resumo do histórico exportado

- Chamadas exportadas: 83 (status HTTP: 200: 12, 400: 9, 401: 3, 403: 1, 404: 24, 429: 28, 502: 3, 503: 3)
- Respostas com sucesso por modelo efetivo: gemini-3-flash: 3, glm-5: 3, gpt-5.6-terra: 3, grok-4.7: 3
- Tentativas feitas por combos automáticos: auto/best-reasoning: 31, auto/coding: 35

As 66 tentativas dos combos automáticos são do teste de conectividade de 30/11 (16h13): `auto/best-reasoning`
e `auto/coding` percorreram vários provedores e esgotaram (limites de uso 429, modelos inexistentes 404).
Por isso o projeto passou a chamar cada modelo diretamente e a registrar o modelo efetivo. As 12 respostas com
sucesso são: o teste de conectividade dos 4 modelos (2 rodadas) e as 4 tarefas reais abaixo.

| Data | Modelo efetivo | Tarefa | Prompt e resposta |
|---|---|---|---|
| 30/11 16h20 | grok-4.7 | Cenários de caixa-preta só a partir dos requisitos | `respostas/2026-11-30-caixa-preta-*` |
| 30/11 17h21 | gpt-5.6-terra | Auditoria de segurança independente do código | `respostas/2026-11-30-auditoria-*` |
| 30/11 22h32 | gemini-3-flash | Revisão dos textos das telas | `respostas/2026-11-30-textos-*` |
| 01/12 05h23 | glm-5 | Revisão do README como o professor | `respostas/2026-12-01-readme-*` |

Colunas do CSV: data e hora (Brasília), status HTTP, modelo pedido, modelo efetivo, provedor, duração (ms),
tokens de entrada, saída e raciocínio, combo (quando houve) e tipo de erro. Ficaram de fora de propósito: conta
do provedor, IDs de conexão e de chave, resumo da requisição e corpo das mensagens.
