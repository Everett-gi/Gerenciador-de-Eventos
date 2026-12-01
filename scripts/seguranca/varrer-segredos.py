#!/usr/bin/env python3
"""Procura segredos no histórico inteiro do Git e em pacotes gerados (JAR, .zip de entrega).

Uso (da raiz do projeto):
   python scripts/seguranca/varrer-segredos.py [--zip arquivo.zip_ou_jar ...]

O que procura:
  1. Padrões de credenciais conhecidas (chave privada, AWS, GitHub, Slack, Google, OpenAI/Anthropic, Firecrawl,
     JWT) e atribuições do tipo api_key = "valor longo".
  2. O VALOR de cada variável de ambiente cujo nome parece segredo (KEY, TOKEN, SECRET, PASSWORD, SENHA), com
     12 caracteres ou mais: prova que as chaves reais desta máquina (ex.: OMNIROUTE_API_KEY) nunca foram
     commitadas nem empacotadas. Só o NOME da variável aparece no relatório, nunca o valor.
  3. Arquivos que não podem estar versionados: banco (.db), .env, chaves (.key, .pem, .p12, .jks, id_rsa).

Varre todos os blobs de todos os commits (git rev-list --all --objects), não só a versão atual.
Código de saída: 0 sem achados, 1 com achados, 2 em erro de uso.
"""
import io
import os
import re
import subprocess
import sys
import zipfile

PADROES = {
   "chave privada": re.compile(rb"-----BEGIN (?:RSA |EC |OPENSSH |DSA |ENCRYPTED )?PRIVATE KEY-----"),
   "AWS access key": re.compile(rb"\bAKIA[0-9A-Z]{16}\b"),
   "token do GitHub": re.compile(rb"\b(?:ghp|gho|ghu|ghs|ghr)_[A-Za-z0-9]{36}\b|\bgithub_pat_[A-Za-z0-9_]{60,}\b"),
   "token do Slack": re.compile(rb"\bxox[baprs]-[A-Za-z0-9-]{10,}\b"),
   "chave do Google": re.compile(rb"\bAIza[0-9A-Za-z_\-]{35}\b"),
   "chave OpenAI/Anthropic": re.compile(rb"\bsk-(?:ant-|proj-)?[A-Za-z0-9_\-]{32,}\b"),
   "chave do Firecrawl": re.compile(rb"\bfc-[0-9a-f]{32}\b"),
   "JWT": re.compile(rb"\beyJ[A-Za-z0-9_\-]{10,}\.eyJ[A-Za-z0-9_\-]{10,}\.[A-Za-z0-9_\-]{10,}"),
   "atribuição de segredo": re.compile(
      rb"(?i)\b(?:api[_-]?key|secret|access[_-]?token|auth[_-]?token|password|passwd)\s*[:=]\s*[\"'][^\"'\s$]{16,}[\"']"),
}
ARQUIVOS_PROIBIDOS = re.compile(r"(?i)(?:\.db|\.db-journal|\.env(?:\..*)?|\.key|\.pem|\.p12|\.jks|(?:^|/)id_rsa)$")
NOME_SEGREDO = re.compile(r"(?i)(KEY|TOKEN|SECRET|PASSWORD|PASSWD|SENHA)")


def segredos_do_ambiente():
   valores = {}
   for nome, valor in os.environ.items():
      if NOME_SEGREDO.search(nome) and len(valor) >= 12 and not os.path.exists(valor):
         valores[nome] = valor.encode("utf-8")
   return valores


def procurar(conteudo, origem, ambiente, achados):
   for descricao, padrao in PADROES.items():
      if padrao.search(conteudo):
         achados.append(f"{descricao}: {origem}")
   for nome, valor in ambiente.items():
      if valor in conteudo:
         achados.append(f"valor da variável de ambiente {nome}: {origem}")


def varrer_historico(ambiente, achados):
   objetos = subprocess.run(["git", "rev-list", "--all", "--objects"], capture_output=True, check=True).stdout
   caminhos = {}
   for linha in objetos.decode("utf-8", "replace").splitlines():
      partes = linha.split(" ", 1)
      if len(partes) == 2:
         caminhos.setdefault(partes[0], partes[1])
   if not caminhos:
      return 0
   entrada = "\n".join(caminhos).encode() + b"\n"
   tipos = subprocess.run(["git", "cat-file", "--batch-check"], input=entrada, capture_output=True, check=True)
   blobs = [linha.split()[0] for linha in tipos.stdout.decode().splitlines() if linha.split()[1:2] == ["blob"]]
   for sha in blobs:
      caminho = caminhos[sha]
      if ARQUIVOS_PROIBIDOS.search(caminho):
         achados.append(f"arquivo proibido versionado: {caminho}")
      conteudo = subprocess.run(["git", "cat-file", "-p", sha], capture_output=True, check=True).stdout
      procurar(conteudo, f"{caminho} (blob {sha[:10]})", ambiente, achados)
   return len(blobs)


def varrer_zip(arquivo, ambiente, achados):
   entradas = 0
   with zipfile.ZipFile(arquivo) as pacote:
      for item in pacote.infolist():
         if item.is_dir():
            continue
         entradas += 1
         if ARQUIVOS_PROIBIDOS.search(item.filename):
            achados.append(f"arquivo proibido no pacote: {arquivo}!{item.filename}")
         conteudo = pacote.read(item)
         procurar(conteudo, f"{arquivo}!{item.filename}", ambiente, achados)
         if item.filename.lower().endswith((".jar", ".zip")):
            try:
               with zipfile.ZipFile(io.BytesIO(conteudo)) as interno:
                  for sub in interno.infolist():
                     if not sub.is_dir():
                        procurar(interno.read(sub), f"{arquivo}!{item.filename}!{sub.filename}", ambiente, achados)
            except zipfile.BadZipFile:
               achados.append(f"pacote interno ilegível (conferir à mão): {arquivo}!{item.filename}")
   return entradas


def main(argumentos):
   pacotes = []
   i = 0
   while i < len(argumentos):
      if argumentos[i] == "--zip" and i + 1 < len(argumentos):
         pacotes.append(argumentos[i + 1])
         i += 2
      else:
         print(__doc__)
         return 2
   ambiente = segredos_do_ambiente()
   achados = []
   blobs = varrer_historico(ambiente, achados)
   print(f"Histórico do Git: {blobs} blobs (todas as versões de todos os arquivos).")
   for pacote in pacotes:
      if not os.path.isfile(pacote):
         print(f"Aviso: pacote não encontrado, pulado: {pacote}")
         continue
      print(f"Pacote {pacote}: {varrer_zip(pacote, ambiente, achados)} arquivos.")
   print(f"Variáveis de ambiente com cara de segredo conferidas: {', '.join(sorted(ambiente)) or 'nenhuma'}.")
   if achados:
      print(f"ACHADOS ({len(achados)}):")
      for achado in sorted(set(achados)):
         print("   " + achado)
      return 1
   print("Nenhum segredo encontrado.")
   return 0


if __name__ == "__main__":
   sys.exit(main(sys.argv[1:]))
