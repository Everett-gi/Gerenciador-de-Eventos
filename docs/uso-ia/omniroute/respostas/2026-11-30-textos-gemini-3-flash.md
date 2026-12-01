# Revisão dos textos das telas: Gemini 3 Flash (OmniRoute)

Modelo pedido `antigravity/gemini-3-flash`, modelo efetivo `gemini-3-flash` (ver `../chamadas.jsonl`).
Prompt: `2026-11-30-textos-prompt.txt` (331 textos visíveis extraídos do código, sem o resto do código-fonte).

## Resposta do modelo (sem edição)

| arquivo:linha | texto atual | sugestão | motivo (curto) |
| :--- | :--- | :--- | :--- |
| view/DialogoCompartilhamento.java:68 | <html>Só visualizadores ativos podem receber o evento. | <html>Apenas visualizadores ativos podem receber o evento. | Correção estilística/formal ("Apenas" soa melhor que "Só"). |
| view/DialogoMinhaConta.java:137 | A confirmação não confere com a nova senha. | A confirmação não confere com a nova senha. (Manter ou ajustar para manter consistência com DialogoUsuario) -> A confirmação não confere com a senha. | Inconsistência de texto entre telas para a mesma validação. |
| view/PainelEventosCompartilhados.java:250 | Nenhum evento foi compartilhado com você ainda. | Nenhum evento foi compartilhado com você ainda. | — |
| service/UsuarioService.java:240 | Login deve ter de 3 a 30 caracteres: letras, números, ponto, hífen ou sublinhado. | O login deve ter de 3 a 30 caracteres: letras, números, ponto, hífen ou sublinhado. | Falta de artigo inicial (consistência com outras mensagens de validação). |

Observações gerais de consistência:
1. **Pontuação final em mensagens:** A maioria das mensagens de erro e sucesso não usa ponto final, mas algumas frases completas isoladas o utilizam. Recomenda-se padronizar a ausência de ponto final em tooltips, rótulos e mensagens curtas de diálogo.
2. **Uso de maiúsculas/minúsculas:** Início de frases em validações deve ser sempre com letra maiúscula (ex: "Login deve ter..." vs "O login deve ter...").
3. **Terminologia de entidades:** Manter sempre o termo "evento", "mídia" e "visualizador" de forma uniforme em todas as telas (Administrador, Autor, Visualizador).
4. **Tratamento impessoal vs. "Você":** Evitar misturar o tratamento direto ("sua senha", "com você") com o impessoal ("do usuário", "a pessoa") na mesma seção de mensagens.

## O que foi aplicado (decisão do agente principal, Claude Opus 5.5)

| Item | Decisão | Motivo |
|---|---|---|
| `DialogoCompartilhamento`: "Só visualizadores ativos…" → "Apenas visualizadores ativos…" | Aplicado | Mais formal, sem mudar o sentido |
| `UsuarioService`: "Login deve ter…" → "O login deve ter…" | Aplicado (teste `UsuarioServiceTest.loginComFormatoInvalido` alterado antes, RED→GREEN) | Igual às outras mensagens de validação, que começam com artigo |
| `DialogoMinhaConta`: unificar com "A confirmação não confere com a senha." | Não aplicado | Em Minha conta há senha atual e nova senha; "nova senha" evita ambiguidade |
| `PainelEventosCompartilhados`: sem mudança | — | O próprio modelo listou o texto sem sugerir alteração |
| Observação 1 (tirar o ponto final das mensagens) | Não aplicado | As mensagens de diálogo são frases completas e todas terminam com ponto; o padrão já é consistente |
| Observações 2 a 4 | Já atendidas | Conferido na lista inteira pelo agente principal: maiúscula no início, termos evento/mídia/visualizador uniformes; "você" só nas mensagens dirigidas ao próprio usuário |

Além dos textos, três ajustes de uso anotados no teste do instalador entraram no mesmo commit, cada um com teste
que falhou antes: o primeiro vídeo já vem selecionado nos detalhes do evento, o foco inicial dos detalhes fica no
botão Fechar (`DetalhesEventoE2E`) e o "Buscar" da gestão de usuários passou a ser botão primário, como nas telas de
eventos (`ComponentesTest.botaoPrimarioEhReconhecido` e `GestaoUsuariosE2E`).
