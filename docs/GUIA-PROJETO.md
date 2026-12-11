# Guia do Projeto: Gerenciador de Eventos (PRJ)

Documento de referência para construir o trabalho com o Claude Code. Ele reúne três coisas:

1. **O que o enunciado exige** (PDF "Trabalho de PRJ: Gerenciador de Eventos", versão 1.0 de 11/11/2026).
2. **Como o conteúdo da disciplina funciona e como o professor programa** (Unidade 1, encontros de aritmética, lógica, seleção, repetição, entrada e saída, POO e o projeto do Jogo da Velha).
3. **Como o projeto deve ser programado**, juntando os dois: arquitetura, banco, segurança, testes, harness, skills, entrega.

> Para o agente: este arquivo é a especificação. Antes de qualquer tarefa, leia as seções 3 a 9. Em conflito entre este guia e o PDF, o PDF vence. Em conflito entre conveniência e uma regra marcada como **OBRIGATÓRIO**, a regra vence.

---

## Sumário

1. Visão geral e metas de pontuação
2. Como o conteúdo da disciplina funciona (base de estilo)
3. Convenções de código obrigatórias
4. Stack técnica
5. Arquitetura em camadas
6. Modelo de dados (SQLite)
7. Regras de negócio e autorização
8. Funcionalidades por perfil e telas
9. Segurança
10. Mídias (imagens e vídeos)
11. Exportação e importação
12. Interface gráfica e distribuição
13. Testes, cobertura e auditoria
14. Harness, skills, plugins, MCPs e OmniRoute
15. Documentação e registro do uso de IA
16. Estrutura de diretórios
17. Plano de execução até 11/12/2026
18. Checklist de pontuação (42 pontos)
19. Roteiro de verificação do professor
20. Primeiro prompt para o Claude Code

---

## 1. Visão geral e metas de pontuação

Aplicação **desktop em Java** para cadastrar, organizar, consultar e compartilhar eventos (viagem, festa, formatura, reunião etc.). Cada evento tem nome, data, local e, opcionalmente, descrição, imagens e vídeos. Três perfis: **Administrador**, **Autor** e **Visualizador**.

**Entrega:** 11/12/2026 até 23h59, pelo 11CodeClass. Não há apresentação: o professor corrige sozinho, compilando e executando a partir do README. **Se não for reproduzível, não pontua.**

**Pontuação:** 42 pontos possíveis, nota limitada a 10,0. Grupo de até 3 pessoas (estou solo, não irei fazer em grupo).

**Estratégia:**

- **Prioridade 1:** núcleo mínimo da seção 9 do PDF. Sem ele, nada mais é avaliado.
- **Prioridade 2:** itens de maior valor por esforço (funcionalidades 11 pts, arquitetura 6 pts, IA 7 pts).
- **Meta:** mirar em 25+ pontos implementados e evidenciados, para ter margem caso o professor não aceite algum item.

### Núcleo mínimo (habilita a correção)

A aplicação precisa, antes de tudo:

1. Ser um programa desktop em Java.
2. Compilar e executar segundo as instruções enviadas.
3. Ter interface gráfica funcional.
4. Permitir login.
5. Permitir cadastrar e consultar eventos.
6. Usar persistência de dados.
7. Ter contas de teste para os três perfis.

---

## 2. Como o conteúdo da disciplina funciona (base de estilo)

O código do projeto deve parecer escrito por quem fez a disciplina. Esta seção resume o que foi visto e como o professor programa.

### 2.1 Unidade 1: a base

| Tema | Como funciona | Como o professor usa |
|---|---|---|
| Estrutura | `import java.util.*;`, classe `public` dá nome ao arquivo, constantes, sub-rotinas, `main` | Constantes como `public static final int MAX = 100;` |
| Tipos | `int`, `long`, `double`, `boolean`, `char`, `String`; cada primitivo tem classe associada (`int → Integer`) | `Integer.parseInt`, `Double.parseDouble` para converter texto |
| Aritmética | `+ - * / %`, `Math.pow`, `Math.sqrt`; divisão entre inteiros trunca (`7/2 = 3`); basta um real para virar divisão real | `%` para paridade e último dígito; `/` para cortar dígito |
| Relacionais e lógicos | `> >= < <= == !=`, `&& || !`; intervalos como `n >= 0 && n <= 10` | **Strings nunca com `==`**: sempre `equals` ou `compareTo` |
| Entrada | `Scanner` com `next`, `nextInt`, `nextDouble`, `nextLine` | Cuidado com o ENTER pendente após `nextInt` |
| Saída | `System.out.printf` com `%d`, `%f`, `%.2f`, `%s`, `%04d`, largura `%-10s` | Formatação sempre explícita |
| Seleção | `if-else`, cadeia `else if` (ordem importa), `switch` com `break`, switch-expression com `->` e `yield`, ternário | `switch` para valores discretos; `if` para intervalos |
| Repetição | `for` (definida), `while` (indefinida, cara de busca), `do-while` (garante 1ª execução, cara de menu e validação), for-each | Escolhe o laço pela intenção |
| Vetores e matrizes | `tipo nome[] = new tipo[MAX]`; matriz é vetor de vetores | Declaração no estilo `int n[]`, não `int[] n` |
| Strings | `length()`, `substring`, `indexOf` (devolve -1 se não acha) | Busca por parte do texto com `indexOf(parte) != -1` |

### 2.2 POO: como o professor estrutura um programa

O projeto do Jogo da Velha (zip do professor) é o modelo de arquitetura:

| Classe | Papel | Regra |
|---|---|---|
| `Velha` | Regras do domínio (tabuleiro, vencedor, jogada válida) | **Não lê teclado e não imprime nada** |
| `TUI` | Interface com o usuário (Scanner, printf) | Só conversa com o usuário; delega regras para `Velha` |
| `GUISwing` | Interface gráfica alternativa | Troca a `TUI` sem mudar `Velha` |
| `PlayerIA` | Estratégia separada (sugerir jogada) | Responsabilidade isolada em outra classe |
| `JogoVelha` | `main`: cria os objetos e orquestra | Nenhuma regra de negócio |

Os desafios do professor no final do arquivo ("colocar a interação com o usuário em outra classe", "colocar o sugerirJogada como outra classe") mostram a intenção: **separar responsabilidades**. O projeto é a versão grande dessa mesma ideia.

### 2.3 Conceitos de POO cobrados nas listas

| Conceito | Onde apareceu | Como aplicar no projeto |
|---|---|---|
| Encapsulamento (`private` + get/set, `this.x = x`) | Disciplina, Filme | Todas as entidades |
| Classe coleção que encapsula o vetor | Historico, Locadora, Abrigo | Vira Repository (persistência) + Service (regras) |
| Herança (`extends`, `super(...)`) | Gato extends Animal | Hierarquia de mídias |
| Classe abstrata e método abstrato | Animal, Forma, ProdutoAlugavel | `Midia` abstrata |
| Sobrescrita e polimorfismo | `emitirSom()`, `area()`, `getAluguel()` chamados pela classe base | `Midia.validar()`, `Exportador.exportar()` |
| Hierarquia em níveis | ProdutoAlugavel → Filme → FilmeDVD | Opcional, onde fizer sentido |
| Menu com `do-while` + `switch` | Cadastros 2 a 5, Locadoras | Equivalente gráfico: telas e controllers |
| Média ponderada (CR) | Cadastro de Disciplina 4 | Exemplo de regra centralizada em Service |

---

## 3. Convenções de código obrigatórias

**OBRIGATÓRIO para todo código Java do projeto.**

### 3.1 Formatação (padrão do professor)

- Indentação de **3 espaços**, sem tabs.
- Chaves de classe e de método **em linha própria** (estilo Allman), como nos exercícios:

```java
public class Evento
{
   private int id;
   private String nome;

   public String getNome()
   {
      return nome;
   }
}
```

- Vetores declarados no estilo da disciplina: `byte conteudo[]`, `String partes[]`.
- Constantes em `public static final` com nome em maiúsculas: `TAMANHO_MAXIMO_IMAGEM`.
- Fonte em UTF-8 (configurado no `pom.xml`).

### 3.2 Nomes

- Classes, métodos e variáveis **em português, sem acento**, camelCase: `EventoService`, `buscarPorId`, `listarCompartilhados`.
- Sufixos por camada: `Evento` (entidade), `EventoRepository` (interface), `JdbcEventoRepository` (implementação), `EventoService`, `EventoController`, `EventoView` / `TelaMeusEventos`.

### 3.3 Regras de linguagem

- Strings comparadas **sempre** com `equals` / `equalsIgnoreCase` / `compareTo`. Nunca `==`.
- Atributos sempre `private`; acesso por get/set; `this.atributo = parametro` nos setters e construtores.
- Divisões com cuidado de tipo (lembrar `7/2 = 3`); converter explicitamente quando precisar de real.
- Switch-expression (`->`, `yield`) permitido, pois está no material.
- Coleções: os exercícios usaram vetor com `MAX`; no projeto, resultados de banco usam `List<T>` / `ArrayList<T>` porque a quantidade é desconhecida (justificativa registrada em `docs/decisoes-tecnicas.md`).
- Nada de `System.out.printf` em código de produção da interface gráfica; mensagens ao usuário via componentes Swing (`JOptionPane`, rótulos). Log técnico via `java.util.logging` em arquivo.

### 3.4 Regras de separação (herdadas do Jogo da Velha)

- **Entidade não conhece banco nem tela.**
- **View não contém SQL nem regra de negócio.** Só monta componentes e chama o Controller.
- **Controller não contém SQL.** Recebe a ação da tela, chama o Service, devolve o resultado para a tela.
- **Service concentra regra de negócio, validação e autorização.**
- **Repository é o único lugar com SQL.**

---

## 4. Stack técnica

| Item | Escolha | Motivo |
|---|---|---|
| Linguagem | Java 21 (LTS) | Versão atual e estável |
| Interface | **Swing** | Mesmo caminho do `GUISwing.java` do professor; empacotamento mais simples |
| Visual | FlatLaf (tema customizado) | Identidade visual própria (critério 8.3) |
| Banco | SQLite via `org.xerial:sqlite-jdbc` | Embarcado, sem servidor (recomendado no PDF) |
| Build | Maven | **Obrigatório** pelo PDF |
| JSON | Gson | Exportação/importação em texto |
| Testes unitários | JUnit 5 + Mockito | PDF 7.1 |
| Testes de integração | JUnit 5 + SQLite em arquivo temporário (`@TempDir`) + Maven Failsafe (`*IT.java`) | PDF 7.2 |
| Testes E2E | AssertJ Swing | PDF 7.3, pela interface gráfica |
| Cobertura | JaCoCo | PDF 7.5 |
| Segurança | OWASP Dependency-Check + SpotBugs com FindSecBugs | PDF 7.6 |
| Vídeo | Abrir no player do sistema via `Desktop.getDesktop().open(...)`; player embutido via JavaFX `JFXPanel` como melhoria | Swing não reproduz vídeo nativamente |
| Instalador | `jpackage` (JDK) | PDF 8.3 |

### 4.1 Ferramentas de desenvolvimento assistido por IA (PDF seção 6, obrigatório)

| Item | Escolha | Papel |
|---|---|---|
| Agente de programação | Claude Code | Analisa o projeto, planeja, implementa, testa, revisa e documenta |
| Roteador de LLMs | **OmniRoute** | Gateway local que concentra vários provedores e modelos num único endpoint, com fallback entre eles e registro das requisições |
| Plugins | Plugins do Claude Code (ex.: superpowers) | Fluxos prontos de planejamento, TDD, depuração e revisão |
| Skills do projeto | `.claude/skills/` | Procedimentos próprios, versionados no repositório (são estes que pontuam) |
| MCPs | Servidores MCP de documentação, banco, GitHub e busca | Dão ao agente acesso a documentação atualizada, ao SQLite e ao repositório |

Detalhes, regras e limites na seção 14.

**Regra para o agente:** não inventar números de versão. Antes de adicionar dependência, consultar a versão estável mais recente no Maven Central e conferir se não há CVE conhecido.

---

## 5. Arquitetura em camadas

### 5.1 Fluxo de uma ação

```
View (Swing)  →  Controller  →  Service  →  Repository  →  SQLite
   tela           orquestra      regras,      SQL
                                 validação,   parametrizado
                                 autorização
```

O PDF avalia **separação real**, não nome de pacote. Cada camada só conhece a camada imediatamente abaixo, por interface quando possível.

### 5.2 Pacotes

```
br.edu.faeterj.eventos
├── App.java                  (main: splash, inicializa banco, abre login; equivale ao JogoVelha)
├── config/                   (Configuracao, Conexao, InicializadorBanco, DadosDemo)
├── entity/                   (Usuario, Perfil, Evento, Midia, Imagem, Video, Compartilhamento)
├── repository/               (interfaces)
│   └── jdbc/                 (implementações JDBC)
├── service/                  (UsuarioService, AutenticacaoService, EventoService,
│                              MidiaService, CompartilhamentoService, AutorizacaoService,
│                              ExportacaoService)
├── service/exportacao/       (Exportador interface, ExportadorJson, ExportadorBinario)
├── controller/               (LoginController, UsuarioController, EventoController, ...)
├── view/                     (telas Swing)
│   └── componentes/          (botões com ícone, painel de miniaturas, tema)
├── security/                 (GeradorHashSenha, Sessao)
└── exception/                (ValidacaoException, AcessoNegadoException,
                               NaoEncontradoException, RegraNegocioException)
```

### 5.3 Exemplo de cada camada no estilo do professor

**Entidade (encapsulada, como a Disciplina):**

```java
public class Evento
{
   private int id;
   private String nome;
   private LocalDate data;
   private String local;
   private String descricao;
   private int autorId;

   public int getId() { return id; }
   public void setId(int id) { this.id = id; }

   public String getNome() { return nome; }
   public void setNome(String nome) { this.nome = nome; }

   // demais get/set seguem o mesmo padrão
}
```

**Hierarquia com polimorfismo (como Forma / ProdutoAlugavel):**

```java
public abstract class Midia
{
   private int id;
   private int eventoId;
   private String nomeOriginal;
   private String tipoMime;
   private long tamanho;

   public abstract long getTamanhoMaximo();
   public abstract boolean formatoValido(byte cabecalho[]);
   public abstract String getDescricaoTipo();
}

public class Imagem extends Midia
{
   public static final long TAMANHO_MAXIMO = 10L * 1024 * 1024;

   public long getTamanhoMaximo() { return TAMANHO_MAXIMO; }
   public String getDescricaoTipo() { return "Imagem"; }

   public boolean formatoValido(byte cabecalho[])
   {
      // JPEG: FF D8 FF ; PNG: 89 50 4E 47
      ...
   }
}
```

**Repository (único lugar com SQL, sempre parametrizado):**

```java
public class JdbcEventoRepository implements EventoRepository
{
   private Conexao conexao;

   public JdbcEventoRepository(Conexao conexao)
   {
      this.conexao = conexao;
   }

   public List<Evento> buscarPorAutorENome(int autorId, String parteNome)
   {
      String sql = "SELECT id, nome, data, local, descricao, autor_id FROM evento "
                 + "WHERE autor_id = ? AND nome LIKE ? ESCAPE '\\' ORDER BY data";
      ...
      ps.setInt(1, autorId);
      ps.setString(2, "%" + escaparLike(parteNome) + "%");
      ...
   }
}
```

**Service (regra e autorização, nunca só na tela):**

```java
public Evento buscarParaVisualizacao(Usuario usuario, int eventoId)
{
   Evento evento = eventoRepository.buscarPorId(eventoId)
      .orElseThrow(() -> new NaoEncontradoException("Evento não encontrado."));

   if (!autorizacao.podeVerEvento(usuario, evento))
      throw new NaoEncontradoException("Evento não encontrado.");

   return evento;
}
```

Repare: sem permissão, responde "não encontrado" (não "acesso negado"), para não confirmar que um evento privado existe.

**Controller (orquestra, sem SQL):**

```java
public class EventoController
{
   private EventoService eventoService;
   private Sessao sessao;

   public List<Evento> listarMeusEventos(FiltroEvento filtro)
   {
      return eventoService.listarDoAutor(sessao.getUsuario(), filtro);
   }
}
```

---

## 6. Modelo de dados (SQLite)

### 6.1 Script `src/main/resources/db/schema.sql`

```sql
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS usuario (
   id          INTEGER PRIMARY KEY AUTOINCREMENT,
   nome        TEXT    NOT NULL CHECK (length(trim(nome)) > 0),
   login       TEXT    NOT NULL UNIQUE COLLATE NOCASE,
   senha_hash  TEXT    NOT NULL,
   perfil      TEXT    NOT NULL CHECK (perfil IN ('ADMINISTRADOR','AUTOR','VISUALIZADOR')),
   ativo       INTEGER NOT NULL DEFAULT 1 CHECK (ativo IN (0,1)),
   criado_em   TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS evento (
   id          INTEGER PRIMARY KEY AUTOINCREMENT,
   nome        TEXT    NOT NULL CHECK (length(trim(nome)) > 0),
   data        TEXT    NOT NULL,              -- ISO yyyy-MM-dd
   local       TEXT    NOT NULL CHECK (length(trim(local)) > 0),
   descricao   TEXT,
   autor_id    INTEGER NOT NULL REFERENCES usuario(id),
   criado_em   TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS midia (
   id             INTEGER PRIMARY KEY AUTOINCREMENT,
   evento_id      INTEGER NOT NULL REFERENCES evento(id) ON DELETE CASCADE,
   tipo           TEXT    NOT NULL CHECK (tipo IN ('IMAGEM','VIDEO')),
   nome_original  TEXT    NOT NULL,
   tipo_mime      TEXT    NOT NULL,
   tamanho        INTEGER NOT NULL,
   sha256         TEXT    NOT NULL,
   miniatura      BLOB,                       -- só imagens
   criado_em      TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS midia_conteudo (
   midia_id  INTEGER PRIMARY KEY REFERENCES midia(id) ON DELETE CASCADE,
   conteudo  BLOB    NOT NULL                  -- binário real no banco (critério 8.2)
);

CREATE TABLE IF NOT EXISTS compartilhamento (
   evento_id        INTEGER NOT NULL REFERENCES evento(id) ON DELETE CASCADE,
   visualizador_id  INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
   criado_em        TEXT    NOT NULL DEFAULT (datetime('now')),
   PRIMARY KEY (evento_id, visualizador_id)   -- impede compartilhamento duplicado
);

CREATE INDEX IF NOT EXISTS idx_evento_autor ON evento(autor_id);
CREATE INDEX IF NOT EXISTS idx_midia_evento ON midia(evento_id);
CREATE INDEX IF NOT EXISTS idx_comp_visualizador ON compartilhamento(visualizador_id);
```

### 6.2 Decisões

- **Conteúdo binário separado** em `midia_conteudo`: listar mídias não carrega vídeos inteiros na memória.
- **`PRAGMA foreign_keys = ON` em toda conexão aberta** (o SQLite desliga por padrão).
- **Chave primária composta** em `compartilhamento` garante a regra "não compartilhar duas vezes" no próprio banco, além da checagem no Service.
- **Local do banco:** pasta de dados do usuário (`${user.home}/.gerenciador-eventos/eventos.db`), nunca a pasta de instalação (que pode ser somente leitura no Windows). O caminho é configurável por propriedade de sistema para os testes.
- **Inicialização:** na primeira execução, `InicializadorBanco` roda o `schema.sql`; se a base estiver vazia, `DadosDemo` cria usuários, eventos, mídias e compartilhamentos de exemplo. Comando para recriar: `--reset-demo`.

### 6.3 Contas de teste (dados de demonstração, não são senhas reais)

| Login | Perfil | Observação |
|---|---|---|
| `admin` | Administrador | Gerencia usuários |
| `autor1` | Autor | Tem eventos com imagens e vídeos |
| `autor2` | Autor | Tem eventos próprios |
| `visu1` | Visualizador | Recebe eventos de `autor1` e `autor2` |
| `visu2` | Visualizador | Não recebe o evento principal (prova de acesso negado) |

Senhas de demonstração documentadas no README (ex.: `Demo@2026`). Nunca usar senha pessoal real.

---

## 7. Regras de negócio e autorização

**OBRIGATÓRIO:** toda verificação de permissão acontece no **Service**. Esconder ou desabilitar botão é só conforto visual; o PDF exige que a chamada direta a uma função também seja barrada.

### 7.1 Matriz de permissões (PDF 2.4)

| Operação | Admin | Autor | Visualizador |
|---|---|---|---|
| Gerenciar contas de usuários | Sim | Não | Não |
| Criar eventos | Não | Sim | Não |
| Editar/excluir eventos próprios | Não | Sim | Não |
| Editar/excluir eventos de terceiros | Não | Não | Não |
| Compartilhar/revogar eventos próprios | Não | Sim | Não |
| Consultar eventos próprios | Não | Sim | Não |
| Consultar eventos recebidos | Não | Não | Sim |
| Atualizar a própria senha | Sim | Sim | Sim |

### 7.2 `AutorizacaoService`: regras centrais

```java
public boolean podeGerenciarUsuarios(Usuario u)   { return u.getPerfil() == Perfil.ADMINISTRADOR; }
public boolean podeCriarEvento(Usuario u)         { return u.getPerfil() == Perfil.AUTOR; }
public boolean podeAlterarEvento(Usuario u, Evento e)
{
   return u.getPerfil() == Perfil.AUTOR && e.getAutorId() == u.getId();
}
public boolean podeVerEvento(Usuario u, Evento e)
{
   if (u.getPerfil() == Perfil.AUTOR)
      return e.getAutorId() == u.getId();
   if (u.getPerfil() == Perfil.VISUALIZADOR)
      return compartilhamentoRepository.existe(e.getId(), u.getId());
   return false;   // administrador NÃO acessa conteúdo de eventos
}
```

Toda operação de Service recebe o usuário autenticado e chama a regra correspondente **antes** de acessar dados. Isso vale também para o conteúdo binário das mídias.

### 7.3 Regras de usuários

- Login único (sem diferenciar maiúsculas); tentativa de duplicar gera `ValidacaoException` com mensagem clara.
- Nome e login não vazios; senha com tamanho mínimo (ex.: 8 caracteres).
- Usuário inativo não faz login.
- Administrador não pode excluir nem desativar a si mesmo, nem o último administrador ativo.
- Exclusão de autor com eventos: bloqueada com mensagem sugerindo **desativar**. Exclusão de visualizador remove seus compartilhamentos (cascata).
- Qualquer usuário altera a própria senha (exige senha atual), nunca o próprio perfil.
- Administrador redefine senha de outros e gerencia a situação (ativo/inativo).

### 7.4 Regras de eventos

- Nome e local não vazios (após `trim`), data válida (rejeitar `31/02`).
- Autor vem **da sessão**, nunca de campo editável.
- Autor só lista, altera, exclui e compartilha os próprios eventos.
- Filtros: nome, data (intervalo), local; para o visualizador, também autor.
- Exclusão pede confirmação e apaga mídias e compartilhamentos em cascata.

### 7.5 Regras de compartilhamento

- Só com usuários de perfil **Visualizador** e ativos.
- Duplicado é impedido (Service + chave primária).
- Revogação remove o registro; como toda consulta lê do banco, o acesso cai na próxima consulta (sem cache de permissão).
- Autor consulta a lista de quem tem acesso a cada evento.

### 7.6 Confirmações

Toda exclusão, revogação, redefinição de senha e desativação abre `JOptionPane.showConfirmDialog` antes de chamar o Controller.

---

## 8. Funcionalidades por perfil e telas

### 8.1 Telas mínimas (PDF seção 4)

| Tela | Perfil | Conteúdo |
|---|---|---|
| Splash | Todos | Logo e carregamento ao abrir |
| Login | Todos | Login, senha, entrar |
| Usuários | Admin | Tabela com filtros por nome, login e perfil; incluir, editar, excluir, ativar/desativar, redefinir senha |
| Cadastro de usuário | Admin | Formulário de inclusão e edição |
| Meus eventos | Autor | Tabela com filtros e ordenação; novo, editar, excluir, mídias, compartilhar, detalhes |
| Cadastro de evento | Autor | Nome, data, local, descrição |
| Mídias do evento | Autor | Adicionar imagens e vídeos, miniaturas, remover |
| Compartilhamento | Autor | Lista de visualizadores com acesso; conceder e revogar |
| Eventos compartilhados | Visualizador | Tabela com filtros (nome, data, local, autor) |
| Detalhes do evento | Autor e Visualizador | Dados completos, miniaturas, imagem ampliada, lista e reprodução de vídeos |
| Minha conta | Todos | Alterar a própria senha e nome |
| Sobre | Todos | Nome, versão, integrantes, tecnologias, disciplina, professor |

Telas podem ser combinadas em abas e diálogos, desde que tudo fique acessível.

### 8.2 Regras de interface

- Após login, mostrar **somente** as operações do perfil (menu montado a partir do perfil da sessão).
- Botão "Sair" volta para o login (troca de sessão na mesma instalação, PDF 3.5).
- Todo componente relevante recebe `setName("...")` para os testes E2E encontrarem.
- Operações demoradas (carregar vídeo, exportar, importar) em `SwingWorker`, fora da thread de eventos, com cursor de espera.
- Erros: mensagem amigável em `JOptionPane`; nunca mostrar stack trace ao usuário; detalhe técnico vai para o log.

---

## 9. Segurança

**OBRIGATÓRIO (PDF 5.5).**

### 9.1 Senhas: hash com salt

PBKDF2 com HMAC-SHA256 do próprio JDK (sem dependência extra):

- Salt de 16 bytes com `SecureRandom`, diferente para cada senha.
- 600.000 iterações (recomendação OWASP para PBKDF2-HMAC-SHA256); configurável para os testes rodarem rápido.
- Armazenamento no formato `pbkdf2$iteracoes$saltBase64$hashBase64`.
- Comparação em tempo constante com `MessageDigest.isEqual`.
- Senha manipulada como `char[]` e zerada após o uso.

```java
public class GeradorHashSenha
{
   private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
   private static final int TAMANHO_SALT = 16;
   private static final int TAMANHO_HASH_BITS = 256;

   private int iteracoes;

   public GeradorHashSenha(int iteracoes)
   {
      this.iteracoes = iteracoes;
   }

   public String gerarHash(char senha[])
   {
      byte salt[] = new byte[TAMANHO_SALT];
      new SecureRandom().nextBytes(salt);
      byte hash[] = derivar(senha, salt, iteracoes);
      return "pbkdf2$" + iteracoes + "$" + codificar(salt) + "$" + codificar(hash);
   }

   public boolean verificar(char senha[], String armazenado)
   {
      String partes[] = armazenado.split("\\$");
      int it = Integer.parseInt(partes[1]);
      byte salt[] = Base64.getDecoder().decode(partes[2]);
      byte esperado[] = Base64.getDecoder().decode(partes[3]);
      byte obtido[] = derivar(senha, salt, it);
      return MessageDigest.isEqual(esperado, obtido);
   }
}
```

### 9.2 Login

- Mensagem genérica "Login ou senha inválidos" (não revela se o login existe).
- Opcional: bloqueio temporário após 5 falhas seguidas.

### 9.3 SQL

- **Somente `PreparedStatement`.** Proibido concatenar entrada do usuário em SQL.
- Filtros com `LIKE` escapam `%`, `_` e `\` e usam `ESCAPE '\'`.

### 9.4 Arquivos e mídias

- Lista branca de formatos: imagens JPEG e PNG; vídeos MP4 (H.264/AAC).
- Validar por **assinatura do arquivo (magic bytes)** e não só pela extensão; imagens também validadas com `ImageIO.read`.
- Limites: imagem até 10 MB, vídeo até 100 MB (documentados no README).
- Para reproduzir vídeo, o binário é extraído para um arquivo temporário com **nome gerado pela aplicação** (nunca o nome original, evitando path traversal), dentro da pasta temporária da aplicação, apagado ao fechar.
- Nome original guardado só como texto de exibição.

### 9.5 Segredos

- Nenhuma credencial real, token ou chave no repositório.
- Chave da API do NVD (Dependency-Check) lida de variável de ambiente `NVD_API_KEY`; nunca commitada.
- `.gitignore` cobre `*.db` de produção, `target/`, `.env`, logs.

### 9.6 Importação

- Arquivo importado é entrada não confiável: validar todos os campos com as mesmas regras do cadastro, limitar tamanhos lidos e tratar arquivo corrompido com mensagem clara.
- **Não usar serialização nativa do Java** (`ObjectInputStream`) no formato binário: é vulnerabilidade conhecida de desserialização (CWE-502). Usar formato próprio com `DataOutputStream`/`DataInputStream` (seção 11).

---

## 10. Mídias (imagens e vídeos)

| Requisito (PDF 3.3) | Como implementar |
|---|---|
| Selecionar mídias do computador | `JFileChooser` com filtro de extensões e seleção múltipla |
| Várias imagens e vídeos por evento | Tabela `midia` 1:N com `evento` |
| Miniaturas e imagem ampliada | Miniatura gerada com `ImageIO` ao inserir (gravada em `midia.miniatura`); clique abre diálogo com a imagem em tamanho real com rolagem |
| Listar e reproduzir vídeos | Lista na tela de detalhes; botão "Reproduzir" extrai o BLOB para arquivo temporário e abre com `Desktop.getDesktop().open(...)`. Melhoria opcional: player embutido com JavaFX `JFXPanel` + `MediaView` |
| Remover com ação explícita | Botão "Remover mídia" com confirmação |
| Mídias acessíveis após reabrir | Conteúdo gravado como BLOB em `midia_conteudo` |
| Formatos e limites documentados | Seção "Mídias" no README |

O **conteúdo binário fica de fato no SQLite** (não só o caminho): isso vale os 2 pontos de imagem e vídeo no banco (PDF 5.3 e 8.2).

Antes de entregar o conteúdo de uma mídia, o `MidiaService` verifica `podeVerEvento` para o evento dono da mídia.

---

## 11. Exportação e importação

Vale 2 pontos (texto + binário). **Relatório sem importação não conta.**

### 11.1 Escopo

O **autor** exporta os próprios eventos (com mídias e a lista de visualizadores por login). Coerente com as permissões: administrador não acessa conteúdo de eventos.

### 11.2 Polimorfismo (como Forma / ProdutoAlugavel)

```java
public interface Exportador
{
   void exportar(List<EventoExportado> eventos, OutputStream saida) throws IOException;
   List<EventoExportado> importar(InputStream entrada) throws IOException;
   String getExtensao();
}

public class ExportadorJson implements Exportador { ... }     // .json, mídias em Base64
public class ExportadorBinario implements Exportador { ... }  // .gevt, formato próprio
```

O `ExportacaoService` recebe o `Exportador` escolhido e não sabe qual é, igual ao laço que chamava `mostrar()` sem saber a forma.

### 11.3 Formato binário próprio

```
cabeçalho:  "GEVT" (4 bytes) | versão (int) | quantidade de eventos (int)
por evento: nome (UTF) | data (UTF) | local (UTF) | descricao (UTF) |
            qtd mídias (int) | [tipo (UTF) | nome (UTF) | mime (UTF) | tamanho (long) | bytes]
            qtd compartilhamentos (int) | [login (UTF)]
```

Na leitura: conferir assinatura e versão, rejeitar tamanhos negativos ou acima dos limites, tratar fim de arquivo inesperado.

### 11.4 Regras da importação

- Eventos importados recebem **novos identificadores** e autor = usuário autenticado.
- Compartilhamentos religados **pelo login**; logins inexistentes ou que não são visualizadores são ignorados e listados no relatório final.
- Tudo dentro de uma **transação**: erro em qualquer registro desfaz a importação inteira.
- Ao final, diálogo com resumo: eventos importados, mídias, compartilhamentos, avisos.
- Arquivos de exemplo em `exemplos/exportacao/` (exigido na entrega quando o recurso existe).

---

## 12. Interface gráfica e distribuição

| Critério (PDF 8.3) | Pts | Como fazer |
|---|---|---|
| Telas com identidade visual | 1,0 | FlatLaf com paleta própria (arquivo de propriedades do tema), logo, fontes e espaçamentos consistentes |
| Splash | 0,5 | `JWindow` com logo e barra de progresso enquanto o banco inicializa (ou `SplashScreen-Image` no manifest) |
| Ícone da aplicação | 0,5 | `setIconImages(...)` em todas as janelas e `--icon` no `jpackage` (`.ico` no Windows, `.png` no Linux) |
| Ícones nos botões | 0,5 | Conjunto de ícones de código aberto (licença registrada em `docs/licencas.md`) |
| Tela Sobre | 0,5 | Nome, versão (lida do `pom.xml` via recurso filtrado), integrantes, tecnologias, disciplina, professor |
| Instalador | 1,0 | `jpackage` gerando `.msi`/`.exe` (Windows, exige WiX Toolset) ou `.deb` (Linux), com runtime Java embutido. Banco na pasta do usuário, então funciona em qualquer máquina sem caminho fixo |

### 12.1 Formato de entrega: três níveis, todos feitos

O PDF exige apenas que o projeto **compile e execute pelo Maven segundo o README** (seções 5.1, 9 e 11.2); o instalador é opcional e vale 1,0 ponto (8.3). **Decisão do grupo: entregar os três níveis**, e o instalador vai no pacote independentemente do tamanho.

| Nível | Comando | Resultado | Papel |
|---|---|---|---|
| 1. Código + Maven | `mvn clean package` | Compila e roda os testes unitários | **Habilita a correção** (primeiro passo do roteiro do professor) |
| 2. JAR executável | `java -jar target/gerenciador-eventos.jar` | Aplicação abre com um comando, todas as dependências dentro do JAR | Execução sem erro de classpath |
| 3. Instalador | `mvn -Pinstalador package` | `.msi` (Windows) e `.deb` (Linux) em `target/instalador/` | Instala com Java embutido, sem exigir JDK na máquina (1,0 ponto) |

O nível 1 continua sendo o caminho principal: mesmo com instalador, `mvn clean package` + `java -jar` precisam funcionar perfeitamente.

### 12.2 JAR executável

- Plugin `maven-shade-plugin` (ou `maven-assembly-plugin`) na fase `package`, gerando um único JAR com as dependências e `Main-Class: br.edu.faeterj.eventos.App` no manifest.
- Nome fixo pelo `<finalName>gerenciador-eventos</finalName>`, para o comando do README não mudar a cada versão.
- Se a imagem de splash for pelo manifest, incluir `SplashScreen-Image` na configuração do plugin.
- Conferir que o driver SQLite (que carrega biblioteca nativa) funciona de dentro do JAR único no Windows e no Linux.

### 12.3 Instalador (OBRIGATÓRIO para o grupo)

Gerado com `jpackage` (já vem no JDK 21), chamado pelo Maven num perfil `instalador`, a partir do JAR executável.

**Configuração mínima:**

| Opção | Valor | Motivo |
|---|---|---|
| `--name` | `GerenciadorEventos` | Nome do programa instalado |
| `--app-version` | versão do `pom.xml` | Mesma versão mostrada na tela Sobre |
| `--vendor` | nome do grupo | Aparece no "Adicionar ou remover programas" |
| `--input` / `--main-jar` | pasta com o JAR / `gerenciador-eventos.jar` | Origem da aplicação |
| `--icon` | `.ico` (Windows) / `.png` (Linux) | Mesmo ícone da aplicação (critério 8.3) |
| `--win-menu`, `--win-shortcut` | ligados | Atalho no menu Iniciar e na área de trabalho |
| `--win-dir-chooser` | ligado | Usuário escolhe a pasta de instalação |
| `--win-per-user-install` | ligado | Instala sem pedir privilégio de administrador |
| `--linux-shortcut` | ligado | Atalho no menu de aplicativos |

**Regras:**

- O `jpackage` **só gera instalador para o sistema em que roda**. O `.msi` sai de uma máquina Windows (exige o **WiX Toolset** instalado); o `.deb` sai de uma máquina Linux. Gerar os dois, ou no mínimo o de Windows, e confirmar com o professor qual sistema ele usa.
- O runtime Java vai embutido. Se o player de vídeo usar JavaFX, os módulos do JavaFX precisam entrar no pacote; conferir antes de gerar.
- **Nenhum caminho fixo:** banco, temporários e log ficam em `${user.home}/.gerenciador-eventos/`, nunca na pasta de instalação (que no Windows pode ser somente leitura).
- Na primeira execução após instalar, a aplicação cria o banco e carrega os dados de demonstração sozinha, então o professor entra direto com as contas de teste.
- Desinstalar não precisa apagar a pasta de dados do usuário; documentar no README como remover os dados manualmente.

**Teste obrigatório antes de entregar**, numa máquina limpa (ou máquina virtual, ou outro usuário do sistema) **sem JDK instalado**:

1. Instalar pelo `.msi` / `.deb`.
2. Abrir pelo atalho e conferir splash e ícone.
3. Fazer login com as três contas de teste.
4. Abrir um evento com imagem e reproduzir um vídeo.
5. Fechar, reabrir e confirmar a persistência.
6. Desinstalar sem erro.

Registrar o resultado em `docs/distribuicao/teste-instalador.md` com sistema operacional, versão, data e prints. É a evidência do critério 8.3.

### 12.4 Onde o instalador vai na entrega

- **Repositório Git:** o instalador **não** é commitado (binário gerado; `target/` está no `.gitignore`). Só a configuração que o gera.
- **Pacote enviado ao 11CodeClass:** o instalador **vai incluído**, independentemente do tamanho, numa pasta própria:

```
entrega/
├── codigo-fonte/              (repositório sem target/, sem segredos)
├── instalador/
│   └── GerenciadorEventos-1.0.0.msi
└── LEIA-ME-PRIMEIRO.txt       (aponta para o README e para o instalador)
```

- **Atualização de 11/12/2026:** o professor fixou o tamanho da entrega em 40-50 MB. O `.deb` (35,5 MB) saiu do pacote; fica só o `.msi` (41,9 MB) com o código (~4 MB compactado), cerca de 46 MB. O `.deb` continua sendo gerado pelo código com `mvn -Pinstalador package`, e o teste dele segue em `docs/distribuicao/teste-instalador.md`.

- Script `scripts/montar-entrega.sh` / `.ps1`: roda `mvn clean verify`, gera os relatórios, copia o código-fonte limpo e os instaladores para `entrega/` e compacta. Assim o pacote final sai sempre igual e sem lixo.
- Se o 11CodeClass recusar o arquivo pelo tamanho, plano B: publicar os instaladores como *release* no GitHub e colocar o link no README e no `LEIA-ME-PRIMEIRO.txt`, mantendo no pacote o comando que gera o instalador. Testar o upload com antecedência, não no dia 11.

---

## 13. Testes, cobertura e auditoria

Vale 8 pontos (seção 8.6) mais 1 ponto de infraestrutura (8.5). Resultados precisam ser **reproduzíveis por comando**, não afirmações do agente.

### 13.1 Comandos (documentados no README)

| Comando | Executa |
|---|---|
| `mvn test` | Testes unitários (`*Test.java`, Surefire) |
| `mvn verify` | Unitários + integração (`*IT.java`, Failsafe) + relatório JaCoCo |
| `mvn verify -Pe2e` | Inclui os testes E2E pela interface (precisa de tela; no Linux sem tela, `xvfb-run mvn verify -Pe2e`) |
| `mvn verify -Pseguranca` | Dependency-Check + SpotBugs/FindSecBugs |
| `scripts/verificar-tudo.sh` / `.ps1` | Roda tudo em sequência e copia relatórios para `docs/relatorios/` |

### 13.2 Unitários (JUnit 5 + Mockito)

Foco nos Services e validadores, com repositórios simulados (mocks):

- `GeradorHashSenha`: hash diferente para a mesma senha (salt), verificação correta e incorreta.
- `UsuarioService`: login duplicado, campos vazios, não excluir o último administrador.
- `EventoService`: validações de nome, local e data; autor não altera evento alheio.
- `AutorizacaoService`: matriz inteira de permissões (teste parametrizado).
- `CompartilhamentoService`: duplicado rejeitado, só visualizador recebe.
- Validação de mídia: magic bytes, extensão falsa, limite de tamanho.

### 13.3 Integração (Service + Repository + SQLite real)

- Banco em arquivo temporário (`@TempDir`), **nunca o banco de produção**; schema aplicado em cada teste.
- CRUD real com persistência, cascatas, chave composta de compartilhamento, BLOB gravado e lido íntegro (comparar SHA-256), exportação seguida de importação restaurando os registros.

### 13.4 E2E (AssertJ Swing)

Cenário completo pela interface:

1. Login como `autor1`, criar evento, anexar imagem.
2. Compartilhar com `visu1`.
3. Sair; login como `visu1`; evento aparece e abre.
4. Sair; login como `visu2`; evento não aparece.
5. Login como `autor1`; revogar; login como `visu1`; evento sumiu.

Se o AssertJ Swing tiver problema de acesso reflexivo no Java 21, configurar os `--add-opens` necessários no `argLine` e registrar a decisão. Plano B documentado: o mesmo cenário em nível de Controller (pilha completa sem a tela).

### 13.5 Caixa-preta (baseada nos requisitos)

Arquivo `docs/testes/caixa-preta.md` com tabela de cenários derivados **do PDF**, sem olhar o código, usando partição de equivalência e valor limite:

| ID | Requisito | Entrada | Esperado | Teste automatizado |
|---|---|---|---|---|
| CB-01 | 3.1 login único | cadastrar `autor1` de novo | rejeitado | `UsuarioCaixaPretaTest#cb01` |
| CB-02 | 3.2 nome obrigatório | nome `"   "` | rejeitado | ... |
| CB-03 | 3.2 data válida | `31/02/2026` | rejeitado | ... |
| CB-04 | 3.3 limite | vídeo com limite + 1 byte | rejeitado | ... |
| CB-05 | 3.4 duplicado | compartilhar 2x | rejeitado | ... |
| CB-06 | 2.4 terceiros | `autor2` altera evento de `autor1` | negado | ... |
| CB-07 | 3.4 revogação | visualizador após revogar | sem acesso | ... |
| CB-08 | 2.1 admin | admin abre evento | sem acesso | ... |

Cada linha mapeada para um teste JUnit (preferencialmente parametrizado).

### 13.6 Cobertura (JaCoCo)

- Relatório HTML/XML com linhas e ramificações em `target/site/jacoco/`.
- Cópia em `docs/relatorios/cobertura/` gerada pela execução real.
- `docs/testes/cobertura.md` **interpretando**: percentuais por camada, o que não está coberto e por quê (ex.: Views cobertas só pelo E2E), próximos testes. O PDF pontua a interpretação, não um percentual mínimo.

### 13.7 Auditoria de segurança

`docs/seguranca/auditoria.md`, classificando cada item em **Confirmada**, **Suspeita** ou **Sem problemas**, sempre com **como a conclusão foi obtida** (teste, ferramenta ou inspeção) e a evidência (arquivo e comando):

| ID | Item (PDF 7.6) | Método | Resultado | Evidência | Correção |
|---|---|---|---|---|---|
| SEG-01 | Senhas armazenadas | Consulta ao banco + teste | Sem problemas | `SenhaSegurancaIT`, consulta em `usuario.senha_hash` | n/a |
| SEG-02 | Segredos no repositório | Busca por padrões de chave/senha | ... | comando da skill | ... |
| SEG-03 | Separação de permissões | Testes da matriz | ... | `AutorizacaoServiceTest` | ... |
| SEG-04 | Acesso sem autorização e após revogação | Chamada direta ao Service | ... | `AcessoIndevidoIT` | ... |
| SEG-05 | Injeção de SQL | Entradas maliciosas nos filtros + inspeção | ... | `InjecaoSqlIT` | ... |
| SEG-06 | Arquivos e caminhos | Mídia com extensão falsa, nome com `../` | ... | `MidiaSegurancaTest` | ... |
| SEG-07 | Dependências vulneráveis | OWASP Dependency-Check | ... | `target/dependency-check-report.html` | ... |
| SEG-08 | Código inseguro | SpotBugs + FindSecBugs | ... | relatório SpotBugs | ... |

Testes de segurança **somente na própria aplicação e no ambiente de testes**. Vulnerabilidades encontradas e não corrigidas ficam listadas como pendentes, com justificativa.

---

## 14. Harness, skills, plugins, MCPs e OmniRoute

Vale 1,5 (harness) + 1,0 (skills reutilizáveis) + 1,5 (skills de teste e auditoria aplicadas). **Precisa ser demonstrável por arquivos e comandos**; arquivo vazio ou genérico não pontua.

### 14.1 Harness: o que é e o que entra

Conjunto de instruções, configurações, comandos e verificações que estruturam o trabalho do agente:

| Arquivo | Função |
|---|---|
| `CLAUDE.md` (raiz) | Regras do projeto lidas pelo Claude Code em toda sessão |
| `.claude/settings.json` | Permissões (comandos liberados e proibidos) e hooks de verificação |
| `.claude/skills/*/SKILL.md` | Procedimentos especializados |
| `scripts/verificar-tudo.sh` e `.ps1` | Verificação completa reproduzível |
| `docs/GUIA-PROJETO.md` | Este guia (especificação) |

### 14.2 Modelo de `CLAUDE.md`

```markdown
# Gerenciador de Eventos (PRJ)

Especificação completa: docs/GUIA-PROJETO.md. Leia antes de qualquer tarefa.

## Regras invioláveis
- Java 21, Swing, SQLite (sqlite-jdbc), Maven.
- Camadas: entity, repository (único lugar com SQL), service (regras e autorização),
  controller (orquestra), view (só interface). Nunca SQL ou regra de negócio em view.
- Toda permissão verificada no Service. Admin não acessa conteúdo de eventos.
- SQL somente com PreparedStatement. Senha somente com PBKDF2 + salt.
- Estilo: 3 espaços, chaves em linha própria, nomes em português sem acento,
  atributos private com get/set, strings comparadas com equals.
- Nunca commitar segredo, chave ou banco de produção.
- Não inventar versão de dependência: conferir no Maven Central (MCP de busca/documentação).

## Ferramentas de IA (detalhes em docs/GUIA-PROJETO.md, seção 14)
- LLMs via OmniRoute; registrar o modelo efetivo de cada tarefa em docs/uso-ia/registro.md.
- Antes de cada etapa: plano escrito (superpowers:writing-plans). Regra nova: TDD.
- Antes de declarar pronto: verification-before-completion com saída real de mvn verify.
- Usar MCP de documentação para APIs de bibliotecas; MCP SQLite só no banco de desenvolvimento.
- O build e os testes nunca podem depender de OmniRoute, plugin ou MCP.

## Comandos
- Compilar: mvn -q compile
- Testes: mvn verify
- E2E: mvn verify -Pe2e
- Segurança: mvn verify -Pseguranca
- Tudo: ./scripts/verificar-tudo.sh

## Definição de pronto
Uma tarefa só está pronta quando: compila, `mvn verify` passa, há teste cobrindo a regra
nova, e o registro em docs/uso-ia/registro.md foi atualizado.
```

### 14.3 Modelo de `.claude/settings.json`

```json
{
  "permissions": {
    "allow": [
      "Bash(mvn:*)",
      "Bash(./scripts/*)",
      "Bash(git status)",
      "Bash(git diff:*)"
    ],
    "deny": [
      "Read(./.env)",
      "Read(**/*.key)",
      "Bash(git push:*)"
    ]
  },
  "hooks": {
    "PostToolUse": [
      {
        "matcher": "Edit|Write",
        "hooks": [
          { "type": "command", "command": "mvn -q compile" }
        ]
      }
    ]
  }
}
```

O hook compila depois de cada edição, e o erro de compilação volta para o agente corrigir. Conferir a sintaxe atual de hooks na documentação do Claude Code antes de fechar o arquivo.

### 14.4 Skills

Pasta `.claude/skills/<nome>/SKILL.md`. O PDF (7.7) exige que cada skill tenha: **tarefas, pré-condições, comandos de execução, critérios de sucesso, coleta de resultados, diagnóstico de falhas e orientações de correção.**

| Skill | Uso |
|---|---|
| `nova-funcionalidade-camadas` | Gerar entidade → repository → service → controller → view no padrão do projeto |
| `testes-unitarios` | Criar e rodar testes de Service com mocks |
| `testes-integracao` | Criar e rodar testes com SQLite temporário |
| `testes-e2e` | Criar e rodar cenários AssertJ Swing |
| `caixa-preta` | Derivar cenários do PDF e mapeá-los para testes |
| `cobertura` | Gerar JaCoCo e escrever a interpretação |
| `auditoria-seguranca` | Rodar ferramentas, testes de acesso e preencher o relatório |
| `diagnostico-falhas` | Ler relatórios do Surefire/Failsafe, achar causa e propor correção |

**Modelo completo (`.claude/skills/auditoria-seguranca/SKILL.md`):**

```markdown
---
name: auditoria-seguranca
description: Executa a auditoria de segurança do Gerenciador de Eventos (senhas, segredos,
  permissões, acesso após revogação, SQL, arquivos, dependências) e atualiza
  docs/seguranca/auditoria.md com evidências.
---

# Auditoria de segurança

## Tarefas
1. Verificar armazenamento de senhas.
2. Procurar segredos e credenciais no repositório.
3. Validar separação de permissões e acesso indevido (inclusive após revogação).
4. Testar consultas SQL contra injeção e validar entradas.
5. Testar tratamento de arquivos, caminhos e mídias.
6. Verificar dependências com vulnerabilidades conhecidas.
7. Atualizar o relatório.

## Pré-condições
- `mvn -q compile` sem erros.
- Variável `NVD_API_KEY` definida para o Dependency-Check (nunca gravar no repositório).
- Testes executados contra banco temporário, nunca o de produção.

## Comandos
- `mvn verify -Dit.test='*Seguranca*IT,AcessoIndevidoIT,InjecaoSqlIT'`
- `mvn verify -Pseguranca`
- Busca de segredos: `git grep -nIiE "(password|senha|secret|token|api[_-]?key)\s*[=:]" -- ':!docs' ':!*Test.java'`
- Conferir hash no banco de demonstração: `SELECT login, substr(senha_hash,1,7) FROM usuario;`

## Critérios de sucesso
- Todos os testes de segurança passam.
- Nenhuma senha em texto puro; todos os hashes começam com `pbkdf2$`.
- Nenhum segredo real encontrado.
- Nenhuma dependência com CVE de severidade alta sem justificativa.

## Coleta de resultados
- Copiar `target/dependency-check-report.html` e o relatório SpotBugs para
  `docs/relatorios/seguranca/`.
- Para cada item, registrar em `docs/seguranca/auditoria.md`: método, resultado
  (Confirmada / Suspeita / Sem problemas), evidência e correção.

## Diagnóstico de falhas
- Teste de acesso falhou: o Service está liberando sem chamar AutorizacaoService;
  procurar o método chamado pelo teste e conferir a verificação antes do repository.
- Injeção: procurar concatenação de string em SQL (`"... " + variavel`) nos repositories.
- Dependência vulnerável: verificar se existe versão corrigida no Maven Central.

## Orientações de correção
- Corrigir no Service ou Repository, nunca escondendo botão na View.
- Toda correção ganha um teste que reproduz a falha antes de corrigir.
- Registrar a correção no relatório e em docs/uso-ia/registro.md.
```

As demais skills seguem a mesma estrutura de seções.

### 14.5 O que o PDF permite e o que ele condiciona

**Nada no documento proíbe plugins, MCPs ou roteadores de LLM.** A seção 6 diz que a escolha de ferramenta é livre ("GitHub Copilot, Cline, Roo Code, Codex, Claude Code ou equivalentes") e o uso de LLMs é obrigatório. A seção 10 permite bibliotecas e componentes de código aberto, desde que identificados e usados conforme suas licenças.

O documento impõe **condições** que afetam como essas ferramentas são usadas:

| Regra do PDF | Consequência para plugins, MCPs e OmniRoute |
|---|---|
| 6: skills e harness "demonstráveis pelos arquivos e comandos entregues" | Skills de plugins instalados na máquina **não contam como skills do projeto**, porque não vão no pacote. Usar à vontade, mas as skills pontuadas ficam em `.claude/skills/` |
| 6: arquivos vazios ou genéricos não pontuam | Não copiar skill de plugin para o repositório só para inflar a pasta. Skill do projeto precisa ser específica deste sistema |
| 6: explicar "quais ferramentas e modelos utilizou" | Com roteador que troca de modelo, registrar o **modelo que efetivamente respondeu**, não "auto" (ver 14.6) |
| 7: resultados "reproduzíveis sem confiar apenas nas afirmações do agente" | Saída de MCP ou de agente nunca é evidência. Evidência é relatório gerado por comando (`mvn verify`, JaCoCo, Dependency-Check) |
| 5.5 e 11: nenhuma credencial, token ou segredo no repositório | Chave do OmniRoute e chaves de MCPs ficam em variáveis de ambiente; `.mcp.json` versionado só com referências `${VARIAVEL}` |
| 11.1: o professor corrige sozinho, sem assistência | Build, testes e execução **não podem depender** de OmniRoute, MCP ou plugin. Eles servem ao desenvolvimento, não ao produto |
| 7.6: testes de segurança só na própria aplicação e ambiente | MCPs de varredura ou navegação só contra a aplicação local do grupo |
| 10: bibliotecas de terceiros identificadas com licença | Plugins, MCPs e o OmniRoute listados em `docs/licencas.md` e `docs/uso-ia/ferramentas.md` com versão e licença |

### 14.6 OmniRoute

OmniRoute é um proxy de IA que expõe um endpoint único e compatível com as APIs da OpenAI e da Anthropic, roteando para vários provedores, com fallback automático, combinações de modelos ("combos"), painel de controle, registro de requisições e servidor MCP próprio. Roda localmente (Docker, npm ou código-fonte); os exemplos da documentação usam `http://localhost:20128/v1`.

**Como usar no projeto:**

1. Instalar e subir o OmniRoute localmente. Cadastrar os provedores com **contas e chaves próprias**, respeitando os termos de uso de cada provedor. O OmniRoute já exclui do roteamento automático provedores marcados como de risco nos termos; não reativar.
2. Apontar o Claude Code para o OmniRoute pelas variáveis de ambiente indicadas na documentação dele (endpoint e chave). Conferir na documentação atual antes de configurar; não commitar os valores.
3. Criar **combos por tipo de tarefa**, em vez de deixar tudo em `auto`:

| Combo | Uso | Critério |
|---|---|---|
| `prj-raciocinio` | Planejamento, arquitetura, segurança, revisão | Modelos mais fortes; qualidade acima de custo |
| `prj-codigo` | Implementação e correção de testes | Modelos fortes em uso de ferramentas e código |
| `prj-docs` | README, relatórios, registro de IA | Modelos mais baratos |

   O Claude Code depende de uso confiável de ferramentas; modelos fracos erram chamadas, editam o arquivo errado ou entram em laço. Usar modelos baratos só onde o erro é barato de corrigir.

4. **Registro de modelos (evidência para o PDF):** exportar periodicamente o histórico de requisições do painel do OmniRoute (data, modelo efetivo, provedor, tokens) para `docs/uso-ia/omniroute/`, **removendo chaves, cabeçalhos de autenticação e dados pessoais**. Cada linha de `docs/uso-ia/registro.md` cita o modelo real que respondeu.
5. Compressão de tokens do OmniRoute: pode ficar ligada nas tarefas de código. Desligar ao gerar documentação entregue, para não empobrecer o texto.

**Plano B:** se o OmniRoute cair ou um provedor falhar, o Claude Code continua funcionando direto com a conta Anthropic. O projeto não depende dele.

### 14.7 Plugins

Plugins instalados no Claude Code trazem skills, comandos e agentes prontos. Os recomendados e onde entram:

| Plugin / skill | Quando usar |
|---|---|
| superpowers: `brainstorming`, `writing-plans` | Antes de cada etapa da seção 17: plano escrito antes do código |
| superpowers: `test-driven-development` | Regras de Service e autorização: teste vermelho antes da implementação |
| superpowers: `systematic-debugging` | Teste falhando ou comportamento estranho, antes de propor correção |
| superpowers: `verification-before-completion` | Antes de declarar qualquer tarefa pronta: rodar `mvn verify` e mostrar a saída |
| superpowers: `requesting-code-review` e `receiving-code-review` | Ao fechar cada etapa |
| ponytail: `ponytail-review` e `ponytail-audit` | Revisão de mudanças e auditoria do repositório inteiro (excesso de código, riscos, código sem teste) |
| `skill-creator` | **Para escrever as skills do projeto** (seção 14.4) e testá-las |
| design: `accessibility-review`, `ux-copy` | Revisar contraste, navegação por teclado e mensagens das telas Swing |

Os plugins orientam o agente; as skills que valem nota são as do projeto. O registro de IA cita qual plugin foi usado em cada etapa.

### 14.8 MCPs

Servidores MCP dão ao agente acesso a fontes e ferramentas externas. Configuração versionada em `.mcp.json` na raiz, **sem segredos**:

```json
{
  "mcpServers": {
    "documentacao": {
      "command": "npx",
      "args": ["-y", "<pacote-do-servidor-de-documentacao>"]
    },
    "sqlite-dev": {
      "command": "<servidor-sqlite>",
      "args": ["--db", "${HOME}/.gerenciador-eventos/dev/eventos.db"]
    },
    "github": {
      "command": "<servidor-github>",
      "env": { "GITHUB_TOKEN": "${GITHUB_TOKEN}" }
    }
  }
}
```

Conferir na documentação do Claude Code a sintaxe atual do `.mcp.json` e a expansão de variáveis antes de fechar o arquivo; preencher os nomes dos servidores escolhidos.

| MCP | Uso no projeto | Cuidado |
|---|---|---|
| Documentação de bibliotecas (ex.: Context7) | Consultar API atual de sqlite-jdbc, FlatLaf, JUnit 5, AssertJ Swing, JaCoCo, jpackage | Evita API inventada ou versão antiga |
| SQLite | Inspecionar o banco **de desenvolvimento**: schema, conferir hashes, BLOBs, cascatas | Nunca apontar para o banco de produção nem de demonstração entregue |
| GitHub | Issues por etapa, PRs, histórico de commits como evidência | Token em variável de ambiente |
| Busca técnica (ex.: Firecrawl) | Versões no Maven Central, CVEs de dependências, documentação Oracle | Resultado de busca é pista, não evidência; confirmar no build |
| MCP do próprio OmniRoute | Consultar uso, modelos e custos durante o desenvolvimento | Leitura apenas |

### 14.9 Regras de ouro para o agente com essas ferramentas

1. **O produto não depende das ferramentas.** `mvn clean package` e `mvn verify` funcionam numa máquina sem OmniRoute, sem plugin e sem MCP.
2. **Evidência é comando, não conversa.** Toda afirmação ("testes passam", "sem vulnerabilidades") vem com o comando e o relatório gerado.
3. **Segredo nunca entra no repositório.** Antes de cada commit, a skill `auditoria-seguranca` (busca de segredos) roda sobre o diff.
4. **Todo uso é registrado:** ferramenta, plugin ou MCP, modelo efetivo, tarefa, resultado, correção humana.
5. **Revisão humana obrigatória.** O PDF deixa a responsabilidade com o grupo: código gerado é lido e entendido antes do commit. Registrar o que foi rejeitado ou corrigido.

---

## 15. Documentação e registro do uso de IA

Vale 1,5 (documentação técnica) + 1,0 (uso de IA e decisões) + 1,0 (uso comprovado de agente).

| Arquivo | Conteúdo |
|---|---|
| `README.md` | Requisitos (JDK 21, Maven), dependências, como compilar, executar (`java -jar`), instalar pelo instalador, rodar testes, cobertura e auditoria, contas de teste, formatos e limites de mídia, como gerar o instalador (e o WiX no Windows), local do banco e como removê-lo |
| `docs/distribuicao/teste-instalador.md` | Resultado do teste do instalador em máquina limpa (seção 12.3) |
| `docs/arquitetura.md` | Camadas, diagrama de classes (Mermaid), relacionamentos das entidades, fluxo de uma operação, decisões |
| `docs/decisoes-tecnicas.md` | Decisões no formato: contexto, decisão, alternativas, consequência (Swing vs JavaFX, BLOB separado, PBKDF2, formato binário próprio etc.) |
| `docs/testes/` | Caixa-preta, interpretação da cobertura |
| `docs/seguranca/auditoria.md` | Relatório da seção 13.7 |
| `docs/uso-ia/registro.md` | Log cronológico: data, ferramenta, combo do OmniRoute, **modelo efetivo**, plugin/skill/MCP usado, tarefa delegada, prompt (resumo ou exemplo), resultado, o que foi revisado ou corrigido manualmente |
| `docs/uso-ia/prompts-exemplo.md` | Prompts reais representativos |
| `docs/uso-ia/ferramentas.md` | Claude Code, OmniRoute (versão, combos e modelos de cada um), plugins e MCPs usados, com versão, licença e para que serviu cada um |
| `docs/uso-ia/omniroute/` | Exportações do histórico de requisições, sem chaves nem dados pessoais |
| `docs/licencas.md` | Bibliotecas e ícones de terceiros com licença |

**Regra:** registrar também os erros do agente que foram corrigidos. O PDF valoriza "quais decisões ou correções foram feitas", e mostrar revisão crítica conta mais do que mostrar só acertos. O histórico de commits é evidência adicional: commits pequenos e descritivos.

---

## 16. Estrutura de diretórios

```
gerenciador-eventos/
├── CLAUDE.md
├── README.md
├── pom.xml
├── .gitignore
├── .mcp.json              (servidores MCP, só referências ${VARIAVEL})
├── .claude/
│   ├── settings.json
│   └── skills/
│       ├── nova-funcionalidade-camadas/SKILL.md
│       ├── testes-unitarios/SKILL.md
│       ├── testes-integracao/SKILL.md
│       ├── testes-e2e/SKILL.md
│       ├── caixa-preta/SKILL.md
│       ├── cobertura/SKILL.md
│       ├── auditoria-seguranca/SKILL.md
│       └── diagnostico-falhas/SKILL.md
├── scripts/
│   ├── verificar-tudo.sh
│   ├── verificar-tudo.ps1
│   ├── montar-entrega.sh
│   └── montar-entrega.ps1
├── src/
│   ├── main/java/br/edu/faeterj/eventos/...
│   ├── main/resources/
│   │   ├── db/schema.sql
│   │   ├── demo/          (imagens e vídeo curto de exemplo)
│   │   ├── icones/
│   │   └── tema/
│   └── test/java/br/edu/faeterj/eventos/...
├── exemplos/exportacao/   (arquivos .json e .gevt de exemplo)
└── docs/
    ├── GUIA-PROJETO.md
    ├── arquitetura.md
    ├── decisoes-tecnicas.md
    ├── licencas.md
    ├── testes/
    ├── seguranca/
    ├── relatorios/        (testes, cobertura, segurança gerados pela execução real)
    └── uso-ia/
        ├── registro.md
        ├── prompts-exemplo.md
        ├── ferramentas.md
        └── omniroute/     (histórico de requisições exportado e limpo)
```

Não entregar: `target/`, caches, banco de produção, segredos, arquivos grandes desnecessários. O vídeo de demonstração deve ser curto (poucos MB).

---

## 17. Plano de execução até 11/12/2026

| Período | Entregas | Garante |
|---|---|---|
| 27/11 | OmniRoute instalado com combos e registro ligado; plugins e MCPs configurados; `.mcp.json` sem segredos; `docs/uso-ia/ferramentas.md` iniciado | Ferramental de IA pronto e documentado |
| 27 a 28/11 | Projeto Maven, `CLAUDE.md`, `settings.json`, skill `nova-funcionalidade-camadas` (criada com `skill-creator`), schema, entidades, conexão, hash de senha | Base e harness desde o início |
| 29/11 a 01/12 | Login, sessão, CRUD de usuários, CRUD de eventos, dados de demonstração, menu por perfil, JAR executável (`java -jar`) | **Núcleo mínimo** |
| 02 a 04/12 | Mídias em BLOB, miniaturas, vídeo, compartilhamento e revogação, tela de detalhes, eventos compartilhados, filtros | Funcionalidades completas |
| 05 a 06/12 | Testes unitários, integração, caixa-preta, JaCoCo e interpretação; skills de teste | Qualidade |
| 07/12 | E2E, auditoria de segurança, correções; skill de auditoria | Segurança |
| 08/12 | Exportação/importação JSON e binária, splash, ícones, tema, tela Sobre | Pontos extras |
| 09/12 | Instalador `.msi` e `.deb` com `jpackage`, teste em máquina limpa sem JDK, `scripts/montar-entrega` | Distribuição |
| 10/12 | Teste de upload do pacote completo no 11CodeClass | Evita surpresa de tamanho no dia da entrega |
| 10/12 | README, arquitetura, decisões, registro de IA; rodar o roteiro do professor (seção 19) do zero | Reprodutibilidade |
| 11/12 | Margem e entrega antecipada | Segurança de prazo |

Regra de ouro: **sempre manter uma versão que roda.** Cada etapa termina com `mvn verify` passando e commit.

---

## 18. Checklist de pontuação (42 pontos)

Cada item só pontua com implementação **e** evidência inspecionável.

### Funcionalidades e regras (11)
- [ ] Admin: CRUD completo de usuários (2,0)
- [ ] Autor: CRUD completo de eventos (2,0)
- [ ] Visualizador: consulta de compartilhados (1,0)
- [ ] Compartilhamento e revogação (2,0)
- [ ] Login e autenticação (1,0)
- [ ] Controle por perfil, autoria e compartilhamento no Service (2,0)
- [ ] Listagem e filtros de usuários e eventos (1,0)

### Persistência e mídias (6)
- [ ] SQLite (2,0)
- [ ] Conteúdo de imagens no banco (1,0)
- [ ] Conteúdo de vídeos no banco (1,0)
- [ ] Exportação + importação em texto (1,0)
- [ ] Exportação + importação em binário (1,0)

### Interface e distribuição (4)
- [ ] Identidade visual (1,0)
- [ ] Splash (0,5)
- [ ] Ícone da aplicação (0,5)
- [ ] Ícones nos botões (0,5)
- [ ] Tela Sobre (0,5)
- [ ] Instalador funcional (1,0): `.msi` e `.deb` no pacote, testados em máquina limpa, evidência em `docs/distribuicao/`

### Arquitetura (6)
- [ ] Entidades e relacionamentos (1,0)
- [ ] Controllers (1,0)
- [ ] Services com regras centralizadas (1,0)
- [ ] Repositories (1,0)
- [ ] Separação real das camadas (1,0)
- [ ] Maven funcional (1,0)

### IA (7)
- [ ] Uso comprovado de agente (1,0): registro com modelo efetivo + histórico do OmniRoute + commits
- [ ] Harness configurado e funcional (1,5): `CLAUDE.md`, `settings.json`, hooks, `.mcp.json`, scripts
- [ ] Skills reutilizáveis (1,0)
- [ ] Testes automatizados integrados ao build (1,0)
- [ ] Documentação técnica (1,5)
- [ ] Documentação do uso de IA e decisões (1,0)

### Qualidade e segurança (8)
- [ ] Unitários JUnit (1,0)
- [ ] Integração com banco (1,0)
- [ ] E2E (1,0)
- [ ] Caixa-preta (1,0)
- [ ] Relatório de cobertura interpretado (1,0)
- [ ] Auditoria de segurança (1,5)
- [ ] Skills de teste, análise de falhas e correção aplicadas (1,5)

---

## 19. Roteiro de verificação do professor (PDF 11.2)

Executar exatamente isto antes de entregar, numa cópia limpa do repositório:

1. Compilar pelo Maven (`mvn clean package`).
2. Executar com os dados de teste (`java -jar target/gerenciador-eventos.jar`) e, separadamente, pelo instalador em máquina limpa.
3. Entrar como `admin`, consultar e gerenciar usuários.
4. Entrar como `autor1`, criar evento, associar imagens e vídeos.
5. Compartilhar com `visu1`, deixando `visu2` sem acesso.
6. Entrar como `visu1`, consultar o evento e suas mídias, reproduzir vídeo.
7. Entrar como `visu2` e confirmar que não há acesso.
8. Revogar e confirmar a perda de acesso de `visu1`.
9. Fechar, reabrir e confirmar a persistência.
10. Rodar testes, cobertura e auditoria pelo README.

Se algum passo depender de explicação verbal, o README está incompleto.

---

## 20. Primeiro prompt para o Claude Code

Com este arquivo salvo em `docs/GUIA-PROJETO.md` numa pasta vazia:

```
Leia docs/GUIA-PROJETO.md por inteiro. Ele é a especificação do projeto.

Ferramentas (seção 14): estamos usando LLMs via OmniRoute, plugins (superpowers,
ponytail, skill-creator) e MCPs. Use o MCP de documentação para conferir APIs e
versões, e a skill writing-plans antes de codar. Registre o modelo efetivo de
cada tarefa.

Etapa 1 (seção 17, 27 a 28/11):
1. Crie o projeto Maven com Java 21, Swing, sqlite-jdbc, JUnit 5, Mockito,
   Surefire, Failsafe e JaCoCo. Confira as versões estáveis atuais no Maven Central.
2. Crie CLAUDE.md e .claude/settings.json a partir das seções 14.2 e 14.3.
3. Crie a skill nova-funcionalidade-camadas com o skill-creator, seguindo a
   estrutura da seção 14.4. Crie .mcp.json (seção 14.8) sem nenhum segredo.
4. Crie schema.sql (seção 6.1), as entidades (seção 5.3), a Conexao com
   PRAGMA foreign_keys=ON e o GeradorHashSenha (seção 9.1) com testes unitários.
5. Siga as convenções da seção 3 em todo o código.
6. Rode mvn verify e só considere pronto se passar.
7. Registre esta sessão em docs/uso-ia/registro.md (ferramenta, modelo, tarefas,
   decisões, correções).

Antes de escrever código, me mostre o plano e as versões escolhidas.
```

Daí em diante, uma etapa da seção 17 por vez, sempre pedindo plano antes, `mvn verify` depois e registro de IA atualizado.
