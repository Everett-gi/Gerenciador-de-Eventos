# Teste dos instaladores (critério 8.3)

Roteiro do guia, seção 12.3: instalar, abrir pelo atalho (splash e ícone), entrar com as
três contas, abrir evento com imagem e reproduzir vídeo, fechar e reabrir (persistência),
desinstalar. Os instaladores saem de `mvn -Pinstalador package` (jpackage do JDK 21, com o
runtime Java embutido) e ficam em `target/instalador/`.

| Pacote | Gerado em | Tamanho | SHA-256 |
|---|---|---|---|
| `GerenciadorEventos-1.0.0.msi` | Windows 11, WiX Toolset 3.14 | 41,9 MB | ver `entrega/instalador` (muda a cada build) |
| `gerenciador-eventos_1.0.0_amd64.deb` | Ubuntu 24.04 (WSL 2), OpenJDK 21.0.13 | 35,5 MB | idem |

As prints têm um retângulo cinza-escuro por cima: é a janela do assistente (Claude), que a
ferramenta de captura mascara. O aplicativo aparece em volta dela.

## 1. Windows: `.msi`

**Ambiente:** Windows 11 Home 10.0.26300, 30/11/2026. Teste feito como usuário comum, com o
`PATH` reduzido a `C:\Windows` (sem JDK, sem `JAVA_HOME`), para provar que o runtime embutido
é o que roda.

| Passo | Resultado |
|---|---|
| Instalar (`msiexec /i GerenciadorEventos-1.0.0.msi /qn`) | Código de saída 0. Instalação **por usuário** (sem pedir administrador) em `%LOCALAPPDATA%\GerenciadorEventos`, com `runtime\` embutido |
| Atalhos | "Gerenciador de Eventos" no menu Iniciar e na área de trabalho |
| Primeira execução | Abriu a tela de login; criou `%USERPROFILE%\.gerenciador-eventos` com `eventos.db`, `logs\` e `tmp\` e carregou os dados de demonstração |
| Login `visu1` | Lista "Eventos compartilhados comigo" com 3 eventos ([print 03](prints/03-visu1-eventos-recebidos.jpg)) |
| Evento com imagem e vídeo | Detalhes abertos; vídeo extraído para `tmp\midia-<UUID>.mp4` (117.932 bytes) e reproduzido no Reprodutor Multimídia do Windows ([print 04](prints/04-video-no-player-do-sistema.jpg)) |
| Fechar e reabrir | Não recarregou a demonstração (o log não repete "Banco vazio"): dados persistidos. O log da 2ª instância foi para `eventos-0.log.1` porque a 1ª ainda segurava o arquivo de trava |
| Desinstalar (`msiexec /x ... /qn`) | Código 0; pasta de instalação e atalhos removidos; `~\.gerenciador-eventos` preservada (como documentado no README) |

**Observação:** o lançador do jpackage no Windows abre 2 processos por instância
(`GerenciadorEventos.exe` lança o runtime). É o comportamento normal do jpackage.

## 2. Linux: `.deb` (Ubuntu 24.04.5 LTS no WSL 2, interface pelo WSLg)

**Ambiente:** Windows 11 + WSL 2.7.14.0 (kernel 6.18.33.2, WSLg 1.0.73.2), Ubuntu 24.04.5 LTS,
fuso America/Sao_Paulo, 30/11/2026. O pacote foi instalado pelo usuário com
`sudo apt install -y ./gerenciador-eventos_1.0.0_amd64.deb`.

| Passo | Resultado |
|---|---|
| `dpkg-deb --info` | Pacote `gerenciador-eventos` 1.0.0, amd64, dependências só de bibliotecas do sistema (X11, freetype, alsa, xdg-utils); nada de Java |
| Instalar | Arquivos em `/opt/gerenciador-eventos` (bin, lib, runtime). **Falha no pós-instalação** (ver seção 3): o pacote ficou no estado `iF` (meio configurado) |
| Executar com `PATH=/usr/bin:/bin` e ambiente limpo (`env -i`) | Abriu pelo WSLg. `/proc/<pid>/maps` mostra `/opt/gerenciador-eventos/lib/runtime/lib/server/libjvm.so`: roda o Java embutido, não o do sistema |
| Primeira execução | Criou `~/.gerenciador-eventos` (`eventos.db` de 1 MB, `logs/`, `tmp/`); log: "Banco vazio: carregando os dados de demonstração" |
| Login `visu1` | Log "Login realizado: 'visu1'"; 3 eventos compartilhados ([print 05](prints/05-deb-wslg-visu1-eventos.jpg)) |
| Imagem | Detalhes do evento "Formatura", imagem `formatura-2.png` ampliada (1280 × 800 px, 140,5 KB) ([print 06](prints/06-deb-wslg-imagem-ampliada.jpg)) |
| Vídeo | Vídeo extraído para `~/.gerenciador-eventos/tmp/midia-<UUID>.mp4` (117.932 bytes, igual ao do Windows). O Ubuntu do WSL não tem reprodutor de vídeo instalado, então `Desktop.open` falhou e o programa mostrou o aviso previsto ("Não foi possível abrir o reprodutor de vídeo do sistema. O arquivo foi salvo em: ...") e registrou a causa no log, sem travar. O arquivo temporário foi apagado ao fechar |
| Login `autor1` | Log "Login realizado: 'autor1'"; tela "Meus eventos" com Novo, Editar, Excluir, Mídias, Compartilhar, Detalhes, Exportar, Importar ([print 07](prints/07-deb-wslg-autor1.jpg)) |
| Login `admin` | Log "Login realizado: 'admin'"; gestão de usuários com 5 contas ([print 08](prints/08-deb-wslg-admin-hora-utc.jpg)) |
| Fechar e reabrir | 2ª execução sem "Banco vazio" no log: dados persistidos |

## 3. Problemas encontrados no teste e correções

### 3.1 `.deb` ficava meio instalado em sistemas sem menu de aplicativos

O `postinst` gerado pelo jpackage roda `xdg-desktop-menu install` com `set -e`. No WSL (e em
servidores) não existe `/etc/xdg/menus`, o comando termina com
"No writable system menu directory found" e o `dpkg` marca o pacote como meio configurado
(`iF`). O `prerm` tem o mesmo problema, então `apt remove` também pararia com erro.

**Correção:** `--resource-dir src/main/instalador/linux` com `postinst` e `prerm` próprios. Se
o `xdg-desktop-menu` falhar, o atalho é copiado direto para `/usr/share/applications` (onde o
WSLg também o encontra e o mostra no menu Iniciar do Windows); a remoção nunca falha por causa
do menu. O `.desktop` passou a usar o nome "Gerenciador de Eventos" (antes saía
"GerenciadorEventos") e `StartupWMClass=br-edu-faeterj-eventos-App`, para o ícone agrupar
certo na barra de tarefas. Conferido com `dpkg-deb -e` no pacote novo.

### 3.2 "Criado em" mostrava a hora UTC (3 horas adiantada)

A tela do administrador mostrou "01/12/2026 01:13" para contas criadas às 22h13 de 30/11 (print
08). O SQLite grava `datetime('now')` em UTC e o programa exibia o valor sem converter. O mesmo
acontecia no Windows. **Correção:** `UtilSql.lerDataHora` converte de UTC para o fuso do
computador; testes `UtilSqlTest.dataHoraGravadaEmUtcEhConvertidaParaOFusoLocal` e
`JdbcUsuarioRepositoryIT.criadoEmVemNoHorarioLocal` (o segundo falhava com diferença de 179
minutos antes da correção).

Os dois instaladores foram gerados de novo depois dessas correções, com a mesma configuração.

## 4. Reinstalação do `.deb` corrigido e desinstalação

Feita em 01/12/2026 pelo autor (exige `sudo`), com o `.deb` gerado do código final; resultado conferido pelo
agente em `/var/log/dpkg.log` e `/var/log/apt/term.log`.

```bash
sudo apt install -y "/mnt/c/dev/Gerenciador de eventos/entrega/instalador/gerenciador-eventos_1.0.0_amd64.deb"
sudo apt remove -y gerenciador-eventos
```

| Passo | Resultado |
|---|---|
| Instalar por cima do pacote meio configurado (seção 3.1) | O `prerm` antigo falhou de novo (`xdg-desktop-menu`, código 3); o `dpkg` usou o do pacote novo ("trying script from the new package instead ... it looks like that went OK") e seguiu. O `postinst` novo mostrou "Aviso: menu de aplicativos não encontrado; atalho copiado para /usr/share/applications." e o pacote terminou no estado `installed` (`ii`) |
| Desinstalar (`apt remove`) | Sem erro: "Removing gerenciador-eventos (1.0.0) ...". `/opt/gerenciador-eventos` e o atalho em `/usr/share/applications` foram removidos. O `dpkg` deixa o registro `rc` (removido, configuração residual), normal no `remove`; `sudo apt purge gerenciador-eventos` apaga esse registro |
| Dados do usuário | `~/.gerenciador-eventos` preservada (`eventos.db`, `logs/`, `tmp/`), como documentado no README |

Com isso o `.deb` instala, atualiza um pacote quebrado da versão anterior e desinstala sem erro também em sistemas
sem menu de aplicativos, como o Ubuntu do WSL.
