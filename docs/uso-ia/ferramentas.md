# Ferramentas de IA usadas

Nenhuma destas ferramentas é necessária para compilar, testar ou executar o projeto: o build usa só JDK e Maven.

## Agente principal: Claude Code

| Item | Valor |
|---|---|
| Ferramenta | Claude Code 2.1.332 (aplicativo desktop, aba Code), Windows 11 |
| Modelo da sessão principal | Claude Opus 5.5 (`claude-opus-5-5`), esforço alto: planejamento, núcleo, segurança, integração, documentação e correções |
| Subagentes | Claude Sonnet 5.5: as 4 telas das Tarefas 15 a 18, em paralelo e em worktrees isolados. Claude Haiku 5.5: tabela de licenças. Claude Opus 5.5: revisão final do branch inteiro |
| Para que serviu | Escrever código e testes (sempre com o teste falhando antes), rodar o Maven e ler os relatórios, commits, testar os instaladores |

### Harness do projeto (versionado)

| Arquivo | Papel |
|---|---|
| `CLAUDE.md` | Regras invioláveis do projeto (camadas, segurança, estilo do professor, comandos, definição de pronto) lidas pelo agente em toda sessão |
| `.claude/settings.json` | Permissões: libera `mvn`, scripts do projeto e `git` de leitura/commit; **nega** ler `.env`/chaves, `git push --force`, `git reset --hard` e `rm -rf` |
| `.claude/hooks/compilar-apos-edicao.sh` | Hook `PostToolUse`: depois de cada edição de `.java`, compila; se quebrar, o agente vê o erro na hora (aconteceu várias vezes e foi corrigido na sequência) |
| `.claude/skills/` | 8 skills do projeto: `nova-funcionalidade-camadas`, `testes-unitarios`, `testes-integracao`, `testes-e2e`, `caixa-preta`, `cobertura`, `auditoria-seguranca`, `diagnostico-falhas` |
| `.mcp.json` | Servidores MCP do projeto, só com referências a variáveis de ambiente (nenhum segredo no arquivo) |

### Plugins e skills de terceiros

| Plugin | Versão | Para que serviu |
|---|---|---|
| superpowers | 7.0.2 | Processo: `brainstorming` (design aprovado), `writing-plans` (plano de 25 tarefas), `executing-plans` (execução com registro em arquivo), `test-driven-development` (RED → GREEN), `verification-before-completion` (só afirmar "passa" com a saída real), `requesting-code-review` (revisão final) |
| Skills do projeto | — | `diagnostico-falhas` usada quando os E2E falharam no login (causa: janela de outro programa por cima); `testes-e2e`, `cobertura`, `auditoria-seguranca` e `caixa-preta` nas tarefas correspondentes |

### MCPs

| Servidor (`.mcp.json`) | Pacote | Para que serve |
|---|---|---|
| `documentacao` | `@upstash/context7-mcp@4.9.1` | Documentação de bibliotecas (FlatLaf, AssertJ Swing) |
| `sqlite-dev` | `mcp-server-sqlite-npx@0.8.0` | Inspecionar um banco de desenvolvimento (`~/.gerenciador-eventos-dev`), nunca o do usuário |
| `busca` | `firecrawl-mcp@3.42.0` | Pesquisa na web; a chave vem de `FIRECRAWL_API_KEY` |
| `github` | MCP HTTP do GitHub | Repositório; o token vem de `GITHUB_TOKEN` |

Na sessão final, os três primeiros não conectaram a tempo (tempo esgotado) e o do GitHub recusou o token; o
trabalho seguiu sem eles. A licença dos ícones foi conferida no site oficial por um conector Firecrawl do próprio
aplicativo. As versões das dependências foram conferidas no `maven-metadata.xml` do Maven Central.

### Uso do computador (computer use)

Ferramenta do aplicativo desktop para ver a tela e clicar. Usada para testar os instaladores como um usuário:
instalar e abrir o `.msi`, e abrir o `.deb` pela janela WSLg do Ubuntu, fazer login com as três contas, ampliar
imagem e reproduzir vídeo. O agente não digita senha de administrador: o `sudo apt install` do `.deb` foi feito
pelo autor.

## Outros modelos: OmniRoute

| Item | Valor |
|---|---|
| Ferramenta | OmniRoute 3.8.53 (aplicativo desktop, licença MIT), gateway local compatível com a API da OpenAI em `http://localhost:20128/v1` |
| Como foi chamado | `python scripts/ia/consultar-modelo.py <modelo> <prompt.txt> <saida.json>`, que registra cada chamada em `docs/uso-ia/omniroute/chamadas.jsonl` (sem chave). A chave fica na variável de ambiente `OMNIROUTE_API_KEY` |
| Combos | Nenhum criado. Os combos automáticos existentes (`auto/best-reasoning`, `auto/coding`) falharam no teste de 30/11 (limites e modelos inexistentes); por isso cada modelo foi chamado diretamente |
| Configuração do autor | Não alterada |

| Modelo pedido | Modelo efetivo | Provedor | Tarefa |
|---|---|---|---|
| `gc/grok-4.7` | grok-4.7 | grok-cli | Cenários de caixa-preta só dos requisitos |
| `cx/gpt-5.6-terra` | gpt-5.6-terra | codex | Auditoria de segurança independente |
| `antigravity/gemini-3-flash` | gemini-3-flash | antigravity | Revisão dos textos da interface |
| `kr/glm-5` | glm-5 | kiro | Revisão do README como o professor |

Histórico exportado e resumo: [`omniroute/LEIA-ME.md`](omniroute/LEIA-ME.md).

## Por que vários modelos

Revisar com um modelo diferente do que escreveu reduz pontos cegos repetidos. Os modelos externos receberam só o
necessário para cada tarefa (requisitos sem código para a caixa-preta; código sem o histórico da conversa para a
auditoria) e cada sugestão foi conferida antes de aplicar: o registro (`registro.md`) e os arquivos em
`omniroute/respostas/` mostram o que foi aceito, o que foi recusado e por quê.
