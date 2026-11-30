# Design aprovado: Gerenciador de Eventos (PRJ)

- **Data:** 30/11/2026
- **Autor:** Gildean Monteiro Do Nascimento (trabalho individual)
- **Especificação de origem:** `docs/GUIA-PROJETO.md` (guia do projeto, derivado do PDF "Trabalho de PRJ: Gerenciador de Eventos" v1.0)
- **Status:** aprovado pelo autor em 30/11/2026, antes de qualquer código

## 1. Intenção

Aplicação desktop em Java para cadastrar, organizar, consultar e compartilhar eventos, com três perfis
(Administrador, Autor e Visualizador). O professor corrige sozinho, compilando e executando pelo README.
Por isso, o que não for reproduzível por comando não conta. A meta é cobrir o núcleo mínimo e somar
o máximo possível dos 42 pontos, sempre com evidência inspecionável (relatórios gerados por comando).

## 2. Objetivos, não objetivos e antiobjetivos

| Tipo | Item |
|---|---|
| Objetivo | Núcleo mínimo completo (PDF seção 9): desktop Java, compila pelo Maven, GUI, login, cadastro e consulta de eventos, persistência, contas de teste dos três perfis |
| Objetivo | Todas as funcionalidades da seção 8 do guia, regras da seção 7 verificadas no Service |
| Objetivo | Testes unitários, integração, E2E, caixa-preta, cobertura interpretada e auditoria de segurança, todos por comando Maven |
| Objetivo | Exportação/importação em JSON e em binário próprio; splash, ícones, tema, tela Sobre; instalador `.msi` e `.deb` |
| Objetivo | Harness (CLAUDE.md, settings, hooks, skills do projeto, `.mcp.json`) e registro honesto do uso de IA |
| Não objetivo | Player de vídeo embutido (JavaFX): o vídeo abre no player do sistema |
| Não objetivo | Servidor, rede, sincronização entre máquinas |
| Antiobjetivo | Build ou testes dependerem de OmniRoute, plugin ou MCP |
| Antiobjetivo | Regra de permissão só na tela (botão escondido) |
| Antiobjetivo | Segredo, chave ou banco de produção no repositório |
| Antiobjetivo | Afirmar "funciona" sem a saída real de `mvn verify` |

## 3. Restrições

- Java 21 (Temurin 21.0.11 na máquina), Maven 3.9.16, Swing, SQLite via `sqlite-jdbc`.
- Estilo do professor (guia seção 3): 3 espaços, chaves Allman, nomes em português sem acento, vetores `tipo nome[]`, `equals` em strings.
- Camadas: entity → repository (único lugar com SQL) → service (regras, validação, autorização) → controller → view.
- Dados do usuário em `${user.home}/.gerenciador-eventos/` (configurável por propriedade de sistema `eventos.dir`).
- Prazo: entrega em 11/12/2026, 23h59.

## 4. Abordagens consideradas

| Abordagem | Prós | Contras | Decisão |
|---|---|---|---|
| A. Swing + FlatLaf + JDBC puro + SQLite (guia) | Mesmo caminho do `GUISwing` do professor; JAR único simples; `jpackage` direto | Mais código de tela à mão | **Escolhida** |
| B. JavaFX + FXML | Visual moderno, player de vídeo nativo | Módulos nativos por plataforma, shade e instalador mais frágeis, foge do material da disciplina | Descartada |
| C. Swing + ORM (Hibernate/JPA) | Menos SQL manual | Esconde o SQL que o critério "Repositories" quer ver; dependências pesadas; mais CVEs | Descartada |

## 5. Decisões tomadas com o autor

1. Seguir o guia à risca; em conflito, o PDF vence.
2. Vídeo reproduzido pelo player do sistema (`Desktop.open`), extraído para arquivo temporário com nome gerado.
3. Integrante exibido na tela Sobre e no README: **Gildean Monteiro Do Nascimento**. Professor: **Mozar**.
4. Versionamento: Git local com commits pequenos por etapa, enviados ao repositório privado
   `https://github.com/Everett-gi/Gerenciador-de-Eventos`.
5. Instalador: WiX 3.14 (instalado pelo autor via winget) para `.msi`; `.deb` gerado no Ubuntu 24.04 do WSL.
6. Uso de IA:
   - Claude Code com **Opus 5.5** (esforço extra) orquestra, planeja, faz núcleo, segurança e revisão final.
   - Subagentes **Sonnet** e **Haiku** implementam partes independentes (telas, testes, documentação mecânica).
   - Via **OmniRoute** (endpoint local): **GPT-5.6 Terra** faz auditoria de segurança independente do código;
     **Grok 4.7** deriva os cenários de caixa-preta lendo só os requisitos (sem ver o código);
     **Gemini 3 Flash** revisa os textos da interface; **GLM-5** revisa a documentação.
   - Cada uso registrado em `docs/uso-ia/registro.md` com o **modelo efetivo** devolvido pela API.
   - A configuração do OmniRoute do autor não é alterada (sem criar combos); os modelos são chamados direto.

## 6. Decisões técnicas do construtor (registradas para conferência)

| Tema | Decisão | Motivo |
|---|---|---|
| Versões | sqlite-jdbc 3.54.1.0, FlatLaf 3.8, Gson 2.15.0, JUnit 5.14.5, Mockito 5.25.0, AssertJ 3.27.7, AssertJ Swing 3.17.1, Ikonli 12.4.0, JaCoCo 0.8.16, Surefire/Failsafe 3.6.1, Shade 3.6.2, Dependency-Check 13.0.0, SpotBugs plugin 4.10.5.0, FindSecBugs 1.14.0 | Conferidas no `maven-metadata.xml` do Maven Central em 30/11/2026 |
| JUnit | Linha 5.x (5.14.5), não a 6.x | O guia especifica JUnit 5; mesma API Jupiter |
| Ícones de botão | Ikonli (fonte de ícones Material Design 2, Apache 2.0) via Maven | Sem arquivos soltos; nítido em qualquer escala; licença rastreável |
| Logo e ícone da aplicação | Desenhados por código (Java2D) num gerador versionado, PNG/ICO gerados e versionados | Reprodutível, sem licença de terceiros |
| Mídias de demonstração | Imagens geradas por código; vídeo MP4 curto (H.264/AAC) gerado com ffmpeg e versionado | Licença própria, tamanho pequeno |
| Mockito no JDK 21 | Agente `-javaagent` do Mockito no `argLine` | Evita o carregamento dinâmico de agente (aviso do JDK 21) |
| Iterações do PBKDF2 | 600.000 em produção; propriedade de sistema `eventos.pbkdf2.iteracoes` reduz nos testes | Guia 9.1 |
| Bloqueio de login | 5 falhas seguidas bloqueiam o login por 5 minutos (em memória) | Opcional do guia 9.2, barato e testável |

## 7. Parte deixada ao plano

A ordem das etapas, os arquivos de cada tarefa e os testes de cada regra ficam no plano em
`docs/superpowers/plans/2026-11-30-gerenciador-eventos.md`.
