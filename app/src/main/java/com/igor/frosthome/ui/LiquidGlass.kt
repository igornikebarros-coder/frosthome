package com.igor.frosthome.ui

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Parâmetros do Liquid Glass, já convertidos de 0..100 para os valores do shader. */
@Immutable
data class LiquidParams(
    val refraction: Float, // 0..1
    val frost: Float,      // 0..1 (0 = vidro limpo, 1 = fosco)
    val highlight: Float,  // 0..1
    val tint: Float,       // 0..0.6
    val dispersion: Float, // 0..1
    val light: Float = 0f, // 0..1: reflexo de luz que se move ao inclinar o celular
)

/**
 * O "fundo" que o Liquid Glass refrata: o papel de parede desenhado pela própria launcher.
 * Fonte: papel de parede do sistema (se houver permissão) ou a imagem escolhida dentro da FrostHome.
 */
object Backdrop {
    private const val OWN_FILE = "frost_wallpaper.jpg"

    var sharp by mutableStateOf<Bitmap?>(null)
        private set
    private var blurred: Bitmap? = null
    private var blurLevel = -1
    var sharpShader by mutableStateOf<Shader?>(null)
        private set
    var blurShader by mutableStateOf<Shader?>(null)
        private set
    /** Mapeia o bitmap para a janela (center-crop). */
    var matrix by mutableStateOf(Matrix())
        private set
    private var screenW = 0
    private var screenH = 0
    private var baseMatrix = Matrix()
    private var blurScaleX = 1f
    private var blurScaleY = 1f
    private var parX = 0f
    private var parY = 0f

    /**
     * 0..1 — quanto do papel de parede copiado aparece nos painéis.
     * Ao desbloquear, o sistema faz zoom no papel de parede de verdade; a cópia parada dentro
     * do vidro ficaria "descolada" (o bug da transição). Então ela some e volta quando o zoom acaba.
     */
    val settle = androidx.compose.animation.core.Animatable(1f)

    /** Mudar este número faz os painéis de vidro se redesenharem (quando algo se move). */
    val tick = mutableIntStateOf(0)
    fun bump() { tick.intValue++ }

    /** Muda quando o papel de parede precisa ser lido de novo. */
    val reloadToken = mutableIntStateOf(0)
    private var pendingReload = false

    /** Relê o papel de parede, mas mantém o atual na tela até o novo estar pronto (sem piscar). */
    fun requestReload() {
        pendingReload = true
        reloadToken.intValue++
    }

    private var listening = false
    private var lastWallpaperId = -2

    val available get() = sharpShader != null

    fun ownFile(context: Context) = File(context.filesDir, OWN_FILE)

    @SuppressLint("MissingPermission")
    private fun readWallpaper(context: Context): Bitmap? {
        val maxSide = 1600
        // Papel de parede animado do Nimbus: o vidro usa um quadro da mesma paisagem
        if (com.igor.frosthome.data.LiveWallpaper.animatedActive(context)) {
            runCatching {
                val st = com.igor.frosthome.data.Store(context).load().settings
                val (w, h) = com.igor.frosthome.data.LiveWallpaper.screenSize(context)
                val sc = min(1f, maxSide.toFloat() / max(w, h))
                return com.igor.frosthome.data.LiveWallpaper.render(
                    (w * sc).toInt(), (h * sc).toInt(), (com.igor.frosthome.data.LiveWallpaper.nowHour() * 4).toInt() / 4f,
                    com.igor.frosthome.data.LiveWallpaper.currentSky(context, st), st.liveScene, st.liveSeed,
                )
            }
        }
        // Papel de parede animado de outro app (ou sem permissão de leitura): usa o print capturado
        if (WallpaperCapture.shouldUse(context)) WallpaperCapture.load(context, maxSide)?.let { return it }
        val sys = runCatching { WallpaperManager.getInstance(context).drawable }.getOrNull()
        if (sys != null) {
            val w = sys.intrinsicWidth.coerceAtLeast(1)
            val h = sys.intrinsicHeight.coerceAtLeast(1)
            val sc = min(1f, maxSide.toFloat() / max(w, h))
            return runCatching { sys.toBitmap((w * sc).toInt().coerceAtLeast(1), (h * sc).toInt().coerceAtLeast(1)) }.getOrNull()
        }
        val f = ownFile(context)
        if (f.exists()) return BitmapFactory.decodeFile(f.absolutePath)
        return null
    }

    /** Carrega (ou recarrega) o fundo. frost 0..100 define o quanto o fosco desfoca. */
    private var lastOverscale = 1f

    /** overscale > 1 só quando a launcher desenha o próprio fundo (efeito de inclinar precisa de sobra). */
    suspend fun load(context: Context, width: Int, height: Int, frost: Int, force: Boolean = false, overscale: Float = 1f) {
        if (width <= 0 || height <= 0) return
        startListening(context)
        val needsBitmap = force || pendingReload || sharp == null
        pendingReload = false
        val level = (frost / 10f).roundToInt()
        if (!needsBitmap && level == blurLevel && width == screenW && height == screenH && overscale == lastOverscale) return
        lastOverscale = overscale
        withContext(Dispatchers.Default) {
            val bmp = if (needsBitmap) readWallpaper(context) else sharp
            if (bmp == null) {
                sharp = null; sharpShader = null; blurShader = null
                return@withContext
            }
            bmp.prepareToDraw()
            // Desfoque: reduz a imagem e aplica box blur (rápido e bonito ao ampliar)
            val small = Bitmap.createScaledBitmap(bmp, (bmp.width / 8).coerceAtLeast(8), (bmp.height / 8).coerceAtLeast(8), true)
            val blur = boxBlur(small, 1 + level, 3)

            // Center-crop com uma pequena sobra (6%) para o efeito de profundidade poder mexer o fundo
            val base = Matrix()
            // Sem sobra (1.0) o fundo usado pelos painéis coincide com o papel de parede do sistema
            val scale = max(width / bmp.width.toFloat(), height / bmp.height.toFloat()) * overscale
            base.setScale(scale, scale)
            base.postTranslate((width - bmp.width * scale) / 2f, (height - bmp.height * scale) / 2f)

            val s1 = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val s2 = BitmapShader(blur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)

            sharp = bmp; blurred = blur; blurLevel = level
            screenW = width; screenH = height
            baseMatrix = base
            blurScaleX = bmp.width / blur.width.toFloat()
            blurScaleY = bmp.height / blur.height.toFloat()
            sharpShader = s1; blurShader = s2
            applyMatrix()
        }
    }

    private fun applyMatrix() {
        val m = Matrix(baseMatrix).apply { postTranslate(parX, parY) }
        (sharpShader as? BitmapShader)?.setLocalMatrix(m)
        (blurShader as? BitmapShader)?.setLocalMatrix(Matrix(m).apply { preScale(blurScaleX, blurScaleY) })
        matrix = m
        bump()
    }

    /** Desloca o fundo (profundidade ao inclinar o celular ou trocar de página). */
    fun setParallax(dx: Float, dy: Float) {
        if (kotlin.math.abs(dx - parX) < 0.4f && kotlin.math.abs(dy - parY) < 0.4f) return
        parX = dx; parY = dy
        if (sharpShader != null) applyMatrix()
    }

    private fun startListening(context: Context) {
        if (listening || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        listening = true
        val app = context.applicationContext
        lastWallpaperId = runCatching { WallpaperManager.getInstance(app).getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrDefault(-1)
        runCatching {
            WallpaperManager.getInstance(app).addOnColorsChangedListener(
                { _, which ->
                    // Só o papel de parede da tela inicial importa; ignorar o da tela de bloqueio.
                    // A Samsung avisa "cores mudaram" até ao desbloquear: só relê se a imagem trocou mesmo.
                    if (which and WallpaperManager.FLAG_SYSTEM != 0) {
                        val id = runCatching { WallpaperManager.getInstance(app).getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrDefault(-1)
                        if (id == -1 || id != lastWallpaperId || com.igor.frosthome.data.LiveWallpaper.animatedActive(app)) {
                            lastWallpaperId = id
                            requestReload()
                        }
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }
    }

    /** Usa uma imagem escolhida pelo usuário: salva uma cópia e define como papel de parede do sistema. */
    suspend fun setFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (max(opts.outWidth, opts.outHeight) / sample > 2600) sample *= 2
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching false
            ownFile(context).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            runCatching {
                WallpaperManager.getInstance(context).setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
            }
            requestReload()
            true
        }.getOrDefault(false)
    }

    /** Desfoque rápido de uma imagem pequena (usado na "foto" desfocada atrás das pastas). */
    fun blurSnapshot(src: Bitmap, radius: Int): Bitmap = boxBlur(src, radius.coerceIn(1, 40), 3)

    private fun boxBlur(src: Bitmap, radius: Int, passes: Int): Bitmap {
        val w = src.width
        val h = src.height
        val a = IntArray(w * h)
        src.getPixels(a, 0, w, 0, 0, w, h)
        val b = IntArray(w * h)
        repeat(passes) {
            blurLine(a, b, w, h, radius, horizontal = true)
            blurLine(b, a, w, h, radius, horizontal = false)
        }
        return Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun blurLine(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val outer = if (horizontal) h else w
        val inner = if (horizontal) w else h
        val div = 2 * r + 1
        for (o in 0 until outer) {
            var sr = 0; var sg = 0; var sb = 0
            fun idx(i: Int): Int {
                val c = i.coerceIn(0, inner - 1)
                return if (horizontal) o * w + c else c * w + o
            }
            for (i in -r..r) {
                val p = src[idx(i)]
                sr += (p shr 16) and 0xFF; sg += (p shr 8) and 0xFF; sb += p and 0xFF
            }
            for (i in 0 until inner) {
                dst[idx(i)] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val pOut = src[idx(i - r)]
                val pIn = src[idx(i + r + 1)]
                sr += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                sg += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                sb += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }
}

/** Desenha a parte do papel de parede que fica atrás deste elemento (alinhada com a tela). */
@Composable
fun Modifier.backdropWindow(): Modifier {
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val bmp = Backdrop.sharp
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    return this
        .onGloballyPositioned { coords[0] = it }
        .drawBehind {
            val b = bmp ?: return@drawBehind
            Backdrop.tick.intValue
            val a = Backdrop.settle.value
            if (a <= 0.01f) return@drawBehind
            paint.alpha = (a * 255).toInt()
            val pos = coords[0]?.takeIf { it.isAttached }?.positionInWindow() ?: Offset.Zero
            // lido só no desenho: mexer o fundo (profundidade) não recompõe a tela
            val local = Matrix(Backdrop.matrix).apply { postTranslate(-pos.x, -pos.y) }
            drawContext.canvas.nativeCanvas.drawBitmap(b, local, paint)
        }
}

private const val LIQUID_AGSL = """
uniform shader sharp;
uniform shader blurred;
uniform float2 uSize;
uniform float2 uOrigin;
uniform float uRadius;
uniform float uRefraction;
uniform float uFrost;
uniform float uHighlight;
uniform float uDispersion;
uniform float uTint;
uniform float3 uTouch;
uniform float uMinBevel;
uniform float2 uLight;   // inclinação do celular (-1..1)
uniform float uSoftLight; // força do reflexo que acompanha a inclinação

float sdRound(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 bg(float2 p) {
    // Sem fosco ou fosco total: lê só uma imagem (metade do trabalho da GPU)
    if (uFrost < 0.01) { return sharp.eval(p); }
    if (uFrost > 0.99) { return blurred.eval(p); }
    return mix(sharp.eval(p), blurred.eval(p), half(uFrost));
}

half4 main(float2 coord) {
    float2 hs = uSize * 0.5;
    float2 p = coord - hs;
    float r = min(uRadius, min(hs.x, hs.y));
    float d = sdRound(p, hs, r);
    if (d > 0.5) { return half4(0.0); }

    float e = 1.5;
    float2 n = float2(
        sdRound(p + float2(e, 0.0), hs, r) - sdRound(p - float2(e, 0.0), hs, r),
        sdRound(p + float2(0.0, e), hs, r) - sdRound(p - float2(0.0, e), hs, r));
    n = n / max(length(n), 0.0001);

    // Peças baixas (barra de busca, dock) ganham uma borda de lente maior,
    // senão a refração fica fininha e quase some
    float m = min(hs.x, hs.y);
    float bevel = max(max(m * 0.55, 6.0), min(uMinBevel, m * 0.95));
    float t = clamp(1.0 + d / bevel, 0.0, 1.0);
    float bend = t * t * t;
    float2 off = -n * bend * uRefraction * bevel;

    // Toque: o vidro "afunda" e amplia em volta do dedo (e balança ao soltar)
    float2 tp = coord - uTouch.xy;
    float tr = max(min(hs.x, hs.y) * 1.1, 24.0);
    float tw = exp(-dot(tp, tp) / (tr * tr)) * uTouch.z;
    off += -tp * tw * 0.35;

    float2 base = uOrigin + coord;

    half4 col;
    if (uDispersion > 0.001) {
        half4 cr = bg(base + off * (1.0 + uDispersion * 0.4));
        half4 cg = bg(base + off);
        half4 cb = bg(base + off * (1.0 - uDispersion * 0.4));
        col = half4(cr.r, cg.g, cb.b, 1.0);
    } else {
        col = bg(base + off);
    }

    col.rgb = mix(col.rgb, half3(0.0), half(uTint));

    float rim = smoothstep(-3.0, 0.0, d);
    // A "fonte de luz" anda conforme o celular inclina (luz batendo num vidro de verdade)
    float2 ld = normalize(float2(-0.55, -0.85) + uLight * 0.9 * uSoftLight);
    float l1 = clamp(dot(n, ld), 0.0, 1.0);
    float l2 = clamp(dot(n, -ld), 0.0, 1.0);
    col.rgb += half3(rim * (0.15 + 0.65 * l1 + 0.25 * l2) * uHighlight);
    if (uSoftLight > 0.001) {
        // Brilho macio na borda virada para a luz
        float wide = smoothstep(-bevel * 0.6, 0.0, d);
        col.rgb += half3(wide * pow(l1, 5.0) * 0.22 * uSoftLight * uHighlight);
        // Faixa de reflexo bem suave que atravessa o vidro
        float2 q = p / max(hs.x, hs.y);
        float band = dot(q, normalize(float2(1.0, -0.6))) - uLight.x * 0.7 + uLight.y * 0.3;
        col.rgb += half3(exp(-band * band / 0.035) * 0.05 * uSoftLight);
    }
    col.rgb += half3(bend * 0.07 * uHighlight);
    col.rgb += half3(max(tw, 0.0) * 0.07);

    float aa = clamp(0.5 - d, 0.0, 1.0);
    return half4(col.rgb, 1.0) * half(aa);
}
"""

/** Liquid Glass de verdade (Android 13+): refração nas bordas, fosco, brilho e dispersão. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun Modifier.liquidGlass(shape: Shape, params: LiquidParams, touch: Boolean = false): Modifier {
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val sharp = Backdrop.sharpShader
    val blur = Backdrop.blurShader
    val press = remember { Animatable(0f) }
    val touchPos = remember { floatArrayOf(-9999f, -9999f) }
    val scope = rememberCoroutineScope()
    val touchModifier = if (!touch) Modifier else Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull() ?: continue
                if (ch.pressed) {
                    touchPos[0] = ch.position.x; touchPos[1] = ch.position.y
                    if (ch.previousPressed.not()) scope.launch { press.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 420f)) }
                    else Backdrop.bump()
                } else if (ch.previousPressed) {
                    scope.launch { press.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = 220f)) }
                }
            }
        }
    }
    return this
        .then(touchModifier)
        .onGloballyPositioned { coords[0] = it }
        .drawWithCache {
            val shader = RuntimeShader(LIQUID_AGSL)
            val brush = ShaderBrush(shader)
            val outline = shape.createOutline(size, layoutDirection, this)
            val radius = when (outline) {
                is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
                is Outline.Rectangle -> 0f
                is Outline.Generic -> min(size.width, size.height) / 2f
            }
            val clip = (outline as? Outline.Generic)?.path
            onDrawBehind {
                if (sharp == null || blur == null) return@onDrawBehind
                Backdrop.tick.intValue
                val pos = coords[0]?.takeIf { it.isAttached }?.positionInWindow() ?: Offset.Zero
                shader.setInputShader("sharp", sharp)
                shader.setInputShader("blurred", blur)
                shader.setFloatUniform("uSize", size.width, size.height)
                shader.setFloatUniform("uOrigin", pos.x, pos.y)
                shader.setFloatUniform("uRadius", radius)
                shader.setFloatUniform("uRefraction", params.refraction)
                shader.setFloatUniform("uFrost", params.frost)
                shader.setFloatUniform("uHighlight", params.highlight)
                shader.setFloatUniform("uDispersion", params.dispersion)
                shader.setFloatUniform("uTint", params.tint)
                shader.setFloatUniform("uTouch", touchPos[0], touchPos[1], press.value)
                shader.setFloatUniform("uMinBevel", 36.dp.toPx())
                // Ler a inclinação aqui só redesenha o vidro (não recompõe nada)
                val tilt = if (params.light > 0f) Tilt3D.value.value else Offset.Zero
                shader.setFloatUniform("uLight", tilt.x, tilt.y)
                shader.setFloatUniform("uSoftLight", params.light)
                val a = Backdrop.settle.value
                if (a <= 0.01f) {
                    // Durante o zoom do desbloqueio: só um véu leve, sem a cópia do papel de parede
                    if (clip != null) clipPath(clip) { drawRect(Color.White.copy(alpha = 0.06f)) }
                    else drawRect(Color.White.copy(alpha = 0.06f))
                    return@onDrawBehind
                }
                if (clip != null) clipPath(clip) { drawRect(brush, alpha = a) } else drawRect(brush, alpha = a)
            }
        }
}
