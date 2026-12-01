# Arquitetura

Aplicação desktop Java 21 em camadas, no estilo das aulas (Jogo da Velha, `Forma`, `ProdutoAlugavel`): cada camada
só conhece a de baixo, e as regras ficam num lugar só.

## 1. Camadas

```mermaid
flowchart TB
   V["view (Swing)<br/>telas, diálogos, componentes"]
   C["controller<br/>orquestra a ação, pega o usuário da sessão"]
   S["service<br/>regras, validação, AUTORIZAÇÃO, transações"]
   R["repository<br/>interfaces + jdbc/ (único lugar com SQL)"]
   E["entity<br/>Usuario, Evento, Midia, Compartilhamento"]
   DB[("SQLite<br/>~/.gerenciador-eventos/eventos.db")]
   CTX["config.ContextoAplicacao<br/>cria e liga tudo (ponto único de montagem)"]

   V --> C --> S --> R --> DB
   V -. usa .-> E
   C -. usa .-> E
   S -. usa .-> E
   R -. usa .-> E
   CTX -. monta .-> V
   CTX -. monta .-> C
   CTX -. monta .-> S
   CTX -. monta .-> R
```

| Camada | Pacote | Pode | Não pode |
|---|---|---|---|
| View | `view`, `view.componentes` | Montar telas, ler campos, chamar controllers em segundo plano (`Tarefa` = `SwingWorker`), mostrar mensagens (`Mensagens`) | SQL, regra de negócio, decidir permissão |
| Controller | `controller` | Pegar o usuário logado (`Sessao`), converter entrada da tela, chamar o service, transformar falha de arquivo em mensagem | SQL, regra de negócio |
| Service | `service`, `service.exportacao`, `security` | Validar, aplicar regras, **verificar permissão antes de acessar dados**, abrir transação | Conhecer Swing |
| Repository | `repository`, `repository.jdbc` | SQL com `PreparedStatement`; `LIKE` com `UtilSql.padraoContem` e `ESCAPE '\'` | Regra de negócio |
| Entity | `entity` | Dados com `get`/`set`, regras do próprio objeto (ex.: assinatura do arquivo da mídia) | Acessar banco ou tela |

As exceções (`exception`) carregam mensagens para o usuário: `ValidacaoException`, `AcessoNegadoException`,
`NaoEncontradoException`, `RegraNegocioException` e `PersistenciaException` (esta nunca mostra o detalhe técnico,
que vai para o log).

## 2. Modelo de dados

```mermaid
erDiagram
   USUARIO ||--o{ EVENTO : "é autor de"
   EVENTO ||--o{ MIDIA : "tem"
   MIDIA ||--|| MIDIA_CONTEUDO : "conteúdo binário"
   EVENTO ||--o{ COMPARTILHAMENTO : "é compartilhado em"
   USUARIO ||--o{ COMPARTILHAMENTO : "recebe (visualizador)"

   USUARIO {
      int id PK
      text nome
      text login UK "sem diferenciar maiúsculas"
      text senha_hash "pbkdf2$iteracoes$salt$hash"
      text perfil "ADMINISTRADOR | AUTOR | VISUALIZADOR"
      int ativo
      text criado_em "UTC"
   }
   EVENTO {
      int id PK
      text nome
      text data "yyyy-MM-dd"
      text local
      text descricao
      int autor_id FK
      text criado_em
   }
   MIDIA {
      int id PK
      int evento_id FK "ON DELETE CASCADE"
      text tipo "IMAGEM | VIDEO"
      text nome_original
      text tipo_mime
      int tamanho
      text sha256
      blob miniatura "só imagens"
   }
   MIDIA_CONTEUDO {
      int midia_id PK "FK, ON DELETE CASCADE"
      blob conteudo
   }
   COMPARTILHAMENTO {
      int evento_id PK "FK"
      int visualizador_id PK "FK"
      text criado_em
   }
```

- O conteúdo das mídias fica em `midia_conteudo`, separado dos metadados: listar mídias não carrega vídeos inteiros.
- A chave primária composta de `compartilhamento` impede compartilhar o mesmo evento duas vezes com a mesma pessoa.
- Excluir um evento apaga mídias, conteúdo e compartilhamentos em cascata (`PRAGMA foreign_keys = ON` em toda conexão).
- Script: `src/main/resources/db/schema.sql` (idempotente, executado a cada abertura).

## 3. Diagrama de classes (principais)

```mermaid
classDiagram
   direction LR

   class Usuario {
      -int id
      -String nome
      -String login
      -Perfil perfil
      -boolean ativo
   }
   class Evento {
      -int id
      -String nome
      -LocalDate data
      -String local
      -String descricao
      -int autorId
   }
   class Midia {
      <<abstract>>
      -int eventoId
      -String nomeOriginal
      -long tamanho
      -String sha256
      +getTamanhoMaximo()* long
      +formatoValido(byte cabecalho[])* boolean
      +mimePara(byte cabecalho[])* String
      +paraArquivo(String nome)$ Midia
   }
   class Imagem {
      JPEG ou PNG, até 10 MB
   }
   class Video {
      MP4, até 100 MB
   }
   Midia <|-- Imagem
   Midia <|-- Video
   class Compartilhamento {
      -int eventoId
      -int visualizadorId
   }
   class Perfil {
      <<enumeration>>
      ADMINISTRADOR
      AUTOR
      VISUALIZADOR
   }
   Usuario --> Perfil

   class Exportador {
      <<interface>>
      +getExtensao() String
      +exportar(List~EventoExportado~, OutputStream)
      +importar(InputStream) List~EventoExportado~
   }
   class ExportadorJson
   class ExportadorBinario
   Exportador <|.. ExportadorJson
   Exportador <|.. ExportadorBinario

   class AutorizacaoService {
      +podeVerEvento(Usuario, Evento) boolean
      +podeAlterarEvento(Usuario, Evento) boolean
      +podeGerenciarUsuarios(Usuario) boolean
   }
   class EventoService
   class MidiaService
   class CompartilhamentoService
   class UsuarioService
   class ExportacaoService
   class AutenticacaoService
   EventoService --> AutorizacaoService
   MidiaService --> AutorizacaoService
   CompartilhamentoService --> AutorizacaoService
   ExportacaoService --> Exportador : recebe um, sem saber qual

   class EventoRepository {
      <<interface>>
   }
   class JdbcEventoRepository
   EventoRepository <|.. JdbcEventoRepository
   EventoService --> EventoRepository
   class Sessao {
      +getUsuario() Usuario
   }
   class EventoController
   EventoController --> EventoService
   EventoController --> Sessao
   class ContextoAplicacao
   ContextoAplicacao ..> EventoController : cria
   ContextoAplicacao ..> EventoService : cria
   ContextoAplicacao ..> JdbcEventoRepository : cria
```

O diagrama mostra uma linha completa (eventos) e as hierarquias. As outras áreas seguem o mesmo desenho:
`UsuarioController → UsuarioService → UsuarioRepository ← JdbcUsuarioRepository`, e assim para mídias e
compartilhamentos. Os dois pontos de polimorfismo, cobrados na disciplina, são:

- **`Midia` → `Imagem` / `Video`:** cada subclasse sabe seu limite, suas extensões e sua assinatura de arquivo;
  `MidiaService` valida qualquer mídia pelo tipo abstrato (`Midia.paraArquivo(nome)` escolhe a subclasse).
- **`Exportador` → `ExportadorJson` / `ExportadorBinario`:** `ExportacaoService` exporta e importa com qualquer
  formato; o `ExportacaoController` escolhe a implementação pela extensão do arquivo (`.json` ou `.gevt`).

## 4. Fluxo de uma operação: compartilhar um evento

```mermaid
sequenceDiagram
   actor A as Autor (autor1)
   participant V as DialogoCompartilhamento (view)
   participant T as Tarefa (SwingWorker)
   participant C as CompartilhamentoController
   participant SS as Sessao
   participant S as CompartilhamentoService
   participant X as Conexao
   participant AU as AutorizacaoService
   participant R as Repositórios JDBC
   participant DB as SQLite

   A->>V: escolhe visu1 e clica "Conceder acesso"
   V->>T: executar (botão desabilitado, cursor de espera)
   T->>C: compartilhar(eventoId, visualizadorId)
   C->>SS: getUsuario()
   SS->>R: relê o usuário (conta desativada perde o acesso na hora)
   C->>S: compartilhar(autor1, eventoId, visualizadorId)
   S->>X: emTransacao (BEGIN IMMEDIATE)
   S->>R: buscar o evento
   S->>AU: podeAlterarEvento(autor1, evento)?
   alt não é o autor ou o evento não existe
      S-->>V: NaoEncontradoException("Evento não encontrado.")
   end
   S->>R: buscar o destinatário; é visualizador ativo?
   S->>R: já existe o compartilhamento?
   S->>R: inserir(eventoId, visualizadorId)
   R->>DB: INSERT ... (PreparedStatement)
   X->>DB: COMMIT (ou ROLLBACK se algo falhou)
   T-->>V: concluído: recarrega a lista "Pessoas com acesso"
   V-->>A: visu1 aparece na tabela
```

Pontos que se repetem em toda operação:

1. A tela nunca chama SQL nem decide permissão; ela chama o controller dentro de `Tarefa`, que roda fora da
   thread de eventos, desabilita o botão (evita duplo clique) e mostra o erro com `Mensagens`.
2. O controller pega o usuário da `Sessao`, que o relê no banco a cada uso.
3. O service verifica a permissão **antes** de ler ou gravar dados e, quando há verificação e escrita juntas,
   faz as duas na mesma transação `BEGIN IMMEDIATE` (ninguém muda o dado entre a verificação e a gravação).
4. Sem permissão para ver um evento, a resposta é sempre "Evento não encontrado.", igual à de um evento que não existe.

## 5. Inicialização

```mermaid
sequenceDiagram
   participant App
   participant Splash as JanelaSplash
   participant Ctx as ContextoAplicacao
   participant Ini as InicializadorBanco
   participant Demo as DadosDemo
   participant Login as TelaLogin

   App->>Splash: mostra (logo, versão, progresso)
   App->>Ctx: new ContextoAplicacao(Configuracao) em segundo plano
   Ctx->>Ini: cria a pasta de dados e aplica schema.sql
   alt banco vazio ou --reset-demo
      Ctx->>Demo: cria usuários, eventos, mídias e compartilhamentos pelos próprios services
   end
   App->>Splash: fecha
   App->>Login: abre
```

Os dados de demonstração são criados pelos services (as mesmas regras e validações do uso normal), não por SQL solto.

## 6. Segurança na arquitetura

| Tema | Onde fica | Como |
|---|---|---|
| Senhas | `security.GeradorHashSenha` | PBKDF2-HMAC-SHA256, salt de 16 bytes, 600.000 iterações; senha em `char[]` zerada após o uso; comparação em tempo constante |
| Login | `service.AutenticacaoService`, `security.ControleTentativas` | Login normalizado (`trim`, sem diferenciar maiúsculas); 5 falhas bloqueiam por 5 minutos; log sem caracteres de controle |
| Permissões | `service.AutorizacaoService` + cada service | Matriz de permissões por perfil, autoria e compartilhamento, testada de forma parametrizada |
| SQL | `repository.jdbc` | Só `PreparedStatement`; filtros `LIKE` escapados |
| Mídias | `entity.Midia`, `service.MidiaService` | Assinatura + extensão + tamanho; imagem decodificada de verdade com limite de dimensões (contra "bomba de descompressão") |
| Importação | `service.exportacao` | Leitura em fluxo, limites de tamanho, transação desfeita se o arquivo for inválido |

Detalhes e evidências: [`seguranca/auditoria.md`](seguranca/auditoria.md). Decisões e alternativas:
[`decisoes-tecnicas.md`](decisoes-tecnicas.md).
