# Recursos visuais e de demonstração

Logo, ícones, splash, ícone do instalador e mídias de demonstração são gerados por script, a partir da raiz do repositório.

## Regenerar

```
java scripts/GerarRecursos.java
```

Requer apenas o JDK 21 (java.awt e javax.imageio). Gera:

- `src/main/resources/imagens/`: `logo.png`, `icone-16..256.png`, `splash.png`
- `src/main/instalador/`: `icone.ico` (16 a 256 px, entradas PNG) e `icone.png` (256 px, para o .deb)
- `src/main/resources/demo/`: `formatura-1.jpg`, `formatura-2.png`, `paraty-1.jpg`, `paraty-2.jpg`, `aniversario-1.png`

O vídeo de demonstração (`src/main/resources/demo/formatura-video.mp4`) usa o ffmpeg:

```
pwsh -File scripts/gerar-video-demo.ps1     # Windows (ou: powershell -File ...)
./scripts/gerar-video-demo.sh               # Linux
```

Os scripts terminam com erro claro se o ffmpeg não estiver no PATH.

## Licença

Todos os arquivos foram criados para este projeto, de forma procedural (código Java e ffmpeg), sem fotos, ícones, fontes embutidas ou qualquer outro material de terceiros. Podem ser usados, modificados e redistribuídos livremente com o projeto.
