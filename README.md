# Legenda de Vídeo
Capta o áudio que está tocando no celular (vídeo/qualquer app) e transcreve para texto (pt-BR).

## Passos
1. Suba esta pasta num repositório do GitHub (branch `main`). A aba **Actions** gera o APK em *Artifacts*.
2. Worker: `cd worker && npx wrangler deploy` (ou cole `index.js` no painel da Cloudflare e adicione o binding **AI** com nome `AI`). Copie a URL do Worker.
3. Instale o APK, cole a URL do Worker, toque em **Iniciar captura** e aceite as permissões. Abra o vídeo.

## Limites
- Android 10+. Apps que bloqueiam captura de áudio (alguns streamings/DRM) aparecem como silêncio.
- Trechos de 8 s: o texto chega com ~10 s de atraso.
