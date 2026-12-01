# Roteiro do professor executado num clone limpo

Roteiro do PDF, seção 11.2 (guia, seção 19), executado em 01/12/2026 numa cópia nova do repositório
(`git clone` do commit `5fa348b` para uma pasta temporária, sem `target/` e sem dados anteriores), no Windows 11
com JDK 21.0.11 e Maven 3.9.

| Passo | Como foi feito | Resultado |
|---|---|---|
| 1. Compilar pelo Maven | `mvn clean package` | `BUILD SUCCESS` em 24 s; 208 testes unitários, 0 falhas; `target/gerenciador-eventos.jar` gerado |
| 2. Executar com os dados de teste | `java -Deventos.dir=<pasta nova> -jar target/gerenciador-eventos.jar` | Abriu a tela de login; o log registrou "Banco vazio: carregando os dados de demonstração" e criou `eventos.db` (1 MB), `logs/` e `tmp/` |
| 2. Pelo instalador | Teste à parte, em `docs/distribuicao/teste-instalador.md` | `.msi` (Windows) e `.deb` (Ubuntu no WSL) aprovados |
| 3. admin gerencia usuários | `GestaoUsuariosE2E` (robô na interface real): só a aba Usuários; inclui, desativa, redefine senha e exclui | Verde |
| 4. autor1 cria evento e associa mídias | `FluxoCompartilhamentoE2E`: cria o evento e anexa uma imagem pelo seletor de arquivos | Verde |
| 5. Compartilhar com visu1, sem visu2 | `FluxoCompartilhamentoE2E`: concede a visu1 | Verde |
| 6. visu1 vê o evento e as mídias | `FluxoCompartilhamentoE2E` (detalhes com a imagem) e `DetalhesEventoE2E` (evento da demonstração com imagens e vídeo; vídeo já selecionado e "Reproduzir" habilitado). A reprodução no player do sistema foi conferida à mão no teste dos instaladores | Verde |
| 7. visu2 sem acesso | `FluxoCompartilhamentoE2E`: o evento não aparece para visu2 | Verde |
| 8. Revogar | `FluxoCompartilhamentoE2E`: autor1 revoga; visu1 deixa de ver | Verde |
| 9. Fechar, reabrir, persistência | O mesmo `java -jar` fechado e aberto de novo sobre a mesma pasta | A 2ª abertura não recarregou a demonstração (o log não repete "Banco vazio") |
| 10. Testes, cobertura e auditoria pelo README | `powershell -ExecutionPolicy Bypass -File scripts/verificar-tudo.ps1` | 4 etapas OK: `mvn clean verify` (208 + 125), `mvn verify -Pe2e` (+ 3 E2E), `mvn verify -Pseguranca` (SpotBugs/FindSecBugs: 0 apontamentos), OSV.dev (24 dependências, 0 vulnerabilidades) |

Depois desse roteiro, a revisão final do código (subagente Claude Opus) apontou 4 problemas Important, corrigidos
com teste (`docs/uso-ia/registro.md`). A verificação completa foi repetida sobre o código final, com as 4 etapas OK:
221 unitários, 128 de integração e 3 E2E, 0 falhas; SpotBugs 0; OSV 0/24. Depois, a verificação forte (segunda
auditoria independente, matriz de acesso, fuzzing, `RoteiroProfessorIT` com os 10 passos e reabertura) levou a
234 unitários, 136 de integração e 3 E2E, 0 falhas, e nenhum segredo no histórico. Os relatórios dessa última execução estão
em `docs/relatorios/` (testes, cobertura com e sem E2E, segurança); interpretação da cobertura (83,7% das linhas,
70,2% dos ramos) em `docs/testes/cobertura.md`.

Os passos 3 a 8 também podem ser feitos à mão, como descrito no README (seção 4); os testes E2E fazem exatamente
esses cliques na interface real, num banco temporário, e falham se algum passo não funcionar.
