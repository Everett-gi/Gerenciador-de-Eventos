# Prompts de exemplo (reais)

Prompts usados de verdade no projeto, um de cada tipo de uso. Os prompts enviados ao OmniRoute estão completos em
`omniroute/respostas/` (aqui vai o começo, sem o material anexado: requisitos, código ou textos); o hash SHA-256
de cada um está em `omniroute/chamadas.jsonl`.

## 1. Retomar o trabalho no Claude Code (autor → agente principal)

Mensagem do autor ao abrir a sessão final, com o estado guardado em arquivo e não na memória do modelo:

```text
Continuação do projeto Gerenciador de Eventos (trabalho de PRJ, prof. Mozar), em C:\dev\Gerenciador de eventos.
Leia primeiro, nesta ordem:
1. .superpowers/sdd/2026-11-30-gerenciador-eventos/continuacao.md (estado atual, evidências já coletadas,
   o que falta e cuidados)
2. CLAUDE.md
3. .superpowers/sdd/2026-11-30-gerenciador-eventos/progress.md (decisões tomadas)
4. docs/superpowers/plans/2026-11-30-gerenciador-eventos.md (plano; as tarefas 1 a 23 estão prontas)

Continue com superpowers:executing-plans, mantendo o mesmo padrão:
- TDD em toda mudança, com o teste falhando antes;
- mvn verify verde antes de cada commit;
- commit em português com Co-Authored-By e git push;
- registrar o uso de IA em docs/uso-ia/registro.md;
- usar as skills do projeto (.claude/skills) e os modelos do OmniRoute onde fizer sentido.

O que falta, nesta ordem: (1) Tarefa 24 ... (2) Polimento de interface ... (3) Tarefa 25 ...
(4) Revisão final do branch inteiro por um subagente Opus, corrigindo o que for Critical ou Important.
```

Por que funciona: aponta a fonte de verdade (arquivos versionados e o log de decisões), repete as regras de
qualidade e fixa a ordem do trabalho.

## 2. Cenários de caixa-preta sem ver o código (OR: Grok 4.7)

Arquivo completo: `omniroute/respostas/2026-11-30-caixa-preta-prompt.txt`.

```text
Você é um analista de testes sênior. Derive cenários de TESTE CAIXA-PRETA para o sistema descrito abaixo,
usando SOMENTE os requisitos (você NÃO tem acesso ao código). Use partição de equivalência e análise de
valor limite.

Regras de saída:
- Responda em português do Brasil, somente com uma tabela Markdown, sem texto antes ou depois.
- Colunas exatamente: | ID | Requisito | Técnica | Pré-condição | Entrada | Resultado esperado |
- IDs CB-01 a CB-40 (no mínimo 30, no máximo 40 linhas).
- Cubra: login/autenticação (...), mídias (formato pela assinatura e não pela extensão, imagem de exatamente
  10 MB e 10 MB + 1 byte, ...), compartilhamento (...), injeção de SQL nos filtros (...), exportação/importação (...).

REQUISITOS:
(seções 1 e 6 a 11 do guia)
```

Por que funciona: o modelo não vê a implementação, então os cenários testam o que foi pedido, não o que foi
feito. Revisão: os 40 cenários foram mantidos e 2 foram acrescentados (`docs/testes/caixa-preta.md`).

## 3. Auditoria de segurança independente (OR: GPT-5.6 Terra)

Arquivo completo: `omniroute/respostas/2026-11-30-auditoria-prompt.txt`.

```text
Você é um auditor de segurança de aplicações (AppSec) sênior. Revise o código Java abaixo de uma aplicação
desktop (Swing + SQLite) com três perfis (...). Requisitos de segurança declarados: senhas com PBKDF2 + salt;
SQL só com PreparedStatement; toda autorização no Service; sem permissão responder "não encontrado"; (...)

Tarefa: encontre vulnerabilidades REAIS (...). Tabela com as colunas:
| ID | Arquivo:linha aproximada | CWE | Severidade | Achado | Cenário concreto de exploração |
| Correção sugerida | Confiança (Confirmada/Suspeita) |

Regras:
- Só achados concretos que se apliquem a ESTE código; nada de conselhos genéricos.
- (...) No final, uma seção curta "Verificado sem problemas".
- Considere: bypass de autorização (IDOR), condições de corrida relevantes, (...) uso correto de transações.

CÓDIGO:
(services, repositórios, segurança e exportação, com número de linha)
```

Por que funciona: exige cenário de exploração e grau de confiança, o que separa achado real de conselho
genérico. Resultado: 6 achados (A-01 a A-06), todos conferidos e corrigidos com teste.

## 4. Revisão dos textos da interface (OR: Gemini 3 Flash)

Arquivo completo: `omniroute/respostas/2026-11-30-textos-prompt.txt`.

```text
Você é revisor(a) de textos de interface (UX writing) em português do Brasil. (...)
Tarefa: aponte SOMENTE o que vale mudar, por prioridade:
1. erro de português; 2. inconsistência entre telas; 3. mensagem confusa ou técnica demais.
Regras: (...) Botões curtos (1 a 3 palavras) (...) Não reescreva o que já está bom só por estilo. No máximo 40 itens.
TEXTOS: (331 linhas "arquivo:linha: texto", extraídas do código)
```

## 5. README lido como o professor (OR: GLM-5)

Arquivo completo: `omniroute/respostas/2026-12-01-readme-prompt.txt`.

```text
Você é o professor de uma disciplina de Projeto (...) Você recebeu SOMENTE o README abaixo e o código numa
pasta. Não pode perguntar nada ao aluno. Seu roteiro de correção é: (os 10 passos do PDF, seção 11.2)
"Se algum passo depender de explicação verbal, o README está incompleto."
Tarefa: leia o README como esse professor e aponte o que pode travar, confundir ou faltar em CADA passo (...)
Não elogie. Não reescreva o README inteiro.
```

## 6. Tarefa mecânica para subagente barato (CC-Haiku)

Prompt do agente principal para o subagente que montou `docs/licencas.md` (resumido):

```text
Você vai escrever UM arquivo: docs/licencas.md. Não altere nenhum outro arquivo, não rode git, não rode mvn.
1. Leia pom.xml e liste dependências de produção, de teste e plugins de build, com a versão efetiva.
2. Para CADA item, descubra a licença lendo o POM do artefato no repositório local do Maven
   (~/.m2/repository/.../<artifactId>-<versão>.pom, bloco <licenses>; se não houver, siga o <parent>; se ainda
   não houver, procure META-INF/LICENSE no JAR).
   - NUNCA invente uma licença. Se não conseguir confirmar, escreva "não confirmada" e diga onde procurou.
3. (...) 5. Ao terminar, responda com o caminho do arquivo e a lista de itens não confirmados.
```

Revisão do agente principal: conferiu os pontos marcados "confirme" (avisos legais do runtime dentro do `.deb`
e do `.msi`, `NOTICE` no JAR, licença dos ícones no site oficial) e corrigiu a versão do JDK do `.deb`.

## 7. Telas em paralelo (CC-Sonnet ×4)

Cada subagente recebeu uma tarefa do plano (Tarefas 15 a 18), num worktree isolado, com as regras do
`CLAUDE.md`, as assinaturas dos controllers já prontas e a lista de arquivos que podia tocar (arquivos
diferentes para cada um, para não haver conflito). O agente principal integrou os commits e conferiu cada tela
por captura (`scripts/CapturarTelas.java`).
