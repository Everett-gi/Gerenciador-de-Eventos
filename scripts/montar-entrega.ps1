<#
.SYNOPSIS
   Monta o pacote de entrega do Gerenciador de Eventos (PowerShell).

.DESCRIPTION
   1. Roda "mvn clean verify" (pule com -SemTestes) e, com -ComInstalador, "mvn -Pinstalador package".
   2. Copia o código-fonte limpo com "git archive HEAD" (só o que está commitado: sem target/,
      sem banco, sem segredos) para entrega/codigo-fonte/.
   3. Leva para o pacote só o instalador do Windows (.msi). O .deb fica de fora para o .zip caber
      no limite de 40-50 MB da entrega; quem usa Linux gera o .deb pelo código (mvn -Pinstalador package).
      Um .deb que já esteja em entrega/instalador/ continua no disco, mas não entra no .zip.
   4. Copia docs/distribuicao/LEIA-ME-PRIMEIRO.txt para entrega/.
   5. Compacta em GerenciadorEventos-entrega-<versão>.zip, na raiz do projeto (ignorado pelo git),
      e avisa se o tamanho sair da faixa de 40-50 MB.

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

Write-Host '=== instalador (so o .msi; o .deb fica fora do pacote) ===' -ForegroundColor Cyan
foreach ($gerado in Get-ChildItem -Path 'target/instalador' -Filter '*.msi' -File -ErrorAction SilentlyContinue)
{
   Copy-Item -Force $gerado.FullName $instalador
   Write-Host "   copiado: $($gerado.Name)"
}
$msis = @(Get-ChildItem -Path $instalador -Filter '*.msi' -File)
if ($msis.Count -eq 0)
{
   Write-Host 'Aviso: nenhum .msi em entrega/instalador (rode com -ComInstalador).' -ForegroundColor Yellow
}
foreach ($item in $msis)
{
   Write-Host ("   no pacote: {0} ({1:N1} MB)" -f $item.Name, ($item.Length / 1MB))
}
foreach ($item in Get-ChildItem -Path $instalador -File | Where-Object { $_.Extension -ne '.msi' })
{
   Write-Host "   fora do pacote: $($item.Name)"
}

Copy-Item -Force (Join-Path $raiz 'docs/distribuicao/LEIA-ME-PRIMEIRO.txt') $entrega

Write-Host '=== compactando ===' -ForegroundColor Cyan
$zip = Join-Path $raiz "GerenciadorEventos-entrega-$versao.zip"
if (Test-Path $zip)
{
   Remove-Item -Force $zip
}
# Entram so codigo-fonte/, o LEIA-ME e os .msi de instalador/. Os nomes dentro do .zip usam "/"
# para abrir certo em qualquer sistema (o Compress-Archive do PowerShell 5.1 grava "\").
$arquivos = @()
$arquivos += Get-ChildItem -Path $codigo -Recurse -File -Force
$arquivos += Get-Item (Join-Path $entrega 'LEIA-ME-PRIMEIRO.txt')
$arquivos += $msis
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$pacote = [System.IO.Compression.ZipFile]::Open($zip, [System.IO.Compression.ZipArchiveMode]::Create)
try
{
   foreach ($arquivo in $arquivos)
   {
      $nome = $arquivo.FullName.Substring($entrega.Length + 1).Replace('\', '/')
      [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
         $pacote, $arquivo.FullName, $nome, [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
   }
}
finally
{
   $pacote.Dispose()
}

$tamanho = (Get-Item $zip).Length
Write-Host ("Pacote pronto: {0} ({1:N1} MB)" -f $zip, ($tamanho / 1MB)) -ForegroundColor Green
if ($tamanho -gt 50MB)
{
   Write-Host 'Aviso: o pacote passou de 50 MB (limite da entrega: 40-50 MB).' -ForegroundColor Yellow
}
elseif ($tamanho -lt 40MB)
{
   Write-Host 'Aviso: o pacote tem menos de 40 MB; confira se o .msi entrou (limite da entrega: 40-50 MB).' -ForegroundColor Yellow
}
exit 0
