#!/usr/bin/env bash
# Gera src/main/resources/demo/formatura-video.mp4 (6 s, 640x360, 25 fps) com o ffmpeg.
# Uso: ./scripts/gerar-video-demo.sh
set -euo pipefail

if ! command -v ffmpeg >/dev/null 2>&1; then
   echo "ERRO: ffmpeg nao encontrado no PATH. Instale-o (ex.: sudo apt install ffmpeg)." >&2
   exit 1
fi

raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
pasta="$raiz/src/main/resources/demo"
mkdir -p "$pasta"
saida="$pasta/formatura-video.mp4"

fonte="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
filtro="drawtext=fontfile='$fonte':text='Gerenciador de Eventos':fontcolor=white:fontsize=44:x=(w-text_w)/2:y=(h/2)-50,"
filtro+="drawtext=fontfile='$fonte':text='vídeo de demonstração':fontcolor=white@0.85:fontsize=26:x=(w-text_w)/2:y=(h/2)+20,"
filtro+="format=yuv420p"

ffmpeg -y -hide_banner -loglevel error \
   -f lavfi -i "gradients=s=640x360:r=25:d=6:c0=4F46E5:c1=7C3AED:speed=0.03" \
   -f lavfi -i "sine=frequency=440:sample_rate=44100:duration=6" \
   -vf "$filtro" -af "volume=0.1" -t 6 \
   -c:v libx264 -pix_fmt yuv420p -preset slow -crf 28 \
   -c:a aac -b:a 96k -movflags +faststart \
   "$saida"

echo "Gerado: $saida"
