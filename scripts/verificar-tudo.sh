#!/usr/bin/env bash
# Verificação completa do Gerenciador de Eventos (bash).
#
# Roda em sequência, parando na primeira falha:
#   1. mvn clean verify          (unitários + integração + JaCoCo)
#   2. mvn verify -Pe2e          (E2E pela interface; precisa de tela; pule com --sem-e2e)
#   3. mvn verify -Pseguranca    (SpotBugs + FindSecBugs; Dependency-Check se NVD_API_KEY existir)
#   4. python scripts/seguranca/verificar-dependencias-osv.py   (pulado, com aviso, se não houver Python)
#   5. python scripts/seguranca/varrer-segredos.py --zip target/gerenciador-eventos.jar   (histórico do Git + JAR)
# Os relatórios são copiados para docs/relatorios/ (testes, cobertura, seguranca).
#
# Uso: ./scripts/verificar-tudo.sh [--sem-e2e]
#      No Linux sem monitor: xvfb-run -a ./scripts/verificar-tudo.sh

set -u

SEM_E2E=0
for argumento in "$@"; do
   case "$argumento" in
      --sem-e2e) SEM_E2E=1 ;;
      -h|--help)
         sed -n '2,13p' "$0"
         exit 0
         ;;
      *)
         echo "Opção desconhecida: $argumento (use --sem-e2e)" >&2
         exit 2
         ;;
   esac
done

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ" || exit 1
DESTINO="$RAIZ/docs/relatorios"
RESUMO=()

copiar_pasta() {
   local origem="$1" destino="$2"
   if [ -d "$origem" ]; then
      mkdir -p "$destino"
      cp -r "$origem"/. "$destino"/
      echo "   copiado: $origem -> $destino"
   else
      echo "   (não encontrado, nada a copiar: $origem)"
   fi
}

copiar_arquivo() {
   local origem="$1" destino="$2"
   if [ -f "$origem" ]; then
      mkdir -p "$(dirname "$destino")"
      cp -f "$origem" "$destino"
      echo "   copiado: $origem -> $destino"
   fi
}

copiar_relatorios_de_testes() {
   copiar_pasta target/surefire-reports "$DESTINO/testes/surefire"
   copiar_pasta target/failsafe-reports "$DESTINO/testes/failsafe"
   copiar_pasta target/failsafe-reports-e2e "$DESTINO/testes/failsafe-e2e"
}

# executar_etapa "nome" comando args...
executar_etapa() {
   local nome="$1"
   shift
   echo
   echo "=== ETAPA: $nome ==="
   "$@"
   local codigo=$?
   if [ "$codigo" -ne 0 ]; then
      echo
      echo "FALHOU na etapa: $nome (código de saída $codigo)"
      echo "Veja os relatórios em target/ (skill diagnostico-falhas)."
      exit "$codigo"
   fi
   RESUMO+=("OK  $nome")
}

if ! command -v mvn >/dev/null 2>&1; then
   echo "Maven (mvn) não encontrado no PATH." >&2
   exit 1
fi

# 1. Unitários + integração + cobertura (sem tela)
executar_etapa "mvn clean verify" mvn clean verify
copiar_relatorios_de_testes
copiar_pasta target/site/jacoco "$DESTINO/cobertura/sem-e2e"
copiar_pasta target/site/jacoco "$DESTINO/cobertura"

# 2. E2E pela interface (a cobertura passa a incluir a view)
if [ "$SEM_E2E" -eq 1 ]; then
   echo
   echo "AVISO: etapa E2E pulada (--sem-e2e); a cobertura da interface não foi medida."
   RESUMO+=("--  mvn verify -Pe2e (pulada por --sem-e2e)")
else
   executar_etapa "mvn verify -Pe2e (precisa de tela; não mexa no mouse)" mvn verify -Pe2e
   copiar_relatorios_de_testes
   copiar_pasta target/site/jacoco "$DESTINO/cobertura"
fi

# 3. Segurança: SpotBugs + FindSecBugs (+ Dependency-Check se NVD_API_KEY existir)
if [ -z "${NVD_API_KEY:-}" ]; then
   echo
   echo "AVISO: NVD_API_KEY não definida; o Dependency-Check será pulado (a OSV cobre as dependências)."
fi
executar_etapa "mvn verify -Pseguranca" mvn verify -Pseguranca
copiar_arquivo target/spotbugsXml.xml "$DESTINO/seguranca/spotbugs.xml"
copiar_arquivo target/dependency-check-report.html "$DESTINO/seguranca/dependency-check-report.html"
copiar_arquivo target/dependency-check-report.json "$DESTINO/seguranca/dependency-check-report.json"

# 4. Dependências na base OSV.dev (sem chave)
PYTHON=""
if command -v python3 >/dev/null 2>&1; then
   PYTHON="python3"
elif command -v python >/dev/null 2>&1; then
   PYTHON="python"
fi
if [ -z "$PYTHON" ]; then
   echo
   echo "AVISO: Python não encontrado; verificação OSV pulada."
   RESUMO+=("--  verificar-dependencias-osv.py (pulada: sem Python)")
else
   executar_etapa "verificar-dependencias-osv.py" "$PYTHON" scripts/seguranca/verificar-dependencias-osv.py
   # 5. Segredos no histórico inteiro do Git e no JAR gerado
   executar_etapa "varrer-segredos.py" "$PYTHON" scripts/seguranca/varrer-segredos.py --zip target/gerenciador-eventos.jar
fi

echo
echo "=== RESUMO ==="
for linha in "${RESUMO[@]}"; do
   echo "$linha"
done
echo "Relatórios em: $DESTINO"
echo "Verificação concluída com sucesso."
exit 0
