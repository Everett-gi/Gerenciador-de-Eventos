# Gera src/main/resources/demo/formatura-video.mp4 (6 s, 640x360, 25 fps) com o ffmpeg.
# Uso: pwsh -File scripts/gerar-video-demo.ps1   (ou powershell -File ...)
$ErrorActionPreference = 'Stop'

$ffmpeg = Get-Command ffmpeg -ErrorAction SilentlyContinue
if (-not $ffmpeg) {
    Write-Error 'ffmpeg nao encontrado no PATH. Instale-o (winget install Gyan.FFmpeg) e abra um novo terminal.'
    exit 1
}

$raiz = Split-Path -Parent $PSScriptRoot
$pasta = Join-Path $raiz 'src/main/resources/demo'
New-Item -ItemType Directory -Force -Path $pasta | Out-Null
$saida = Join-Path $pasta 'formatura-video.mp4'

# Acentos montados por codigo para nao depender da codificacao deste arquivo.
$i = [char]0x00ed
$c = [char]0x00e7
$a = [char]0x00e3
$subtitulo = "v${i}deo de demonstra${c}${a}o"

$fonte = 'C\:/Windows/Fonts/arial.ttf'
$filtro = "drawtext=fontfile='$fonte':text='Gerenciador de Eventos':fontcolor=white:fontsize=44:x=(w-text_w)/2:y=(h/2)-50," +
          "drawtext=fontfile='$fonte':text='${subtitulo}':fontcolor=white@0.85:fontsize=26:x=(w-text_w)/2:y=(h/2)+20," +
          'format=yuv420p'

$argumentos = @(
    '-y', '-hide_banner', '-loglevel', 'error',
    '-f', 'lavfi', '-i', 'gradients=s=640x360:r=25:d=6:c0=4F46E5:c1=7C3AED:speed=0.03',
    '-f', 'lavfi', '-i', 'sine=frequency=440:sample_rate=44100:duration=6',
    '-vf', $filtro,
    '-af', 'volume=0.1',
    '-t', '6',
    '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-preset', 'slow', '-crf', '28',
    '-c:a', 'aac', '-b:a', '96k',
    '-movflags', '+faststart',
    $saida
)
& $ffmpeg.Source @argumentos
if ($LASTEXITCODE -ne 0) {
    Write-Error "ffmpeg falhou (codigo $LASTEXITCODE)."
    exit $LASTEXITCODE
}
Write-Host "Gerado: $saida"
