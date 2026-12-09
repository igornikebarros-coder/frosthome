# FrostHome 2.0

Launcher Android em Kotlin + Jetpack Compose, com estilo **Vidro fosco** ou **Sólido** (você escolhe).

## Novidades da 2.0
- **Tela de Ajustes própria**, em tela cheia, no Material 3 (sem vidro), acompanha modo claro/escuro.
- **Estilo da interface**: Vidro fosco ou Sólido.
- **Material You**: cores tiradas do papel de parede (Android 12+) ou cor fixa (azul, roxo, verde, rosa, laranja).
- **Pacotes de ícones da Play Store** (formato ADW/Nova/Apex/GO/Lawnchair). Apps que o pacote não cobre recebem o fundo/máscara do pacote.
- **Formato dos ícones** (círculo, squircle, quadrado arredondado, gota) e **ícones temáticos Material You** (Android 13+).
- **Notificações**: contador em cada ícone (número ou ponto) e tela de estatísticas com quantas notificações cada app enviou (hoje e total).
- **Widgets**:
  - segure um widget → Redimensionar (largura **e** altura pela alça do canto), Configurar, Mover, Remover;
  - largura em %, então dá para deixar dois widgets lado a lado;
  - o widget recebe o tamanho real (corrige layouts errados);
  - lista de widgets agrupada por app, com prévia e busca; inclui widgets do perfil de trabalho.
- **Pastas**: 6 estilos de ícone (Grade 2×2, Grade 3×3, Leque, Linha, Destaque, Só o 1º app), 4 jeitos de abrir (expandir do ícone, janela central, painel inferior, tela cheia), colunas, largura e altura ajustáveis.
- **Mais fluida**: apps abrem crescendo a partir do ícone, reordenar não redesenha todos os ícones, ícones carregam em paralelo.

## Gerar o APK (GitHub Actions)
1. Envie todos os arquivos para o repositório (incluindo `.github/` e `app/frosthome-debug.jks`).
2. **Actions → Build APK** → baixe o artefato **FrostHome-apk**.
3. Instale por cima da versão anterior (mesma chave, seus dados ficam).

## Permissões opcionais
- **Acesso a notificações**: Ajustes → Notificações → Acesso às notificações.
- **Bloquear com toque duplo**: Ajustes → Gestos → Permissão de gestos.
