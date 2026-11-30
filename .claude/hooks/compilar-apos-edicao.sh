#!/usr/bin/env bash
# Hook PostToolUse (Edit|Write) do Claude Code.
# Depois de cada edição de arquivo .java, compila o projeto. Se a compilação falhar,
# devolve código 2 e a saída do compilador no stderr: o Claude Code repassa essa saída
# ao agente, que corrige o erro antes de seguir. Outros arquivos são ignorados.

entrada=$(cat)
arquivo=$(printf '%s' "$entrada" | grep -o '"file_path"[[:space:]]*:[[:space:]]*"[^"]*"' | head -1 | sed 's/.*:[[:space:]]*"\(.*\)"$/\1/')

case "$arquivo" in
   *.java) ;;
   *) exit 0 ;;
esac

cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0

saida=$(mvn -q -o -B compile 2>&1)
codigo=$?
if [ $codigo -ne 0 ]; then
   # Sem cache local das dependências, tenta de novo com acesso à rede.
   if printf '%s' "$saida" | grep -q "offline"; then
      saida=$(mvn -q -B compile 2>&1)
      codigo=$?
   fi
fi

if [ $codigo -ne 0 ]; then
   echo "Compilação falhou após editar $arquivo:" >&2
   printf '%s\n' "$saida" | grep -E "ERROR|error:" | head -40 >&2
   exit 2
fi
exit 0
