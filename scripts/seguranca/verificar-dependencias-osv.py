#!/usr/bin/env python3
"""Consulta vulnerabilidades conhecidas das dependências Maven na base pública OSV.dev.

Complementa o OWASP Dependency-Check (perfil Maven "seguranca"), que exige a chave da API do
NVD (variável NVD_API_KEY). A OSV.dev (https://osv.dev, mantida pelo Google) agrega os avisos do
GitHub Security Advisories, do NVD e de outras fontes e não exige chave.

Uso, da raiz do projeto (precisa do Maven e de acesso à internet):
   python scripts/seguranca/verificar-dependencias-osv.py [pasta-de-saida]

Gera <pasta>/osv-dependencias.json e <pasta>/osv-dependencias.md (padrão: docs/relatorios/seguranca).
Sai com código 1 se encontrar alguma vulnerabilidade.
Envia à OSV.dev apenas nomes e versões de bibliotecas públicas (nenhum dado do projeto).
"""
import datetime
import json
import os
import re
import subprocess
import sys
import tempfile
import urllib.request

URL_LOTE = "https://api.osv.dev/v1/querybatch"
URL_VULN = "https://api.osv.dev/v1/vulns/"


def listar_dependencias():
   """Usa o maven-dependency-plugin para listar todas as dependências (inclusive transitivas)."""
   with tempfile.TemporaryDirectory() as pasta:
      saida = os.path.join(pasta, "dependencias.txt")
      mvn = "mvn.cmd" if os.name == "nt" else "mvn"
      subprocess.run([mvn, "-q", "-B", "dependency:list", "-DoutputFile=" + saida, "-DincludeScope=test",
                      "-DexcludeTransitive=false"], check=True)
      with open(saida, encoding="utf-8") as arquivo:
         linhas = arquivo.read().splitlines()
   dependencias = []
   padrao = re.compile(r"^\s*([\w.\-]+):([\w.\-]+):[\w\-]+(?::[\w\-]+)?:([\w.\-]+):(compile|runtime|test|provided)")
   for linha in linhas:
      achado = padrao.match(linha)
      if achado:
         grupo, artefato, versao, escopo = achado.groups()
         dependencias.append({"grupo": grupo, "artefato": artefato, "versao": versao, "escopo": escopo})
   return sorted(dependencias, key=lambda d: (d["escopo"], d["grupo"], d["artefato"]))


def consultar(dependencias):
   consultas = [{"package": {"ecosystem": "Maven", "name": d["grupo"] + ":" + d["artefato"]}, "version": d["versao"]}
                for d in dependencias]
   corpo = json.dumps({"queries": consultas}).encode("utf-8")
   requisicao = urllib.request.Request(URL_LOTE, data=corpo, headers={"Content-Type": "application/json"})
   with urllib.request.urlopen(requisicao, timeout=120) as resposta:
      resultados = json.load(resposta)["results"]
   for dependencia, resultado in zip(dependencias, resultados):
      dependencia["vulnerabilidades"] = [v["id"] for v in resultado.get("vulns", [])]
   return dependencias


def detalhar(identificador):
   with urllib.request.urlopen(URL_VULN + identificador, timeout=60) as resposta:
      dados = json.load(resposta)
   return {"id": identificador, "resumo": dados.get("summary", ""),
           "severidade": [s.get("score") for s in dados.get("severity", [])]}


def main():
   pasta = sys.argv[1] if len(sys.argv) > 1 else os.path.join("docs", "relatorios", "seguranca")
   os.makedirs(pasta, exist_ok=True)
   dependencias = consultar(listar_dependencias())
   for dependencia in dependencias:
      dependencia["detalhes"] = [detalhar(v) for v in dependencia["vulnerabilidades"]]

   quando = datetime.datetime.now().astimezone().isoformat(timespec="seconds")
   with open(os.path.join(pasta, "osv-dependencias.json"), "w", encoding="utf-8") as arquivo:
      json.dump({"data": quando, "fonte": "https://osv.dev", "dependencias": dependencias}, arquivo, ensure_ascii=False, indent=1)

   com_falha = [d for d in dependencias if d["vulnerabilidades"]]
   linhas = ["# Vulnerabilidades conhecidas nas dependências (OSV.dev)", "",
             "- Data da consulta: " + quando,
             "- Fonte: https://osv.dev (GitHub Security Advisories, NVD e outras)",
             "- Comando: `python scripts/seguranca/verificar-dependencias-osv.py`",
             "- Dependências consultadas: %d; com vulnerabilidade conhecida: %d" % (len(dependencias), len(com_falha)), "",
             "| Escopo | Dependência | Versão | Vulnerabilidades |", "|---|---|---|---|"]
   for d in dependencias:
      vulns = ", ".join(x["id"] + (" (" + x["resumo"] + ")" if x["resumo"] else "") for x in d["detalhes"]) or "nenhuma"
      linhas.append("| %s | %s:%s | %s | %s |" % (d["escopo"], d["grupo"], d["artefato"], d["versao"], vulns))
   with open(os.path.join(pasta, "osv-dependencias.md"), "w", encoding="utf-8") as arquivo:
      arquivo.write("\n".join(linhas) + "\n")

   print("Dependências consultadas: %d; com vulnerabilidade conhecida: %d" % (len(dependencias), len(com_falha)))
   for d in com_falha:
      print("  %s:%s:%s -> %s" % (d["grupo"], d["artefato"], d["versao"], ", ".join(d["vulnerabilidades"])))
   sys.exit(1 if com_falha else 0)


if __name__ == "__main__":
   main()
