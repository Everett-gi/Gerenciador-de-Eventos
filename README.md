# Gerenciador de Eventos

Aplicação desktop em **Java 21 (Swing + SQLite)** para cadastrar eventos, anexar imagens e vídeos e
compartilhá-los com outras pessoas, com três perfis de acesso: **Administrador**, **Autor** e **Visualizador**.

Trabalho da disciplina de Projeto (PRJ), FAETERJ, prof. Mozar. Autor: Gildean Monteiro do Nascimento.

![Tela principal do autor](docs/imagens/telas/06-principal-autor.png)

## Sumário

1. [Requisitos](#1-requisitos)
2. [Compilar e executar](#2-compilar-e-executar)
3. [Contas de demonstração](#3-contas-de-demonstração)
4. [Roteiro de verificação](#4-roteiro-de-verificação)
5. [Instalar pelo instalador](#5-instalar-pelo-instalador)
6. [Testes, cobertura e auditoria](#6-testes-cobertura-e-auditoria)
7. [Mídias: formatos e limites](#7-mídias-formatos-e-limites)
8. [Exportação e importação](#8-exportação-e-importação)
9. [Onde ficam os dados e como removê-los](#9-onde-ficam-os-dados-e-como-removê-los)
10. [Gerar o instalador e o pacote de entrega](#10-gerar-o-instalador-e-o-pacote-de-entrega)
11. [Arquitetura e documentação](#11-arquitetura-e-documentação)
12. [Uso de IA no desenvolvimento](#12-uso-de-ia-no-desenvolvimento)
13. [Problemas comuns](#13-problemas-comuns)

## 1. Requisitos

| Para | Precisa de |
|---|---|
| Compilar, testar e executar | **JDK 21** (Temurin, Oracle ou OpenJDK) no `PATH`. Confira com `java -version` |
| Maven | **Opcional.** O projeto traz o Maven Wrapper (`mvnw.cmd` no Windows, `./mvnw` no Linux), que baixa o Maven 3.9.16 sozinho na primeira vez (precisa de internet). Quem já tem Maven 3.9 ou mais novo pode usar `mvn` |
| Testes pela interface (E2E) | Tela e mouse livres durante a execução (o robô clica nas janelas) |
| Verificar dependências na OSV.dev (opcional) | Python 3 e internet |
| Usar o instalador | Nada além do sistema: o Java vai embutido (Windows 10/11 64 bits ou Ubuntu/Debian 64 bits) |
| Gerar o `.msi` | Windows + **WiX Toolset 3.14** no `PATH` ([wixtoolset.org](https://wixtoolset.org/docs/wix3/)) |
| Gerar o `.deb` | Linux com `dpkg-deb` e `fakeroot` (`sudo apt install fakeroot`) |

Dependências da aplicação (baixadas pelo Maven): FlatLaf 3.8 (visual), Ikonli 12.4.0 com Material Design Icons
(ícones), sqlite-jdbc 3.54.1.0 (banco), Gson 2.15.0 (JSON). Testes: JUnit 5.14.5, Mockito 5.25.0, AssertJ 3.27.7,
AssertJ Swing 3.17.1, JaCoCo 0.8.16. Lista completa com licenças em [`docs/licencas.md`](docs/licencas.md).

## 2. Compilar e executar

Na pasta do projeto (onde está o `pom.xml`):

```bash
mvn clean package                          # compila, roda os testes unitários e gera o JAR
java -jar target/gerenciador-eventos.jar   # abre a aplicação
```

Sem Maven instalado, troque `mvn` por `mvnw.cmd` (Windows) ou `./mvnw` (Linux). A primeira execução baixa o
Maven e as dependências (alguns minutos, conforme a internet); as seguintes levam menos de 1 minuto.

- O JAR é único (todas as dependências dentro). Na **primeira execução** a aplicação cria o banco e carrega os
  dados de demonstração (os "dados de teste" do roteiro) sozinha; basta entrar com uma das contas abaixo.
- `java -jar target/gerenciador-eventos.jar --reset-demo` **apaga todos os dados** (usuários, eventos e mídias) e
  recria só a demonstração. Se já houver um banco, a aplicação pede confirmação antes.
- `java -Deventos.dir=C:\outra\pasta -jar target/gerenciador-eventos.jar` usa outra pasta de dados
  (útil para testar sem mexer nos seus dados).

## 3. Contas de demonstração

Todas com a senha **`Demo@2026`** (contas de teste, públicas; não são senhas reais).

| Login | Perfil | O que pode fazer |
|---|---|---|
| `admin` | Administrador | Criar, alterar, ativar/desativar, redefinir senha e excluir usuários. **Não** vê eventos |
| `autor1` | Autor (Ana Paula Souza) | Criar, alterar e excluir os próprios eventos; anexar imagens e vídeos; compartilhar e revogar; exportar e importar |
| `autor2` | Autor (Bruno Lima) | Idem, com outros eventos |
| `visu1` | Visualizador (Carla Mendes) | Ver os eventos compartilhados com ela (3 na demonstração) e suas mídias; reproduzir vídeos |
| `visu2` | Visualizador (Diego Rocha) | Vê só "Viagem a Paraty"; **não** vê a "Formatura de Engenharia 2026" |

Regras de acesso: toda permissão é conferida na camada de serviço. Quem não tem acesso a um evento recebe
"Evento não encontrado." (o sistema não revela que ele existe). Depois de 5 senhas erradas seguidas, o login
fica bloqueado por 5 minutos.

## 4. Roteiro de verificação

O roteiro abaixo é o da especificação (PDF, seção 11.2) e foi executado num clone limpo antes da entrega
([`docs/testes/roteiro-professor.md`](docs/testes/roteiro-professor.md)).

Como as telas são organizadas: depois do login abre a janela principal, com o nome do usuário e os botões
"Minha conta", "Sobre" e "Sair" no topo, uma aba com filtros e uma tabela no meio e **os botões de ação na barra
de baixo**. Os botões que dependem de um item (Editar, Excluir, Mídias...) agem sobre a linha selecionada na
tabela; clique na linha antes. Para trocar de conta, use "Sair" no topo.

1. `mvn clean package` e `java -jar target/gerenciador-eventos.jar` (seção 2).
2. **admin**: aba "Usuários". Filtre por nome, login ou perfil e clique em "Buscar". Na barra de baixo:
   "Novo usuário", "Editar", "Desativar"/"Ativar", "Redefinir senha" e "Excluir".
3. **autor1**: aba "Meus eventos" → "Novo evento" (nome, data dd/mm/aaaa, local, descrição) → "Salvar". Selecione o
   evento na tabela → "Mídias" → "Adicionar mídias" e escolha os arquivos. Há imagens e um vídeo de exemplo na
   pasta do código-fonte `src/main/resources/demo/` (`formatura-1.jpg`, `paraty-1.jpg`, `formatura-video.mp4` etc.).
4. Ainda como autor1, com o evento selecionado: "Compartilhar" → na lista do topo da janela, escolha
   "Carla Mendes (visu1)" → botão "Conceder acesso", ao lado. Não compartilhe com visu2. Feche com "Fechar".
5. **visu1**: aba "Eventos compartilhados" → selecione o evento → "Ver detalhes" (ou dois cliques na linha). Na
   janela de detalhes: selecione uma miniatura → "Ampliar imagem"; o primeiro vídeo já vem selecionado →
   "Reproduzir" (abre no reprodutor de vídeo do sistema).
6. **visu2**: o evento não aparece na tabela (visu2 só vê "Viagem a Paraty" da demonstração).
7. **autor1**: selecione o evento → "Compartilhar" → na tabela "Pessoas com acesso", selecione visu1 →
   "Revogar acesso" → "Sim". Entrando de novo como visu1, o evento sumiu da lista.
8. Feche a janela e abra a aplicação de novo: tudo continua lá (banco em disco, seção 9).
9. Testes, cobertura e auditoria: seção 6.

As telas de cada passo estão em [`docs/imagens/telas/`](docs/imagens/telas/). Os passos 3 a 7 também são
automatizados pelo teste E2E `FluxoCompartilhamentoE2E` (seção 6).

## 5. Instalar pelo instalador

Os instaladores trazem o Java embutido (não precisa de JDK). Eles não ficam no Git (são arquivos gerados). O pacote
de entrega leva só o do Windows, na pasta `instalador/` (ao lado de `codigo-fonte/`): o `.deb` ficou de fora para o
pacote caber no limite de 40-50 MB. Quem usa Linux, ou tem só o código, gera o instalador do próprio sistema com
`mvn -Pinstalador package` (seção 10).

**Windows (`GerenciadorEventos-1.0.0.msi`):** dois cliques no arquivo. A instalação é por usuário (não pede
administrador) e deixa os atalhos "Gerenciador de Eventos" no menu Iniciar e na área de trabalho. Para remover:
Configurações → Aplicativos → Gerenciador de Eventos → Desinstalar.

**Linux (`gerenciador-eventos_1.0.0_amd64.deb`, gerado com `./mvnw -Pinstalador package -DskipTests`):**

```bash
sudo apt install ./target/instalador/gerenciador-eventos_1.0.0_amd64.deb
/opt/gerenciador-eventos/bin/GerenciadorEventos     # ou pelo menu de aplicativos: "Gerenciador de Eventos"
sudo apt remove gerenciador-eventos                 # para desinstalar
```

O teste dos dois instaladores, com prints, está em
[`docs/distribuicao/teste-instalador.md`](docs/distribuicao/teste-instalador.md).

## 6. Testes, cobertura e auditoria

| Comando | O que roda | Relatório |
|---|---|---|
| `mvn test` | Testes unitários (JUnit 5 + Mockito, `*Test.java`) | `target/surefire-reports/` |
| `mvn verify` | Unitários + integração com SQLite real (`*IT.java`, inclusive caixa-preta e segurança) + cobertura | `target/failsafe-reports/`, `target/site/jacoco/index.html` |
| `mvn verify -Pe2e` | Tudo acima + testes pela interface (AssertJ Swing, `*E2E.java`). **Não mexa no mouse** enquanto rodam | `target/failsafe-reports-e2e/` |
| `mvn verify -Pseguranca` | Tudo de `mvn verify` + SpotBugs com FindSecBugs (e OWASP Dependency-Check se a variável `NVD_API_KEY` existir) | `target/spotbugsXml.xml`, `target/dependency-check-report.html` |
| `python scripts/seguranca/verificar-dependencias-osv.py` | Vulnerabilidades conhecidas das dependências na base OSV.dev (sem chave) | `docs/relatorios/seguranca/osv-dependencias.md` |
| `python scripts/seguranca/varrer-segredos.py --zip target/gerenciador-eventos.jar` | Segredos (chaves, tokens, senhas, banco, `.env`) em todas as versões de todos os arquivos do Git e no JAR | Saída no terminal; código 1 se achar algo |
| `scripts/verificar-tudo.ps1` (Windows) ou `./scripts/verificar-tudo.sh` (Linux) | Tudo acima em sequência, parando na primeira falha, e copia os relatórios para `docs/relatorios/` | `docs/relatorios/` |

No Windows, se o PowerShell bloquear o script: `powershell -ExecutionPolicy Bypass -File scripts/verificar-tudo.ps1`.
Sem tela (servidor Linux): `xvfb-run -a ./scripts/verificar-tudo.sh` ou `--sem-e2e`.

Última execução completa (`scripts/verificar-tudo.ps1`, 01/12/2026): **234 unitários, 136 de integração e 3 E2E, 0 falhas**
(um unitário só roda no Linux e aparece como pulado no Windows); SpotBugs/FindSecBugs sem apontamentos; nenhuma
vulnerabilidade conhecida nas 24 dependências; nenhum segredo no histórico do Git nem no JAR. A suíte roda
em cerca de 1 minuto e meio (os E2E levam uns 30 segundos). Se uma etapa falhar, o Maven termina com
`BUILD FAILURE` e indica o relatório da falha; o `verificar-tudo` para nessa etapa e mostra qual foi.

Documentos com a interpretação dos resultados:

- [`docs/testes/requisitos-pdf.md`](docs/testes/requisitos-pdf.md): cada exigência do enunciado e o teste que a prova.
- [`docs/testes/roteiro-professor.md`](docs/testes/roteiro-professor.md): o roteiro de verificação (PDF 11.2) executado num clone limpo.
- [`docs/testes/cobertura.md`](docs/testes/cobertura.md): cobertura por camada (JaCoCo) e o que não é coberto, e por quê.
- [`docs/testes/caixa-preta.md`](docs/testes/caixa-preta.md): 42 cenários derivados só dos requisitos, cada um ligado a um teste.
- [`docs/seguranca/auditoria.md`](docs/seguranca/auditoria.md): auditoria de segurança (senhas, segredos, permissões,
  injeção de SQL, arquivos, dependências, código inseguro), duas auditorias independentes por outro modelo,
  fuzzing da importação e das mídias e a matriz de acesso indevido, com evidências, correções e riscos aceitos.
- [`docs/relatorios/`](docs/relatorios/): relatórios gerados pela execução real (testes, cobertura, segurança).

## 7. Mídias: formatos e limites

| Tipo | Formatos aceitos | Tamanho máximo |
|---|---|---|
| Imagem | JPEG (`.jpg`, `.jpeg`) e PNG (`.png`) | 10 MB; até 12.000 pixels por lado e 40 megapixels |
| Vídeo | MP4 (`.mp4`) | 100 MB |

- O arquivo é conferido pela **assinatura do conteúdo** (bytes iniciais), não só pela extensão: um `.exe`
  renomeado para `.jpg` é recusado. Imagens também precisam ser legíveis de verdade.
- O conteúdo fica **dentro do banco SQLite** (tabela `midia_conteudo`), não em pastas soltas.
- Para reproduzir, o vídeo é extraído para `tmp/` (seção 9) e aberto no reprodutor padrão do sistema;
  os temporários são apagados ao fechar. Sem reprodutor instalado, a aplicação avisa onde salvou o arquivo.

## 8. Exportação e importação

O autor exporta os próprios eventos (com mídias e a lista de visualizadores) em dois formatos, pelo botão
"Exportar" da tela Meus eventos, e importa pelo botão "Importar":

| Formato | Extensão | Descrição |
|---|---|---|
| Texto | `.json` | JSON legível, mídias em Base64 |
| Binário | `.gevt` | Formato próprio (assinatura `GEVT`, versão, registros com tamanho), mais compacto |

Exemplos prontos para testar a importação: [`exemplos/exportacao/`](exemplos/exportacao/) (gerados a partir da
demonstração por `scripts/GerarExemplosExportacao.java`). Arquivo inválido ou corrompido é recusado com
"Arquivo de importação inválido ou corrompido." e nada é gravado.

Cada arquivo leva até **512 MB de mídias**, o mesmo limite na exportação e na importação (assim todo arquivo
exportado pode ser importado de volta). Se os eventos escolhidos passarem disso, a exportação avisa antes de gravar;
selecione menos eventos na tabela e exporte em partes. Se a exportação falhar, um arquivo antigo com o mesmo nome
não é apagado.

## 9. Onde ficam os dados e como removê-los

Tudo fica na pasta do usuário, nunca na pasta de instalação:

| Sistema | Pasta |
|---|---|
| Windows | `C:\Users\<usuário>\.gerenciador-eventos\` |
| Linux | `~/.gerenciador-eventos/` |

Conteúdo: `eventos.db` (banco SQLite com usuários, eventos e mídias), `logs/` (log técnico) e `tmp/` (vídeos
extraídos para reprodução). Desinstalar **não** apaga essa pasta. Para remover os dados, feche a aplicação e apague
a pasta (Windows: `Remove-Item -Recurse "$env:USERPROFILE\.gerenciador-eventos"`; Linux:
`rm -r ~/.gerenciador-eventos`). Na próxima abertura, a demonstração é recriada.

No Linux a pasta fica só para o dono (permissão `700`), e no Windows a pasta do usuário já é privada: outras contas
do computador não leem o banco nem os vídeos temporários. Quem usa a **mesma** conta do sistema consegue abrir o
banco com outra ferramenta; os perfis protegem o que se faz pela aplicação (detalhes em `docs/seguranca/auditoria.md`).

## 10. Gerar o instalador e o pacote de entrega

```bash
mvn -Pinstalador package
```

Gera, em `target/instalador/`, o instalador do sistema em que roda (o `jpackage` não gera instalador de outro
sistema): `GerenciadorEventos-1.0.0.msi` no Windows (exige o WiX 3.14) ou `gerenciador-eventos_1.0.0_amd64.deb` no
Linux. As opções de cada sistema estão em `src/main/instalador/`.

O pacote de entrega (código-fonte limpo + instalador `.msi` + `LEIA-ME-PRIMEIRO.txt` + `.zip`) sai, no Windows, de:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/montar-entrega.ps1 -ComInstalador
```

O código vem de `git archive` (só o que está commitado: sem `target/`, banco ou segredos). O `.zip` leva só o `.msi`:
o `.deb` fica de fora para o pacote caber no limite de 40-50 MB da entrega (com o `.msi` de 41,9 MB e o código, o
`.zip` fica perto de 46 MB). Um `.deb` que já esteja em `entrega/instalador/` continua no disco, mas não entra no
`.zip`. O script mostra o tamanho final e avisa se ele sair da faixa. No Linux, `./scripts/montar-entrega.sh` monta o
mesmo pacote, desde que o `.msi` gerado no Windows tenha sido copiado para `entrega/instalador/` antes.

Sem um Windows à mão, o workflow [`.github/workflows/entrega.yml`](.github/workflows/entrega.yml) monta o mesmo pacote
numa máquina Windows do GitHub (WiX 3.14 da imagem), confere o `.zip` (um `.msi`, nenhum `.deb`, 40-50 MB) e o deixa
para baixar na aba **Actions** → execução → **Artifacts**.

## 11. Arquitetura e documentação

Camadas: `entity` → `repository` (único lugar com SQL, só `PreparedStatement`) → `service` (regras, validação e
autorização) → `controller` (orquestra) → `view` (Swing, só interface), montadas em `ContextoAplicacao`.

| Documento | Conteúdo |
|---|---|
| [`docs/arquitetura.md`](docs/arquitetura.md) | Camadas, diagramas (Mermaid) de classes, entidades e de uma operação completa |
| [`docs/decisoes-tecnicas.md`](docs/decisoes-tecnicas.md) | Decisões com contexto, alternativas e consequências |
| [`docs/licencas.md`](docs/licencas.md) | Bibliotecas e ícones de terceiros com licença |
| [`docs/GUIA-PROJETO.md`](docs/GUIA-PROJETO.md) | Especificação completa do projeto |
| [`docs/distribuicao/`](docs/distribuicao/) | Teste dos instaladores e modelo do `LEIA-ME-PRIMEIRO.txt` |

```
src/main/java/br/edu/faeterj/eventos/
├── App.java            ponto de entrada (splash, banco, login)
├── config/             configuração, conexão e transações, schema, dados de demonstração, log
├── entity/             Usuario, Evento, Midia (Imagem, Video), Compartilhamento, filtros
├── exception/          exceções de negócio (mensagens para o usuário)
├── repository/         interfaces + jdbc/ (SQL)
├── security/           hash de senha PBKDF2, sessão, controle de tentativas
├── service/            regras e autorização; exportacao/ (JSON e binário)
├── controller/         uma classe por área (login, usuários, eventos, mídias, compartilhamento, exportação)
└── view/               telas Swing; componentes/ (tema, botões, ícones, tarefas em segundo plano)
```

## 12. Uso de IA no desenvolvimento

O projeto foi desenvolvido com o Claude Code (Claude Opus 5.5 na sessão principal, subagentes Sonnet e Haiku) e
com outros modelos pelo gateway local OmniRoute (GPT-5.6 Terra na auditoria, Grok 4.7 nos cenários de
caixa-preta, Gemini 3 Flash na revisão dos textos, GLM-5 na revisão deste README).

| Documento | Conteúdo |
|---|---|
| [`docs/uso-ia/registro.md`](docs/uso-ia/registro.md) | Log cronológico: ferramenta, modelo efetivo, skill, tarefa, resultado e o que foi corrigido |
| [`docs/uso-ia/ferramentas.md`](docs/uso-ia/ferramentas.md) | Claude Code, OmniRoute, plugins, skills e MCPs: versão e para que serviu cada um |
| [`docs/uso-ia/prompts-exemplo.md`](docs/uso-ia/prompts-exemplo.md) | Prompts reais representativos |
| [`docs/uso-ia/omniroute/`](docs/uso-ia/omniroute/) | Histórico das chamadas ao OmniRoute (sem chaves) e as respostas usadas |
| [`CLAUDE.md`](CLAUDE.md), [`.claude/`](.claude/) | Harness: regras do projeto, permissões, hook de compilação e 8 skills do projeto |

O build e os testes **não dependem** de IA, OmniRoute, plugin ou MCP.

## 13. Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| `'java' não é reconhecido` ou `release version 21 not supported` | JDK 21 não está no `PATH` (ou há um JDK mais antigo antes dele). Instale o JDK 21 e confira `java -version` e `mvn -v` |
| `mvn` não encontrado | Use `mvnw.cmd` (Windows) ou `./mvnw` (Linux) no lugar de `mvn` |
| Esqueci a senha | Entre como `admin` → aba Usuários → selecione a conta → "Redefinir senha". Se foi a senha do próprio admin, a única saída é recomeçar do zero (linha abaixo) |
| Quero recomeçar do zero | `java -jar target/gerenciador-eventos.jar --reset-demo`: **apaga tudo** e recria a demonstração (pede confirmação) |
| "Muitas tentativas sem sucesso" | 5 senhas erradas seguidas bloqueiam o login por 5 minutos (proteção contra força bruta) |
| Vídeo não abre | O sistema não tem reprodutor de MP4 associado. A aplicação mostra onde salvou o arquivo; abra-o com qualquer reprodutor |
| E2E falha com "Timed out waiting for component" | Alguém mexeu no mouse/teclado durante o teste, ou não há tela. Rode de novo sem usar o computador, ou use `--sem-e2e`/`-SemE2E` no `verificar-tudo` |
| `mvn -Pinstalador package` falha no Windows com erro do WiX | WiX Toolset 3.14 ausente do `PATH` (`candle.exe` e `light.exe`) |
