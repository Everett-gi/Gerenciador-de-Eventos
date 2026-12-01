---
name: cobertura
description: Gera o relatório de cobertura JaCoCo do Gerenciador de Eventos (sem e com os testes E2E), lê jacoco.xml/index.html por pacote, copia os relatórios para docs/relatorios/cobertura/ e escreve a interpretação em docs/testes/cobertura.md. Use quando pedirem cobertura, JaCoCo, "quanto está testado", ou antes de entregar o relatório de testes.
---

# Cobertura de testes (JaCoCo)

O PDF pontua a **interpretação** da cobertura, não um percentual mínimo. O objetivo é saber o que está coberto, o que não está e por quê.
Unitários, integração e E2E gravam no mesmo `target/jacoco.exec`; o relatório sai na fase `verify`.

## Tarefas
1. Gerar a cobertura **sem interface**: `mvn clean verify` (headless).
2. Gerar a cobertura **com interface**: `mvn clean verify -Pe2e` (precisa de tela, mouse usado; ver skill `testes-e2e`). Guardar os dois resultados
   (copiar o primeiro para `docs/relatorios/cobertura/sem-e2e/` antes de rodar o segundo, que o `clean` apagaria).
3. Ler os números por pacote em `target/site/jacoco/index.html` (tabela por pacote) ou extrair de `target/site/jacoco/jacoco.xml`
   (contadores `INSTRUCTION`, `BRANCH`, `LINE`, `METHOD`, `CLASS` de cada `<package>`).
4. Calcular por camada: `entity`, `repository.jdbc`, `service`, `service.exportacao`, `controller`, `security`, `config`, `view`, `view.componentes`.
5. Para cada classe com cobertura baixa (menos de ~70% de linhas ou ramos), classificar a causa:
   (a) código de interface coberto só pelo E2E; (b) tratamento de erro de E/S ou do sistema difícil de provocar (`IOException` de disco);
   (c) código morto -> remover; (d) falta de teste -> escrever (skill `testes-unitarios`/`testes-integracao`).
6. Escrever/atualizar `docs/testes/cobertura.md` com: comando usado e data; tabela por camada (linhas e ramos, com e sem E2E);
   interpretação (o que o número significa, não só o número); lista do que não está coberto e por quê; próximos testes.
7. Copiar o relatório para `docs/relatorios/cobertura/` (HTML do site e `jacoco.xml`).
8. Registrar em `docs/uso-ia/registro.md`.

## Pré-condições
- `mvn verify` passando: cobertura de build quebrado não é confiável.
- JDK 21 e agente JaCoCo 0.8.16 (já configurado no `pom.xml`; o `argLine` usa `@{argLine}` para somar com o Mockito).
- Para a etapa 2: tela disponível e ninguém usando o mouse.
- Não rodar duas medições ao mesmo tempo (`target/jacoco.exec` é único).

## Comandos
```
mvn clean verify                       # unitários + integração + JaCoCo (sem tela)
mvn clean verify -Pe2e                 # inclui a interface (tela necessária)
xvfb-run -a mvn clean verify -Pe2e     # Linux sem monitor
# abrir:
start target/site/jacoco/index.html    # Windows (PowerShell/cmd);  xdg-open no Linux
# copiar para a documentação (PowerShell):
Copy-Item target/site/jacoco -Destination docs/relatorios/cobertura -Recurse -Force
# copiar (bash):
mkdir -p docs/relatorios/cobertura && cp -r target/site/jacoco/. docs/relatorios/cobertura/
# totais por pacote a partir do XML (python):
python - <<'PY'
import xml.etree.ElementTree as E
r=E.parse('target/site/jacoco/jacoco.xml').getroot()
for p in r.iter('package'):
    c={x.get('type'):(int(x.get('missed')),int(x.get('covered'))) for x in p.findall('counter')}
    def pct(t): m,v=c.get(t,(0,0)); return 100*v/(m+v) if m+v else 0
    print(f"{p.get('name'):55s} linhas {pct('LINE'):5.1f}%  ramos {pct('BRANCH'):5.1f}%")
PY
```

## Critérios de sucesso
- Existem `target/site/jacoco/index.html` e `jacoco.xml` gerados na execução real (data de hoje).
- `docs/testes/cobertura.md` traz valores por camada **iguais** aos do relatório, os dois cenários (sem e com E2E) e comando reproduzível.
- Cada lacuna relevante tem causa e decisão (aceita com justificativa, ou teste planejado/escrito).
- A diferença entre "sem E2E" e "com E2E" na camada `view` está explicada.
- Nada de percentual inventado ou arredondado para cima: copiar do relatório.

## Coleta de resultados
- `target/site/jacoco/` (HTML), `target/site/jacoco/jacoco.xml`, `target/site/jacoco/jacoco.csv` e `target/jacoco.exec`.
- Cópia versionada em `docs/relatorios/cobertura/` (feita também por `scripts/verificar-tudo.ps1`/`.sh`).
- Texto interpretativo em `docs/testes/cobertura.md`.

## Diagnóstico de falhas
- **`target/site/jacoco` não existe:** `mvn test` não gera o relatório; ele sai na fase `verify` (execução `relatorio`).
- **Cobertura 0% em tudo:** o agente não foi injetado; conferir `@{argLine}` no `argLine` do Surefire/Failsafe e que `-DargLine=` não foi sobrescrito na linha de comando.
- **`view` quase 0%:** esperado sem `-Pe2e` (as telas só são exercitadas pela interface); rodar com o perfil e2e.
- **Percentual caiu depois de uma mudança:** código novo sem teste; abrir a classe no HTML (linhas vermelhas/amarelas) para ver os ramos faltantes.
- **Relatório do E2E ausente:** o E2E falhou/foi pulado; ler `target/failsafe-reports-e2e/` (skill `diagnostico-falhas`).
- **`Skipping JaCoCo execution due to missing execution data file`:** nenhum teste rodou (filtro `-Dtest`/`-Dit.test` não casou).

## Orientações de correção
- Falta de teste em regra de negócio (service) ou SQL (repository): escrever o teste (TDD) em vez de justificar.
- Exceções de E/S impossíveis de provocar: justificar por escrito no `cobertura.md`; não escrever teste artificial só para o número.
- Código nunca executado e sem finalidade: remover.
- Depois de qualquer ajuste, repetir `mvn clean verify` e atualizar os números do documento.
