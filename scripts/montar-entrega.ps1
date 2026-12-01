<#
.SYNOPSIS
   Monta o pacote de entrega do Gerenciador de Eventos (PowerShell).

.DESCRIPTION
   1. Roda "mvn clean verify" (pule com -SemTestes) e, com -ComInstalador, "mvn -Pinstalador package".
   2. Copia o código-fonte limpo com "git archive HEAD" (só o que está commitado: sem target/,
      sem banco, sem segredos) para entrega/codigo-fonte/.
   3. Copia os instaladores de target/instalador/ para entrega/instalador/ (o .deb só sai de
      um Linux: copie-o para entrega/instalador/ antes; o script mantém o que já estiver lá).
   4. Copia docs/distribuicao/LEIA-ME-PRIMEIRO.txt para entrega/.
   5. Compacta tudo em GerenciadorEventos-entrega-<versão>.zip, na raiz do projeto (ignorado pelo git).

.PARAMETER SemTestes
   Não roda "mvn clean verify" (use só se acabou de rodar).

.PARAMETER ComInstalador
   Também gera o .msi com "mvn -Pinstalador package" (exige o WiX Toolset 3.x no PATH).

.EXAMPLE
   powershell -ExecutionPolicy Bypass -File scripts/montar-entrega.ps1 -ComInstalador
#>
param(
   [switch]$SemTestes,
   [switch]$ComInstalador
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

function Executar-Maven
{
   param([string[]]$Argumentos)
   if (Get-Command mvn -ErrorAction SilentlyContinue)
   {
      & mvn @Argumentos
   }
   else
   {
      & (Join-Path $raiz 'mvnw.cmd') @Argumentos
   }
   if ($LASTEXITCODE -ne 0)
   {
      Write-Host "FALHOU: mvn $($Argumentos -join ' ') (codigo $LASTEXITCODE). Pacote nao montado." -ForegroundColor Red
      exit $LASTEXITCODE
   }
}

$pom = Get-Content -Raw -Encoding UTF8 'pom.xml'
if ($pom -notmatch '<artifactId>gerenciador-eventos</artifactId>\s*<version>([^<]+)</version>')
{
   Write-Host 'Versao nao encontrada no pom.xml.' -ForegroundColor Red
   exit 1
}
$versao = $Matches[1]

if (-not (Get-Command git -ErrorAction SilentlyContinue))
{
   Write-Host 'git nao encontrado no PATH (necessario para copiar o codigo-fonte limpo).' -ForegroundColor Red
   exit 1
}
$pendentes = git status --porcelain --untracked-files=no
if ($pendentes)
{
   Write-Host 'Aviso: ha alteracoes nao commitadas; o codigo-fonte do pacote sai do ultimo commit (HEAD).' -ForegroundColor Yellow
}

if (-not $SemTestes)
{
   Write-Host '=== mvn clean verify ===' -ForegroundColor Cyan
   Executar-Maven @('-B', 'clean', 'verify')
}
if ($ComInstalador)
{
   Write-Host '=== mvn -Pinstalador package ===' -ForegroundColor Cyan
   Executar-Maven @('-B', '-Pinstalador', 'package', '-DskipTests')
}

$entrega = Join-Path $raiz 'entrega'
$codigo = Join-Path $entrega 'codigo-fonte'
$instalador = Join-Path $entrega 'instalador'
if (Test-Path $codigo)
{
   Remove-Item -Recurse -Force $codigo
}
New-Item -ItemType Directory -Force -Path $codigo, $instalador | Out-Null

Write-Host '=== codigo-fonte (git archive HEAD) ===' -ForegroundColor Cyan
$arquivoFonte = Join-Path $entrega 'codigo-fonte.zip'
git archive --format=zip -o $arquivoFonte HEAD
if ($LASTEXITCODE -ne 0)
{
   Write-Host 'git archive falhou.' -ForegroundColor Red
   exit 1
}
Expand-Archive -Path $arquivoFonte -DestinationPath $codigo -Force
Remove-Item -Force $arquivoFonte

Write-Host '=== instaladores ===' -ForegroundColor Cyan
foreach ($gerado in Get-ChildItem -Path 'target/instalador' -Include '*.msi', '*.deb' -Recurse -ErrorAction SilentlyContinue)
{
   Copy-Item -Force $gerado.FullName $instalador
   Write-Host "   copiado: $($gerado.Name)"
}
$instaladores = Get-ChildItem -Path $instalador -File | Where-Object { $_.Extension -in '.msi', '.deb' }
if (-not $instaladores)
{
   Write-Host 'Aviso: nenhum instalador em entrega/instalador (rode com -ComInstalador; o .deb vem do Linux).' -ForegroundColor Yellow
}
foreach ($item in $instaladores)
{
   Write-Host ("   {0} ({1:N1} MB)" -f $item.Name, ($item.Length / 1MB))
}

Copy-Item -Force (Join-Path $raiz 'docs/distribuicao/LEIA-ME-PRIMEIRO.txt') $entrega

Write-Host '=== compactando ===' -ForegroundColor Cyan
$zip = Join-Path $raiz "GerenciadorEventos-entrega-$versao.zip"
if (Test-Path $zip)
{
   Remove-Item -Force $zip
}
Compress-Archive -Path (Join-Path $entrega '*') -DestinationPath $zip -CompressionLevel Optimal
Write-Host ("Pacote pronto: {0} ({1:N1} MB)" -f $zip, ((Get-Item $zip).Length / 1MB)) -ForegroundColor Green
exit 0
