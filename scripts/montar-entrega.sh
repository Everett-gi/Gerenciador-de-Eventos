#!/usr/bin/env bash
# Monta o pacote de entrega do Gerenciador de Eventos (bash).
#
#   1. Roda "mvn clean verify" (pule com --sem-testes) e, com --com-instalador, "mvn -Pinstalador package".
#   2. Copia o código-fonte limpo com "git archive HEAD" (só o que está commitado: sem target/,
#      sem banco, sem segredos) para entrega/codigo-fonte/.
#   3. Copia os instaladores de target/instalador/ para entrega/instalador/ (o .msi só sai do
#      Windows: copie-o para entrega/instalador/ antes; o script mantém o que já estiver lá).
#   4. Copia docs/distribuicao/LEIA-ME-PRIMEIRO.txt para entrega/.
#   5. Compacta tudo em GerenciadorEventos-entrega-<versão>.zip, na raiz do projeto (ignorado pelo git).
#
# Uso: ./scripts/montar-entrega.sh [--sem-testes] [--com-instalador]

set -u

SEM_TESTES=0
COM_INSTALADOR=0
for argumento in "$@"; do
   case "$argumento" in
      --sem-testes) SEM_TESTES=1 ;;
      --com-instalador) COM_INSTALADOR=1 ;;
      -h|--help)
         sed -n '2,13p' "$0"
         exit 0
         ;;
      *)
         echo "Opção desconhecida: $argumento (use --sem-testes e/ou --com-instalador)" >&2
         exit 2
         ;;
   esac
done

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ" || exit 1

executar_maven() {
   if command -v mvn > /dev/null 2>&1; then
      mvn "$@"
   else
      ./mvnw "$@"
   fi
   local codigo=$?
   if [ "$codigo" -ne 0 ]; then
      echo "FALHOU: mvn $* (código $codigo). Pacote não montado." >&2
      exit "$codigo"
   fi
}

VERSAO="$(tr -d '\r\n' < pom.xml | sed -n 's|.*<artifactId>gerenciador-eventos</artifactId>[[:space:]]*<version>\([^<]*\)</version>.*|\1|p')"
if [ -z "$VERSAO" ]; then
   echo "Versão não encontrada no pom.xml." >&2
   exit 1
fi

if ! command -v git > /dev/null 2>&1; then
   echo "git não encontrado (necessário para copiar o código-fonte limpo)." >&2
   exit 1
fi
if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
   echo "Aviso: há alterações não commitadas; o código-fonte do pacote sai do último commit (HEAD)." >&2
fi

if [ "$SEM_TESTES" -eq 0 ]; then
   echo "=== mvn clean verify ==="
   executar_maven -B clean verify
fi
if [ "$COM_INSTALADOR" -eq 1 ]; then
   echo "=== mvn -Pinstalador package ==="
   executar_maven -B -Pinstalador package -DskipTests
fi

ENTREGA="$RAIZ/entrega"
mkdir -p "$ENTREGA/instalador"
if [ -d "$ENTREGA/codigo-fonte" ]; then
   find "$ENTREGA/codigo-fonte" -mindepth 1 -delete
fi
mkdir -p "$ENTREGA/codigo-fonte"

echo "=== código-fonte (git archive HEAD) ==="
git archive --format=tar HEAD | tar -x -C "$ENTREGA/codigo-fonte" || { echo "git archive falhou." >&2; exit 1; }

echo "=== instaladores ==="
for gerado in target/instalador/*.msi target/instalador/*.deb; do
   [ -f "$gerado" ] || continue
   cp -f "$gerado" "$ENTREGA/instalador/"
   echo "   copiado: $(basename "$gerado")"
done
ENCONTROU=0
for item in "$ENTREGA"/instalador/*.msi "$ENTREGA"/instalador/*.deb; do
   [ -f "$item" ] && ENCONTROU=1
done
if [ "$ENCONTROU" -eq 0 ]; then
   echo "Aviso: nenhum instalador em entrega/instalador (rode com --com-instalador; o .msi vem do Windows)." >&2
fi
ls -l "$ENTREGA"/instalador/ 2> /dev/null | tail -n +2

cp -f docs/distribuicao/LEIA-ME-PRIMEIRO.txt "$ENTREGA/"

echo "=== compactando ==="
ZIP="$RAIZ/GerenciadorEventos-entrega-$VERSAO.zip"
rm -f "$ZIP"
if command -v zip > /dev/null 2>&1; then
   (cd "$ENTREGA" && zip -qr "$ZIP" .)
else
   python3 - "$ENTREGA" "$ZIP" << 'FIM'
import os, sys, zipfile
origem, destino = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(destino, "w", zipfile.ZIP_DEFLATED) as pacote:
    for pasta, _, arquivos in os.walk(origem):
        for nome in arquivos:
            caminho = os.path.join(pasta, nome)
            pacote.write(caminho, os.path.relpath(caminho, origem))
FIM
fi
[ -f "$ZIP" ] || { echo "Falha ao compactar." >&2; exit 1; }
echo "Pacote pronto: $ZIP ($(du -h "$ZIP" | cut -f1))"
exit 0
