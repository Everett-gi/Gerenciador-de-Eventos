# Licenças de terceiros

Este arquivo lista as licenças dos componentes usados pelo Gerenciador de Eventos. As dependências de **produção** entram no JAR executável e no instalador. O runtime Java (JDK) entra só no instalador. As dependências de **teste**, os **plugins de build** e as ferramentas de geração (WiX, ffmpeg) não são distribuídos no JAR nem no instalador.

## Bibliotecas Maven

Versões resolvidas a partir das propriedades do `pom.xml`. A coluna "Conferido em" indica o POM lido no repositório local do Maven (`C:\Users\gmnas\.m2\repository\`).

| Componente (groupId:artifactId) | Versão | Uso (produção / teste / build) | Licença | Conferido em |
|---|---|---|---|---|
| org.xerial:sqlite-jdbc | 3.54.1.0 | produção | Apache-2.0 | `org/xerial/sqlite-jdbc/3.54.1.0/sqlite-jdbc-3.54.1.0.pom` |
| com.formdev:flatlaf | 3.8 | produção | Apache-2.0 | `com/formdev/flatlaf/3.8/flatlaf-3.8.pom` |
| com.formdev:flatlaf-extras | 3.8 | produção | Apache-2.0 | `com/formdev/flatlaf-extras/3.8/flatlaf-extras-3.8.pom` |
| org.kordamp.ikonli:ikonli-swing | 12.4.0 | produção | Apache-2.0 | `org/kordamp/ikonli/ikonli-swing/12.4.0/ikonli-swing-12.4.0.pom` |
| org.kordamp.ikonli:ikonli-materialdesign2-pack | 12.4.0 | produção | Apache-2.0 (o `META-INF/LICENSE` dentro do JAR é o texto da Apache 2.0) | `org/kordamp/ikonli/ikonli-materialdesign2-pack/12.4.0/ikonli-materialdesign2-pack-12.4.0.pom` |
| com.google.code.gson:gson | 2.15.0 | produção | Apache-2.0 | `com/google/code/gson/gson/2.15.0/gson-2.15.0.pom` |
| org.junit.jupiter:junit-jupiter (importado do junit-bom) | 5.14.5 | teste | EPL-2.0 | `org/junit/jupiter/junit-jupiter/5.14.5/junit-jupiter-5.14.5.pom` (versão do `org/junit/junit-bom/5.14.5/junit-bom-5.14.5.pom`) |
| org.mockito:mockito-core | 5.25.0 | teste | MIT | `org/mockito/mockito-core/5.25.0/mockito-core-5.25.0.pom` |
| org.mockito:mockito-junit-jupiter | 5.25.0 | teste | MIT | `org/mockito/mockito-junit-jupiter/5.25.0/mockito-junit-jupiter-5.25.0.pom` |
| org.assertj:assertj-core | 3.27.7 | teste | Apache-2.0 | `org/assertj/assertj-core/3.27.7/assertj-core-3.27.7.pom` |
| org.assertj:assertj-swing | 3.17.1 | teste | Apache-2.0 (sem bloco `<licenses>` no POM; herdada do `assertj-parent-pom` 2.2.1) | `org/assertj/assertj-swing/3.17.1/assertj-swing-3.17.1.pom`, pai em `org/assertj/assertj-swing-parent-pom/3.17.1/` e `org/assertj/assertj-parent-pom/2.2.1/assertj-parent-pom-2.2.1.pom` |
| org.jacoco:jacoco-maven-plugin | 0.8.16 | build (cobertura) | EPL-2.0 | `org/jacoco/jacoco-maven-plugin/0.8.16/jacoco-maven-plugin-0.8.16.pom` (pai `org/jacoco/org.jacoco.build/0.8.16/org.jacoco.build-0.8.16.pom`) |
| com.github.spotbugs:spotbugs-maven-plugin | 4.10.5.0 | build (perfil seguranca) | Apache-2.0 | `com/github/spotbugs/spotbugs-maven-plugin/4.10.5.0/spotbugs-maven-plugin-4.10.5.0.pom` |
| com.github.spotbugs:spotbugs | 4.10.5 | build (perfil seguranca) | LGPL-2.1 | `com/github/spotbugs/spotbugs/4.10.5/spotbugs-4.10.5.pom` |
| com.h3xstream.findsecbugs:findsecbugs-plugin | 1.14.0 | build (perfil seguranca) | LGPL (conforme o site oficial; o POM não está no `.m2`, só o JAR, e o JAR não traz arquivo de licença) | `com/h3xstream/findsecbugs/findsecbugs-plugin/1.14.0/findsecbugs-plugin-1.14.0.jar` (somente JAR) |
| org.owasp:dependency-check-maven | 13.0.0 | build (perfil seguranca) | Apache-2.0 (no pai `org/owasp/dependency-check-parent/13.0.0/dependency-check-parent-13.0.0.pom`) | `org/owasp/dependency-check-maven/13.0.0/dependency-check-maven-13.0.0.pom` |
| org.apache.maven.plugins:maven-shade-plugin | 3.6.2 | build (JAR executável) | Apache-2.0 (cabeçalho ASF; sem bloco `<licenses>`, herdado de `maven-parent` 47) | `org/apache/maven/plugins/maven-shade-plugin/3.6.2/maven-shade-plugin-3.6.2.pom` |
| org.codehaus.mojo:exec-maven-plugin | 3.8.0 | build (perfil instalador) | Apache-2.0 | `org/codehaus/mojo/exec-maven-plugin/3.8.0/exec-maven-plugin-3.8.0.pom` |
| org.apache.maven.plugins:maven-antrun-plugin | 3.2.0 | build (perfil instalador) | Apache-2.0 (cabeçalho ASF; sem bloco `<licenses>`, herdado de `maven-parent` 45) | `org/apache/maven/plugins/maven-antrun-plugin/3.2.0/maven-antrun-plugin-3.2.0.pom` |

## Outros componentes e ferramentas

| Componente | Versão | Uso (produção / teste / build) | Licença | Conferido em |
|---|---|---|---|---|
| Material Design Icons (Pictogrammers), fonte de ícones usada pelo ikonli | 7.4.47 (fonte `materialdesignicons-webfont.ttf` dentro do pack) | produção (ícones embutidos no JAR) | Apache-2.0 para ícones e fontes (Pictogrammers Free License; ícones de marcas/logotipos não são cobertos e não são usados aqui) | Fonte: `META-INF/resources/materialdesign2/7.4.47/fonts/materialdesignicons-webfont.ttf` dentro do JAR do pack. A licença não vem no JAR; texto conferido em 01/12/2026 em https://pictogrammers.com/docs/general/license/ |
| OpenJDK 21, runtime embutido pelo jpackage | 21.0.11 (Eclipse Temurin, no `.msi`); 21.0.13 (pacote do Ubuntu, no `.deb`) | produção (somente nos instaladores) | GPL-2.0 com a exceção de linking do OpenJDK (Classpath/Assembly Exception) | `C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot\legal\java.base\LICENSE` (GPL-2.0) e `...\legal\java.base\ASSEMBLY_EXCEPTION` |
| WiX Toolset | 3.14 | build (gera o .msi; não vai no produto) | Microsoft Reciprocal License (MS-RL) | `C:\Program Files (x86)\WiX Toolset v3.14\LICENSE.TXT` |
| Logo, ícones, splash, ícone do instalador e mídias de demonstração | projeto | produção (imagens em `src/main/resources`) | Criados para o projeto por `scripts/GerarRecursos.java`, sem material de terceiros | `scripts/LEIA-ME-RECURSOS.md` |
| Vídeo de demonstração (`formatura-video.mp4`) | projeto | produção (arquivo em `src/main/resources/demo`) | Gerado a partir das mídias do projeto; ffmpeg usado só como ferramenta | `scripts/gerar-video-demo.ps1` e `scripts/gerar-video-demo.sh` |
| ffmpeg (build gyan.dev) | 9.1 | build (ferramenta de geração do vídeo; não distribuída) | GPL-3.0 (build com `--enable-gpl` e `--enable-version3`) | `ffmpeg -buildconf` na instalação local |

## Observações

- **Apache-2.0** (sqlite-jdbc, FlatLaf, Ikonli, Gson e as dependências de teste/plugins com essa licença): a
  licença pede que, ao redistribuir, o texto da licença e os avisos `NOTICE` acompanhem o programa. O
  `maven-shade-plugin` usa `ApacheLicenseResourceTransformer` (que descarta os `LICENSE` repetidos) e
  `ApacheNoticeResourceTransformer`; conferido em 01/12/2026, o JAR gerado traz só um `META-INF/NOTICE` vazio.
  Os nomes, versões e licenças de tudo o que vai no JAR estão neste arquivo, que acompanha o código-fonte do
  pacote de entrega.
- **Material Design Icons**: Apache-2.0 (ícones e fontes), conforme o site oficial; o JAR do Ikonli não traz o
  texto dessa licença.
- **OpenJDK nos instaladores**: GPL-2.0 com a exceção de linking ("Classpath/Assembly Exception"), que permite
  distribuir o runtime junto com um programa de outra licença. Os avisos legais vão junto: conferido em
  01/12/2026, o `.deb` tem 46 arquivos em `opt/gerenciador-eventos/lib/runtime/legal/` e o `.msi` (extraído com
  `msiexec /a`, sem instalar) tem 56 em `runtime\legal\`.
- **LGPL (SpotBugs e FindSecBugs)**, **EPL-2.0 (JUnit, JaCoCo)**, **MIT (Mockito)**, **MS-RL (WiX)** e
  **GPL-3.0 (ffmpeg)**: ferramentas de análise, teste ou build. Não entram no JAR nem nos instaladores.
