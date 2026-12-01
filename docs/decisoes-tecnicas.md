# Decisões técnicas

Cada decisão no formato **contexto → decisão → alternativas → consequência**. As decisões de escopo foram tomadas
com o autor no início (design aprovado em `docs/superpowers/specs/2026-11-30-gerenciador-eventos-design.md`); as
demais, durante a construção, ficaram registradas no plano e no log de execução.

## D-01. Interface: Swing + FlatLaf (e não JavaFX)

- **Contexto:** a disciplina usa Swing (exemplo `GUISwing` do professor); o PDF pede identidade visual, splash e
  ícones; o programa precisa virar JAR único e instalador.
- **Decisão:** Swing com o tema FlatLaf (paleta própria em `tema/FlatLightLaf.properties`) e ícones Material
  Design pelo Ikonli.
- **Alternativas:** JavaFX + FXML (visual moderno e player de vídeo embutido, mas módulos nativos por sistema,
  JAR único e instalador mais frágeis e fora do material da disciplina).
- **Consequência:** mais código de tela feito à mão; em troca, o mesmo JAR roda em Windows e Linux e o
  `jpackage` funciona direto. Sem player embutido (D-07).

## D-02. Persistência: SQLite com JDBC puro (sem ORM)

- **Contexto:** aplicação desktop de um usuário por vez, sem servidor; o critério "Repositories" quer ver o
  acesso a dados.
- **Decisão:** SQLite (`sqlite-jdbc`), um arquivo em `~/.gerenciador-eventos/eventos.db`; repositórios com
  interface (`repository`) e implementação JDBC (`repository.jdbc`), o único lugar com SQL, sempre com
  `PreparedStatement`.
- **Alternativas:** Hibernate/JPA (menos SQL manual, mas esconde o SQL avaliado, dependências pesadas e mais
  CVEs); H2 ou Derby (sem vantagem para o caso e menos conhecidos).
- **Consequência:** SQL explícito e testável (`Jdbc*RepositoryIT` contra banco real); filtros `LIKE` precisam de
  escape (`UtilSql.padraoContem` + `ESCAPE '\'`), coberto por `InjecaoSqlIT`.

## D-03. Mídias dentro do banco, com o conteúdo em tabela separada

- **Contexto:** o PDF pontua "conteúdo de imagens e vídeos no banco"; vídeos podem ter 100 MB.
- **Decisão:** metadados em `midia` (nome, tipo, tamanho, SHA-256, miniatura) e bytes em `midia_conteudo`
  (BLOB), ligados 1:1 com `ON DELETE CASCADE`.
- **Alternativas:** BLOB na própria `midia` (listar mídias carregaria vídeos inteiros); arquivos numa pasta com
  o caminho no banco (não atende ao critério e quebra ao mover o banco).
- **Consequência:** listagens leves; o conteúdo só é lido ao ampliar uma imagem ou reproduzir um vídeo. O banco
  cresce com as mídias (limites de 10 MB e 100 MB por arquivo).

## D-04. Validação de mídia por assinatura do conteúdo

- **Contexto:** extensão é só nome; um executável renomeado para `.jpg` não pode entrar.
- **Decisão:** hierarquia `Midia` → `Imagem` / `Video`, cada uma com assinatura (magic bytes), extensões e limite;
  imagem também precisa ser decodificada pelo `ImageIO`, com limite de 12.000 pixels por lado e 40 megapixels
  antes de decodificar.
- **Alternativas:** confiar na extensão ou no tipo MIME informado pelo sistema.
- **Consequência:** arquivos renomeados, vazios ou corrompidos são recusados com mensagem clara (`MidiaService`,
  `MidiaSegurancaIT`); o limite de dimensões impede a "bomba de descompressão" (PNG pequeno que vira gigabytes
  na memória). É também o exemplo de polimorfismo da disciplina.

## D-05. Senhas com PBKDF2-HMAC-SHA256 e salt

- **Contexto:** guia 9.1; senha nunca pode ficar legível no banco nem no log.
- **Decisão:** `GeradorHashSenha` com PBKDF2WithHmacSHA256, salt aleatório de 16 bytes, 600.000 iterações e hash de
  256 bits, no formato `pbkdf2$iteracoes$salt$hash`; senha em `char[]` zerada após o uso; comparação com
  `MessageDigest.isEqual`. A propriedade `eventos.pbkdf2.iteracoes` reduz as iterações só nos testes.
- **Alternativas:** bcrypt ou Argon2 (exigiriam biblioteca externa); SHA-256 simples (rápido demais para
  ataque de dicionário).
- **Consequência:** login leva uma fração de segundo de propósito; por isso roda fora da thread da interface.
  Só usa o JDK.

## D-06. Autorização centralizada no service, com resposta "Evento não encontrado."

- **Contexto:** o PDF exige que a permissão não dependa da tela.
- **Decisão:** `AutorizacaoService` concentra a matriz (perfil × autoria × compartilhamento) e todo service a
  consulta **antes** de ler ou gravar. Sem permissão para ver um evento, a resposta é a mesma de um evento
  inexistente. A `Sessao` relê o usuário no banco a cada uso, então desativar uma conta tira o acesso na hora.
- **Alternativas:** esconder botões na tela (não protege nada); responder "acesso negado" (revela que o evento existe).
- **Consequência:** testes chamam os services direto, sem tela, e provam o bloqueio (`AcessoIndevidoIT`, matriz
  parametrizada em `AutorizacaoServiceTest`).

## D-07. Vídeo no reprodutor do sistema

- **Contexto:** Swing não toca vídeo; um player embutido exigiria JavaFX ou biblioteca nativa (VLCJ).
- **Decisão:** o vídeo é extraído do banco para `~/.gerenciador-eventos/tmp/` com nome gerado (UUID) e aberto
  com `Desktop.open`; os temporários são apagados ao fechar.
- **Alternativas:** JavaFX `MediaView` (D-01); VLCJ (exige VLC instalado e código nativo).
- **Consequência:** sem dependência nativa; o vídeo abre no programa que a pessoa já usa. Sem reprodutor
  associado (ex.: Ubuntu do WSL), a aplicação avisa onde salvou o arquivo (visto no teste do `.deb`).

## D-08. Transações `BEGIN IMMEDIATE` para verificar e gravar juntos

- **Contexto:** a auditoria independente (achados A-02 e A-03) mostrou que regras como "manter pelo menos um
  administrador ativo" eram verificadas e gravadas em momentos diferentes; duas instâncias abertas no mesmo
  banco podiam passar pela verificação ao mesmo tempo.
- **Decisão:** `Conexao.emTransacao` abre `BEGIN IMMEDIATE` (reserva a escrita no início) e as regras que
  dependem do estado do banco rodam dentro da mesma transação da gravação.
- **Alternativas:** `synchronized` na aplicação (não protege duas instâncias); transação comum `BEGIN DEFERRED`
  (a reserva só acontece na primeira escrita, depois da verificação).
- **Consequência:** a segunda instância espera a primeira terminar; `ConexaoIT` prova a reserva.

## D-09. Exportação polimórfica: JSON e formato binário próprio

- **Contexto:** o PDF pontua exportação/importação em texto e em binário.
- **Decisão:** interface `Exportador` com `ExportadorJson` (Gson, mídias em Base64) e `ExportadorBinario`
  (assinatura `GEVT`, versão, registros com tamanho, `DataOutputStream`); `ExportacaoService` trabalha com
  qualquer um, e o controller escolhe pela extensão. A importação lê em fluxo, confere tamanhos antes de
  alocar, revalida cada mídia como no envio normal e desfaz tudo se o arquivo for inválido.
- **Alternativas:** serialização Java (`ObjectOutputStream`: frágil entre versões e insegura ao desserializar
  arquivo de terceiros); ZIP com arquivos soltos.
- **Consequência:** o mesmo código de negócio para os dois formatos; arquivo truncado ou de outra aplicação gera
  "Arquivo de importação inválido ou corrompido." e o banco fica como estava. Depois da revisão final, a
  exportação passou a respeitar o mesmo teto de 512 MB de mídias da importação (todo arquivo exportado volta),
  a ler o conteúdo de uma mídia por vez e a gravar num arquivo temporário que só substitui o destino no fim.

## D-10. Dados de demonstração criados pelos próprios services

- **Contexto:** o professor precisa entrar direto com as contas de teste, inclusive pelo instalador.
- **Decisão:** em banco vazio (ou com `--reset-demo`), `DadosDemo` cria usuários, eventos, mídias e
  compartilhamentos chamando os services, não por SQL.
- **Alternativas:** script SQL de carga (pularia validações e o hash de senha); banco pronto dentro do JAR.
- **Consequência:** a demonstração passa pelas mesmas regras do uso normal e serve de teste (`DadosDemoIT`).

## D-11. Datas: gravadas em UTC, mostradas no fuso local

- **Contexto:** o teste do `.deb` mostrou "Criado em 01/12 01:13" para contas criadas às 22h13 de 30/11: o
  `datetime('now')` do SQLite grava em UTC.
- **Decisão:** o banco continua em UTC; `UtilSql.lerDataHora` converte para o fuso do computador ao ler.
- **Alternativas:** `datetime('now','localtime')` no schema (o banco mudaria de sentido conforme a máquina em que
  o arquivo fosse aberto).
- **Consequência:** horários certos na tela; o arquivo do banco é portável entre fusos.

## D-12. Instalador com jpackage e runtime reduzido

- **Contexto:** instalador vale 1 ponto e precisa funcionar sem JDK na máquina.
- **Decisão:** perfil Maven `instalador` chama o `jpackage` do JDK 21 com runtime reduzido (`jlink` só com os
  módulos indicados pelo `jdeps`, mais `jdk.localedata` para o pt-BR): `.msi` por usuário (WiX 3.14) e `.deb`.
  No Linux, `postinst`/`prerm` próprios (`src/main/instalador/linux/`) porque os do jpackage falham em sistemas
  sem menu de aplicativos.
- **Alternativas:** Launch4j + instalador próprio (sem Java embutido); Inno Setup (só Windows); GraalVM native
  image (Swing e reflexão complicam).
- **Consequência:** instaladores de 36 a 42 MB com Java dentro; cada sistema gera só o seu instalador.

## D-13. Interface responsiva: operações demoradas em `Tarefa`

- **Contexto:** hash de senha, leitura de mídias e exportação podem levar segundos; a tela não pode travar nem
  aceitar duplo clique.
- **Decisão:** `Tarefa` (sobre `SwingWorker`) roda o trabalho fora da thread de eventos, desabilita o botão de
  origem, põe cursor de espera e mostra o erro com `Mensagens` (sem detalhe técnico ao usuário).
- **Consequência:** o E2E espera `Tarefa.emAndamento() == 0` em vez de pausas fixas; ele achou um erro real de
  ordem (a contagem precisa cair antes do callback, que pode abrir um diálogo modal), corrigido com teste.

## D-14. Uso de IA: modelos diferentes para revisão independente

- **Contexto:** o PDF pede uso comprovado de agente e registro das decisões e correções.
- **Decisão:** Claude Code (Opus) conduz; subagentes Sonnet fazem telas em paralelo, em arquivos separados; modelos
  de outras empresas, via OmniRoute, fazem o que pede um olhar independente: GPT-5.6 Terra audita o código,
  Grok 4.7 deriva os cenários de caixa-preta **sem ver o código**, Gemini 3 Flash revisa os textos e GLM-5
  revisa o README. Cada chamada registra o modelo efetivo.
- **Alternativas:** um único modelo para tudo (o mesmo autor revisando o próprio trabalho tende aos mesmos
  pontos cegos).
- **Consequência:** a auditoria externa achou 6 problemas reais (A-01 a A-06), todos corrigidos com teste. O
  build e os testes não dependem de nenhuma dessas ferramentas.
