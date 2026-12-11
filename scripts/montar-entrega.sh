#!/usr/bin/env bash
# Monta o pacote de entrega do Gerenciador de Eventos (bash).
#
#   1. Roda "mvn clean verify" (pule com --sem-testes).
#   2. Copia o código-fonte limpo com "git archive HEAD" (só o que está commitado: sem target/,
#      sem banco, sem segredos) para entrega/codigo-fonte/.
#   3. Leva para o pacote só o instalador do Windows (.msi). O .deb fica de fora para o .zip caber
#      no limite de 40-50 MB da entrega; quem usa Linux gera o .deb pelo código (mvn -Pinstalador package).
#      O .msi só sai do Windows: copie-o para entrega/instalador/ antes (ou deixe-o em target/instalador/).
#   4. Copia docs/distribuicao/LEIA-ME-PRIMEIRO.txt para entrega/.
#   5. Compacta em GerenciadorEventos-entrega-<versão>.zip, na raiz do projeto (ignorado pelo git),
#      e avisa se o tamanho sair da faixa de 40-50 MB.
#
# Uso: ./scripts/montar-entrega.sh [--sem-testes]

set -u

SEM_TESTES=0
for argumento in "$@"; do
   case "$argumento" in
      --sem-testes) SEM_TESTES=1 ;;
      -h|--help)
         sed -n '2,14p' "$0"
         exit 0
         ;;
      *)
         echo "Opção desconhecida: $argumento (use --sem-testes)" >&2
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

ENTREGA="$RAIZ/entrega"
mkdir -p "$ENTREGA/instalador"
if [ -d "$ENTREGA/codigo-fonte" ]; then
   find "$ENTREGA/codigo-fonte" -mindepth 1 -delete
fi
mkdir -p "$ENTREGA/codigo-fonte"

echo "=== código-fonte (git archive HEAD) ==="
git archive --format=tar HEAD | tar -x -C "$ENTREGA/codigo-fonte" || { echo "git archive falhou." >&2; exit 1; }

echo "=== instalador (só o .msi; o .deb fica fora do pacote) ==="
for gerado in target/instalador/*.msi; do
   [ -f "$gerado" ] || continue
   cp -f "$gerado" "$ENTREGA/instalador/"
   echo "   copiado: $(basename "$gerado")"
done
ENCONTROU=0
for item in "$ENTREGA"/instalador/*; do
   [ -f "$item" ] || continue
   case "$item" in
      *.msi)
         ENCONTROU=1
         echo "   no pacote: $(basename "$item") ($(du -h "$item" | cut -f1))"
         ;;
      *)
         echo "   fora do pacote: $(basename "$item")"
         ;;
   esac
done
if [ "$ENCONTROU" -eq 0 ]; then
   echo "Aviso: nenhum .msi em entrega/instalador (ele só sai do Windows: copie-o para lá antes)." >&2
fi

cp -f docs/distribuicao/LEIA-ME-PRIMEIRO.txt "$ENTREGA/"

echo "=== compactando ==="
ZIP="$RAIZ/GerenciadorEventos-entrega-$VERSAO.zip"
rm -f "$ZIP"
# Entram só codigo-fonte/, o LEIA-ME e os .msi de instalador/: um .deb deixado lá fica de fora.
python3 - "$ENTREGA" "$ZIP" << 'FIM'
import os, sys, zipfile
origem, destino = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(destino, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as pacote:
    for pasta, _, arquivos in os.walk(origem):
        for nome in sorted(arquivos):
            caminho = os.path.join(pasta, nome)
            relativo = os.path.relpath(caminho, origem).replace(os.sep, "/")
            if relativo == "LEIA-ME-PRIMEIRO.txt" or relativo.startswith("codigo-fonte/") \
                  or (relativo.startswith("instalador/") and relativo.endswith(".msi")):
                pacote.write(caminho, relativo)
FIM
[ -f "$ZIP" ] || { echo "Falha ao compactar (precisa do python3)." >&2; exit 1; }

BYTES="$(wc -c < "$ZIP" | tr -d ' ')"
MB="$(awk -v b="$BYTES" 'BEGIN { printf "%.1f", b / 1048576 }')"
echo "Pacote pronto: $ZIP ($MB MB)"
if [ "$BYTES" -gt $((50 * 1048576)) ]; then
   echo "Aviso: o pacote passou de 50 MB (limite da entrega: 40-50 MB)." >&2
elif [ "$BYTES" -lt $((40 * 1048576)) ]; then
   echo "Aviso: o pacote tem menos de 40 MB; confira se o .msi entrou (limite da entrega: 40-50 MB)." >&2
fi
exit 0
