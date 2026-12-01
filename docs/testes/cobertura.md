# Cobertura de testes (JaCoCo) e interpretação

- **Execução:** `scripts/verificar-tudo.ps1` em 01/12/2026, depois da verificação forte e da segunda auditoria (etapa
  `mvn verify -Pe2e`: unitários + integração + E2E pela interface, no mesmo `jacoco.exec`). Medições anteriores:
  83,1% (30/11), 83,5% e 83,4% (01/12, antes e depois da revisão de código).
- **Resultado dos testes:** 373 testes (234 unitários, um deles só roda no Linux; 136 de integração; 3 E2E), 0 falhas, 0 erros
  (`docs/relatorios/testes/resultado-testes.md`).
- **Relatório completo:** `docs/relatorios/cobertura/index.html` (cópia de `target/site/jacoco/`), com linhas
  e ramificações por pacote, classe e método; `jacoco.xml` e `jacoco.csv` para leitura por ferramenta.
- **Skill:** `.claude/skills/cobertura/SKILL.md`.

O PDF pontua a **interpretação** da cobertura, não um percentual mínimo. Por isso, além dos números, este
documento explica o que está e o que não está coberto, e por quê.

## Números por pacote

| Pacote (camada) | Linhas | Ramificações | Métodos |
|---|---|---|---|
| `service` (regras de negócio e autorização) | 524/548 (95,6%) | 239/282 (84,8%) | 109/113 (96,5%) |
| `security` (hash de senha, sessão, tentativas) | 72/78 (92,3%) | 33/40 (82,5%) | 16/17 (94,1%) |
| `service.exportacao` (JSON e binário) | 279/308 (90,6%) | 119/128 (93,0%) | 46/54 (85,2%) |
| `entity` | 187/211 (88,6%) | 30/32 (93,8%) | 98/111 (88,3%) |
| `repository.jdbc` (único lugar com SQL) | 301/343 (87,8%) | 77/84 (91,7%) | 53/53 (100%) |
| `view.componentes` | 293/338 (86,7%) | 69/118 (58,5%) | 67/74 (90,5%) |
| `controller` | 96/113 (85,0%) | 8/10 (80,0%) | 38/42 (90,5%) |
| `config` (conexão, transações, schema, demonstração) | 235/282 (83,3%) | 46/60 (76,7%) | 58/64 (90,6%) |
| `view` (telas Swing) | 1417/1807 (78,4%) | 185/388 (47,7%) | 186/274 (67,9%) |
| `exception` | 12/12 (100%) | — | 6/6 (100%) |
| raiz (`App`, ponto de entrada) | 2/46 (4,3%) | 4/12 (33,3%) | 2/11 (18,2%) |
| **Total** | **3418/4086 (83,7%)** | **810/1154 (70,2%)** | **679/819 (82,9%)** |

## Interpretação

**1. As regras do sistema estão bem cobertas.** Os pacotes que concentram o que o PDF avalia (permissões,
validações, senhas, SQL, importação) estão entre 88% e 96% de linhas. A matriz de permissões do PDF 2.4 é
testada inteira (`AutorizacaoServiceTest`, 51 casos) e cada regra de serviço tem teste unitário com o caso
válido e os inválidos, inclusive os valores-limite (senha de 7 e 8 caracteres, mídia de 10 MB e 10 MB + 1 byte,
29/02 em ano bissexto e não bissexto).

**2. As ramificações não cobertas nos serviços são, em sua maioria, caminhos de erro técnico.** Exemplos:
`catch` de `IOException` ao ler um arquivo que some entre a escolha e a leitura, `NoSuchAlgorithmException`
do SHA-256 (impossível numa JVM padrão) e o caminho de falha de `Files.write` no temporário de vídeo. Simular
essas falhas exigiria falsificar o sistema de arquivos; o comportamento esperado (mensagem amigável e log) é o
mesmo padrão já testado em outros pontos.

**3. A camada `view` é coberta pelos testes E2E, e por isso a cobertura de ramos é menor (47,7%).** As telas só
são exercitadas pelos três testes de ponta a ponta (`FluxoCompartilhamentoE2E`, `GestaoUsuariosE2E` e
`DetalhesEventoE2E`), que
seguem os caminhos principais do roteiro do professor. Ramos não cobertos são, na maior parte, estados de
habilitação de botões com combinações de seleção, mensagens de erro e diálogos que só aparecem em falhas
(ex.: sem reprodutor de vídeo instalado, arquivo de exportação já existente). Medido: sem o perfil `e2e`
(`mvn clean verify`), a camada `view` tem 14 de 1807 linhas cobertas (0,8%, só o modelo de tabela usado no
`TextoDeUsuarioTest`; relatório em `docs/relatorios/cobertura/sem-e2e/`); praticamente toda a cobertura das telas vem dos
testes E2E, o que mostra que a interface é realmente exercitada por eles e não "de graça" por outros testes.
(Os componentes de `view.componentes` também têm testes sem tela em `ComponentesTest`.)

**4. O que tem 0% e por quê.**

| Classe | Por que não é coberta | Como é verificada |
|---|---|---|
| `App` (ponto de entrada, quase 0%) | Abre o splash e a janela de login em um processo novo; os testes montam o `ContextoAplicacao` direto (só a regra de confirmação do `--reset-demo` tem teste, `AppTest`) | Execução manual do JAR e do instalador (roteiro do professor e `docs/distribuicao/teste-instalador.md`) |
| `JanelaSplash` | Aparece só na abertura pelo `App` | Captura de tela gerada por `scripts/CapturarTelas.java` (`docs/imagens/telas/01-splash.png`) |
| `DialogoImagemAmpliada` | Os E2E não abrem a imagem ampliada (abrir exigiria interagir com rolagem) | Capturas de tela e uso manual; a decodificação usa a mesma `ImageIO` testada em `MidiaServiceTest` |

**5. Pontos com cobertura parcial que merecem atenção.**

- `PainelMeusEventos` (61,6%): exportar e importar pela interface abrem `JFileChooser` de salvar/abrir; a
  lógica por trás (`ExportacaoController` e `ExportacaoService`) tem 100% dos fluxos principais cobertos por
  `ControllersIT` e `ExportacaoServiceIT`.
- `DialogoMidias` (65,9%): reprodução de vídeo chama o player do sistema (`Desktop.open`), que não é
  automatizável; a extração segura para o temporário é coberta por `MidiaSegurancaIT`.
- `EntradaLimitada` (61,1%): os métodos `read()` de um byte e `skip` não são usados pelos leitores atuais; o
  caminho usado (`read` em bloco) e o estouro do limite são testados.

## Próximos testes sugeridos

1. E2E da exportação e importação pela interface (escolher arquivo no `JFileChooser` de salvar e abrir).
2. E2E de erros de validação na tela (data 31/02 no cadastro de evento mostrando a mensagem e mantendo o diálogo).
3. Teste da `DialogoImagemAmpliada` com a opção "Ajustar à janela".
4. Testes de falha de disco com um `FileSystem` em memória (ex.: Jimfs) para os `catch` de `IOException`.
