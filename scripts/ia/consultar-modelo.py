#!/usr/bin/env python3
"""Consulta um modelo pelo OmniRoute (gateway local compatível com a API da OpenAI) e registra a chamada.

Uso:
   python scripts/ia/consultar-modelo.py <modelo> <arquivo-prompt> <arquivo-saida.json> [max_tokens] [rotulo-da-tarefa]

Exemplo:
   python scripts/ia/consultar-modelo.py gc/grok-4.7 prompt.txt resposta.json 12000 "caixa-preta T19"

Variáveis de ambiente (nunca gravadas no repositório):
   OMNIROUTE_BASE_URL  ex.: http://localhost:20128/v1
   OMNIROUTE_API_KEY   chave do OmniRoute

Cada chamada acrescenta uma linha em docs/uso-ia/omniroute/chamadas.jsonl com data, modelo pedido,
modelo efetivo devolvido pela API, tokens, duração e o SHA-256 do prompt. Não grava a chave, os
cabeçalhos de autenticação nem o texto do prompt (que pode ser grande); a resposta fica no arquivo de saída.

Ferramenta de desenvolvimento: o build e os testes do projeto não dependem dela.
"""
import datetime
import hashlib
import json
import os
import sys
import time
import urllib.error
import urllib.request

REGISTRO = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "uso-ia", "omniroute", "chamadas.jsonl")


def consultar(modelo, prompt, max_tokens):
   url = os.environ["OMNIROUTE_BASE_URL"].rstrip("/") + "/chat/completions"
   corpo = json.dumps({"model": modelo, "messages": [{"role": "user", "content": prompt}],
                       "max_tokens": max_tokens}).encode("utf-8")
   requisicao = urllib.request.Request(url, data=corpo, headers={
      "Authorization": "Bearer " + os.environ["OMNIROUTE_API_KEY"],
      "Content-Type": "application/json"})
   inicio = time.time()
   try:
      with urllib.request.urlopen(requisicao, timeout=900) as resposta:
         dados = json.load(resposta)
      return {"ok": True, "modelo_pedido": modelo, "modelo_efetivo": dados.get("model"),
              "segundos": round(time.time() - inicio, 1), "uso": dados.get("usage"),
              "texto": dados["choices"][0]["message"].get("content")}
   except urllib.error.HTTPError as erro:
      return {"ok": False, "modelo_pedido": modelo, "segundos": round(time.time() - inicio, 1),
              "erro": erro.read().decode("utf-8", "replace")[:500]}
   except Exception as erro:  # rede, tempo esgotado
      return {"ok": False, "modelo_pedido": modelo, "segundos": round(time.time() - inicio, 1),
              "erro": str(erro)[:500]}


def registrar(resultado, prompt, rotulo):
   uso = resultado.get("uso") or {}
   linha = {
      "data": datetime.datetime.now().astimezone().isoformat(timespec="seconds"),
      "tarefa": rotulo,
      "modelo_pedido": resultado["modelo_pedido"],
      "modelo_efetivo": resultado.get("modelo_efetivo"),
      "ok": resultado["ok"],
      "segundos": resultado["segundos"],
      "tokens_entrada": uso.get("prompt_tokens"),
      "tokens_saida": uso.get("completion_tokens"),
      "sha256_prompt": hashlib.sha256(prompt.encode("utf-8")).hexdigest(),
   }
   os.makedirs(os.path.dirname(REGISTRO), exist_ok=True)
   with open(REGISTRO, "a", encoding="utf-8") as arquivo:
      arquivo.write(json.dumps(linha, ensure_ascii=False) + "\n")


def main():
   if len(sys.argv) < 4:
      print(__doc__)
      sys.exit(1)
   modelo, caminho_prompt, caminho_saida = sys.argv[1], sys.argv[2], sys.argv[3]
   max_tokens = int(sys.argv[4]) if len(sys.argv) > 4 else 4000
   rotulo = sys.argv[5] if len(sys.argv) > 5 else ""
   with open(caminho_prompt, encoding="utf-8") as arquivo:
      prompt = arquivo.read()
   resultado = consultar(modelo, prompt, max_tokens)
   with open(caminho_saida, "w", encoding="utf-8") as arquivo:
      json.dump(resultado, arquivo, ensure_ascii=False, indent=1)
   registrar(resultado, prompt, rotulo)
   print(json.dumps({k: v for k, v in resultado.items() if k != "texto"}, ensure_ascii=False))
   sys.exit(0 if resultado["ok"] else 2)


if __name__ == "__main__":
   main()
