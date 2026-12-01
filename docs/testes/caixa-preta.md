# Testes de caixa-preta

Cenários derivados **somente dos requisitos** (PDF/guia), sem olhar o código, com partição de equivalência e análise de valor limite (guia 13.5).

## Como foram obtidos

1. Os requisitos (seções 1 e 6 a 11 do guia) foram enviados ao modelo **Grok 4.7** pelo OmniRoute, sem nenhum código-fonte; o prompt e a resposta bruta estão em `docs/uso-ia/omniroute/respostas/` (`2026-11-30-caixa-preta-prompt.txt` e `2026-11-30-caixa-preta-grok-4.7.md`).
2. A lista foi revisada: as 40 linhas foram mantidas; CB-41 e CB-42 foram acrescentadas na revisão (login com espaços/maiúsculas e bloqueio por tentativas, que o modelo não cobriu).
3. Cada linha virou um método de `src/test/java/br/edu/faeterj/eventos/caixapreta/CaixaPretaIT.java` com o mesmo identificador (`cb01` … `cb42`), executado pela pilha real (controller → service → repository → SQLite) com os dados de demonstração.

## Como executar

```
mvn verify -Dit.test=CaixaPretaIT
```
Resultado da execução de 30/11/2026: **42 testes, 0 falhas** (`target/failsafe-reports/TEST-br.edu.faeterj.eventos.caixapreta.CaixaPretaIT.xml`).

## Cenários

| ID | Requisito | Técnica | Pré-condição | Entrada | Resultado esperado | Teste automatizado |
|---|---|---|---|---|---|---|
| CB-01 | 9.2 login | Partição válida | Aplicação na tela de login; conta admin ativa | Login admin e senha correta de demonstração | Sessão de Administrador aberta; menu exibe somente operações de administrador | `CaixaPretaIT#cb01` |
| CB-02 | 9.2 mensagem genérica | Partição inválida | Tela de login; admin ativo | Login admin e senha incorreta | Mensagem genérica "Login ou senha inválidos"; permanece no login, sem indicar que o login existe | `CaixaPretaIT#cb02` |
| CB-03 | 7.3 usuário inativo | Partição inválida | visu2 desativado pelo administrador; tela de login | Login visu2 e senha correta de demonstração | Login recusado com a mesma mensagem genérica "Login ou senha inválidos" | `CaixaPretaIT#cb03` |
| CB-04 | 9.2 login inexistente | Partição inválida | Tela de login | Login inexistente e qualquer senha | Mesma mensagem genérica "Login ou senha inválidos", sem revelar que o login não existe | `CaixaPretaIT#cb04` |
| CB-05 | 7.3 login único | Partição inválida | Admin autenticado; login admin já cadastrado | Novo usuário com login ADMIN, nome válido e senha de 8 caracteres | Cadastro recusado com mensagem clara de login duplicado, sem diferenciar maiúsculas | `CaixaPretaIT#cb05` |
| CB-06 | 7.3 campos vazios | Partição inválida | Admin na tela de cadastro de usuário | Nome vazio ou só espaços, login novo válido e senha de 8 caracteres | Cadastro recusado; nome obrigatório não aceito | `CaixaPretaIT#cb06` |
| CB-07 | 7.3 campos vazios | Partição inválida | Admin na tela de cadastro de usuário | Login vazio, nome válido e senha de 8 caracteres | Cadastro recusado; login obrigatório não aceito | `CaixaPretaIT#cb07` |
| CB-08 | 7.3 senha mínima | Valor limite | Admin na tela de cadastro de usuário | Senha com exatamente 7 caracteres e demais campos válidos e novos | Cadastro recusado por senha abaixo do mínimo de 8 caracteres | `CaixaPretaIT#cb08` |
| CB-09 | 7.3 senha mínima | Valor limite | Admin na tela de cadastro de usuário | Senha com exatamente 8 caracteres, nome e login novos válidos | Usuário criado com sucesso | `CaixaPretaIT#cb09` |
| CB-10 | 7.3 último administrador | Partição inválida | Somente admin está ativo como administrador | Admin tenta desativar ou excluir a própria conta | Operação bloqueada; admin permanece ativo e é o último administrador | `CaixaPretaIT#cb10` |
| CB-11 | 7.4 nome do evento | Partição inválida | autor1 autenticado no cadastro de evento | Nome somente com espaços, local válido e data 15/06/2026 | Evento recusado; nome vazio após trim | `CaixaPretaIT#cb11` |
| CB-12 | 7.4 local do evento | Partição inválida | autor1 autenticado no cadastro de evento | Nome válido, local somente com espaços e data 15/06/2026 | Evento recusado; local vazio após trim | `CaixaPretaIT#cb12` |
| CB-13 | 7.4 data válida | Partição inválida | autor1 autenticado no cadastro de evento | Data 31/02/2026, nome e local válidos | Data rejeitada; evento não gravado | `CaixaPretaIT#cb13` |
| CB-14 | 7.4 data válida | Partição válida | autor1 autenticado no cadastro de evento | Data 29/02/2024 (ano bissexto), nome e local válidos | Evento cadastrado com data 2024-02-29 e autor igual a autor1 da sessão | `CaixaPretaIT#cb14` |
| CB-15 | 7.4 data válida | Partição inválida | autor1 autenticado no cadastro de evento | Data 29/02/2026 (ano não bissexto), nome e local válidos | Data rejeitada; evento não gravado | `CaixaPretaIT#cb15` |
| CB-16 | 7.2 alterar evento de terceiro | Partição inválida | autor2 autenticado; evento principal pertence a autor1 | autor2 tenta editar ou excluir o evento de autor1 | Operação barrada no serviço; evento de autor1 permanece inalterado | `CaixaPretaIT#cb16` |
| CB-17 | 9.4 assinatura do arquivo | Partição inválida | autor1 na tela de mídias do próprio evento | Arquivo com extensão .jpg cujo conteúdo não tem assinatura JPEG nem PNG | Mídia recusada; nada gravado, pois o formato não é aceito só pela extensão | `CaixaPretaIT#cb17` |
| CB-18 | 9.4 formatos permitidos | Partição válida | autor1 na tela de mídias do próprio evento | JPEG ou PNG com assinatura válida e tamanho inferior a 10 MB | Imagem aceita, conteúdo persistido e miniatura disponível | `CaixaPretaIT#cb18` |
| CB-19 | 9.4 limite de imagem | Valor limite | autor1 adicionando imagem ao próprio evento | Imagem JPEG ou PNG válida de exatamente 10 MB | Imagem aceita | `CaixaPretaIT#cb19` |
| CB-20 | 9.4 limite de imagem | Valor limite | autor1 adicionando imagem ao próprio evento | Imagem válida de 10 MB mais 1 byte | Imagem recusada por exceder 10 MB | `CaixaPretaIT#cb20` |
| CB-21 | 9.4 limite de vídeo | Valor limite | autor1 adicionando vídeo ao próprio evento | MP4 com assinatura válida de exatamente 100 MB | Vídeo aceito | `CaixaPretaIT#cb21` |
| CB-22 | 9.4 limite de vídeo | Valor limite | autor1 adicionando vídeo ao próprio evento | MP4 válido de 100 MB mais 1 byte | Vídeo recusado por exceder 100 MB | `CaixaPretaIT#cb22` |
| CB-23 | 9.4 arquivo vazio | Partição inválida | autor1 na tela de mídias do próprio evento | Arquivo de 0 byte com extensão .png ou .mp4 | Arquivo recusado por ausência de assinatura válida | `CaixaPretaIT#cb23` |
| CB-24 | 7.5 compartilhamento duplicado | Partição inválida | autor1 autenticado; evento principal já compartilhado com visu1 | Conceder novamente o mesmo evento a visu1 | Compartilhamento duplicado impedido; permanece um único acesso para visu1 | `CaixaPretaIT#cb24` |
| CB-25 | 7.5 somente visualizador | Partição inválida | autor1 na tela de compartilhamento de evento próprio | Destinatário autor2, de perfil Autor | Compartilhamento recusado; autor não pode receber acesso | `CaixaPretaIT#cb25` |
| CB-26 | 7.5 somente visualizador | Partição inválida | autor1 na tela de compartilhamento de evento próprio | Destinatário admin, de perfil Administrador | Compartilhamento recusado; administrador não pode receber acesso | `CaixaPretaIT#cb26` |
| CB-27 | 7.5 visualizador ativo | Partição inválida | visu2 está inativo; autor1 em evento próprio | Compartilhar o evento com visu2 | Compartilhamento recusado por visualizador inativo | `CaixaPretaIT#cb27` |
| CB-28 | 7.5 revogação | Partição válida | Evento principal de autor1 compartilhado com visu1 | autor1 revoga visu1 e confirma o diálogo | Registro removido; visu1 deixa de aparecer na lista de acesso | `CaixaPretaIT#cb28` |
| CB-29 | 7.5 acesso após revogar | Partição inválida | Compartilhamento de visu1 revogado; visu1 autenticado em nova consulta | visu1 consulta eventos compartilhados e tenta abrir o evento principal | Evento não é listado e o acesso ao conteúdo é negado | `CaixaPretaIT#cb29` |
| CB-30 | 7.2 administrador e eventos | Partição inválida | admin autenticado | admin tenta abrir detalhes, mídias ou exportar o evento de autor1 | Acesso negado; administrador não consulta conteúdo de eventos | `CaixaPretaIT#cb30` |
| CB-31 | 7.2 visualizador sem compartilhamento | Partição inválida | visu2 ativo e autenticado; evento principal compartilhado apenas com visu1 | visu2 consulta a lista e tenta abrir o evento principal | Evento ausente da lista; acesso negado | `CaixaPretaIT#cb31` |
| CB-32 | 7.1 eventos recebidos | Partição válida | visu1 autenticado; compartilhamento do evento principal vigente | visu1 abre a lista de eventos compartilhados | Evento principal de autor1 visível, com dados e mídias permitidas | `CaixaPretaIT#cb32` |
| CB-33 | 7.1 criar evento | Partição válida | autor1 autenticado no cadastro de evento | Nome, local e data válidos, sem informar autor em campo editável | Evento criado com autor igual a autor1 da sessão | `CaixaPretaIT#cb33` |
| CB-34 | 7.1 criar evento | Partição inválida | visu1 autenticado | visu1 tenta criar um evento pela interface ou por chamada direta | Operação barrada; nenhum evento é criado | `CaixaPretaIT#cb34` |
| CB-35 | 9.3 filtros SQL | Partição inválida | autor1 em Meus eventos, com um ou mais eventos próprios | Filtro de nome com ' OR '1'='1 | Texto tratado como literal; não retorna eventos indevidos, sem erro de SQL nem stack trace | `CaixaPretaIT#cb35` |
| CB-36 | 9.3 escape de LIKE | Partição inválida | autor1 em Meus eventos; nenhum nome é composto apenas pelo curinga | Filtro de nome ou local com % | % é escapado e não retorna todos os eventos | `CaixaPretaIT#cb36` |
| CB-37 | 9.6 arquivo corrompido | Partição inválida | autor1 na importação | Arquivo de exportação truncado, com fim inesperado no meio de um evento | Mensagem clara de arquivo corrompido; importação inteira desfeita, sem evento parcial | `CaixaPretaIT#cb37` |
| CB-38 | 11.3 assinatura do arquivo | Partição inválida | autor1 na importação | Arquivo cuja assinatura inicial não é GEVT | Arquivo rejeitado; nenhum evento importado | `CaixaPretaIT#cb38` |
| CB-39 | 11.4 login inexistente | Partição inválida | autor2 autenticado; arquivo válido com evento, mídia e compartilhamento para o login fantasma | Importar o arquivo | Evento importado com novo identificador e autor autor2; login fantasma ignorado e listado no relatório | `CaixaPretaIT#cb39` |
| CB-40 | 11.1 exportação do autor | Partição válida | autor1 autenticado; evento principal com mídias e compartilhado com visu1 | Exportar os próprios eventos no formato binário | Arquivo gerado com assinatura GEVT, mídias e o login visu1; conteúdo de terceiros não é exportado | `CaixaPretaIT#cb40` |
| CB-41 | 9.2 login (acrescentado na revisão) | Partição válida | Tela de login | Login "  AUTOR1 " (espaços e maiúsculas) e senha correta | Entra como autor1 (login normalizado, sem diferenciar maiúsculas) | `CaixaPretaIT#cb41` |
| CB-42 | 9.2 bloqueio (acrescentado na revisão) | Valor limite | Tela de login | 5 senhas erradas seguidas para visu1 e depois a senha correta | 6ª tentativa recusada com "Muitas tentativas sem sucesso..." | `CaixaPretaIT#cb42` |

## Observações da revisão

- CB-10: o sistema recusa pela regra "não desativar/excluir a própria conta" (mensagem específica), que vem antes da regra do último administrador; o resultado esperado (operação bloqueada, admin continua ativo) se mantém. A regra do último administrador em si é coberta por `UsuarioServiceTest#naoRemoveOUltimoAdministradorAtivo`.
- CB-19 e CB-21 usam arquivos de exatamente 10 MB e 100 MB (PNG real completado com bytes, MP4 com cabeçalho `ftyp`); CB-20 e CB-22, um byte a mais.
- CB-37 e CB-38 conferem também que nenhum evento foi gravado (a importação é uma transação única).
