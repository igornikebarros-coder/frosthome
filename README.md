# FrostHome

Launcher Android em vidro fosco, feita em Kotlin + Jetpack Compose.

## Recursos
- **Tela inicial** com relógio/data (toque abre os alarmes), widgets de outros apps e grade de apps reordenável.
- **Dock** de vidro com até 5 apps (arraste para reordenar).
- **Gaveta de apps**: deslize para cima para abrir, segue o dedo e fecha puxando para baixo.
  - Busca (ignora acentos; Enter abre o primeiro resultado).
  - **Arraste para reorganizar** a ordem dos apps (segure e arraste).
  - **Pastas**: crie a partir de um app ou selecionando vários. Os apps que entram na pasta **saem da lista da gaveta** automaticamente; ao tirar da pasta, voltam.
  - 6 formatos de pasta (Círculo, Squircle, Quadrado, Gota, Hexágono, Flor) e 3 estilos de ícone (Grade 2×2, Grade 3×3, Pilha).
- **Gestos**: deslizar para cima (gaveta), para baixo (notificações ou busca), toque duplo (bloquear tela), segurar no vazio (menu).
- **Desfoque real do papel de parede** no Android 12+ enquanto a gaveta/pastas abrem.
- Animações com mola em tudo: abrir gaveta, pastas, menus, reordenação e toque nos ícones.

## Gerar o APK (GitHub Actions)
1. Crie um repositório novo no GitHub e envie todos os arquivos desta pasta (incluindo `.github/` e `app/frosthome-debug.jks`).
2. Vá em **Actions** → **Build APK**. Ele roda sozinho a cada push (ou clique em *Run workflow*).
3. Ao terminar, baixe o artefato **FrostHome-apk** e instale o `.apk`.
4. Pressione Home e escolha **FrostHome** → **Sempre**.

A chave `frosthome-debug.jks` é fixa, então cada APK novo instala por cima do anterior sem perder pastas e ajustes.

## Primeiro uso
- Para o **toque duplo bloquear a tela**: Ajustes → *Ativar gestos* → ative "FrostHome gestos" em Acessibilidade.
- Para colocar apps na tela inicial/dock: na gaveta, segure o app → *Adicionar à tela inicial* / *Adicionar ao dock*.
