---
name: auditoria-seguranca
description: Executa a auditoria de segurança do Gerenciador de Eventos (senhas, segredos, permissões, acesso após revogação, injeção de SQL, arquivos e mídias, dependências, código inseguro com SpotBugs + FindSecBugs, revisão por outro modelo) e atualiza docs/seguranca/auditoria.md com evidências. Use quando pedirem auditoria, segurança, vulnerabilidades, OWASP, CVE, "revisar a segurança" ou ao fechar uma entrega.
---

# Auditoria de segurança

Cada item termina em **Confirmada**, **Suspeita** ou **Sem problemas**, com *como a conclusão foi obtida* (teste, ferramenta ou inspeção)
e a evidência (arquivo e comando). Testes de segurança rodam **somente na própria aplicação e em banco temporário**.
O relatório vivo é `docs/seguranca/auditoria.md` (itens SEG-01 a SEG-08, achados A-01 a A-06 da revisão por outro modelo, triagem do SpotBugs, pendências).

## Tarefas
1. **Senhas (SEG-01):** rodar `SenhaSegurancaIT` (hash `pbkdf2$` com salt distinto por conta; arquivo `.db` sem a senha em texto; senha fora do log; troca gera hash novo) e `GeradorHashSenhaTest`.
2. **Segredos (SEG-02):** `git grep` por padrões de senha/token/chave; conferir que `.db`, `.env`, `*.key` não estão versionados.
3. **Permissões (SEG-03):** `AutorizacaoServiceTest` (matriz 3 perfis x 8 operações + contas inativas).
4. **Acesso indevido e revogação (SEG-04):** `AcessoIndevidoIT` (admin, visu2 e autor2 barrados; revogação vale na consulta seguinte; resposta igual para evento proibido e inexistente), `ControllersIT#contaDesativadaPorOutraInstanciaPerdeOAcessoNaHora`, `SessaoTest`.
5. **Injeção de SQL (SEG-05):** `InjecaoSqlIT` (`' OR '1'='1`, `%`, `'; DROP TABLE evento; --`, `UNION SELECT`) e inspeção: nenhum SQL concatenado fora de constantes; `LIKE` só com `UtilSql.padraoContem` e `ESCAPE '\'`.
6. **Arquivos e mídias (SEG-06):** `MidiaSegurancaIT` (executável com extensão de imagem, arquivo gigante sem ser lido, nome com `../`), `MidiaServiceTest` (bomba de descompressão), `ExportadorJsonTest`, `ExportadorBinarioTest`.
7. **Dependências (SEG-07):** `python scripts/seguranca/verificar-dependencias-osv.py` (OSV.dev, sem chave) e, com `NVD_API_KEY`, o OWASP Dependency-Check do perfil `seguranca`.
8. **Código inseguro (SEG-08):** SpotBugs 4.10.5 + FindSecBugs com `mvn verify -Pseguranca`; triar cada tipo: corrigir, ou excluir em `spotbugs-exclusoes.xml` **com justificativa** (cada `<Match>` comentado com o motivo e o teste que o prova).
9. **Revisão por outro modelo:** enviar só o código de segurança/serviços/repositórios a um modelo de outro fornecedor via OmniRoute pedindo achados concretos (arquivo, risco, severidade); classificar cada achado (Confirmada/Suspeita/Sem problemas), corrigir com teste vermelho antes, e registrar como A-NN.
10. Atualizar `docs/seguranca/auditoria.md` e `docs/uso-ia/registro.md`; copiar os relatórios para `docs/relatorios/seguranca/`.

## Pré-condições
- `mvn -q compile` sem erros e `mvn verify` verde (a base precisa estar estável antes de auditar).
- `NVD_API_KEY` definida **apenas no ambiente** para o Dependency-Check (o perfil `nvd` liga `dependency-check.skip=false` sozinho quando a variável existe; nunca gravar a chave em arquivo, comando ou log). Sem ela, o Dependency-Check é pulado e a OSV cobre a lacuna (registrar em "Pendências").
- Python 3 e internet para a OSV (o script envia só nomes e versões de bibliotecas públicas, nenhum dado do projeto).
- Para a revisão por outro modelo: `OMNIROUTE_BASE_URL` e `OMNIROUTE_API_KEY` no ambiente; não enviar `.db`, senhas ou segredos.
- Testes sempre contra banco temporário (`BancoTeste`), nunca `~/.gerenciador-eventos`.

## Comandos
```
mvn verify -Dit.test='SenhaSegurancaIT,AcessoIndevidoIT,InjecaoSqlIT,MidiaSegurancaIT'
mvn test -Dtest='AutorizacaoServiceTest,GeradorHashSenhaTest,SessaoTest,MidiaServiceTest,ExportadorJsonTest,ExportadorBinarioTest'
mvn verify -Pseguranca                         # SpotBugs + FindSecBugs (e Dependency-Check se NVD_API_KEY existir)
python scripts/seguranca/verificar-dependencias-osv.py        # gera docs/relatorios/seguranca/osv-dependencias.md e .json
git grep -nIiE "(password|senha|secret|token|api[_-]?key)\s*[=:]" -- ':!docs' ':!*Test.java' ':!*IT.java'
git grep -nIE "(sk-[A-Za-z0-9]{20,}|ghp_[A-Za-z0-9]{20,}|AKIA[0-9A-Z]{16}|BEGIN (RSA |EC )?PRIVATE KEY)"
git ls-files | grep -E "\.(db|env|key|pem)$"                   # deve ficar vazio
git grep -n "new ObjectInputStream" -- src/main                 # CWE-502: deve ficar vazio (só há um comentário explicando que não é usado)
git grep -nE "\"[^\"]*(SELECT|INSERT|UPDATE|DELETE)[^\"]*\"\s*\+" -- src/main   # SQL concatenado: só pode aparecer com constantes (COLUNAS, SELECAO, ORDEM), nunca com variável de entrada
python scripts/ia/consultar-modelo.py <modelo-outro-fornecedor> <prompt-auditoria.txt> <resposta.json> 12000 "auditoria seguranca"
```
O banco de demonstração deve ter só hashes: `SELECT login, substr(senha_hash,1,7) FROM usuario;` retorna `pbkdf2$` para todas as linhas (qualquer cliente SQLite, só leitura, em cópia do banco).

## Critérios de sucesso
- Todos os testes de segurança passam.
- Nenhuma senha em texto puro; todos os hashes começam com `pbkdf2$`.
- Nenhum segredo real encontrado (o `Demo@2026` das contas de demonstração é público e documentado).
- SpotBugs: `BugInstance size is 0` após correções e exclusões justificadas; nenhuma exclusão sem comentário.
- OSV: 0 vulnerabilidades (ou cada uma com versão corrigida aplicada ou justificativa); Dependency-Check sem CVSS alto não justificado.
- Cada achado do modelo revisor tem classificação, correção e teste que prova.

## Coleta de resultados
- `target/spotbugsXml.xml` -> copiar para `docs/relatorios/seguranca/spotbugs.xml`.
- `target/dependency-check-report.html` (só com a chave) -> `docs/relatorios/seguranca/`.
- `docs/relatorios/seguranca/osv-dependencias.md` e `.json` (gerados pelo script).
- `target/failsafe-reports/*SegurancaIT*`, `*AcessoIndevidoIT*`, `*InjecaoSqlIT*`.
- Prompt e resposta bruta do modelo revisor em `docs/uso-ia/omniroute/respostas/`.
- Tudo resumido em `docs/seguranca/auditoria.md` (tabela SEG-01..08, achados A-NN, triagem, pendências). `scripts/verificar-tudo.*` faz as cópias.

## Diagnóstico de falhas
- **Teste de acesso falhou:** o service liberou sem chamar `AutorizacaoService`; abrir o método chamado pelo teste e conferir `exigirXxx` **antes** do repository; para revogação, conferir se algo guarda `Usuario`/permissão em cache (`Sessao` relê o usuário do banco a cada uso, achado A-01).
- **Injeção:** procurar concatenação (`"... " + variavel`) nos repositories; valores sempre por `?`.
- **SpotBugs reporta tipo novo:** primeiro tentar corrigir o código; só excluir (falso positivo/idioma do Swing) com comentário e teste que prova.
- **`dependency-check` baixa a base NVD por horas ou falha 403/429:** chave ausente/inválida ou limite; rodar de novo com `NVD_API_KEY` válida; não é motivo para desligar a ferramenta, registrar em "Pendências".
- **OSV acusa dependência:** ver se há versão corrigida no Maven Central (`maven-metadata.xml`), atualizar no `pom.xml` e rodar `mvn verify` completo; nunca inventar versão.
- **`git grep` de segredos acha só nomes de variável (`campoSenha`, `senha == null`):** falso positivo; documentar, não apagar.
- **Script OSV sai com código 1:** há vulnerabilidade encontrada; abrir `osv-dependencias.md`.

## Orientações de correção
- Corrigir no Service ou Repository, nunca escondendo botão na View.
- Toda correção ganha antes um teste que reproduz a falha (vermelho), depois a correção (verde), depois `mvn verify` e `mvn verify -Pseguranca`.
- Registrar a correção no relatório (coluna "Correção" e achado A-NN) e em `docs/uso-ia/registro.md`.
- Vulnerabilidade não corrigida vai para "Pendências" com justificativa e risco aceito explícito.
- Segredo vazado: revogar a chave, remover do histórico se necessário e só então atualizar o relatório.
