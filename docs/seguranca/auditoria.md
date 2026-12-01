# Auditoria de segurança

Auditoria do Gerenciador de Eventos conforme o item 7.6 do PDF e a seção 13.7 do guia. Cada item diz
**como** a conclusão foi obtida (teste, ferramenta ou inspeção), a **evidência** (arquivo e comando) e o
**resultado**: **Confirmada** (vulnerabilidade existe), **Suspeita** (indício não comprovado) ou
**Sem problemas**. Todos os testes de segurança rodam só na própria aplicação, contra banco temporário.

- Data: 30/11/2026 (versão 1.0.0)
- Skill usada: `.claude/skills/auditoria-seguranca/SKILL.md`

## Como reproduzir

```
mvn verify                                   # testes, inclusive os de segurança (*SegurancaIT, AcessoIndevidoIT, InjecaoSqlIT)
mvn verify -Pseguranca                       # + SpotBugs/FindSecBugs; Dependency-Check se NVD_API_KEY existir
python scripts/seguranca/verificar-dependencias-osv.py   # dependências na base OSV.dev (sem chave)
git grep -nIiE "(password|senha|secret|token|api[_-]?key)\s*[=:]" -- ':!docs' ':!*Test.java' ':!*IT.java'
```

## Resumo

| ID | Item (PDF 7.6) | Método | Resultado | Evidência | Correção |
|---|---|---|---|---|---|
| SEG-01 | Senhas armazenadas | Consulta direta à tabela `usuario` e ao arquivo do banco; testes | Sem problemas | `SenhaSegurancaIT` (hash `pbkdf2$` com salt distinto por conta; arquivo `.db` sem a senha; senha nunca no log); `GeradorHashSenhaTest` | n/a |
| SEG-02 | Segredos no repositório | Busca por padrões de senha/token/chave e por arquivos `.db`, `.env`, `.key` versionados | Sem problemas | Comando `git grep` acima: só nomes de variáveis (`campoSenha`, `senha == null`); nenhum padrão de chave (`sk-`, `ghp_`, `AKIA`, chave privada); `.gitignore` cobre `*.db`, `.env`, `*.key`. A senha `Demo@2026` das contas de demonstração é pública e documentada no README | n/a |
| SEG-03 | Separação de permissões | Teste parametrizado da matriz do PDF 2.4 (3 perfis × 8 operações + contas inativas) | Sem problemas | `AutorizacaoServiceTest` (51 casos); `AcessoIndevidoIT#visualizadorEAutorNaoGerenciamUsuarios` | n/a |
| SEG-04 | Acesso sem autorização e após revogação | Chamadas diretas aos services (sem tela), inclusive logo após revogar; duas instâncias do programa no mesmo banco | Sem problemas (após correção de A-01) | `AcessoIndevidoIT` (admin, visu2 e autor2 barrados; revogação vale na consulta seguinte; resposta igual para evento proibido e inexistente); `ControllersIT#contaDesativadaPorOutraInstanciaPerdeOAcessoNaHora`; `CaixaPretaIT` CB-29 a CB-31 | Sessão passou a reler o usuário no banco a cada uso (A-01) |
| SEG-05 | Injeção de SQL | Entradas maliciosas em todos os filtros e no login; inspeção dos repositórios | Sem problemas | `InjecaoSqlIT` (8 entradas, como `' OR '1'='1`, `%`, `'; DROP TABLE evento; --`, `UNION SELECT`); `CaixaPretaIT` CB-35/CB-36; só `PreparedStatement` com `?`, `LIKE` com `ESCAPE '\'` | n/a |
| SEG-06 | Arquivos, caminhos e mídias | Mídia com extensão falsa, arquivo gigante, nome com `../`, bomba de descompressão, importação corrompida | Sem problemas | `MidiaSegurancaIT`, `MidiaServiceTest` (incl. `bombaDeDescompressaoRejeitadaPeloCabecalho`), `ExportadorJsonTest`, `ExportadorBinarioTest`, `CaixaPretaIT` CB-17 a CB-23 e CB-37/CB-38 | Limites de memória da importação (A-04) |
| SEG-07 | Dependências vulneráveis | OSV.dev (todas as 24 dependências, diretas e transitivas); OWASP Dependency-Check configurado | Sem problemas (OSV) | `docs/relatorios/seguranca/osv-dependencias.md` (0 vulnerabilidades em 24 dependências); Dependency-Check no perfil `seguranca`, executado quando `NVD_API_KEY` existe (ver "Pendências") | n/a |
| SEG-08 | Código inseguro | SpotBugs 4.10.5 + FindSecBugs 1.14.0, esforço máximo, limiar mais baixo (`Low`) | Sem problemas (após correções) | `mvn verify -Pseguranca` → "BugInstance size is 0"; `docs/relatorios/seguranca/spotbugs.xml`; triagem abaixo | 9 apontamentos corrigidos no código; os demais justificados em `spotbugs-exclusoes.xml` |

## Auditoria independente por outro modelo (GPT-5.6 Terra, via OmniRoute)

Antes da interface ficar pronta, o código de segurança, serviços, repositórios e exportação foi enviado ao
modelo GPT-5.6 Terra (outro fornecedor, sem participação na escrita do código) pedindo só achados concretos.
Resposta bruta: `docs/uso-ia/omniroute/respostas/2026-11-30-auditoria-gpt-5.6-terra.md`.

| ID | Achado | Severidade | Classificação após análise | Correção e teste que prova |
|---|---|---|---|---|
| A-01 | Sessão guardava o objeto `Usuario`: conta desativada em outra instância do programa continuava operando | Alta | Confirmada | `Sessao` relê o usuário no banco a cada uso; `SessaoTest#contaDesativadaDuranteASessaoPerdeOAcesso`, `ControllersIT#contaDesativadaPorOutraInstanciaPerdeOAcessoNaHora` (commit "fix: sessão relê o usuário…") |
| A-02 | Corrida entre validar o destinatário do compartilhamento e gravar | Média | Confirmada (em tese: exige duas instâncias abertas) | Validação e gravação na mesma transação `BEGIN IMMEDIATE`; `ConexaoIT#transacaoReservaAEscritaDesdeOInicio`, `CompartilhamentoServiceTest#destinoConferidoEGravadoNaMesmaTransacao` |
| A-03 | Corrida na regra do último administrador | Média | Confirmada (em tese) | Contagem e alteração na mesma transação `IMMEDIATE`; `UsuarioServiceTest#regraDoUltimoAdministradorConferidaDentroDaTransacao` |
| A-04 | Importação carregava tudo na memória (risco de `OutOfMemoryError`) | Alta | Confirmada | JSON lido em fluxo (`JsonReader`), Base64 conferido antes de decodificar, teto de 512 MB de mídias por importação; `ExportadorJsonTest#somaDasMidiasAcimaDoLimiteRejeitada`, `ExportadorBinarioTest#somaDasMidiasAcimaDoLimiteRejeitadaAntesDeAlocar` |
| A-05 | Consultas administrativas devolviam o hash da senha | Média | Confirmada | Hash só sai em `buscarPorLogin` (autenticação) e `buscarSenhaHash` (troca de senha); `JdbcUsuarioRepositoryIT#hashDaSenhaNaoSaiNasConsultasAdministrativas` |
| A-06 | Log de login aceitava caracteres de controle além de CR/LF (ESC/ANSI) | Baixa | Confirmada | Todo `\p{Cntrl}` trocado por `_` e tamanho limitado; `AutenticacaoServiceTest#logNaoRecebeCaracteresDeControleDoLogin` |

Cada correção teve primeiro um teste que falhou (vermelho) e depois passou (verde).

## Triagem do SpotBugs + FindSecBugs

Primeira execução: **164 apontamentos** (limiar `Low`, o mais rigoroso). Tratamento:

| Tipo | Qtde | Decisão | Motivo |
|---|---|---|---|
| `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` | 3 | **Corrigido** | `Path.getFileName()` chamado duas vezes; guardado em variável (`ExportacaoController`, `MidiaService`, `PainelMeusEventos`) |
| `UNSAFE_HASH_EQUALS` | 1 | **Corrigido** | SHA-256 da importação comparado com `MessageDigest.isEqual` |
| `CT_CONSTRUCTOR_THROW` | 2 | **Corrigido** | `GeradorHashSenha` e `DialogoImagemAmpliada` viraram `final` (sem subclasse, sem ataque por finalizador) |
| `USO_UNSAFE_STATIC_METHOD_SYNCHRONIZATION` | 3 | **Corrigido** | `Imagens` e `Mensagens` sincronizam numa trava privada, não no objeto `Class` |
| `MC_OVERRIDABLE_METHOD_CALL_IN_CONSTRUCTOR`, `SE_BAD_FIELD`, `SIC_INNER_SHOULD_BE_STATIC_ANON` | 116 | Excluído (pacote `view`) | Idioma do Swing: a tela é montada no construtor; telas nunca são serializadas |
| `EI_EXPOSE_REP`, `EI_EXPOSE_REP2` | 22 | Excluído | Objetos do mesmo processo (dependências injetadas de propósito, entidades); copiar mídias de até 100 MB dobraria a memória |
| `SQL_INJECTION_JDBC`, `SQL_NONCONSTANT_STRING_PASSED_TO_EXECUTE` | 6 | Excluído (falso positivo) | SQL só com trechos constantes; valores por `?`; `InicializadorBanco` executa o `schema.sql` do JAR. Prova: `InjecaoSqlIT` |
| `CRLF_INJECTION_LOGS` | 6 | Excluído (falso positivo) | Login sanitizado (teste) e caminhos da própria aplicação |
| `PATH_TRAVERSAL_IN` | 1 | Excluído | Caminho escolhido pelo próprio usuário no `JFileChooser` |
| `IMPROPER_UNICODE`, `DM_EXIT`, `THROWS_*` | 4 | Excluído | Nome de coluna JDBC (ASCII); saída com código 1 quando o banco não pode ser criado; estilo de exceções |

Depois das correções e exclusões: **0 apontamentos** (`mvn verify -Pseguranca`).

## Outras verificações feitas por inspeção

| Verificação | Resultado | Onde |
|---|---|---|
| Desserialização nativa (`ObjectInputStream`, CWE-502) | Não usada | `git grep -n "new ObjectInputStream" -- src/main` vazio (o nome só aparece no comentário que explica a decisão); formato binário próprio com `DataInputStream` |
| Mensagens de erro ao usuário | Sem stack trace nem detalhe técnico | `Mensagens` (teste `ComponentesTest#erroInesperadoNaoVazaDetalheTecnico`); detalhe vai para o log |
| Enumeração de logins | Mesma mensagem para login inexistente, senha errada e conta inativa; tempo semelhante (hash fictício) | `AutenticacaoServiceTest`, `CaixaPretaIT` CB-02 a CB-04 |
| Força bruta no login | Bloqueio de 5 minutos após 5 falhas | `ControleTentativasTest`, `CaixaPretaIT#cb42` |
| Temporários de vídeo | Nome gerado (`midia-UUID.mp4`) na pasta da aplicação, apagados ao sair e na abertura seguinte | `MidiaSegurancaIT` |
| Dados fora da pasta de instalação | Banco, logs e temporários em `${user.home}/.gerenciador-eventos` | `Configuracao` |

## Pendências

- **Dependency-Check (NVD):** configurado no perfil `seguranca` e liga sozinho quando a variável de ambiente
  `NVD_API_KEY` existe (chave gratuita do NVD). Nesta máquina não havia chave; a consulta equivalente foi feita
  na OSV.dev, que inclui os avisos do NVD e do GitHub. Com a chave, rodar `mvn verify -Pseguranca` e copiar
  `target/dependency-check-report.html` para `docs/relatorios/seguranca/`.
- Riscos aceitos: um aplicativo desktop de um usuário por vez; quem tem acesso ao arquivo `eventos.db` na pasta
  do usuário consegue ler os eventos (o banco não é criptografado); fora do escopo do trabalho.
