# Gerenciador de Eventos (PRJ)

Especificação completa: `docs/GUIA-PROJETO.md`. Design aprovado: `docs/superpowers/specs/2026-11-30-gerenciador-eventos-design.md`.
Plano de implementação: `docs/superpowers/plans/2026-11-30-gerenciador-eventos.md`. Leia antes de qualquer tarefa.

## Regras invioláveis
- Java 21, Swing (FlatLaf), SQLite (sqlite-jdbc), Maven. Pacote raiz `br.edu.faeterj.eventos`.
- Camadas: `entity`, `repository` (único lugar com SQL), `service` (regras, validação e autorização),
  `controller` (orquestra, sem SQL), `view` (só interface). Nunca SQL ou regra de negócio em view.
- Toda permissão é verificada no Service, antes de acessar dados. Administrador não acessa conteúdo de eventos.
  Sem permissão para ver um evento, responder "Evento não encontrado." (não revelar que existe).
- SQL somente com `PreparedStatement`; filtros `LIKE` com `UtilSql.padraoContem` e `ESCAPE '\'`.
- Senha somente com PBKDF2-HMAC-SHA256 + salt (`GeradorHashSenha`), manipulada como `char[]` e zerada após o uso.
- Mídias validadas por assinatura (magic bytes) e extensão; conteúdo binário gravado no SQLite (`midia_conteudo`).
- Estilo do professor: indentação de 3 espaços, chaves de classe/método em linha própria, nomes em português
  sem acento, atributos `private` com get/set, vetores `tipo nome[]`, strings comparadas com `equals`.
- Sem `System.out`/`printStackTrace` em produção: mensagens ao usuário por `Mensagens`/`JOptionPane`,
  log técnico por `java.util.logging` (arquivo em `${user.home}/.gerenciador-eventos/logs`).
- Nunca commitar segredo, chave, `.env` ou banco de dados.
- Não inventar versão de dependência: conferir no Maven Central (`maven-metadata.xml` ou MCP de busca).

## Ferramentas de IA (detalhes no guia, seção 14)
- Modelos via OmniRoute: `python scripts/ia/consultar-modelo.py <modelo> <prompt.txt> <saida.json>` registra o
  modelo efetivo em `docs/uso-ia/omniroute/chamadas.jsonl` (sem chaves). Registrar cada tarefa em `docs/uso-ia/registro.md`.
- Antes de cada etapa: plano escrito (superpowers:writing-plans). Regra nova: TDD (teste vermelho antes).
- Antes de declarar pronto: superpowers:verification-before-completion com a saída real de `mvn verify`.
- Skills do projeto em `.claude/skills/` (testes, cobertura, auditoria, diagnóstico, nova funcionalidade).
- O build e os testes nunca podem depender de OmniRoute, plugin ou MCP.

## Comandos
- Compilar: `mvn -q compile`
- Testes unitários: `mvn test`
- Unitários + integração + cobertura: `mvn verify`
- E2E pela interface (precisa de tela): `mvn verify -Pe2e`
- Segurança (SpotBugs/FindSecBugs + Dependency-Check): `mvn verify -Pseguranca`
- Instalador (.msi no Windows / .deb no Linux): `mvn -Pinstalador package`
- Tudo, com cópia dos relatórios: `scripts/verificar-tudo.ps1` ou `./scripts/verificar-tudo.sh`
- Executar: `java -jar target/gerenciador-eventos.jar` (`--reset-demo` recria os dados de demonstração)

## Definição de pronto
Uma tarefa só está pronta quando: compila, `mvn verify` passa, há teste cobrindo a regra nova,
o commit foi feito com mensagem descritiva e o registro em `docs/uso-ia/registro.md` foi atualizado.
