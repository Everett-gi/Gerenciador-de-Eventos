# Resposta bruta do Grok 4.7 (via OmniRoute) — cenários de caixa-preta

- Modelo pedido: `gc/grok-4.7`; modelo efetivo devolvido pela API: `grok-4.7`
- O modelo recebeu somente os requisitos (seções 1, 6 a 11 do guia), sem acesso ao código.
- Prompt: `docs/uso-ia/omniroute/respostas/2026-11-30-caixa-preta-prompt.txt`
- Esta é a saída sem edição; a versão revisada e mapeada para testes está em `docs/testes/caixa-preta.md`.

| ID | Requisito | Técnica | Pré-condição | Entrada | Resultado esperado |
|---|---|---|---|---|---|
| CB-01 | 9.2 login | Partição válida | Aplicação na tela de login; conta admin ativa | Login admin e senha correta de demonstração | Sessão de Administrador aberta; menu exibe somente operações de administrador |
| CB-02 | 9.2 mensagem genérica | Partição inválida | Tela de login; admin ativo | Login admin e senha incorreta | Mensagem genérica "Login ou senha inválidos"; permanece no login, sem indicar que o login existe |
| CB-03 | 7.3 usuário inativo | Partição inválida | visu2 desativado pelo administrador; tela de login | Login visu2 e senha correta de demonstração | Login recusado com a mesma mensagem genérica "Login ou senha inválidos" |
| CB-04 | 9.2 login inexistente | Partição inválida | Tela de login | Login inexistente e qualquer senha | Mesma mensagem genérica "Login ou senha inválidos", sem revelar que o login não existe |
| CB-05 | 7.3 login único | Partição inválida | Admin autenticado; login admin já cadastrado | Novo usuário com login ADMIN, nome válido e senha de 8 caracteres | Cadastro recusado com mensagem clara de login duplicado, sem diferenciar maiúsculas |
| CB-06 | 7.3 campos vazios | Partição inválida | Admin na tela de cadastro de usuário | Nome vazio ou só espaços, login novo válido e senha de 8 caracteres | Cadastro recusado; nome obrigatório não aceito |
| CB-07 | 7.3 campos vazios | Partição inválida | Admin na tela de cadastro de usuário | Login vazio, nome válido e senha de 8 caracteres | Cadastro recusado; login obrigatório não aceito |
| CB-08 | 7.3 senha mínima | Valor limite | Admin na tela de cadastro de usuário | Senha com exatamente 7 caracteres e demais campos válidos e novos | Cadastro recusado por senha abaixo do mínimo de 8 caracteres |
| CB-09 | 7.3 senha mínima | Valor limite | Admin na tela de cadastro de usuário | Senha com exatamente 8 caracteres, nome e login novos válidos | Usuário criado com sucesso |
| CB-10 | 7.3 último administrador | Partição inválida | Somente admin está ativo como administrador | Admin tenta desativar ou excluir a própria conta | Operação bloqueada; admin permanece ativo e é o último administrador |
| CB-11 | 7.4 nome do evento | Partição inválida | autor1 autenticado no cadastro de evento | Nome somente com espaços, local válido e data 15/06/2026 | Evento recusado; nome vazio após trim |
| CB-12 | 7.4 local do evento | Partição inválida | autor1 autenticado no cadastro de evento | Nome válido, local somente com espaços e data 15/06/2026 | Evento recusado; local vazio após trim |
| CB-13 | 7.4 data válida | Partição inválida | autor1 autenticado no cadastro de evento | Data 31/02/2026, nome e local válidos | Data rejeitada; evento não gravado |
| CB-14 | 7.4 data válida | Partição válida | autor1 autenticado no cadastro de evento | Data 29/02/2024 (ano bissexto), nome e local válidos | Evento cadastrado com data 2024-02-29 e autor igual a autor1 da sessão |
| CB-15 | 7.4 data válida | Partição inválida | autor1 autenticado no cadastro de evento | Data 29/02/2026 (ano não bissexto), nome e local válidos | Data rejeitada; evento não gravado |
| CB-16 | 7.2 alterar evento de terceiro | Partição inválida | autor2 autenticado; evento principal pertence a autor1 | autor2 tenta editar ou excluir o evento de autor1 | Operação barrada no serviço; evento de autor1 permanece inalterado |
| CB-17 | 9.4 assinatura do arquivo | Partição inválida | autor1 na tela de mídias do próprio evento | Arquivo com extensão .jpg cujo conteúdo não tem assinatura JPEG nem PNG | Mídia recusada; nada gravado, pois o formato não é aceito só pela extensão |
| CB-18 | 9.4 formatos permitidos | Partição válida | autor1 na tela de mídias do próprio evento | JPEG ou PNG com assinatura válida e tamanho inferior a 10 MB | Imagem aceita, conteúdo persistido e miniatura disponível |
| CB-19 | 9.4 limite de imagem | Valor limite | autor1 adicionando imagem ao próprio evento | Imagem JPEG ou PNG válida de exatamente 10 MB | Imagem aceita |
| CB-20 | 9.4 limite de imagem | Valor limite | autor1 adicionando imagem ao próprio evento | Imagem válida de 10 MB mais 1 byte | Imagem recusada por exceder 10 MB |
| CB-21 | 9.4 limite de vídeo | Valor limite | autor1 adicionando vídeo ao próprio evento | MP4 com assinatura válida de exatamente 100 MB | Vídeo aceito |
| CB-22 | 9.4 limite de vídeo | Valor limite | autor1 adicionando vídeo ao próprio evento | MP4 válido de 100 MB mais 1 byte | Vídeo recusado por exceder 100 MB |
| CB-23 | 9.4 arquivo vazio | Partição inválida | autor1 na tela de mídias do próprio evento | Arquivo de 0 byte com extensão .png ou .mp4 | Arquivo recusado por ausência de assinatura válida |
| CB-24 | 7.5 compartilhamento duplicado | Partição inválida | autor1 autenticado; evento principal já compartilhado com visu1 | Conceder novamente o mesmo evento a visu1 | Compartilhamento duplicado impedido; permanece um único acesso para visu1 |
| CB-25 | 7.5 somente visualizador | Partição inválida | autor1 na tela de compartilhamento de evento próprio | Destinatário autor2, de perfil Autor | Compartilhamento recusado; autor não pode receber acesso |
| CB-26 | 7.5 somente visualizador | Partição inválida | autor1 na tela de compartilhamento de evento próprio | Destinatário admin, de perfil Administrador | Compartilhamento recusado; administrador não pode receber acesso |
| CB-27 | 7.5 visualizador ativo | Partição inválida | visu2 está inativo; autor1 em evento próprio | Compartilhar o evento com visu2 | Compartilhamento recusado por visualizador inativo |
| CB-28 | 7.5 revogação | Partição válida | Evento principal de autor1 compartilhado com visu1 | autor1 revoga visu1 e confirma o diálogo | Registro removido; visu1 deixa de aparecer na lista de acesso |
| CB-29 | 7.5 acesso após revogar | Partição inválida | Compartilhamento de visu1 revogado; visu1 autenticado em nova consulta | visu1 consulta eventos compartilhados e tenta abrir o evento principal | Evento não é listado e o acesso ao conteúdo é negado |
| CB-30 | 7.2 administrador e eventos | Partição inválida | admin autenticado | admin tenta abrir detalhes, mídias ou exportar o evento de autor1 | Acesso negado; administrador não consulta conteúdo de eventos |
| CB-31 | 7.2 visualizador sem compartilhamento | Partição inválida | visu2 ativo e autenticado; evento principal compartilhado apenas com visu1 | visu2 consulta a lista e tenta abrir o evento principal | Evento ausente da lista; acesso negado |
| CB-32 | 7.1 eventos recebidos | Partição válida | visu1 autenticado; compartilhamento do evento principal vigente | visu1 abre a lista de eventos compartilhados | Evento principal de autor1 visível, com dados e mídias permitidas |
| CB-33 | 7.1 criar evento | Partição válida | autor1 autenticado no cadastro de evento | Nome, local e data válidos, sem informar autor em campo editável | Evento criado com autor igual a autor1 da sessão |
| CB-34 | 7.1 criar evento | Partição inválida | visu1 autenticado | visu1 tenta criar um evento pela interface ou por chamada direta | Operação barrada; nenhum evento é criado |
| CB-35 | 9.3 filtros SQL | Partição inválida | autor1 em Meus eventos, com um ou mais eventos próprios | Filtro de nome com ' OR '1'='1 | Texto tratado como literal; não retorna eventos indevidos, sem erro de SQL nem stack trace |
| CB-36 | 9.3 escape de LIKE | Partição inválida | autor1 em Meus eventos; nenhum nome é composto apenas pelo curinga | Filtro de nome ou local com % | % é escapado e não retorna todos os eventos |
| CB-37 | 9.6 arquivo corrompido | Partição inválida | autor1 na importação | Arquivo de exportação truncado, com fim inesperado no meio de um evento | Mensagem clara de arquivo corrompido; importação inteira desfeita, sem evento parcial |
| CB-38 | 11.3 assinatura do arquivo | Partição inválida | autor1 na importação | Arquivo cuja assinatura inicial não é GEVT | Arquivo rejeitado; nenhum evento importado |
| CB-39 | 11.4 login inexistente | Partição inválida | autor2 autenticado; arquivo válido com evento, mídia e compartilhamento para o login fantasma | Importar o arquivo | Evento importado com novo identificador e autor autor2; login fantasma ignorado e listado no relatório |
| CB-40 | 11.1 exportação do autor | Partição válida | autor1 autenticado; evento principal com mídias e compartilhado com visu1 | Exportar os próprios eventos no formato binário | Arquivo gerado com assinatura GEVT, mídias e o login visu1; conteúdo de terceiros não é exportado |
