package com.igor.frosthome.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.remember
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.BadgeStyle
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.Ids

/**
 * Tudo que um ícone precisa para se desenhar. Fica separado da lista/ordem,
 * então reordenar não faz todos os ícones se redesenharem (mais fluido).
 */
@Immutable
data class TileEnv(
    val apps: Map<String, AppInfo>,
    val folders: Map<String, Folder>,
    val badges: Map<String, Int>,
    val badgeStyle: BadgeStyle,
    /** Apps bloqueados pelo modo foco (aparecem apagados com cadeado). */
    val locked: Set<String> = emptySet(),
    /** Apps que pedem digital para abrir (cadeado pequeno). */
    val privateApps: Set<String> = emptySet(),
    /** Apps em pares. */
    val pairs: Map<String, Pair<String, String>> = emptyMap(),
    val folderNames: com.igor.frosthome.data.FolderNames = com.igor.frosthome.data.FolderNames.Follow,
    val folderScale: Float = 1f,
    val folderBg: com.igor.frosthome.data.FolderBg = com.igor.frosthome.data.FolderBg.Glass,
) {
    fun badgeForApp(app: AppInfo): Int = badges[app.packageName] ?: 0
    fun badgeForFolder(f: Folder): Int =
        f.apps.mapNotNull { apps[it]?.packageName }.distinct().sumOf { badges[it] ?: 0 }
}

/** Desenha um item (app ou pasta) a partir do ID. */
@Composable
fun ItemTile(
    id: String,
    env: TileEnv,
    iconSize: Dp,
    showLabel: Boolean,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    /** Sem espaço extra em cima (dock): o ícone fica centralizado. */
    compact: Boolean = false,
) {
    val pad = if (compact) Modifier.padding(start = 7.dp, end = 7.dp, top = 9.dp, bottom = 3.dp) else Modifier.padding(top = 7.dp, end = 4.dp, start = 4.dp)
    if (Ids.isShortcut(id)) {
        // Atalho de app fixado: ícone do atalho com o ícone do app pequeno no canto
        val context = androidx.compose.ui.platform.LocalContext.current
        val app = env.apps[Ids.shortcutApp(id)] ?: return
        val sc by androidx.compose.runtime.produceState(com.igor.frosthome.system.Shortcuts.pinned[id], id, app) {
            if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.igor.frosthome.system.Shortcuts.resolve(context, id, env.apps)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(pad.size(iconSize)) {
                val ic = sc?.icon
                if (ic != null) Image(ic, null, Modifier.fillMaxSize().clip(RoundedCornerShape(28)))
                else Image(app.icon, null, Modifier.fillMaxSize().then(frameModifier()))
                Image(app.icon, null, Modifier.size(iconSize * 0.4f).align(Alignment.BottomEnd).offset(3.dp, 3.dp))
            }
            if (showLabel) Label(sc?.label ?: app.label, compact)
        }
        return
    }
    if (Ids.isPair(id)) {
        val pair = env.pairs[Ids.raw(id)] ?: return
        val a = env.apps[pair.first] ?: return
        val b = env.apps[pair.second] ?: return
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(pad) { PairIcon(a, b, iconSize) }
            if (showLabel) Label("${a.label.take(8)} | ${b.label.take(8)}", compact)
        }
        return
    }
    if (Ids.isFolder(id)) {
        val folder = env.folders[Ids.raw(id)] ?: return
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            // Mesma caixa do ícone de um app: o tamanho da pasta muda por dentro, sem desalinhar a grade
            Box(pad.size(iconSize), contentAlignment = Alignment.Center) {
                FolderIcon(folder, env.apps, iconSize * env.folderScale, env.folderBg)
                Badge(env.badgeForFolder(folder), env.badgeStyle, Modifier.align(badgeAlign(env.badgeStyle)), iconSize)
            }
            val named = when (env.folderNames) {
                com.igor.frosthome.data.FolderNames.Always -> true
                com.igor.frosthome.data.FolderNames.Never -> false
                com.igor.frosthome.data.FolderNames.Follow -> showLabel
            }
            if (named) Label(folder.name.ifBlank { "Pasta" }, compact)
        }
    } else {
        val app = env.apps[Ids.raw(id)] ?: return
        AppTile(
            app, iconSize, showLabel, selected, selectionMode, env.badgeForApp(app), env.badgeStyle,
            locked = app.key in env.locked, isPrivate = app.key in env.privateApps, compact = compact,
        )
    }
}

@Composable
fun AppTile(
    app: AppInfo,
    iconSize: Dp,
    showLabel: Boolean,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    badge: Int = 0,
    badgeStyle: BadgeStyle = BadgeStyle.Off,
    locked: Boolean = false,
    isPrivate: Boolean = false,
    compact: Boolean = false,
) {
    val dim by animateFloatAsState(if ((selectionMode && !selected) || locked) 0.45f else 1f, label = "dim")
    // Balança de leve quando chega notificação nova (como um "toc toc")
    val shake = remember { androidx.compose.animation.core.Animatable(0f) }
    var lastBadge by remember { androidx.compose.runtime.mutableIntStateOf(badge) }
    LaunchedEffect(badge) {
        if (badge > lastBadge && BadgeLook.wiggle && badgeStyle != BadgeStyle.Off) {
            shake.snapTo(0f)
            shake.animateTo(1f, androidx.compose.animation.core.tween(620, easing = androidx.compose.animation.core.LinearEasing))
            shake.snapTo(0f)
        }
        lastBadge = badge
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = dim },
    ) {
        Box(if (compact) Modifier.padding(start = 7.dp, end = 7.dp, top = 9.dp, bottom = 3.dp) else Modifier.padding(top = 7.dp, end = 4.dp, start = 4.dp)) {
            val liveTint = LocalLivePersonalizeColor.current
            Image(
                app.icon, contentDescription = app.label,
                colorFilter = liveTint?.let { androidx.compose.ui.graphics.ColorFilter.tint(it.copy(alpha = 0.45f), androidx.compose.ui.graphics.BlendMode.SrcAtop) },
                modifier = Modifier.size(iconSize).then(frameModifier()).graphicsLayer {
                    val t = shake.value
                    if (t > 0f) {
                        // Seno amortecido: 3 balançadas que vão diminuindo
                        val damp = 1f - t
                        rotationZ = kotlin.math.sin(t * 6f * Math.PI.toFloat()) * 12f * damp
                        val pop = 1f + 0.08f * kotlin.math.sin(t * Math.PI.toFloat())
                        scaleX = pop; scaleY = pop
                    }
                },
            )
            if (selectionMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (selected) Glass.Accent else Color.Black.copy(alpha = 0.35f))
                        .border(1.5.dp, Color.White, CircleShape),
                ) {
                    if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            } else if (locked) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) { Icon(Icons.Filled.Lock, "Bloqueado pelo modo foco", tint = Color.White, modifier = Modifier.size(12.dp)) }
            } else {
                Badge(badge, badgeStyle, Modifier.align(badgeAlign(badgeStyle)), iconSize)
                if (isPrivate) PrivateMark(Modifier.align(Alignment.BottomEnd))
            }
        }
        if (showLabel) Label(app.label, compact)
    }
}

/** Ícone de par de apps: dois ícones na diagonal, num quadrado de vidro. */
@Composable
fun PairIcon(a: AppInfo, b: AppInfo, size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(size * 0.28f)),
    ) {
        Image(a.icon, a.label, modifier = Modifier.size(size * 0.58f).align(Alignment.TopStart).offset(size * 0.06f, size * 0.06f))
        Image(b.icon, b.label, modifier = Modifier.size(size * 0.58f).align(Alignment.BottomEnd).offset(-size * 0.06f, -size * 0.06f))
    }
}

/** Cadeado pequeno: app/pasta protegido pela digital. */
@Composable
fun PrivateMark(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .offset(x = 3.dp, y = 3.dp)
            .size(17.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
    ) { Icon(Icons.Filled.Lock, "Protegido", tint = Color.White, modifier = Modifier.size(10.dp)) }
}

/** Aparência dos contadores (vem dos Ajustes → Notificações). */
object BadgeLook {
    var color by androidx.compose.runtime.mutableStateOf(com.igor.frosthome.data.BadgeColor.Theme)
    var scale by androidx.compose.runtime.mutableFloatStateOf(1f)
    var left by androidx.compose.runtime.mutableStateOf(false)
    var pulse by androidx.compose.runtime.mutableStateOf(false)
    /** O ícone balança quando chega uma notificação nova. */
    var wiggle by androidx.compose.runtime.mutableStateOf(true)
}

/** Onde o contador fica no ícone. */
fun badgeAlign(style: BadgeStyle): Alignment = when (style) {
    BadgeStyle.Line -> Alignment.BottomCenter
    BadgeStyle.Glow -> Alignment.Center
    else -> if (BadgeLook.left) Alignment.TopStart else Alignment.TopEnd
}

/** Contador de notificações no ícone. */
@Composable
fun Badge(count: Int, style: BadgeStyle, modifier: Modifier = Modifier, iconSize: Dp = 48.dp) {
    if (count <= 0 || style == BadgeStyle.Off) return
    val sc = BadgeLook.scale
    val off = when (style) {
        BadgeStyle.Line -> Modifier.offset(y = 7.dp)
        BadgeStyle.Glow -> Modifier
        else -> Modifier.offset(x = if (BadgeLook.left) (-5).dp else 5.dp, y = (-5).dp)
    }
    AnimatedVisibility(
        visible = count > 0 && style != BadgeStyle.Off,
        modifier = modifier.then(off),
        enter = scaleIn(),
        exit = scaleOut(),
    ) {
        val bc = BadgeLook.color
        val glassy = bc == com.igor.frosthome.data.BadgeColor.Glass
        // "Vidro": vidro escuro com borda clara (o branco translúcido de antes sumia no papel de parede)
        val fill = when (bc) {
            com.igor.frosthome.data.BadgeColor.Theme -> Glass.Accent
            com.igor.frosthome.data.BadgeColor.Glass -> Color(0xD91A1F2B)
            else -> Color(bc.argb)
        }
        val textColor = when {
            glassy -> Color.White
            bc == com.igor.frosthome.data.BadgeColor.Theme -> Color.Black
            else -> Color.White
        }
        // Pula quando chega uma notificação nova
        val bump = remember { androidx.compose.animation.core.Animatable(1f) }
        var prev by remember { androidx.compose.runtime.mutableIntStateOf(count) }
        LaunchedEffect(count) {
            if (count > prev) {
                bump.snapTo(1.45f)
                bump.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.32f, stiffness = 520f))
            }
            prev = count
        }
        // Pulso lento opcional (só enquanto a tela está em uso)
        val pulse = if (BadgeLook.pulse && LocalWidgetMotion.current) {
            val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "badgePulse")
            t.animateFloat(
                1f, 1.12f,
                androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    androidx.compose.animation.core.RepeatMode.Reverse,
                ),
                label = "p",
            ).value
        } else 1f
        val bumpMod = Modifier.graphicsLayer { val v = bump.value * pulse; scaleX = v; scaleY = v }
        val rim = Color.White.copy(alpha = if (glassy) 0.85f else 1f)
        when (style) {
            BadgeStyle.Dot -> Box(
                bumpMod
                    .size(12.dp * sc)
                    .clip(CircleShape)
                    .background(fill)
                    .border(1.5.dp, rim, CircleShape)
            )
            // Traço embaixo do ícone (como um indicador de app aberto)
            BadgeStyle.Line -> Box(
                bumpMod
                    .size(width = 16.dp * sc, height = 4.dp * sc)
                    .clip(RoundedCornerShape(50))
                    .background(if (glassy) Color.White.copy(alpha = 0.85f) else fill)
            )
            // Anel brilhante em volta do ícone
            // Tamanho do ícone (antes era "preencher tudo", o que esticava a caixa e escondia o nome)
            BadgeStyle.Glow -> Box(
                bumpMod
                    .size(iconSize)
                    .drawBehind {
                        val c = if (glassy) Color.White else fill
                        val r = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.3f)
                        drawRoundRect(c.copy(alpha = 0.28f), cornerRadius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(7.dp.toPx() * sc))
                        drawRoundRect(c, cornerRadius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(2.2.dp.toPx() * sc))
                    }
            )
            else -> Text(
                if (count > 99) "99+" else "$count",
                color = textColor,
                fontSize = (11.5f * sc).sp,
                fontWeight = FontWeight.ExtraBold,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = if (textColor == Color.White) androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.45f), blurRadius = 3f) else null,
                ),
                textAlign = TextAlign.Center,
                modifier = bumpMod
                    .defaultMinSize(minWidth = 19.dp * sc)
                    .clip(RoundedCornerShape(50))
                    .background(fill)
                    .border(1.5.dp, rim, RoundedCornerShape(50))
                    .padding(horizontal = 5.dp * sc, vertical = 1.dp),
            )
        }
    }
}

@Composable
fun FolderIcon(folder: Folder, apps: Map<String, AppInfo>, size: Dp, bg: com.igor.frosthome.data.FolderBg = com.igor.frosthome.data.FolderBg.Glass) {
    val shape = folder.shape.toShape()
    val icons = folder.apps.mapNotNull { apps[it] }.let { l -> if (folder.alpha) l.sortedBy { it.label.lowercase() } else l }
    Box(
        contentAlignment = Alignment.Center,
        // Ícones pequenos não refratam o fundo (seria um shader por ícone a cada quadro ao rolar)
        modifier = Modifier.size(size).let {
            when (bg) {
                com.igor.frosthome.data.FolderBg.Glass -> it.glass(shape, strength = 1.3f, sampleBackdrop = false)
                com.igor.frosthome.data.FolderBg.Tinted -> it.clip(shape).background(
                    Color(icons.firstOrNull()?.color ?: 0xFF5B7CFA.toInt()).copy(alpha = 0.55f)
                ).border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                com.igor.frosthome.data.FolderBg.None -> it
            }
        },
    ) {
        // Pasta trancada não mostra o que tem dentro
        if (folder.locked) {
            Icon(Icons.Filled.Lock, "Pasta trancada", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(size * 0.38f))
            return@Box
        }
        when (folder.style) {
            FolderStyle.Grid2 -> MiniGrid(icons.take(4), 2, size)
            FolderStyle.Grid3 -> MiniGrid(icons.take(9), 3, size)
            FolderStyle.Stack -> MiniStack(icons.take(3), size)
            FolderStyle.Row -> MiniRow(icons.take(3), size)
            FolderStyle.Featured -> MiniFeatured(icons, size)
            FolderStyle.Single -> MiniSingle(icons, size)
            FolderStyle.Ring -> MiniRing(icons.take(6), size)
            FolderStyle.Bubbles -> MiniBubbles(icons.take(3), size)
            FolderStyle.Mosaic -> MiniMosaic(icons, size)
        }
    }
}

@Composable
private fun MiniGrid(icons: List<AppInfo>, n: Int, size: Dp) {
    val gap = size * 0.05f
    val cell = (size * 0.68f - gap * (n - 1)) / n
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (r in 0 until n) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until n) {
                    val app = icons.getOrNull(r * n + c)
                    if (app != null) Image(app.icon, null, Modifier.size(cell))
                    else Spacer(Modifier.size(cell))
                }
            }
        }
    }
}

@Composable
private fun MiniStack(icons: List<AppInfo>, size: Dp) {
    val cell = size * 0.5f
    Box(contentAlignment = Alignment.Center) {
        icons.reversed().forEachIndexed { i, app ->
            val pos = icons.size - 1 - i // 0 = frente
            val angle = when (pos) { 0 -> 0f; 1 -> -14f; else -> 14f }
            val dx = when (pos) { 0 -> 0.dp; 1 -> -(size * 0.12f); else -> size * 0.12f }
            Image(
                app.icon, null,
                Modifier
                    .offset(x = dx, y = if (pos == 0) 0.dp else size * 0.03f)
                    .rotate(angle)
                    .size(cell),
            )
        }
    }
}

@Composable
private fun MiniRow(icons: List<AppInfo>, size: Dp) {
    val cell = size * 0.26f
    Row(horizontalArrangement = Arrangement.spacedBy(size * 0.03f)) {
        icons.forEach { Image(it.icon, null, Modifier.size(cell)) }
    }
}

/** Roda: até 6 apps em volta de um círculo. */
@Composable
private fun MiniRing(icons: List<AppInfo>, size: Dp) {
    val n = icons.size.coerceAtLeast(1)
    val r = size * 0.27f
    val ic = size * (if (n <= 3) 0.3f else 0.24f)
    Box(Modifier.size(size)) {
        icons.forEachIndexed { i, a ->
            val ang = -Math.PI / 2 + i * 2 * Math.PI / n
            Image(
                a.icon, null,
                Modifier
                    .align(Alignment.Center)
                    .offset(r * kotlin.math.cos(ang).toFloat(), r * kotlin.math.sin(ang).toFloat())
                    .size(ic),
            )
        }
    }
}

/** Bolhas: três apps redondos sobrepostos. */
@Composable
private fun MiniBubbles(icons: List<AppInfo>, size: Dp) {
    val spots = listOf(Triple(-0.13f, -0.12f, 0.42f), Triple(0.17f, 0.02f, 0.32f), Triple(-0.06f, 0.2f, 0.26f))
    Box(Modifier.size(size)) {
        icons.forEachIndexed { i, a ->
            val (dx, dy, sc) = spots[i]
            Image(
                a.icon, null,
                Modifier
                    .align(Alignment.Center)
                    .offset(size * dx, size * dy)
                    .size(size * sc)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
            )
        }
    }
}

/** Mosaico: um app grande e três pequenos em "L". */
@Composable
private fun MiniMosaic(icons: List<AppInfo>, size: Dp) {
    val big = icons.firstOrNull() ?: return
    val g = size * 0.03f
    val b = size * 0.4f
    val sm = (b - g) / 2
    Column(verticalArrangement = Arrangement.spacedBy(g)) {
        Row(horizontalArrangement = Arrangement.spacedBy(g)) {
            Image(big.icon, null, Modifier.size(b))
            Column(verticalArrangement = Arrangement.spacedBy(g)) {
                icons.getOrNull(1)?.let { Image(it.icon, null, Modifier.size(sm)) }
                icons.getOrNull(2)?.let { Image(it.icon, null, Modifier.size(sm)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(g)) {
            icons.drop(3).take(3).forEach { Image(it.icon, null, Modifier.size(sm)) }
        }
    }
}

@Composable
private fun MiniFeatured(icons: List<AppInfo>, size: Dp) {
    val big = icons.firstOrNull() ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(big.icon, null, Modifier.size(size * 0.44f))
        Spacer(Modifier.width(size * 0.04f))
        Column(verticalArrangement = Arrangement.spacedBy(size * 0.025f)) {
            icons.drop(1).take(3).forEach { Image(it.icon, null, Modifier.size(size * 0.16f)) }
        }
    }
}

@Composable
private fun MiniSingle(icons: List<AppInfo>, size: Dp) {
    val first = icons.firstOrNull() ?: return
    Box {
        Image(first.icon, null, Modifier.size(size * 0.62f))
        if (icons.size > 1) {
            Text(
                "+${icons.size - 1}",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = size * 0.08f, y = size * 0.06f)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
fun Label(text: String, compact: Boolean = false) {
    Text(
        text,
        style = (if (LocalPlainLabels.current || LocalOverlay.current) PlainLabelStyle else LabelStyle).let { st ->
            if (LocalPalette.current.labelOutline) st.copy(shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1f), 7f)) else st
        },
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = if (compact) 2.dp else 6.dp, start = 2.dp, end = 2.dp).fillMaxWidth(),
    )
}


/** Moldura de vidro atrás do ícone do app (Ajustes → Aparência → Moldura nos ícones). */
@Composable
private fun frameModifier(): Modifier {
    val pal = LocalPalette.current
    var m: Modifier = Modifier
    if (pal.iconFrame) m = m.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp)).padding(10.dp)
    if (pal.icon3d) {
        // Ícone 3D: sombra embaixo e brilho na metade de cima
        m = m.shadow(elevation = 5.dp, shape = RoundedCornerShape(16.dp), clip = false).drawWithContent {
            drawContent()
            drawRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.Transparent), startY = 0f, endY = size.height * 0.55f),
                blendMode = BlendMode.SrcAtop,
            )
        }
    }
    return m
}
