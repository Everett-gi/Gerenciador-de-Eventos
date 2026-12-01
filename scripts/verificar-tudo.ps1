<#
.SYNOPSIS
   Verificação completa do Gerenciador de Eventos (PowerShell).

.DESCRIPTION
   Roda em sequência, parando na primeira falha:
     1. mvn clean verify          (unitários + integração + JaCoCo)
     2. mvn verify -Pe2e          (E2E pela interface; precisa de tela; pule com -SemE2E)
     3. mvn verify -Pseguranca    (SpotBugs + FindSecBugs; Dependency-Check se NVD_API_KEY existir)
     4. python scripts/seguranca/verificar-dependencias-osv.py   (pulado, com aviso, se não houver Python)
     5. python scripts/seguranca/varrer-segredos.py --zip target/gerenciador-eventos.jar   (histórico do Git + JAR)
   Os relatórios são copiados para docs/relatorios/ (testes, cobertura, seguranca).

.PARAMETER SemE2E
   Não executa a etapa 2 (útil sem tela, em servidor ou enquanto outra pessoa usa o mouse).

.EXAMPLE
   powershell -ExecutionPolicy Bypass -File scripts/verificar-tudo.ps1 -SemE2E
#>
param(
   [switch]$SemE2E
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

$destino = Join-Path $raiz 'docs/relatorios'
$resumo = New-Object System.Collections.Generic.List[string]

function Copiar-Pasta
{
   param([string]$Origem, [string]$Destino)
   if (Test-Path $Origem)
   {
      New-Item -ItemType Directory -Force -Path $Destino | Out-Null
      Copy-Item -Path (Join-Path $Origem '*') -Destination $Destino -Recurse -Force
      Write-Host "   copiado: $Origem -> $Destino"
   }
   else
   {
      Write-Host "   (nao encontrado, nada a copiar: $Origem)"
   }
}

function Copiar-Arquivo
{
   param([string]$Origem, [string]$Destino)
   if (Test-Path $Origem)
   {
      New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Destino) | Out-Null
      Copy-Item -Path $Origem -Destination $Destino -Force
      Write-Host "   copiado: $Origem -> $Destino"
   }
}

function Copiar-RelatoriosDeTestes
{
   Copiar-Pasta 'target/surefire-reports' (Join-Path $destino 'testes/surefire')
   Copiar-Pasta 'target/failsafe-reports' (Join-Path $destino 'testes/failsafe')
   Copiar-Pasta 'target/failsafe-reports-e2e' (Join-Path $destino 'testes/failsafe-e2e')
}

function Executar-Etapa
{
   param([string]$Nome, [scriptblock]$Comando)
   Write-Host ''
   Write-Host "=== ETAPA: $Nome ===" -ForegroundColor Cyan
   & $Comando
   $codigo = $LASTEXITCODE
   if ($codigo -ne 0)
   {
      Write-Host ''
      Write-Host "FALHOU na etapa: $Nome (codigo de saida $codigo)" -ForegroundColor Red
      Write-Host 'Veja os relatorios em target/ (skill diagnostico-falhas).'
      exit $codigo
   }
   $resumo.Add("OK  $Nome")
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue))
{
   Write-Host 'Maven (mvn) nao encontrado no PATH.' -ForegroundColor Red
   exit 1
}

# 1. Unitários + integração + cobertura (sem tela)
Executar-Etapa 'mvn clean verify' { mvn clean verify }
Copiar-RelatoriosDeTestes
Copiar-Pasta 'target/site/jacoco' (Join-Path $destino 'cobertura/sem-e2e')
Copiar-Pasta 'target/site/jacoco' (Join-Path $destino 'cobertura')

# 2. E2E pela interface (a cobertura passa a incluir a view)
if ($SemE2E)
{
   Write-Host ''
   Write-Host 'AVISO: etapa E2E pulada (-SemE2E); a cobertura da interface nao foi medida.' -ForegroundColor Yellow
   $resumo.Add('--  mvn verify -Pe2e (pulada por -SemE2E)')
}
else
{
   Executar-Etapa 'mvn verify -Pe2e (precisa de tela; nao mexa no mouse)' { mvn verify -Pe2e }
   Copiar-RelatoriosDeTestes
   Copiar-Pasta 'target/site/jacoco' (Join-Path $destino 'cobertura')
}

# 3. Segurança: SpotBugs + FindSecBugs (+ Dependency-Check se NVD_API_KEY existir)
if (-not $env:NVD_API_KEY)
{
   Write-Host ''
   Write-Host 'AVISO: NVD_API_KEY nao definida; o Dependency-Check sera pulado (a OSV cobre as dependencias).' -ForegroundColor Yellow
}
Executar-Etapa 'mvn verify -Pseguranca' { mvn verify -Pseguranca }
Copiar-Arquivo 'target/spotbugsXml.xml' (Join-Path $destino 'seguranca/spotbugs.xml')
Copiar-Arquivo 'target/dependency-check-report.html' (Join-Path $destino 'seguranca/dependency-check-report.html')
Copiar-Arquivo 'target/dependency-check-report.json' (Join-Path $destino 'seguranca/dependency-check-report.json')

# 4. Dependências na base OSV.dev (sem chave)
$python = Get-Command python -ErrorAction SilentlyContinue
if (-not $python) { $python = Get-Command python3 -ErrorAction SilentlyContinue }
if (-not $python)
{
   Write-Host ''
   Write-Host 'AVISO: Python nao encontrado; verificacao OSV pulada.' -ForegroundColor Yellow
   $resumo.Add('--  verificar-dependencias-osv.py (pulada: sem Python)')
}
else
{
   $caminhoPython = $python.Source
   Executar-Etapa 'verificar-dependencias-osv.py' { & $caminhoPython 'scripts/seguranca/verificar-dependencias-osv.py' }
   # 5. Segredos no histórico inteiro do Git e no JAR gerado
   Executar-Etapa 'varrer-segredos.py' { & $caminhoPython 'scripts/seguranca/varrer-segredos.py' '--zip' 'target/gerenciador-eventos.jar' }
}

Write-Host ''
Write-Host '=== RESUMO ===' -ForegroundColor Green
$resumo | ForEach-Object { Write-Host $_ }
Write-Host "Relatorios em: $destino"
Write-Host 'Verificacao concluida com sucesso.' -ForegroundColor Green
exit 0
