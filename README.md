# FrostHome 5.0

## Novidades da 5.0
- **APK release otimizado (R8)**: menor, mais rápido e sem modo de depuração. O GitHub Actions agora gera `app-release.apk`.
- **Baseline Profile + ProfileInstaller**: o Android pré-compila as partes mais usadas (gaveta, pastas, páginas, animações) logo após instalar.
- **Relatório de erros**: se a launcher travar, o erro fica em Ajustes → Sistema e permissões → Relatório de erros (copiar/compartilhar).

# FrostHome 4.9

## Novidades da 4.9
- Pastas muito mais leves: em vez de desfocar a tela inteira a cada quadro, a launcher tira uma "foto" da tela ao tocar na pasta, desfoca uma única vez e só faz essa imagem aparecer/sumir. A animação de abrir/fechar passa a mexer só em transparência.

# FrostHome 4.8

## Novidades da 4.8
- Desbloqueio: a launcher não desenha mais uma cópia própria do papel de parede (só quando o efeito "Ao inclinar" está ligado, e aí ela aparece depois da transição do sistema). A troca do wallpaper de bloqueio para o da tela inicial fica a cargo do sistema, como em qualquer launcher.
- Pastas abrem/fecham mais leves: desfoque em passos maiores, nada é redesenhado à toa durante a animação e a tela de trás não é processada quando não aparece.
- Gaveta rola mais suave: ícones de pasta sem shader, nomes sem sombra, contadores só quando existem e sem redesenhar o fundo a cada quadro.

# FrostHome 4.7

## Novidades da 4.7
- "Mover para a pasta" agora rola e mostra todas as pastas.
- Liquid Glass: pastas, menus, cards e a lista de widgets não refratam mais o papel de parede (mostram o que está de fato atrás) — sem o pedaço do wallpaper cortando a pasta e sem o fundo "se mexendo" na aba de widgets.
- Tom do vidro (Claro/Escuro) e intensidade, valendo para Vidro fosco e Desfoque (Ajustes → Aparência).

# FrostHome 4.6

## Novidades da 4.6
- Estilo **Sólido substituído por Desfoque**: painéis com o fundo desfocado e véu claro ou escuro, com densidade ajustável (Ajustes → Aparência). Também disponível para o dock.
- Widgets mantêm o próprio formato e fundo (inclusive transparente, como os da Samsung) — sem recorte quadrado.
- Pastas: botão "+" para adicionar apps; a lista só mostra apps que ainda não estão em nenhuma pasta.

# FrostHome 4.5

## Novidades da 4.5
- Widgets da Samsung (e outros de Android 12+): a tela de configuração opcional não é mais aberta; se a configuração for cancelada mas o widget funcionar sem ela, ele entra assim mesmo.
- Mensagens claras quando o sistema bloqueia um widget; a launcher vai até a página onde o widget foi colocado.

# FrostHome 4.4

## Novidades da 4.4
- A animação de abrir app não usa mais um círculo de cor sólida (que virava uma faixa branca em ícones claros). Agora a tela inicial desfoca e um véu translúcido claro ou escuro cresce do ícone, com borda suave. Cor e densidade ajustáveis em Ajustes → Tela inicial → Animações.

# FrostHome 4.3

## Novidades da 4.3
- **Feed do Google** à esquerda (ou Página Hoje, ou nada) — Ajustes → Tela inicial. Usa o protocolo padrão das launchers; o Google só libera para launchers autorizadas, então pode ser preciso um app "ponte" (bridge) do feed.
- **Novas transições**: Pilha, Rotação, Sanfona, Tablet (além das anteriores) e **ícones em onda** ao trocar de página.
- **Animações ao abrir app**: Padrão do sistema, Crescer do ícone, Revelar do ícone, Líquida. **Ao voltar**: Assentar, Aproximar, Subir, Nenhuma.
- **Mais fluida**: usa a taxa máxima da tela (90/120 Hz) e encaixe de página mais macio.

# FrostHome 4.2

## Novidades da 4.2
- Desfoque dos apps da tela inicial ao abrir a gaveta, com intensidade ajustável (Ajustes → Aparência).
- Ao abrir uma pasta, tudo atrás desfoca e só a pasta fica nítida (intensidade ajustável).
- Precisa de Android 12+; em versões anteriores a tela apenas escurece.

# FrostHome 4.1

## Novidades da 4.1
- Desbloqueio mais rápido: sem animação extra ao desbloquear, janela não translúcida e o fundo do Liquid Glass não pisca mais ao trocar do papel de parede de bloqueio.
- Segurar um ícone abre um card pequeno colado a ele (ações rápidas, notificações, atalhos e opções).
- Segurar um widget abre o card em cima do próprio widget (Redimensionar, Configurar, Remover).
- Tela infinita (da última página para a primeira).
- Dock: altura e largura ajustáveis.
- Transparência do vidro: Baixa, Média ou Alta.

# FrostHome 4.0

## Novidades da 4.0
- **Tela inicial em páginas com posição livre**: ícones e widgets em qualquer célula; segure e arraste; encoste na borda para trocar/criar página. Transições: Padrão, Cubo, Carrossel, Profundidade, Zoom, Virar.
- **Arrastar da gaveta (ou do dock) direto para a tela inicial**, e da tela inicial para o dock. Soltar um app sobre outro cria pasta também na tela inicial.
- **Página Hoje** (à esquerda): clima, agenda, lembretes, notificações recentes, tempo de tela e modo foco.
- **Gaveta**: abas automáticas e personalizadas, apps ocultos (com digital), sugestões dos mais usados, busca universal (apps, contas, contatos, ajustes do sistema, web, Play Store). Sem contorno nas laterais/topo e com degradê suave no topo da lista.
- **Ícones**: editar nome/ícone de cada app (pacote de ícones ou imagem da galeria), animação líquida ao abrir, prévia das notificações ao segurar, atalhos do app (Nova conversa etc.), deslizar para cima no ícone (opcional).
- **Gestos configuráveis**: dois dedos para cima/baixo, pinça, toque duplo, deslizar no dock — cada um com a ação que você quiser (inclusive abrir um app).
- **Liquid Glass reage ao toque**, **profundidade do papel de parede** (páginas e inclinação), **widgets redimensionáveis por células**.
- **Backup e temas** (exportar/importar .json), **modo foco** com horário, **tempo de uso** por app.
- **Ajustes reorganizados** em categorias.

# FrostHome 3.0

## Novidades da 3.0
- **Liquid Glass** (Android 13+): refração real nas bordas, fosco ajustável (de vidro limpo a totalmente fosco), brilho da borda, escurecimento e dispersão de cor. Predefinições Limpo / Equilibrado / Fosco.
  - Para refratar, a launcher precisa do papel de parede: escolha a imagem em Ajustes → Liquid Glass → "Escolher papel de parede" (também vira o papel de parede do sistema) ou permita "Ler o atual".
- **Pastas arrastando**: na gaveta, segure um app, arraste e pare em cima de outro app (ou de uma pasta). Quando ele destacar, solte.
- **Dock personalizável**: Vidro, Liquid Glass, Sólido ou Transparente; Flutuante, Pílula ou Barra inteira; 4 a 7 apps, arredondamento, tamanho dos ícones e nomes.
- **Widgets**: agora lista todos os provedores do aparelho (inclui apps sem ícone e perfil de trabalho), carrega em segundo plano e as prévias têm cache.
- **Mais rápida**: molas mais firmes, entrada em cascata na gaveta, ícones assentando ao voltar para a tela inicial.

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
