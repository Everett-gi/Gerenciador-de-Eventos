# Registro do uso de IA

Log cronológico do desenvolvimento assistido por IA. Cada linha diz a ferramenta, o **modelo efetivo**
(o que de fato respondeu, não "auto"), o plugin/skill/MCP usado, a tarefa delegada, o resultado e o que foi
revisado ou corrigido. As chamadas ao OmniRoute também ficam registradas, linha a linha, em
`docs/uso-ia/omniroute/chamadas.jsonl` (gerado por `scripts/ia/consultar-modelo.py`, sem chaves).

Legenda de ferramentas:
- **CC-Opus**: Claude Code (aplicativo desktop), sessão principal com Claude Opus 5.5 (`claude-opus-5-5`), esforço extra.
- **CC-Sonnet / CC-Haiku**: subagentes do Claude Code com Claude Sonnet 5.5 / Haiku 5.5.
- **OR:<modelo>**: chamada ao gateway local OmniRoute; o nome após `OR:` é o modelo efetivo devolvido pela API.

| Data | Ferramenta / modelo efetivo | Plugin / skill / MCP | Tarefa delegada | Resultado | Revisão ou correção humana/agente |
|---|---|---|---|---|---|
| 30/11/2026 | CC-Opus | superpowers:using-superpowers | Ler o guia (1.291 linhas) e levantar o ambiente (JDK, Maven, ffmpeg, WSL, OmniRoute, gh) | Ambiente mapeado; WiX ausente; OmniRoute ativo | — |
| 30/11/2026 | CC-Opus + OR:gpt-5.6-terra, OR:gemini-3-flash, OR:grok-4.7, OR:glm-5 | — | Teste de conectividade dos modelos do OmniRoute | 4 modelos responderam; combos `auto/best-reasoning` e `auto/coding` esgotaram tentativas; conexões GitHub e Kiro com token expirado | Decisão: chamar modelos diretamente em vez de `auto`, para registrar o modelo efetivo |
| 30/11/2026 | CC-Opus | superpowers:brainstorming | Confirmar escopo e decisões abertas (integrante, Git, instalador) | Design aprovado pelo autor | O autor instalou o WiX manualmente (exigia admin + .NET 3.5); o winget do agente falhou sem privilégio |
| 30/11/2026 | CC-Opus | superpowers:writing-plans | Plano de implementação em 25 tarefas (`docs/superpowers/plans/`) | Plano aprovado | Autorrevisão encontrou assinatura inconsistente de `UsuarioController.listar` entre as tarefas 12 e 15; corrigida no plano |
| 30/11/2026 | OR:grok-4.7 | — | Derivar cenários de caixa-preta **só dos requisitos**, sem ver o código (partição de equivalência e valor limite) | 40 cenários (`docs/uso-ia/omniroute/respostas/2026-11-30-caixa-preta-grok-4.7.md`) | Revisão e mapeamento para testes na Tarefa 19 |
| 30/11/2026 | CC-Opus | superpowers:executing-plans, superpowers:test-driven-development | Tarefa 1: `pom.xml`, harness (`CLAUDE.md`, `settings.json`, hook, `.mcp.json`), script do OmniRoute | `mvn verify` verde; JAR único executável | Agente corrigiu o próprio erro: o shade reprocessava o JAR já sombreado (avisos de classes sobrepostas) → `forceCreation` no jar plugin. Endpoint MCP do OmniRoute não existe nesta instalação (`/api/mcp` → 404) → OmniRoute usado por script, não por MCP. O modelo do guia negava `git push`; trocado por negar só `push --force`, pois o autor autorizou push |
| 30/11/2026 | CC-Opus | superpowers:test-driven-development | Tarefas 2–5: entidades e hierarquia de mídias, PBKDF2/sessão/bloqueio, conexão com transações e schema, repositórios JDBC | Todos os testes escritos antes e vistos falhando (RED) antes da implementação | `LogTest` falhou de verdade: o nível do log sai traduzido ("GRAVE") no locale pt-BR; o teste foi corrigido para não depender do idioma |
| 30/11/2026 | CC-Sonnet (subagente em worktree isolado) | — | Gerar logo, ícones (16–256 px e .ico), splash e mídias de demonstração por código (`scripts/GerarRecursos.java`) e vídeo MP4 com ffmpeg | 21 arquivos; MP4 H.264/AAC de 6 s e 115 KB | O agente principal conferiu visualmente logo, splash, ícone de 32 px e duas ilustrações e validou o vídeo com `ffprobe` antes de incorporar o commit. Erro do agente principal: `git add -A` incluiu a pasta do worktree como repositório embutido; corrigido com commit e `.gitignore` |
| 30/11/2026 | CC-Opus | superpowers:test-driven-development | Tarefas 6–11: autorização (matriz parametrizada 3×8), autenticação, regras de usuários, eventos, mídias, compartilhamento e exportação/importação | 187 unitários + 45 de integração verdes | Teste de "bomba de descompressão" validado por mutação: com a checagem de dimensões desligada o teste falha; restaurado. A restauração por `git checkout` falhou (arquivo ainda não versionado) e foi feita pelo backup |
| 30/11/2026 | CC-Opus | superpowers:executing-plans | Tarefa 12: controllers, `ContextoAplicacao` e dados de demonstração criados pelos próprios services | 57 testes de integração verdes, incluindo o fluxo completo sem tela | — |
