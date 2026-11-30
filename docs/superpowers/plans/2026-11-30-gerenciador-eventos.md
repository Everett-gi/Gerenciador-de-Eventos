# Gerenciador de Eventos Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Aplicação desktop Java 21 (Swing + SQLite) para cadastrar, consultar e compartilhar eventos com três perfis, com testes, auditoria, instalador e documentação reproduzíveis por comando.

**Architecture:** Camadas `entity → repository (JDBC, único lugar com SQL) → service (regras, validação, autorização) → controller (orquestra) → view (Swing)`, montadas num ponto único (`ContextoAplicacao`). Banco SQLite em `${user.home}/.gerenciador-eventos/`, mídias como BLOB em tabela separada. Exportação polimórfica (`Exportador` → JSON / binário próprio).

**Tech Stack:** Java 21, Maven 3.9, Swing + FlatLaf 3.8 + Ikonli 12.4.0, sqlite-jdbc 3.54.1.0, Gson 2.15.0, JUnit 5.14.5, Mockito 5.25.0, AssertJ 3.27.7, AssertJ Swing 3.17.1, JaCoCo 0.8.16, Surefire/Failsafe 3.6.1, Shade 3.6.2, SpotBugs plugin 4.10.5.0 + FindSecBugs 1.14.0, Dependency-Check 13.0.0, jpackage (JDK 21) + WiX 3.14.

**Spec:** `docs/GUIA-PROJETO.md` (especificação) e `docs/superpowers/specs/2026-11-30-gerenciador-eventos-design.md` (decisões aprovadas).

## Global Constraints

- Pacote raiz `br.edu.faeterj.eventos`; `groupId` `br.edu.faeterj`, `artifactId` `gerenciador-eventos`, versão `1.0.0`, `<finalName>gerenciador-eventos</finalName>`.
- `maven.compiler.release` = 21; `project.build.sourceEncoding` = UTF-8.
- Estilo: indentação de **3 espaços**, sem tabs; chaves de classe e método **em linha própria** (Allman); vetores `byte conteudo[]`; constantes `public static final` em MAIÚSCULAS; nomes em português **sem acento**, camelCase; atributos `private` com get/set e `this.x = x`.
- Strings **sempre** com `equals`/`equalsIgnoreCase`/`compareTo`, nunca `==`.
- Nenhum `System.out`/`printStackTrace` em código de produção; log técnico via `java.util.logging` (arquivo); mensagens ao usuário via `JOptionPane`/rótulos.
- View não tem SQL nem regra; Controller não tem SQL; **toda** permissão é verificada no Service; Repository é o único lugar com SQL e usa **somente** `PreparedStatement`; `LIKE` com `ESCAPE '\'`.
- Sem permissão para ver um evento ⇒ `NaoEncontradoException("Evento não encontrado.")` (não revelar existência).
- Senhas: PBKDF2WithHmacSHA256, salt 16 bytes `SecureRandom`, 600.000 iterações (propriedade `eventos.pbkdf2.iteracoes` sobrescreve), hash 256 bits, formato `pbkdf2$iteracoes$saltBase64$hashBase64`, comparação `MessageDigest.isEqual`, senha em `char[]` zerada após uso.
- Mídias: imagens JPEG/PNG até `10L * 1024 * 1024` bytes; vídeos MP4 até `100L * 1024 * 1024` bytes; validação por magic bytes + extensão; imagens também por `ImageIO`.
- Dados em `${user.home}/.gerenciador-eventos/` (propriedade `eventos.dir` sobrescreve): `eventos.db`, `logs/`, `tmp/`.
- Contas de demonstração, todas com senha `Demo@2026`: `admin` (ADMINISTRADOR), `autor1`, `autor2` (AUTOR), `visu1`, `visu2` (VISUALIZADOR).
- Mensagens de interface em português com acentuação correta.
- Build e testes não podem depender de OmniRoute, MCP ou plugin. Toda afirmação de "passa" vem da saída real de `mvn verify`.
- Cada tarefa termina com `mvn verify` verde e commit (mensagem em português, prefixo `feat:`, `test:`, `docs:`, `build:`, `fix:`), seguido de `git push`.

## Review Focus

1. **Login com maiúsculas/espaços** (`" Autor1 "`): deve autenticar `autor1` (login normalizado com `trim`, comparação sem diferenciar maiúsculas) — teste em Task 6.
2. **Arquivo de mídia renomeado** (`.exe` renomeado para `.jpg`, PNG renomeado para `.mp4`, arquivo de 0 bytes): rejeitado com mensagem clara, nada gravado — teste em Task 9.
3. **Importação de arquivo truncado ou de outra aplicação**: mensagem "Arquivo de importação inválido ou corrompido." e banco inalterado (transação desfeita) — teste em Task 11.
4. **Filtro com caracteres especiais** (`%`, `_`, `\`, `'`): busca literal, sem erro de SQL e sem retornar tudo — teste em Task 5.
5. **Dois cliques em "Salvar"/fechar janela durante operação longa**: operações demoradas rodam em `SwingWorker` com botão desabilitado e cursor de espera — conferido no E2E (Task 20) e na revisão das telas.

---

## Distribuição de modelos (registrar em `docs/uso-ia/registro.md`)

| Tarefas | Quem executa | Revisão |
|---|---|---|
| 1–13 (base, domínio, persistência, serviços, visual base) | Opus 5.5 (sessão principal) | Revisor Opus ao fim do bloco |
| 14–18 (telas) | Subagentes Sonnet em paralelo (um por tarefa, arquivos disjuntos) | Opus revisa cada tela |
| 19 (casos caixa-preta) | Grok 4.7 via OmniRoute deriva os cenários só dos requisitos; Sonnet implementa os testes | Opus |
| 21 (auditoria) | GPT-5.6 Terra via OmniRoute revisa o código de segurança de forma independente; Opus consolida | — |
| 14–18 (textos) | Gemini 3 Flash via OmniRoute revisa microtextos das telas | Opus aplica |
| 25 (docs) | Haiku para tabelas mecânicas (licenças); GLM-5 via OmniRoute revisa README | Opus |

---

### Task 1: Projeto Maven, harness inicial e esqueleto executável

**Files:**
- Create: `pom.xml`, `.gitignore`, `.gitattributes`, `CLAUDE.md`, `.claude/settings.json`, `.claude/hooks/compilar-apos-edicao.sh`, `.mcp.json`
- Create: `src/main/resources/versao.properties` (filtrado: `versao=${project.version}`), `src/main/resources/sobre.properties`
- Create: `src/main/java/br/edu/faeterj/eventos/App.java` (temporário: abre `JOptionPane` com a versão)
- Test: `src/test/java/br/edu/faeterj/eventos/config/VersaoTest.java`

**Interfaces:**
- Produces: perfis Maven `e2e`, `seguranca`, `instalador` (este último preenchido na Task 24); propriedade `argLine` composta (JaCoCo + agente Mockito + `-Djava.awt.headless=true` nos testes não E2E); Failsafe roda `**/*IT.java`; perfil `e2e` acrescenta `**/*E2E.java` sem headless e com `-Dsun.java2d.uiScale=1`.

- [ ] **Step 1:** `pom.xml` com dependências (sqlite-jdbc, flatlaf, flatlaf-extras, gson, ikonli-swing, ikonli-materialdesign2-pack; test: junit-jupiter via `junit-bom` 5.14.5, junit-jupiter-params, mockito-core, mockito-junit-jupiter, assertj-core, assertj-swing) e plugins com versões fixas (compiler 3.15.0, resources 3.5.0, surefire 3.6.1, failsafe 3.6.1, jar 3.5.1, shade 3.6.2 com `ServicesResourceTransformer`, `ManifestResourceTransformer` `Main-Class: br.edu.faeterj.eventos.App`, filtro excluindo `module-info.class`, `META-INF/*.SF|*.DSA|*.RSA`, `META-INF/versions/*/module-info.class`; dependency 3.8.x goal `properties` para o caminho do agente Mockito; jacoco 0.8.16 `prepare-agent` + `report` na fase `verify`; enforcer 3.7.0 exigindo Java 21 e Maven 3.9).
- [ ] **Step 2:** Teste `VersaoTest.versaoFiltradaPeloMaven`: carrega `/versao.properties` e afirma `versao` igual a `"1.0.0"` (não contém `${`).
- [ ] **Step 3:** `mvn -q verify` → BUILD SUCCESS; `java -jar target/gerenciador-eventos.jar` abre e fecha.
- [ ] **Step 4:** `CLAUDE.md` (modelo do guia 14.2, adaptado), `.claude/settings.json` (guia 14.3; hook `PostToolUse` em `Edit|Write` chamando `.claude/hooks/compilar-apos-edicao.sh`, que só compila quando o arquivo editado termina em `.java` e devolve código 2 com a saída do compilador em caso de erro), `.mcp.json` só com `${VARIAVEL}`.
- [ ] **Step 5:** Commit `build: projeto Maven, harness inicial e esqueleto executável` + push.

### Task 2: Exceções e entidades

**Files:**
- Create em `exception/`: `AplicacaoException` (abstrata, `RuntimeException`), `ValidacaoException`, `AcessoNegadoException`, `NaoEncontradoException`, `RegraNegocioException` (todas `extends AplicacaoException`, construtor `(String mensagem)`), `PersistenciaException extends RuntimeException` (`(String mensagem, Throwable causa)`).
- Create em `entity/`: `Perfil`, `Usuario`, `Evento`, `TipoMidia`, `Midia` (abstrata), `Imagem`, `Video`, `Compartilhamento`, `FiltroUsuario`, `FiltroEvento`.
- Test: `entity/MidiaTest.java`

**Interfaces (Produces):**
- `enum Perfil { ADMINISTRADOR, AUTOR, VISUALIZADOR; String getDescricao(); }` → "Administrador", "Autor", "Visualizador".
- `Usuario`: `int id; String nome; String login; String senhaHash; Perfil perfil; boolean ativo; LocalDateTime criadoEm` + get/set (`isAtivo`).
- `Evento`: `int id; String nome; LocalDate data; String local; String descricao; int autorId; String autorNome; LocalDateTime criadoEm`.
- `enum TipoMidia { IMAGEM, VIDEO }`.
- `abstract class Midia`: `int id; int eventoId; String nomeOriginal; String tipoMime; long tamanho; String sha256; byte miniatura[]; LocalDateTime criadoEm`; abstratos `long getTamanhoMaximo()`, `boolean formatoValido(byte cabecalho[])`, `String getDescricaoTipo()`, `TipoMidia getTipo()`, `String getExtensoesPermitidas()[]`; estático `Midia nova(TipoMidia tipo)`; estático `Midia paraArquivo(String nomeArquivo)` (por extensão, minúsculas; `null` se não suportada).
- `Imagem`: `TAMANHO_MAXIMO = 10L * 1024 * 1024`; JPEG `FF D8 FF`; PNG `89 50 4E 47 0D 0A 1A 0A`; extensões `jpg`, `jpeg`, `png`; `String mimePara(byte cabecalho[])` → `image/jpeg`|`image/png`.
- `Video`: `TAMANHO_MAXIMO = 100L * 1024 * 1024`; MP4 = bytes 4..7 iguais a `ftyp`; extensão `mp4`; mime `video/mp4`.
- `Compartilhamento`: `int eventoId; int visualizadorId; String visualizadorNome; String visualizadorLogin; LocalDateTime criadoEm`.
- `FiltroUsuario`: `String nome; String login; Perfil perfil` (null = sem filtro).
- `FiltroEvento`: `String nome; LocalDate dataInicio; LocalDate dataFim; String local; String autor` (null/vazio = sem filtro).

- [ ] **Step 1:** Testes `MidiaTest`: `jpegValido`, `pngValido`, `mp4Valido` (cabeçalho `00 00 00 18 66 74 79 70 69 73 6F 6D`), `pngComExtensaoMp4Invalido`, `cabecalhoCurtoInvalido` (3 bytes), `paraArquivoPorExtensao` (`"FOTO.JPG"` → `Imagem`, `"x.mp4"` → `Video`, `"x.exe"` → `null`), `limites` (Imagem 10485760, Video 104857600).
- [ ] **Step 2:** Rodar `mvn -q test -Dtest=MidiaTest` → FAIL (classes inexistentes).
- [ ] **Step 3:** Implementar exceções e entidades.
- [ ] **Step 4:** `mvn -q test -Dtest=MidiaTest` → PASS.
- [ ] **Step 5:** Commit `feat: entidades, hierarquia de mídias e exceções do domínio` + push.

### Task 3: Segurança (hash de senha, sessão, tentativas)

**Files:**
- Create: `security/GeradorHashSenha.java`, `security/Sessao.java`, `security/ControleTentativas.java`
- Test: `security/GeradorHashSenhaTest.java`, `security/SessaoTest.java`, `security/ControleTentativasTest.java`

**Interfaces (Produces):**
- `GeradorHashSenha(int iteracoes)`; `String gerarHash(char senha[])`; `boolean verificar(char senha[], String armazenado)` (retorna `false` para texto malformado, nunca lança); constantes `ALGORITMO = "PBKDF2WithHmacSHA256"`, `TAMANHO_SALT = 16`, `TAMANHO_HASH_BITS = 256`, `ITERACOES_PADRAO = 600000`, `PREFIXO = "pbkdf2"`.
- `Sessao`: `void iniciar(Usuario u)`, `void encerrar()`, `boolean isAutenticado()`, `Usuario getUsuario()` (lança `AcessoNegadoException("Sessão encerrada. Entre novamente.")` sem usuário).
- `ControleTentativas(Clock relogio)`: `MAXIMO_FALHAS = 5`, `DURACAO_BLOQUEIO = Duration.ofMinutes(5)`; `boolean estaBloqueado(String login)`, `void registrarFalha(String login)`, `void registrarSucesso(String login)`; chave = login `trim().toLowerCase(Locale.ROOT)`.

- [ ] **Step 1:** Testes: `hashesDiferentesParaMesmaSenha`, `formatoPbkdf2` (regex `^pbkdf2\$1000\$[A-Za-z0-9+/=]+\$[A-Za-z0-9+/=]+$` com 1000 iterações), `verificaSenhaCorreta`, `rejeitaSenhaIncorreta`, `armazenadoMalformadoRetornaFalse` (`"abc"`, `"pbkdf2$x$y$z"`, `null`), `respeitaIteracoesGravadas` (hash gerado com 1000 verificado por instância de 2000); sessão sem usuário lança; bloqueia na 5ª falha, libera após 5 min (`Clock` ajustável), sucesso zera contador.
- [ ] **Step 2:** Rodar → FAIL. **Step 3:** Implementar. **Step 4:** Rodar → PASS.
- [ ] **Step 5:** Commit `feat: hash PBKDF2 com salt, sessão e bloqueio por tentativas` + push.

### Task 4: Configuração, conexão, schema e log

**Files:**
- Create: `config/Configuracao.java`, `config/Conexao.java`, `config/OperacaoTransacional.java`, `config/InicializadorBanco.java`, `config/Log.java`, `src/main/resources/db/schema.sql`
- Test: `config/ConexaoIT.java`, `config/InicializadorBancoIT.java`, `support/BancoTeste.java` (test helper)

**Interfaces (Produces):**
- `Configuracao(Path diretorioDados, int iteracoesPbkdf2)`; `static Configuracao padrao()` (lê `eventos.dir`, `eventos.pbkdf2.iteracoes`); `Path getDiretorioDados()`, `Path getArquivoBanco()` (`eventos.db`), `Path getDiretorioLogs()`, `Path getDiretorioTemporario()`, `int getIteracoesPbkdf2()`, `void criarDiretorios()`; `static String getVersao()` (de `versao.properties`).
- `Conexao(Path arquivoBanco)`; `Connection abrir() throws SQLException` — nova conexão com `PRAGMA foreign_keys = ON` executado explicitamente e `busy_timeout` 5000; dentro de transação devolve a conexão da transação embrulhada num `java.lang.reflect.Proxy` cujo `close()` não faz nada; `<T> T emTransacao(OperacaoTransacional<T> operacao)` — `commit` no sucesso, `rollback` em qualquer exceção; `AplicacaoException` e `RuntimeException` relançadas como estão, checadas viram `PersistenciaException`; aninhada reaproveita a externa.
- `@FunctionalInterface OperacaoTransacional<T> { T executar() throws Exception; }`.
- `InicializadorBanco(Conexao conexao)`; `void inicializar()` (executa `schema.sql` do classpath, separando por `;`, ignorando linhas `--`); `boolean bancoVazio()` (sem usuários).
- `Log.configurar(Path diretorioLogs)` — `FileHandler` `eventos-%g.log`, 1 MB × 3, `SimpleFormatter`; remove o console handler do logger raiz.
- `schema.sql` = guia 6.1, acrescido de `CHECK (tamanho > 0)` em `midia`.
- Test helper `BancoTeste.criar(Path tempDir)` → `ContextoAplicacao` (Task 12) com 1000 iterações; até a Task 12, devolve `Conexao` inicializada.

- [ ] **Step 1:** ITs: `foreignKeysLigadas` (`PRAGMA foreign_keys` = 1), `schemaIdempotente` (inicializar 2×), `bancoVazioAntesDeUsuarios`, `rollbackDesfazInsercoes` (insert + exceção ⇒ 0 linhas), `commitPersiste`, `closeDentroDaTransacaoNaoFecha`.
- [ ] **Step 2:** `mvn -q verify -Dit.test=ConexaoIT` → FAIL. **Step 3:** Implementar. **Step 4:** → PASS.
- [ ] **Step 5:** Commit `feat: conexão SQLite com chaves estrangeiras, transações e schema` + push.

### Task 5: Repositórios JDBC

**Files:**
- Create: `repository/UsuarioRepository.java`, `EventoRepository.java`, `MidiaRepository.java`, `CompartilhamentoRepository.java`; `repository/jdbc/JdbcUsuarioRepository.java`, `JdbcEventoRepository.java`, `JdbcMidiaRepository.java`, `JdbcCompartilhamentoRepository.java`, `repository/jdbc/UtilSql.java`
- Test: `repository/jdbc/UtilSqlTest.java`, `repository/jdbc/*RepositoryIT.java` (4)

**Interfaces (Produces):**
- `UsuarioRepository`: `Usuario inserir(Usuario u)` (devolve com id), `void atualizar(Usuario u)` (nome, login, perfil, ativo), `void atualizarSenha(int id, String senhaHash)`, `void excluir(int id)`, `Optional<Usuario> buscarPorId(int id)`, `Optional<Usuario> buscarPorLogin(String login)` (sem diferenciar maiúsculas), `List<Usuario> listar(FiltroUsuario filtro)` (ordenado por nome), `boolean existeLogin(String login, int ignorarId)`, `int contarAdministradoresAtivos()`, `List<Usuario> listarVisualizadoresAtivos()`, `int contar()`.
- `EventoRepository`: `Evento inserir(Evento e)`, `void atualizar(Evento e)`, `void excluir(int id)`, `Optional<Evento> buscarPorId(int id)` (com `autorNome` via JOIN), `List<Evento> listarDoAutor(int autorId, FiltroEvento f)`, `List<Evento> listarCompartilhadosCom(int visualizadorId, FiltroEvento f)` (filtro `autor` busca no nome do autor), `int contarDoAutor(int autorId)`; ordenação `data, nome`.
- `MidiaRepository`: `Midia inserir(Midia m, byte conteudo[])` (grava `midia` e `midia_conteudo` na mesma transação via `Conexao.emTransacao`), `List<Midia> listarDoEvento(int eventoId)` (sem conteúdo, com miniatura), `Optional<Midia> buscarPorId(int id)`, `Optional<byte[]> buscarConteudo(int midiaId)`, `void excluir(int id)`.
- `CompartilhamentoRepository`: `void inserir(int eventoId, int visualizadorId)`, `boolean remover(int eventoId, int visualizadorId)`, `boolean existe(int eventoId, int visualizadorId)`, `List<Compartilhamento> listarDoEvento(int eventoId)` (com nome e login, ordenado por nome).
- `UtilSql`: `static String escaparLike(String texto)` (escapa `\`, `%`, `_` com `\`), `static String padraoContem(String texto)` → `"%" + escaparLike(texto.trim()) + "%"`.
- Todas as implementações recebem `Conexao` no construtor e convertem `SQLException` em `PersistenciaException`. Datas gravadas em ISO (`LocalDate.toString()`), lidas com `LocalDate.parse`; `criado_em` lido com padrão `yyyy-MM-dd HH:mm:ss`.

- [ ] **Step 1:** `UtilSqlTest`: `escapaCuringas` (`"50%_a\\b"` → `"50\\%\\_a\\\\b"`).
- [ ] **Step 2:** ITs: CRUD de cada repositório; `loginUnicoSemDiferenciarMaiusculas` (inserir `AUTOR1` após `autor1` lança `PersistenciaException`); `filtrosEventos` (nome parcial, intervalo de datas inclusivo, local); `filtroComCuringasELiteral` (evento `"100% festa"` e `"1000 festa"`: filtro `"100%"` retorna só o primeiro; filtro `"' OR '1'='1"` retorna vazio); `excluirEventoApagaMidiasECompartilhamentos` (cascata); `blobIntegro` (5 MB aleatórios, SHA-256 igual na leitura); `compartilhamentoDuplicadoViolaChave`; `excluirVisualizadorRemoveCompartilhamentos`.
- [ ] **Step 3:** Rodar → FAIL. **Step 4:** Implementar. **Step 5:** Rodar → PASS.
- [ ] **Step 6:** Commit `feat: repositórios JDBC com SQL parametrizado` + push.

### Task 6: Autorização e autenticação

**Files:**
- Create: `service/AutorizacaoService.java`, `service/AutenticacaoService.java`
- Test: `service/AutorizacaoServiceTest.java`, `service/AutenticacaoServiceTest.java`

**Interfaces:**
- Consumes: `CompartilhamentoRepository.existe`, `UsuarioRepository.buscarPorLogin`, `GeradorHashSenha`, `ControleTentativas`.
- Produces: `AutorizacaoService(CompartilhamentoRepository)`: `boolean podeGerenciarUsuarios(Usuario u)`, `boolean podeCriarEvento(Usuario u)`, `boolean podeAlterarEvento(Usuario u, Evento e)`, `boolean podeVerEvento(Usuario u, Evento e)` (guia 7.2; usuário `null` ou inativo ⇒ `false`); `void exigirGerenciarUsuarios(Usuario u)` e `void exigirCriarEvento(Usuario u)` lançam `AcessoNegadoException("Operação não permitida para o seu perfil.")`.
- Produces: `AutenticacaoService(UsuarioRepository, GeradorHashSenha, ControleTentativas)`: `Usuario autenticar(String login, char senha[])` — login `trim`; vazio ⇒ `ValidacaoException("Informe login e senha.")`; bloqueado ⇒ `RegraNegocioException("Muitas tentativas sem sucesso. Aguarde alguns minutos e tente de novo.")`; inexistente, inativo ou senha errada ⇒ `ValidacaoException("Login ou senha inválidos.")` (com verificação contra hash fictício quando o login não existe, para tempo semelhante); zera `senha` no `finally`.

- [ ] **Step 1:** `AutorizacaoServiceTest` parametrizado (`@MethodSource`) cobrindo a matriz do guia 7.1 para os 3 perfis × 8 operações, incluindo: admin não vê evento; autor2 não altera evento de autor1; visualizador vê só com compartilhamento (mock `existe`); usuário inativo nada pode.
- [ ] **Step 2:** `AutenticacaoServiceTest`: sucesso com `" Autor1 "`; senha errada; login inexistente; inativo (mesma mensagem); bloqueio após 5 falhas; senha zerada após chamada (array preenchido com `'\0'`).
- [ ] **Step 3:** → FAIL. **Step 4:** Implementar. **Step 5:** → PASS.
- [ ] **Step 6:** Commit `feat: autorização centralizada e autenticação` + push.

### Task 7: UsuarioService

**Files:** Create `service/UsuarioService.java`; Test `service/UsuarioServiceTest.java`

**Interfaces:**
- Consumes: `UsuarioRepository`, `EventoRepository.contarDoAutor`, `GeradorHashSenha`, `AutorizacaoService`.
- Produces: `UsuarioService(UsuarioRepository, EventoRepository, GeradorHashSenha, AutorizacaoService)`; constantes `TAMANHO_MINIMO_SENHA = 8`, `TAMANHO_MAXIMO_SENHA = 128`, `TAMANHO_MAXIMO_NOME = 100`, padrão de login `^[A-Za-z0-9._-]{3,30}$`.
  - `List<Usuario> listar(Usuario atual, FiltroUsuario f)`
  - `Usuario buscar(Usuario atual, int id)`
  - `Usuario criar(Usuario atual, String nome, String login, Perfil perfil, char senha[])`
  - `Usuario atualizar(Usuario atual, int id, String nome, String login, Perfil perfil)`
  - `void excluir(Usuario atual, int id)`
  - `void alterarSituacao(Usuario atual, int id, boolean ativo)`
  - `void redefinirSenha(Usuario atual, int id, char novaSenha[])`
  - `void alterarPropriaSenha(Usuario atual, char senhaAtual[], char novaSenha[])`
  - `Usuario alterarProprioNome(Usuario atual, String nome)`
  - Todas as operações administrativas chamam `exigirGerenciarUsuarios` antes do repositório. Mensagens: `"Já existe um usuário com este login."`, `"Informe o nome."`, `"Login deve ter de 3 a 30 caracteres: letras, números, ponto, hífen ou sublinhado."`, `"A senha deve ter pelo menos 8 caracteres."`, `"Você não pode excluir a sua própria conta."`, `"Você não pode desativar a sua própria conta."`, `"Você não pode alterar o seu próprio perfil."`, `"É preciso manter pelo menos um administrador ativo."`, `"Este autor possui eventos cadastrados. Desative a conta em vez de excluí-la."`, `"Senha atual incorreta."`, `"Usuário não encontrado."`.

- [ ] **Step 1:** Testes (Mockito): não-admin recebe `AcessoNegadoException` em todas as operações administrativas; login duplicado (`existeLogin` true); nome `"   "`; senha de 7 caracteres rejeitada e 8 aceita; não exclui/desativa a si mesmo; não rebaixa último admin; autor com eventos não excluído; visualizador excluído chama `excluir`; senha gravada começa com `pbkdf2$`; troca da própria senha exige a atual; perfil próprio inalterável.
- [ ] **Step 2:** → FAIL. **Step 3:** Implementar. **Step 4:** → PASS.
- [ ] **Step 5:** Commit `feat: regras de usuários no serviço` + push.

### Task 8: EventoService

**Files:** Create `service/EventoService.java`; Test `service/EventoServiceTest.java`

**Interfaces:**
- Produces: `EventoService(EventoRepository, AutorizacaoService)`; `FORMATO_DATA = "dd/MM/uuuu"` com `ResolverStyle.STRICT`; limites `TAMANHO_MAXIMO_NOME = 120`, `TAMANHO_MAXIMO_LOCAL = 120`, `TAMANHO_MAXIMO_DESCRICAO = 2000`, ano entre 1900 e 2100.
  - `static LocalDate converterData(String texto)` → `ValidacaoException("Data inválida. Use o formato dd/mm/aaaa.")`
  - `static LocalDate converterDataOpcional(String texto)` (vazio/máscara vazia ⇒ `null`)
  - `void validar(String nome, LocalDate data, String local, String descricao)`
  - `Evento criar(Usuario atual, String nome, String data, String local, String descricao)` (autor = `atual.getId()`)
  - `Evento atualizar(Usuario atual, int eventoId, String nome, String data, String local, String descricao)`
  - `void excluir(Usuario atual, int eventoId)`
  - `List<Evento> listarDoAutor(Usuario atual, FiltroEvento f)` (exige AUTOR)
  - `List<Evento> listarCompartilhados(Usuario atual, FiltroEvento f)` (exige VISUALIZADOR)
  - `Evento buscarParaVisualizacao(Usuario atual, int eventoId)`
  - `Evento buscarParaAlteracao(Usuario atual, int eventoId)`
  - Filtro com `dataInicio` depois de `dataFim` ⇒ `ValidacaoException("A data inicial não pode ser posterior à data final.")`.

- [ ] **Step 1:** Testes: `31/02/2026` e `29/02/2026` rejeitados; `29/02/2028` aceito; nome/local só espaços; nome de 121 caracteres; autor2 alterando evento de autor1 ⇒ `NaoEncontradoException`; admin e visualizador não criam; criado usa id da sessão; visualizador sem compartilhamento ⇒ `NaoEncontradoException("Evento não encontrado.")`.
- [ ] **Step 2–4:** FAIL → implementar → PASS.
- [ ] **Step 5:** Commit `feat: regras de eventos no serviço` + push.

### Task 9: MidiaService e miniaturas

**Files:** Create `service/MidiaService.java`, `service/GeradorMiniatura.java`, `config/ArquivosTemporarios.java`; Test `service/MidiaServiceTest.java`, `service/GeradorMiniaturaTest.java`

**Interfaces:**
- Produces: `GeradorMiniatura`: `LADO_MAXIMO = 200`; `byte[] gerar(BufferedImage imagem)` (PNG, proporção mantida).
- Produces: `ArquivosTemporarios(Path diretorio)`: `Path criar(String extensao)` (nome `midia-<UUID>.<extensao>`, extensão só de `[a-z0-9]{1,5}`), `void limpar()`.
- Produces: `MidiaService(MidiaRepository, EventoRepository, AutorizacaoService, GeradorMiniatura, ArquivosTemporarios)`; `DIMENSAO_MAXIMA_IMAGEM = 12000` (largura e altura, lidas pelo `ImageReader` antes de decodificar):
  - `Midia preparar(String nomeArquivo, byte conteudo[])` — tipo pela extensão (`Midia.paraArquivo`); vazio ⇒ `"O arquivo está vazio."`; acima do limite ⇒ `"Arquivo acima do limite de 10 MB para imagens."`/`"... 100 MB para vídeos."`; assinatura inválida ⇒ `"O conteúdo do arquivo não corresponde a uma imagem JPEG/PNG ou a um vídeo MP4."`; extensão não suportada ⇒ `"Formato não suportado. Use JPEG, PNG ou MP4."`; calcula SHA-256 (hex minúsculo), mime, tamanho, miniatura (imagens).
  - `Midia adicionar(Usuario atual, int eventoId, Path arquivo)` — confere tamanho com `Files.size` **antes** de ler.
  - `Midia adicionar(Usuario atual, int eventoId, String nomeArquivo, byte conteudo[])`
  - `List<Midia> listar(Usuario atual, int eventoId)`
  - `byte[] obterConteudo(Usuario atual, int midiaId)`
  - `void remover(Usuario atual, int midiaId)`
  - `Path extrairParaArquivoTemporario(Usuario atual, int midiaId)` — nunca usa o nome original.
  - Leitura/remoção checam `podeVerEvento`/`podeAlterarEvento` do evento dono **antes** do conteúdo; sem permissão ⇒ `NaoEncontradoException("Mídia não encontrada.")`.

- [ ] **Step 1:** Testes: PNG real gerado em memória aceito (miniatura ≤ 200 px); bytes `MZ` renomeados `.jpg` rejeitados; PNG renomeado `.mp4` rejeitado; 0 bytes rejeitado; imagem `10L*1024*1024 + 1` rejeitada antes de decodificar (cabeçalho JPEG + zeros); vídeo `100L*1024*1024 + 1` rejeitado; extensão `.gif` rejeitada; visualizador sem compartilhamento ⇒ `NaoEncontradoException`; temporário com nome `../../x.mp4` gera `midia-<uuid>.mp4` dentro do diretório.
- [ ] **Step 2–4:** FAIL → implementar → PASS.
- [ ] **Step 5:** Commit `feat: mídias com validação por assinatura, miniaturas e temporários seguros` + push.

### Task 10: CompartilhamentoService

**Files:** Create `service/CompartilhamentoService.java`; Test `service/CompartilhamentoServiceTest.java`

**Interfaces (Produces):** `CompartilhamentoService(CompartilhamentoRepository, EventoRepository, UsuarioRepository, AutorizacaoService)`:
- `void compartilhar(Usuario atual, int eventoId, int visualizadorId)` — dono; destino VISUALIZADOR e ativo (`"Só é possível compartilhar com visualizadores ativos."`); duplicado ⇒ `ValidacaoException("Este evento já está compartilhado com esse usuário.")`.
- `void revogar(Usuario atual, int eventoId, int visualizadorId)` — inexistente ⇒ `NaoEncontradoException("Compartilhamento não encontrado.")`.
- `List<Compartilhamento> listar(Usuario atual, int eventoId)`; `List<Usuario> listarDisponiveis(Usuario atual, int eventoId)` (visualizadores ativos ainda sem acesso).

- [ ] **Step 1:** Testes: duplicado rejeitado; com autor/admin rejeitado; inativo rejeitado; não dono ⇒ `NaoEncontradoException`; revogar chama `remover`; disponíveis excluem quem já tem acesso.
- [ ] **Step 2–4:** FAIL → implementar → PASS. **Step 5:** Commit `feat: compartilhamento e revogação` + push.

### Task 11: Exportação e importação (JSON e binário)

**Files:** Create `service/exportacao/Exportador.java`, `ExportadorJson.java`, `ExportadorBinario.java`, `EventoExportado.java`, `MidiaExportada.java`, `EntradaLimitada.java`; `service/ExportacaoService.java`, `service/RelatorioImportacao.java`; Test `service/exportacao/ExportadorJsonTest.java`, `ExportadorBinarioTest.java`, `service/ExportacaoServiceIT.java`

**Interfaces (Produces):**
- `interface Exportador { void exportar(List<EventoExportado> eventos, OutputStream saida) throws IOException; List<EventoExportado> importar(InputStream entrada) throws IOException; String getExtensao(); String getDescricao(); }`
- `EventoExportado`: `String nome; String data` (ISO); `String local; String descricao; List<MidiaExportada> midias; List<String> loginsCompartilhados`.
- `MidiaExportada`: `TipoMidia tipo; String nomeOriginal; String tipoMime; byte conteudo[]`.
- `ExportadorJson`: extensão `json`; raiz `{"formato":"gerenciador-eventos","versao":1,"eventos":[...]}`; mídia com `tipo`, `nomeOriginal`, `tipoMime`, `tamanho`, `sha256`, `conteudoBase64`; importação confere `formato`, `versao`, `tamanho` e `sha256`.
- `ExportadorBinario`: extensão `gevt`; `ASSINATURA = "GEVT"`, `VERSAO = 1`; layout do guia 11.3 com `DataOutputStream`; limites `MAXIMO_EVENTOS = 10000`, `MAXIMO_MIDIAS_POR_EVENTO = 1000`, `MAXIMO_COMPARTILHAMENTOS = 10000`, tamanho de mídia `0 < t <= Video.TAMANHO_MAXIMO`. **Sem** `ObjectInputStream`.
- Erros de formato nos dois ⇒ `ValidacaoException("Arquivo de importação inválido ou corrompido.")` (`EOFException`, assinatura, versão, limites, JSON malformado).
- `EntradaLimitada(InputStream, long limite)`: lança `IOException` ao passar de `TAMANHO_MAXIMO_ARQUIVO = 1L * 1024 * 1024 * 1024`.
- `RelatorioImportacao`: `int eventos; int midias; int compartilhamentos; List<String> avisos` + `String resumo()`.
- `ExportacaoService(EventoRepository, MidiaRepository, CompartilhamentoRepository, UsuarioRepository, EventoService, MidiaService, AutorizacaoService, Conexao)`:
  - `void exportar(Usuario atual, List<Integer> eventoIds, Exportador exportador, OutputStream saida)` (lista vazia = todos do autor; ids de outro autor ⇒ `NaoEncontradoException`)
  - `RelatorioImportacao importar(Usuario atual, Exportador exportador, InputStream entrada)` — tudo em `conexao.emTransacao`; valida com `eventoService.validar` e `midiaService.preparar`; autor = `atual`; logins inexistentes/não visualizadores/inativos viram aviso `"Login 'x' ignorado: não é um visualizador ativo."`.

- [ ] **Step 1:** Testes unitários de ida e volta para cada formato (2 eventos, 1 imagem, 1 vídeo de bytes `ftyp`, 2 logins); truncado na metade ⇒ `ValidacaoException`; assinatura `XXXX`; quantidade negativa; JSON com `sha256` alterado.
- [ ] **Step 2:** `ExportacaoServiceIT`: exporta do autor1, importa no autor2 em banco limpo: contagens iguais, SHA-256 das mídias iguais, compartilhamentos religados por login, aviso para login inexistente; importação com evento inválido no meio ⇒ nenhum evento gravado.
- [ ] **Step 3–5:** FAIL → implementar → PASS. **Step 6:** Commit `feat: exportação e importação em JSON e binário próprio` + push.

### Task 12: Controllers, contexto da aplicação e dados de demonstração

**Files:** Create `controller/LoginController.java`, `UsuarioController.java`, `EventoController.java`, `MidiaController.java`, `CompartilhamentoController.java`, `ExportacaoController.java`; `config/ContextoAplicacao.java`, `config/DadosDemo.java`; `scripts/GerarRecursos.java`, `scripts/gerar-video-demo.ps1`, `scripts/gerar-video-demo.sh`; recursos `src/main/resources/demo/*.jpg|png|mp4`; Test `config/DadosDemoIT.java`, `controller/ControllersIT.java`

**Interfaces (Produces):**
- `ContextoAplicacao(Configuracao config)` monta tudo (Conexao, repositórios, serviços, controllers, `Sessao`, `ArquivosTemporarios`); `void inicializarBanco(boolean recriarDemo)` (cria diretórios, `InicializadorBanco.inicializar`, carrega `DadosDemo` se vazio ou se `recriarDemo` — que apaga o arquivo antes); getters `getLoginController()`, `getUsuarioController()`, `getEventoController()`, `getMidiaController()`, `getCompartilhamentoController()`, `getExportacaoController()`, `getSessao()`, `getConfiguracao()`.
- Controllers recebem o Service e a `Sessao` e sempre passam `sessao.getUsuario()`. Assinaturas espelham os serviços sem o parâmetro `Usuario atual`, com estas exceções explícitas: `LoginController.entrar(String login, char senha[])` → `Usuario`, `sair()`, `getUsuarioLogado()`; `UsuarioController.listar(String nome, String login, Perfil perfil)` monta o `FiltroUsuario`; `MidiaController.prepararReproducao(int midiaId)` → `Path` (chama `extrairParaArquivoTemporario`); `ExportacaoController.exportar(List<Integer> ids, Path destino)` e `importar(Path origem)` escolhem `Exportador` pela extensão (`.json` / `.gevt`; outra ⇒ `ValidacaoException("Escolha um arquivo .json ou .gevt.")`); `EventoController.listarMeusEventos(String nome, String dataInicio, String dataFim, String local)` e `listarCompartilhados(String nome, String dataInicio, String dataFim, String local, String autor)` convertem datas com `EventoService.converterDataOpcional`.
- `DadosDemo(ContextoAplicacao)`: `SENHA_DEMO = "Demo@2026"`; cria admin pelo repositório (bootstrap) e os demais pelo `UsuarioService`; eventos criados **pelos serviços** com a sessão do autor:
  - autor1: "Formatura de Engenharia 2026" (2 imagens + vídeo; compartilhado só com visu1), "Viagem a Paraty" (2 imagens; visu1 e visu2), "Reunião de planejamento" (sem mídia, não compartilhado).
  - autor2: "Aniversário da Júlia" (1 imagem; visu1), "Workshop de Java" (não compartilhado).
- `scripts/GerarRecursos.java` (execução: `java scripts/GerarRecursos.java`): gera com Java2D o logo (`src/main/resources/imagens/logo.png` 512 px, `splash.png`), ícones `src/main/resources/imagens/icone-{16,24,32,48,64,128,256}.png`, `src/main/instalador/icone.ico` (entradas PNG) e `icone.png`, e as imagens de demonstração. `gerar-video-demo` usa ffmpeg (`testsrc2` + texto + tom de 440 Hz, 6 s, 640×360, `libx264 -pix_fmt yuv420p`, `aac`, `-movflags +faststart`).

- [ ] **Step 1:** `DadosDemoIT`: 5 usuários com hash `pbkdf2$`; visu1 vê 3 eventos, visu2 vê 1 e não vê "Formatura de Engenharia 2026"; evento principal tem 2 imagens e 1 vídeo com SHA-256 iguais aos recursos.
- [ ] **Step 2:** `ControllersIT`: fluxo pelo contexto (login autor1 → cria → compartilha com visu1 → sair → visu1 lista → visu2 não lista → revoga → visu1 não lista); controller sem login lança `AcessoNegadoException`.
- [ ] **Step 3–5:** FAIL → implementar → PASS. **Step 6:** Commit `feat: controllers, contexto da aplicação e dados de demonstração` + push.

### Task 13: Base visual, splash e inicialização

**Files:** Create `view/componentes/Tema.java`, `Icones.java`, `Imagens.java`, `Mensagens.java`, `Tarefa.java`, `Botoes.java`, `ModeloTabela.java`; `view/JanelaSplash.java`; `src/main/resources/tema/FlatLightLaf.properties`; Modify `App.java`

**Interfaces (Produces):**
- `Tema.aplicar()` — FlatLaf claro com `FlatLaf.registerCustomDefaultsSource("tema")`; cor de destaque `#4F46E5`, fundo `#F7F7FB`, fonte padrão 13 pt, cantos arredondados 10; constantes de cor `COR_PRIMARIA`, `COR_FUNDO`, `COR_TEXTO_SECUNDARIO`.
- `Icones.criar(Ikon ikon)` (16 px, cor do tema) e constantes `NOVO`, `EDITAR`, `EXCLUIR`, `SALVAR`, `CANCELAR`, `BUSCAR`, `LIMPAR`, `MIDIAS`, `COMPARTILHAR`, `DETALHES`, `REPRODUZIR`, `EXPORTAR`, `IMPORTAR`, `SAIR`, `ENTRAR`, `CONTA`, `SOBRE`, `SENHA`, `ATIVAR`, `DESATIVAR`, `REVOGAR`, `ADICIONAR`, `REMOVER`, `USUARIOS`, `EVENTOS`.
- `Imagens.getIconesAplicacao()` → `List<Image>` (16…256); `Imagens.getLogo(int lado)`.
- `Mensagens`: `void erro(Component pai, Throwable e)` (`AplicacaoException` ⇒ mensagem própria; outras ⇒ `"Não foi possível concluir a operação. Detalhes técnicos foram registrados no log."` + `Logger.log(SEVERE)`), `void info(Component pai, String m)`, `boolean confirmar(Component pai, String m)` (`showConfirmDialog` com "Sim"/"Não").
- `Tarefa.executar(Component pai, Callable<T> trabalho, Consumer<T> aoConcluir)` — `SwingWorker`, cursor de espera, desabilita o componente durante a execução, erros via `Mensagens.erro`.
- `Botoes.criar(String texto, Ikon icone, String nome)` (`setName(nome)`, tooltip, mnemônico opcional).
- `ModeloTabela<T>` abstrato (`AbstractTableModel` com `setLinhas(List<T>)`, `getLinha(int)`).
- `JanelaSplash` (`JWindow` com logo, nome, versão e `JProgressBar` indeterminada; `setName("janelaSplash")`).
- `App.main(String args[])`: `Log.configurar`, `Tema.aplicar`, splash, `SwingWorker` com `ContextoAplicacao.inicializarBanco(args contém "--reset-demo")` + `ArquivosTemporarios.limpar()`, fecha o splash (mínimo 1,2 s) e abre `TelaLogin`; falha na inicialização ⇒ diálogo de erro e saída com código 1.

- [ ] **Step 1:** Rodar `java scripts/GerarRecursos.java` e `scripts/gerar-video-demo.ps1`; conferir arquivos gerados.
- [ ] **Step 2:** `mvn -q verify` → PASS; `java -jar target/gerenciador-eventos.jar` mostra splash e abre o login (Task 14 entrega o login; até lá um `JFrame` provisório).
- [ ] **Step 3:** Commit `feat: tema, ícones, splash e inicialização da aplicação` + push.

### Task 14: Login, janela principal, minha conta e Sobre

**Files:** Create `view/TelaLogin.java`, `view/TelaPrincipal.java`, `view/DialogoMinhaConta.java`, `view/DialogoSobre.java`

**Interfaces:**
- Consumes: `ContextoAplicacao`, `LoginController`, `UsuarioController.alterarPropriaSenha/alterarProprioNome`, `Tema`, `Icones`, `Imagens`, `Mensagens`, `Tarefa`, `Configuracao.getVersao()`, `/sobre.properties`.
- Produces: `TelaLogin(ContextoAplicacao)` (`setName("telaLogin")`; campos `campoLogin`, `campoSenha`, botão `botaoEntrar`; Enter envia); `TelaPrincipal(ContextoAplicacao)` (`setName("telaPrincipal")`, `JTabbedPane` `abas` montado **pelo perfil**: ADMINISTRADOR → aba "Usuários" (`PainelUsuarios`); AUTOR → "Meus eventos" (`PainelMeusEventos`); VISUALIZADOR → "Eventos compartilhados" (`PainelEventosCompartilhados`); barra superior com nome/perfil e botões `botaoMinhaConta`, `botaoSobre`, `botaoSair`); "Sair" encerra a sessão, fecha a janela e abre `TelaLogin`. Todas as janelas chamam `setIconImages(Imagens.getIconesAplicacao())`.
- Sobre: nome "Gerenciador de Eventos", versão, integrante "Gildean Monteiro Do Nascimento", disciplina "PRJ", professor "Mozar", instituição "FAETERJ", tecnologias (Java 21, Swing, FlatLaf, SQLite, Maven, Gson, Ikonli), lidos de `sobre.properties`.
- Até as Tasks 15–18, as abas usam um `JPanel` provisório com o nome do painel.

- [ ] **Step 1:** Implementar. **Step 2:** Abrir o JAR e entrar com as cinco contas, conferindo as abas por perfil. **Step 3:** `mvn -q verify` → PASS. **Step 4:** Commit `feat: telas de login, principal, minha conta e sobre` + push.

### Task 15: Gestão de usuários (Administrador)

**Files:** Create `view/PainelUsuarios.java`, `view/DialogoUsuario.java`, `view/ModeloTabelaUsuarios.java`

**Interfaces:** Consumes `UsuarioController` (`listar(String nome, String login, Perfil perfil)`, `criar`, `atualizar`, `excluir`, `alterarSituacao`, `redefinirSenha`, `buscar`). Produces `PainelUsuarios(ContextoAplicacao)` com filtros `filtroNomeUsuario`, `filtroLoginUsuario`, `filtroPerfilUsuario` (combo com "Todos"), tabela `tabelaUsuarios` (Nome, Login, Perfil, Situação; ordenável), botões `botaoNovoUsuario`, `botaoEditarUsuario`, `botaoExcluirUsuario`, `botaoAtivarDesativar`, `botaoRedefinirSenha`; `DialogoUsuario` modal (inclusão com senha + confirmação; edição sem senha).

- [ ] **Step 1:** Implementar com confirmação (`Mensagens.confirmar`) para excluir, desativar e redefinir senha. **Step 2:** Testar manualmente como `admin`. **Step 3:** `mvn -q verify`. **Step 4:** Commit `feat: tela de gestão de usuários` + push.

### Task 16: Meus eventos (Autor) com exportação/importação

**Files:** Create `view/PainelMeusEventos.java`, `view/DialogoEvento.java`, `view/ModeloTabelaEventos.java`

**Interfaces:** Consumes `EventoController`, `ExportacaoController`, `DialogoMidias` (Task 17), `DialogoCompartilhamento` (Task 17), `DialogoDetalhesEvento` (Task 18) — até existirem, botões chamam `Mensagens.info("Em construção")`. Produces `PainelMeusEventos(ContextoAplicacao)`: filtros `filtroNomeEvento`, `filtroDataInicio`, `filtroDataFim` (máscara `##/##/####`), `filtroLocalEvento`, botões `botaoBuscar`, `botaoLimparFiltros`; tabela `tabelaEventos` (Nome, Data dd/MM/yyyy, Local; ordenável por data real); botões `botaoNovoEvento`, `botaoEditarEvento`, `botaoExcluirEvento`, `botaoMidias`, `botaoCompartilhar`, `botaoDetalhes`, `botaoExportar` (seleção ou todos; `JFileChooser` com filtros JSON/GEVT), `botaoImportar` (resumo do `RelatorioImportacao`). `DialogoEvento`: `campoNomeEvento`, `campoDataEvento`, `campoLocalEvento`, `campoDescricaoEvento`, `botaoSalvarEvento`, `botaoCancelarEvento`.

- [ ] **Step 1:** Implementar. **Step 2:** Testar como `autor1` (criar, editar, excluir com confirmação, filtros, exportar/importar). **Step 3:** `mvn -q verify`. **Step 4:** Commit `feat: tela meus eventos com exportação e importação` + push.

### Task 17: Mídias e compartilhamento (Autor)

**Files:** Create `view/DialogoMidias.java`, `view/componentes/PainelMiniaturas.java`, `view/DialogoImagemAmpliada.java`, `view/DialogoCompartilhamento.java`

**Interfaces:** Consumes `MidiaController` (`listar`, `adicionar(int eventoId, Path)`, `remover`, `obterConteudo`, `prepararReproducao`) e `CompartilhamentoController`. Produces:
- `PainelMiniaturas(Consumer<Midia> aoAbrir)` com `setMidias(List<Midia>)`, seleção única (`getSelecionada()`), vídeos com ícone de vídeo e nome.
- `DialogoMidias(Window, ContextoAplicacao, Evento)` (`dialogoMidias`; botões `botaoAdicionarMidia` com `JFileChooser` múltiplo filtrando jpg/jpeg/png/mp4, `botaoRemoverMidia` com confirmação, `botaoReproduzirVideo`; adição em `Tarefa`).
- `DialogoImagemAmpliada(Window, String titulo, byte conteudo[])` com `JScrollPane`.
- `DialogoCompartilhamento(Window, ContextoAplicacao, Evento)` (`dialogoCompartilhamento`; `tabelaComAcesso` (Nome, Login, Desde), `comboDisponiveis`, `botaoConceder`, `botaoRevogar` com confirmação).

- [ ] **Step 1:** Implementar. **Step 2:** Testar como `autor1`. **Step 3:** `mvn -q verify`. **Step 4:** Commit `feat: telas de mídias e compartilhamento` + push.

### Task 18: Eventos compartilhados e detalhes (Visualizador e Autor)

**Files:** Create `view/PainelEventosCompartilhados.java`, `view/DialogoDetalhesEvento.java`

**Interfaces:** Consumes `EventoController.listarCompartilhados`, `buscarParaVisualizacao`, `MidiaController`, `PainelMiniaturas`, `DialogoImagemAmpliada`. Produces `PainelEventosCompartilhados(ContextoAplicacao)` (`tabelaCompartilhados` com Nome, Data, Local, Autor; filtros nome, datas, local, `filtroAutor`; `botaoDetalhesCompartilhado`); `DialogoDetalhesEvento(Window, ContextoAplicacao, int eventoId)` (`dialogoDetalhes`; dados completos, miniaturas de imagens (clique amplia), `listaVideos` + `botaoReproduzir` que extrai para temporário e chama `Desktop.getDesktop().open` em `Tarefa`, com mensagem se não houver player).

- [ ] **Step 1:** Implementar. **Step 2:** Testar como `visu1` (vê 3, abre imagem, reproduz vídeo) e `visu2` (não vê a formatura). **Step 3:** `mvn -q verify`. **Step 4:** Commit `feat: eventos compartilhados e detalhes com reprodução de vídeo` + push.

### Task 19: Testes de segurança e caixa-preta

**Files:** Create `src/test/java/.../seguranca/SenhaSegurancaIT.java`, `AcessoIndevidoIT.java`, `InjecaoSqlIT.java`, `MidiaSegurancaTest.java`; `src/test/java/.../caixapreta/CaixaPretaIT.java`; `docs/testes/caixa-preta.md`

- [ ] **Step 1:** `SenhaSegurancaIT`: todos os `senha_hash` do banco de demonstração começam com `pbkdf2$600000$`… (com iterações do teste) e nenhum contém `Demo@2026`; salts distintos.
- [ ] **Step 2:** `AcessoIndevidoIT`: chamadas diretas aos **serviços** (sem tela): admin abre evento/mídia ⇒ `NaoEncontradoException`; visu2 abre evento principal e conteúdo de mídia ⇒ negado; visu1 após revogação ⇒ negado; autor2 edita/exclui/compartilha evento de autor1 ⇒ negado.
- [ ] **Step 3:** `InjecaoSqlIT`: entradas `' OR '1'='1`, `%`, `_`, `\`, `'; DROP TABLE evento; --` em todos os filtros e no login: sem exceção, sem vazamento, tabelas intactas.
- [ ] **Step 4:** `MidiaSegurancaTest`: extensão falsa, nome com `../`, mídia gigante.
- [ ] **Step 5:** `CaixaPretaIT` parametrizado com os cenários derivados pelo Grok 4.7 (arquivo em `docs/testes/caixa-preta.md`, cada linha mapeada para `CaixaPretaIT#cbNN`).
- [ ] **Step 6:** `mvn verify` → PASS. **Step 7:** Commit `test: segurança e caixa-preta` + push.

### Task 20: Testes E2E pela interface

**Files:** Create `src/test/java/.../e2e/FluxoCompartilhamentoE2E.java`

- [ ] **Step 1:** Cenário do guia 13.4 com AssertJ Swing (`Robot`, `FrameFixture`, `WindowFinder.findFrame("telaPrincipal")`), contexto em `@TempDir`, imagem anexada via `JFileChooserFixture`.
- [ ] **Step 2:** `mvn verify -Pe2e` → PASS (registrar `--add-opens` se necessários). **Step 3:** Commit `test: cenário E2E de compartilhamento pela interface` + push.

### Task 21: Perfil de segurança e auditoria

**Files:** Modify `pom.xml` (perfil `seguranca`: SpotBugs `effort=Max`, `threshold=Low` com FindSecBugs, `excludeFilterFile` `spotbugs-exclusoes.xml` só com justificativas; Dependency-Check com `nvdApiKeyEnvironmentVariable=NVD_API_KEY`, `formats` HTML+JSON, `failBuildOnCVSS=7`); Create `spotbugs-exclusoes.xml`, `docs/seguranca/auditoria.md`

- [ ] **Step 1:** `mvn verify -Pseguranca`; corrigir achados reais (teste antes da correção).
- [ ] **Step 2:** Revisão independente do GPT-5.6 Terra (OmniRoute) sobre `security/`, `service/`, `repository/jdbc/`, `service/exportacao/`; classificar cada apontamento (Confirmada/Suspeita/Sem problemas) com evidência.
- [ ] **Step 3:** Preencher `docs/seguranca/auditoria.md` (SEG-01…SEG-08) e copiar relatórios para `docs/relatorios/seguranca/`. **Step 4:** Commit `docs: auditoria de segurança com evidências` + push.

### Task 22: Cobertura interpretada

- [ ] **Step 1:** `mvn verify` e `mvn verify -Pe2e`; copiar `target/site/jacoco/` para `docs/relatorios/cobertura/`.
- [ ] **Step 2:** `docs/testes/cobertura.md` com percentuais por pacote (linhas e ramos), o que não é coberto e por quê, próximos testes. **Step 3:** Commit + push.

### Task 23: Skills do projeto e scripts de verificação

**Files:** Create `.claude/skills/{nova-funcionalidade-camadas,testes-unitarios,testes-integracao,testes-e2e,caixa-preta,cobertura,auditoria-seguranca,diagnostico-falhas}/SKILL.md`; `scripts/verificar-tudo.sh`, `scripts/verificar-tudo.ps1`

- [ ] **Step 1:** Cada skill com as seções exigidas (Tarefas, Pré-condições, Comandos, Critérios de sucesso, Coleta de resultados, Diagnóstico de falhas, Orientações de correção), específica deste projeto (classes, comandos e caminhos reais).
- [ ] **Step 2:** `scripts/verificar-tudo.*`: `mvn clean verify`, `mvn verify -Pe2e`, `mvn verify -Pseguranca` (pula Dependency-Check sem `NVD_API_KEY`, avisando), copia relatórios para `docs/relatorios/`; código de saída ≠ 0 em falha.
- [ ] **Step 3:** Rodar `scripts/verificar-tudo.ps1` → sucesso. **Step 4:** Commit + push.

### Task 24: Instalador e pacote de entrega

**Files:** Modify `pom.xml` (perfil `instalador` com `exec-maven-plugin` 3.8.0 chamando `jpackage`; perfis ativados por SO definindo `jpackage.tipo` = `msi`/`deb` e o ícone); Create `scripts/montar-entrega.ps1`, `scripts/montar-entrega.sh`, `exemplos/exportacao/eventos-exemplo.json`, `eventos-exemplo.gevt`, `docs/distribuicao/teste-instalador.md`, `LEIA-ME-PRIMEIRO.txt` (modelo)

- [ ] **Step 1:** `mvn -Pinstalador package` no Windows → `target/instalador/GerenciadorEventos-1.0.0.msi` (`--win-menu --win-shortcut --win-dir-chooser --win-per-user-install`, `--vendor "Gildean Monteiro Do Nascimento"`).
- [ ] **Step 2:** No WSL (Ubuntu 24.04): `mvn -Pinstalador package` → `.deb` (`--linux-shortcut`).
- [ ] **Step 3:** Testar instalação (Windows por usuário; Linux no WSL sem JDK no PATH), login das três contas, imagem, vídeo, persistência, desinstalação; registrar em `docs/distribuicao/teste-instalador.md` com prints.
- [ ] **Step 4:** `montar-entrega` gera `entrega/` (código-fonte limpo via `git archive`, instaladores, LEIA-ME) e o `.zip`. **Step 5:** Commit + push.

### Task 25: Documentação final, registro de IA e roteiro do professor

**Files:** Create/complete `README.md`, `docs/arquitetura.md` (Mermaid de classes e camadas, fluxo de uma operação), `docs/decisoes-tecnicas.md`, `docs/licencas.md`, `docs/uso-ia/registro.md`, `docs/uso-ia/prompts-exemplo.md`, `docs/uso-ia/ferramentas.md`, `docs/uso-ia/omniroute/` (histórico exportado sem chaves nem dados pessoais)

- [ ] **Step 1:** README com tudo do guia 15 (requisitos, compilar, executar, instalar, testes, cobertura, auditoria, contas, mídias e limites, gerar instalador com WiX, local do banco e remoção).
- [ ] **Step 2:** Revisão do README pelo GLM-5 (OmniRoute) como "professor que só tem o README"; aplicar correções.
- [ ] **Step 3:** Rodar o roteiro do guia 19 do zero numa cópia limpa (`git clone` em pasta temporária): `mvn clean package`, `java -jar`, passos 3–10.
- [ ] **Step 4:** Commit `docs: documentação final e registro do uso de IA` + push.
