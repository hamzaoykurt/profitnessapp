package com.cosmibit.profitness.core.theme

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateContentSize
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.cosmibit.profitness.core.ui.LocalWindowClass
import com.cosmibit.profitness.core.ui.SinemaLayout
import com.cosmibit.profitness.core.ui.navLabelsFit
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.composed
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.runtime.State
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * SİNEMA camı: `sinemaGlass` bağımlılıksız — yarı saydam koyu dolgu + kenar + üst parlama + gölge; `sinemaCapsuleGlass` Haze kaynağı varsa blur uygular.
 * Cam YALNIZ foto/gradyan üstünde kullanılır.
 */
fun Modifier.sinemaGlass(shape: Shape, fillAlpha: Float = 0.70f): Modifier = this
    .shadow(16.dp, shape, ambientColor = Sinema.Page.copy(0.40f), spotColor = Sinema.Page.copy(0.40f))
    .clip(shape)
    .background(Sinema.Surface.copy(alpha = fillAlpha))   // siyah/Ink tint yok (yon-cam-siyah)

/** Haze kaynağı: foto sayfa katmanı sağlar; kapsül/hap camı bununla arka planı bulanıklaştırır (yoksa düz yarı saydam dolgu). */
val LocalSinemaHaze = staticCompositionLocalOf<HazeState?> { null }

/**
 * Cam blur'ları yarı çözünürlükte hesaplanır (piksel sayısı 1/4): 16-32dp bulanıklıkta fark görünmez, GPU yükü düşer.
 * Görsel sorun çıkarsa tek satır: HazeInputScale.None.
 */
@OptIn(ExperimentalHazeApi::class)
private val SinemaHazeScale: HazeInputScale = HazeInputScale.Fixed(0.5f)

/**
 * CAM C (tek yer, .ekip/yon-cam-siyah.md "Genel cam tonu" + mockup `.glass`/`.stone`): siyah tint YOK, cam = beyaz ışık.
 * - Dolgu: beyaz dikey degrade [fillTop → fillBottom] (varsayılan .14 → .08); `overlay` varsa üstüne düz örtü (ör. vurgu %18).
 * - Kenar 1.5dp: varsayılan 165° beyaz .50/.14 (%38)/.06 (%72)/.22; `edgeColors` verilirse dikey degrade (tek renk = düz).
 * - İç üst ışık (1dp beyaz .34 + üstten 14dp sönen .22), iç alt gölge (sayfa rengi .22), dış gölge 0 6 14 sayfa .45.
 * - `fill` (seçili taş `.stone`): düz dolgu + iç ışık .18 + iç alt gölge .18; glow YOK (yon-renk-v2). `glow` yalnız geriye uyum.
 * - Haze kaynağı varsa (foto üstü) + API≥31 arkayı bulanıklaştırır; yoksa aynı dolgu, yalnız blur yok.
 * Tüm çizim drawWithCache içinde (boyut/şekil değişene kadar Path/Brush önbellekte).
 */
fun Modifier.sinemaCapsuleGlass(
    shape: Shape,
    blur: Dp = 24.dp,
    fill: Color? = null,
    glow: Color? = null,
    fillTop: Float = 0.14f,
    fillBottom: Float = 0.08f,
    overlay: Color? = null,
    edgeColors: List<Color>? = null,
    shadow: Boolean = fill == null,
    /** Geriye uyum: düz kenar rengi (ör. odakta vurgu). Eski varsayılan beyaz .18 → yeni 165° degrade kenar. */
    edge: Color? = null,
    /** Geriye uyum: eski siyah tint alfası; YOK SAYILIR (cam = beyaz ışık). */
    @Suppress("UNUSED_PARAMETER") fillAlpha: Float? = null
): Modifier = composed {
    val edgeColors = edgeColors ?: edge?.takeIf { it != LegacyGlassEdge }?.let { listOf(it) }
    val haze = LocalSinemaHaze.current
    val blurOk = fill == null && haze != null && Build.VERSION.SDK_INT >= 31
    Modifier
        // dış gölge: şeklin DIŞINA düşer (içine sızmaz) — sayfa rengi, siyah değil
        .then(if (shadow) Modifier.drawWithCache {
            val path = shapePath(shape, size, layoutDirection, this)
            val androidPath = path.asAndroidPath()
            val paint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                this.color = android.graphics.Color.TRANSPARENT
                setShadowLayer(14.dp.toPx(), 0f, 6.dp.toPx(), Sinema.Page.copy(0.45f).toArgb())
            }
            onDrawBehind {
                clipPath(path, ClipOp.Difference) {
                    drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(androidPath, paint) }
                }
            }
        } else Modifier)
        .then(if (glow != null) Modifier.sinemaGlow(glow, 18.dp, 6.dp, shape) else Modifier)
        .clip(shape)
        .then(
            if (blurOk) Modifier.hazeEffect(state = haze!!) {
                blurRadius = blur
                @OptIn(ExperimentalHazeApi::class)
                run { inputScale = SinemaHazeScale }
                backgroundColor = Sinema.Page
                // dolgu aşağıda çiziliyor; neredeyse saydam tint Haze'in varsayılan koyu tintini devre dışı bırakır
                tints = listOf(HazeTint(Color.White.copy(alpha = 0.01f)))
                noiseFactor = 0f
            } else Modifier
        )
        .drawWithCache {
            val w = size.width
            val h = size.height
            val path = shapePath(shape, size, layoutDirection, this)
            val shifted = Path().apply { addPath(path, Offset(0f, 1.dp.toPx())) }
            val fillBrush: Brush = if (fill != null) androidx.compose.ui.graphics.SolidColor(fill)
                else Brush.verticalGradient(0f to Color.White.copy(fillTop), 1f to Color.White.copy(fillBottom), startY = 0f, endY = h)
            val topLineColor = Color.White.copy(if (fill != null) 0.18f else 0.34f)
            val sheen = if (fill == null) Brush.verticalGradient(
                0f to Color.White.copy(0.22f), 1f to Color.Transparent, startY = 0f, endY = 14.dp.toPx().coerceAtMost(h)
            ) else null
            val innerH = (if (fill != null) 6.dp else 8.dp).toPx().coerceAtMost(h)
            val inner = Brush.verticalGradient(
                0f to Color.Transparent, 1f to Sinema.Page.copy(if (fill != null) 0.18f else 0.22f),
                startY = h - innerH, endY = h
            )
            val edgeBrush: Brush? = when {
                fill != null -> null
                edgeColors != null && edgeColors.size == 1 -> androidx.compose.ui.graphics.SolidColor(edgeColors[0])
                edgeColors != null -> Brush.verticalGradient(edgeColors, startY = 0f, endY = h)
                else -> camKenari(size)
            }
            onDrawBehind {
                drawRect(fillBrush)
                overlay?.let { drawRect(it) }
                sheen?.let { drawRect(it) }
                drawRect(inner, topLeft = Offset(0f, h - innerH), size = Size(w, innerH))
                // iç üst ışık: şeklin üst kenarını izleyen 1dp hilal
                // üst iç parlama: sheen (gradyan) yeterli; ince çizgi yok
                if (fill == null) drawPath(path, edgeBrush ?: camKenari(size), style = Stroke(2.dp.toPx()))
            }
        }
}

/** [sinemaRaised] seviyesi: Card = kart/blok, Mini = çip / ikon diski / segment (aynı dil, düşük kontrast). */
enum class SinemaRaise { Card, Mini }

/**
 * YÜKSELTİLMİŞ BLOK (cam OLMAYAN yüzeyler; tek yer; KALAN-ISLER 2a): dikey gradyan dolgu #22252D -> #16181D,
 * 1.5dp GRADYAN kenar (sol-üst beyaz .18 -> orta .05 -> sağ-alt .02), üst iç parlama 1dp (yatayda sönümlü; [accent] verilirse c2 .10),
 * alt iç gölge, iki katman dış gölge (yumuşak + temas). Basılma ölçeği (.98) çağıranın sinemaClickable'ından gelir.
 * [fill]: seçili/dolu hal (düz renk; gradyan yerine). Mini seviyede aynı dil, düşük kontrast, küçük gölge.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun Modifier.sinemaRaised(
    shape: Shape,
    level: SinemaRaise = SinemaRaise.Card,
    accent: Color? = null,
    fill: Color? = null,
    /** Renkli blok: dolgu gradyanı tint ile karışır (üst ~α.26, alt ~α.10), kenar/üst parlama tint tonlu. Düz siyah üstündeki anlamlı yüzeyler için. */
    tint: Color? = null,
    /** Yüzey gradyanı üst/alt rengi override (ör. alt menü: ince fark #1B1D23 -> #14161B). */
    top: Color? = null,
    bottom: Color? = null
): Modifier = composed {
    // basılma durumu: üstteki sinemaClickable / sinemaPressScale ModifierLocal ile yayınlar; dış gölge ~%40 azalır, üst parlama söner
    val holder = remember { mutableStateOf<State<Boolean>?>(null) }
    // PERF: zincir parametreler değişmedikçe aynı örnek -> drawWithCache önbelleği (Path/Paint/Brush) her
    // yeniden kompozisyonda yeniden kurulmaz; yalnız boyut/parametre değişince.
    remember(shape, level, accent, fill, tint, top, bottom) {
        Modifier
            .modifierLocalConsumer { holder.value = SinemaPressedLocal.current }
            .sinemaRaisedImpl(shape, level, accent, fill, tint, top, bottom) { holder.value?.value == true }
    }
}

/** Basılma durumu yayını (sinemaClickable / sinemaPressScale -> sinemaRaised). */
val SinemaPressedLocal = modifierLocalOf<State<Boolean>?> { null }

private fun Modifier.sinemaRaisedImpl(
    shape: Shape,
    level: SinemaRaise,
    accent: Color?,
    fill: Color?,
    tint: Color?,
    surfaceTop: Color?,
    surfaceBottom: Color?,
    pressed: () -> Boolean
): Modifier {
    val mini = level == SinemaRaise.Mini
    // Ufak nötr yüzeyler (çip, gün kutusu, kayan seçim) cam: arkası görünür, ışık kenardan. Opak kalacak yer [surfaceTop] verir.
    if (mini && fill == null && surfaceTop == null) return this.clip(shape).drawWithCache {
        val path = shapePath(shape, size, layoutDirection, this)
        val govde = Brush.verticalGradient(0f to Color.White.copy(0.15f), 1f to Color.White.copy(0.05f), startY = 0f, endY = size.height)
        val kenar = camKenari(size)
        val cizgi = Stroke(2.dp.toPx())   // yarısı clip ile kesilir: 1dp
        onDrawBehind {
            drawRect(govde)
            tint?.let { drawRect(it.copy(alpha = 0.16f)) }
            drawPath(path, kenar, alpha = if (pressed()) 0.55f else 1f, style = cizgi)
        }
    }
    // PERF (telefon, ilk çizim): kart başına 3 ayrı setShadowLayer/blur maskesi (30dp+5dp+renkli) her kart boyutu için ilk çizimde
    // yeniden üretiliyordu → soğuk açılış/ilk sekme girişinde kare kaybı. Siyah yükseklik gölgesi artık GPU'nun yerel (RenderNode)
    // gölgesi ile çizilir (ucuz, önbellekli); yalnız dolu renkli (vurgu) yüzeyde tek renkli parlama blur'u kalır.
    // Düz nötr kart: 3D (gölge, üst parlama, alt iç gölge) aynı, gövde hafif cam: arkadaki ışık sızar, kenar parlar.
    if (fill == null && surfaceTop == null && surfaceBottom == null && Sinema.koyu) return this
        .drawWithCache {
            // dış gölge şeklin DIŞINDA kalır: saydam gövdenin içine sızmaz
            val path = shapePath(shape, size, layoutDirection, this)
            val golge = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                this.color = android.graphics.Color.TRANSPARENT
                setShadowLayer(14.dp.toPx(), 0f, 7.dp.toPx(), Color.Black.copy(0.45f).toArgb())
            }
            onDrawBehind { clipPath(path, ClipOp.Difference) { drawIntoCanvas { it.nativeCanvas.drawPath(path.asAndroidPath(), golge) } } }
        }
        .clip(shape)
        .drawWithCache {
            val h = size.height
            val path = shapePath(shape, size, layoutDirection, this)
            val govde = Brush.verticalGradient(0f to Color.White.copy(0.13f), 1f to Color.White.copy(0.05f), startY = 0f, endY = h)
            val glowH = 10.dp.toPx().coerceAtMost(h)
            val parlama = Brush.verticalGradient(0f to (accent ?: tint ?: Color.White).copy(if (tint != null) 0.20f else 0.12f), 1f to Color.Transparent, startY = 0f, endY = glowH)
            val innerH = 22.dp.toPx().coerceAtMost(h)
            val icGolge = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(0.22f), startY = h - innerH, endY = h)
            val kenar = camKenari(size)
            val cizgi = Stroke(2.dp.toPx())
            onDrawBehind {
                drawRect(Sinema.Page.copy(alpha = 0.30f))   // yazı arkadaki bulutta da okunur
                drawRect(govde)
                tint?.let { drawRect(it.copy(alpha = 0.07f)) }
                drawRect(icGolge, topLeft = Offset(0f, h - innerH), size = Size(size.width, innerH))
                drawRect(parlama, size = Size(size.width, glowH), alpha = if (pressed()) 0.55f else 1f)
                drawPath(path, kenar, alpha = 0.75f, style = cizgi)
            }
        }
    return this
        .shadow(
            elevation = if (mini) 7.dp else 14.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(if (!Sinema.koyu) 0.09f else if (mini) 0.30f else 0.34f),
            spotColor = Color.Black.copy(if (!Sinema.koyu) 0.16f else if (mini) 0.60f else 0.68f)
        )
        .then(
            if (fill != null) Modifier.drawWithCache {
                val androidPath = shapePath(shape, size, layoutDirection, this).asAndroidPath()
                val coloredPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    this.color = android.graphics.Color.TRANSPARENT
                    setShadowLayer(18.dp.toPx(), 0f, 7.dp.toPx(), fill.copy(0.26f).toArgb())
                }
                onDrawBehind { drawIntoCanvas { c -> c.nativeCanvas.drawPath(androidPath, coloredPaint) } }
            } else Modifier
        )
        .clip(shape)
        .drawWithCache {
            val w = size.width
            val h = size.height
            val path = shapePath(shape, size, layoutDirection, this)
            val shifted = Path().apply { addPath(path, Offset(0f, 1.dp.toPx())) }
            val baseTop = surfaceTop ?: if (Sinema.koyu) lerp(Sinema.Page, Color.White, if (mini) 0.14f else 0.16f) else Color.White
            val baseBottom = surfaceBottom ?: if (Sinema.koyu) lerp(Sinema.Page, Color.White, 0.07f) else Color.White   // zeminden ayrışır (kontrast >= 1.15)
            val tintL = tint   // saf doygun ton (beyaz karışımı yok); alt kısım aynı hue koyu
            val top = if (tintL != null) lerp(baseTop, tintL, 0.03f) else baseTop
            val bottom = baseBottom
            val fillBrush: Brush = if (fill != null) Brush.verticalGradient(0f to fill, 1f to lerp(fill, Color.Black, 0.07f), startY = 0f, endY = h)
                else Brush.verticalGradient(0f to top, 1f to bottom, startY = 0f, endY = h)
            val edgeBrush = Brush.linearGradient(
                0f to (tint?.let { lerp(it, Color.White, 0.35f) } ?: Color.White).copy(if (tint != null) 0.30f else 0.10f), 0.4f to Color.White.copy(0.025f), 1f to Color.Transparent,
                start = Offset.Zero, end = Offset(w, h)
            )
            val glowColor = (accent ?: tint?.let { lerp(it, Color.White, 0.4f) } ?: Color.White).copy(if (fill != null) 0.30f else if (tint != null) 0.20f else 0.12f).let { if (fill != null) it.copy(0.12f) else it }
            // şişkin his: üstte 6-10dp'ye yayılan yumuşak parlama (tek çizgi değil)
            val glowH = (if (mini) 6.dp else 10.dp).toPx().coerceAtMost(h)
            val topGlow = Brush.verticalGradient(0f to glowColor, 1f to Color.Transparent, startY = 0f, endY = glowH)
            val innerH = (if (mini) 10.dp else 22.dp).toPx().coerceAtMost(h)
            val inner = Brush.verticalGradient(
                0f to Color.Transparent, 0.35f to Color.Black.copy(0.12f * (if (fill != null) 0.25f else 1f) * 0.25f), 0.7f to Color.Black.copy(0.12f * (if (fill != null) 0.25f else 1f)), 1f to Color.Black.copy(if (fill != null) 0.07f else 0.30f), startY = h - innerH, endY = h
            )
            val edgeStroke = Stroke(3.dp.toPx())   // 1.5dp görünür: dış yarısı clip ile kesilir
            onDrawBehind {
                drawRect(fillBrush)
                if (fill != null || Sinema.koyu) drawRect(inner, topLeft = Offset(0f, h - innerH), size = Size(w, innerH))
                drawRect(topGlow, size = Size(w, glowH), alpha = if (pressed()) 0.55f else 1f)
                // kenar çizgisi YOK: ayrım dolgu gradyanı + üst parlama + alt iç gölge + dış gölge
            }
        }
}

/**
 * DOLU renk (vurgu) yüzey zemini: `.clip(shape).background(accent)` yerine drop-in. Dikey gradyan (üst açık / alt koyu),
 * üstte yumuşak parlama, altta iç gölge. Gölge/clip uygulamaz (çağıran clip'ten SONRA koyar).
 */
fun Modifier.sinemaSolid(color: Color): Modifier = this.drawWithCache {
    // PERF: fırçalar boyut/renk değişmedikçe bir kez kurulur (eskiden her karede 3 Brush).
    val h = size.height
    val fillB = Brush.verticalGradient(0f to color, 1f to lerp(color, Color.Black, 0.07f), startY = 0f, endY = h)
    val gh = 9.dp.toPx().coerceAtMost(h)
    val glowB = Brush.verticalGradient(0f to Color.White.copy(0.12f), 1f to Color.Transparent, startY = 0f, endY = gh)
    val ih = 14.dp.toPx().coerceAtMost(h)
    val innerB = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(0.06f), startY = h - ih, endY = h)
    onDrawBehind {
        drawRect(fillB)
        drawRect(glowB, size = Size(size.width, gh))
        drawRect(innerB, topLeft = Offset(0f, h - ih), size = Size(size.width, ih))
    }
}

/** Cam kenarı: ışık sol üstten, sağ altta ince yansıma. Yumuşak: sert kontur gibi durmaz. */
private fun camKenari(size: Size): Brush = Brush.linearGradient(
    0f to Color.White.copy(0.38f), 0.35f to Color.White.copy(0.10f),
    0.7f to Color.White.copy(0.04f), 1f to Color.White.copy(0.18f),
    start = Offset.Zero, end = Offset(size.width, size.height)
)

/** Eski kapsül varsayılan kenarı; verilirse yeni degrade kenar kullanılır. */
private val LegacyGlassEdge = Color.White.copy(0.18f)

private fun shapePath(shape: Shape, size: Size, dir: androidx.compose.ui.unit.LayoutDirection, d: androidx.compose.ui.unit.Density): Path {
    val outline = shape.createOutline(size, dir, d)
    return Path().apply {
        when (outline) {
            is Outline.Rectangle -> addRect(outline.rect)
            is Outline.Rounded -> addRoundRect(outline.roundRect)
            is Outline.Generic -> addPath(outline.path)
        }
    }
}

// ── Menü durumu ──────────────────────────────────────────────────────────────

/**
 * Antrenman pager'ı `pagerOwned` olur ve `pagerBusy` ile kaydırma durumunu bildirir; menü kaydırma sırasında
 * kısa süre saklanır (çizimdeki `.nv3.hide`). Diğer sayfalarda menü hep görünür.
 */
@Stable
class SinemaNavState {
    var scrollHidden by mutableStateOf(false)
    var pagerOwned by mutableStateOf(false)
    var pagerBusy by mutableStateOf(false)
    /** AI Koç kurulum gibi açık düz zeminli alt sayfa: menü foto değil sayfa rengi alır. */
    var lightPage by mutableStateOf(false)
    val hidden: Boolean get() = if (pagerOwned) pagerBusy else scrollHidden
}

val LocalSinemaNav = staticCompositionLocalOf { SinemaNavState() }

@Immutable
data class SinemaNavItem(val icon: ImageVector, val label: String)

/** Çizimdeki menü yüksekliği (sistem çubuğu hariç). */
val SinemaNavHeight = 72.dp   // yüzen bar 62dp + alt boşluk 12dp + üst nefes; içerik alt boşlukları bunu kullanır

/** Menü camının yukarı doğru yumuşakça söndüğü yükseklik. */
val NavFadeHeight = 56.dp

/**
 * Alt menü: yüzen 64dp opak 3D kapsül; seçili sekme = vurgu renkli hap (ikon + 13sp etiket), diğerleri yalnız 24dp ikon.
 * `onPhoto` = foto sayfası (Antrenman/AI Koç/Keşfet): zemin şeffaf, beyaz %70, seçili beyaz.
 * Değilse düz zemin sayfası (Programlar/Profil): zemin sayfa rengi, ikincil metin, seçili ana metin.
 * Seçili simge her iki durumda vurgu renginde.
 */
@Composable
fun SinemaNavBar(
    items: List<SinemaNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    visible: Boolean,
    onPhoto: Boolean,
    modifier: Modifier = Modifier,
    /** Verilirse menü cam olur ve arkasındaki içeriği gösterir. */
    camArka: CamArka? = null
) {
    val theme = LocalAppTheme.current
    val accent = theme.effectiveAccentColor
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hideProgress by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = tween(Sinema.NavMs, easing = SinemaMotion.EaseStandard),
        label = "sinema_nav_hide"
    )
    if (hideProgress >= 1f) return

    // İnce yüzen 3D blok: opak koyu yüzey (blur yok), tam kapsül; seçili sekme = ikon + etiket yan yana vurgu renkli hap,
    // diğerleri yalnız ikon -> 5 sekme her ekranda sığar, etiket kesilmez. Altında içerikle çakışmayı kesen sayfa rengi geçişi.
    val passive = Sinema.textSecondary(theme)
    val onAccent = theme.effectiveOnAccentColor
    val barH = 64.dp
    val barShape = RoundedCornerShape(32.dp)
    val pillShape = RoundedCornerShape(28.dp)
    val page = Sinema.page(theme)
    val scrimH = 28.dp + barH + 8.dp + inset
    Box(
        modifier
            .fillMaxWidth()
            .height(SinemaNavHeight + inset)
            .graphicsLayer {
                translationY = hideProgress * 14.dp.toPx()
                alpha = 1f - hideProgress
            }
    ) {
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().requiredHeight(scrimH)
                .background(
                    Brush.verticalGradient(
                        0f to page.copy(alpha = 0f),
                        // düz menüde bar + altı TAM opak; cam menüde arkası görünsün diye hafif
                        (28.dp / scrimH).coerceIn(0.05f, 0.9f) to page.copy(alpha = if (camArka == null) 1f else 0.40f),
                        ((28.dp + 64.dp) / scrimH).coerceIn(0.1f, 0.95f) to page.copy(alpha = if (camArka == null) 1f else 0.92f),
                        1f to page.copy(alpha = if (camArka == null) 1f else 0.97f)
                    )
                )
        )
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = inset + 8.dp, start = 16.dp, end = 16.dp)
                .widthIn(max = SinemaLayout.NavMax)
                .fillMaxWidth()
                .height(barH)
                .then(
                    if (camArka == null) Modifier.sinemaRaised(barShape, SinemaRaise.Card, top = lerp(Sinema.Page, Color.White, 0.10f), bottom = lerp(Sinema.Page, Color.White, 0.06f))
                    else Modifier.camYuzey(barShape, 32.dp, camArka, ton = 0.66f, renk = lerp(Sinema.Page, Color.White, 0.08f))
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val navHaptic = LocalHapticFeedback.current
            val navMotion = rememberSinemaMotionOn()
            items.forEachIndexed { i, item ->
                val selected = i == selectedIndex
                val pop = remember { Animatable(1f) }
                var wasSelected by remember { mutableStateOf(selected) }
                LaunchedEffect(selected) {
                    if (selected && !wasSelected && navMotion) {
                        pop.snapTo(0.84f)
                        pop.animateTo(1f, SinemaMotion.pop())
                    }
                    wasSelected = selected
                }
                val pillA by animateFloatAsState(if (selected) 1f else 0f, tween(SinemaMotion.Quick), label = "nav_pill")
                val weightAnim by animateFloatAsState(if (selected) 2.7f else 1f, tween(SinemaMotion.Standard, easing = SinemaMotion.EaseStandard), label = "nav_w")
                val fg by animateColorAsState(if (selected) onAccent else passive, tween(SinemaMotion.Quick), label = "nav_fg")
                val src = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(weightAnim)
                        .fillMaxHeight()
                        .sinemaPressScale(src, 0.94f)
                        .semantics { contentDescription = item.label }
                        .selectable(selected = selected, indication = null, interactionSource = src,
                            role = Role.Tab, onClick = {
                                if (!selected) navHaptic.performHapticFeedback(SinemaHaptics.Light)
                                onSelect(i)
                            }),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.matchParentSize()
                            .graphicsLayer { alpha = pillA }
                            .sinemaRaised(pillShape, SinemaRaise.Mini, fill = accent)
                    )
                    Row(
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp).clearAndSetSemantics { }
                    ) {
                        Icon(
                            item.icon, contentDescription = null, tint = fg,
                            modifier = Modifier.size(24.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                        )
                        if (selected) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                item.label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer { alpha = pillA }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Geniş ekran (>=840dp) yan menüsü: Sinema cam kapsül, dikey; aynı simge/etiket/semantik kuralları (`navLabelsFit`).
 * Haze kaynağı yok, cam düz dolgu (blur yok). Dashboard `RailWidth` kadar içeriği sağa alır.
 */
@Composable
fun SinemaNavRail(
    items: List<SinemaNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val railTheme = LocalAppTheme.current
    val accent = railTheme.effectiveAccentColor
    val railOnAccent = railTheme.effectiveOnAccentColor
    val railPassive = Sinema.textSecondary(railTheme)
    val win = LocalWindowClass.current
    val shape = RoundedCornerShape(32.dp)
    val railW = 72.dp
    val showLabels = navLabelsFit(railW.value - 8f, win.fontScale, items.maxOfOrNull { it.label.length } ?: 0)
    val haptic = LocalHapticFeedback.current
    Box(modifier.fillMaxHeight().systemBarsPadding().padding(start = 12.dp, top = 12.dp, bottom = 12.dp), contentAlignment = Alignment.CenterStart) {
        Column(
            Modifier.width(railW).sinemaRaised(shape, SinemaRaise.Card).padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { i, item ->
                val selected = i == selectedIndex
                val tint by animateColorAsState(if (selected) railOnAccent else railPassive, tween(SinemaMotion.Quick), label = "rail_icon")
                val labelTint by animateColorAsState(if (selected) railOnAccent else railPassive, tween(SinemaMotion.Quick), label = "rail_label")
                Column(
                    Modifier
                        .padding(horizontal = 6.dp)
                        .fillMaxWidth().heightIn(min = 56.dp)
                        .then(if (selected) Modifier.sinemaRaised(RoundedCornerShape(24.dp), SinemaRaise.Mini, fill = accent) else Modifier)
                        .animateContentSize()
                        .selectable(selected = selected, indication = null, interactionSource = remember { MutableInteractionSource() },
                            role = Role.Tab, onClick = {
                                if (!selected) haptic.performHapticFeedback(SinemaHaptics.Light)
                                onSelect(i)
                            }),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(24.dp))
                    if (showLabels && selected) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.label, style = Sinema.Nav.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold), color = labelTint,
                            maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics { }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gerçek yumuşak renkli parlama (çizimdeki `box-shadow: 0 dy blur color`): şeklin arkasına bulanık gölge katmanı çizer.
 * `Modifier.shadow` renk/spot'u cihazda zayıf kaldığı için glow bununla yapılır. Eleman içeriği üstüne çizer, şeklin içi görünmez.
 */
fun Modifier.sinemaGlow(color: Color, blur: Dp = Sinema.GlowBlur, dy: Dp = Sinema.GlowDy, shape: Shape): Modifier = this.drawWithCache {
    val androidPath = shapePath(shape, size, layoutDirection, this).asAndroidPath()
    val paint = androidx.compose.ui.graphics.Paint().asFrameworkPaint().apply {
        isAntiAlias = true
        this.color = android.graphics.Color.TRANSPARENT
        setShadowLayer(blur.toPx(), 0f, dy.toPx(), color.toArgb())
    }
    onDrawBehind { drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(androidPath, paint) } }
}

/**
 * GLOW DİSİPLİNİ (yon-renk-v2): renkli parlama YALNIZ ekranın tek birincil düğmesinde ve (ekranda birincil düğme yoksa) FAB'da.
 * Değer tek yerden: c1 α.22, blur 24dp, dy 10dp. [color] alfası yok sayılır.
 */
fun Modifier.sinemaPrimaryGlow(color: Color, shape: Shape): Modifier =
    sinemaGlow(color.copy(alpha = Sinema.GlowAlpha), Sinema.GlowBlur, Sinema.GlowDy, shape)

/** Renksiz yükseklik gölgesi (glow yerine): 0 4dp 12dp siyah α.35. */
fun Modifier.sinemaShade(shape: Shape): Modifier =
    // PERF: blur'lu setShadowLayer yerine yerel (RenderNode) gölge; opak dolu düğmelerde kullanılır.
    this.shadow(6.dp, shape, clip = false, ambientColor = Color.Black.copy(0.25f), spotColor = Color.Black.copy(Sinema.ShadeAlpha + 0.20f))

/** Sabit başlık altı yumuşak geçiş: içeriğin üst kenarı [height] boyunca solar (sert kesik yok). */
fun Modifier.sinemaTopFade(height: Dp = 24.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = height.toPx()),
            size = Size(size.width, height.toPx()), blendMode = BlendMode.DstIn
        )
    }

/**
 * Yumuşak geçişli işaret halkası (sert kontur YOK): şeklin iç kenarında 6-10dp'ye yayılan, üst-solda daha parlak / alt-sağda sönük renkli parıltı.
 * Üst üste binen sönük konturlar iç içe bir blur etkisi verir; seçili/aktif kart ve çiplerde `border` yerine kullanılır.
 */
fun Modifier.sinemaSoftRing(color: Color, shape: Shape, spread: Dp = 10.dp): Modifier = this.drawWithCache {
    // PERF: BlurMaskFilter (yazılım blur'u, her boyutta yeniden rasterize) kaldırıldı. Yerine şekle kırpılmış 3 kademeli
    // saydam kontur: iç kenara doğru α azalır (ucuz GPU stroke), yön gradyanı (üst-sol parlak) aynı kalır.
    val w = size.width
    val h = size.height
    val sp = spread.toPx()
    val clipP = shapePath(shape, size, layoutDirection, this).asAndroidPath()
    val a = color.alpha * 0.45f   // çok yumuşak / düşük α: yalnız aktif işareti
    fun argb(al: Float) = color.copy(alpha = a * al).toArgb()
    val shader = android.graphics.LinearGradient(
        0f, 0f, w, h,
        intArrayOf(argb(1f), argb(0.62f), argb(0.28f), argb(0.10f), argb(0.04f)),
        floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f), android.graphics.Shader.TileMode.CLAMP
    )
    // kontur şekil kenarında ortalanır, kırpma ile yalnız içteki yarısı görünür: genişlik 2x = iç bant
    val paints = listOf(sp * 2.0f to 0.30f, sp * 1.1f to 0.30f, sp * 0.45f to 0.32f).map { (sw, al) ->
        android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = sw
            alpha = (al * 255).toInt()
            this.shader = shader
        }
    }
    onDrawWithContent {
        drawContent()
        drawIntoCanvas { canvas ->
            val n = canvas.nativeCanvas
            n.save(); n.clipPath(clipP); paints.forEach { n.drawPath(clipP, it) }; n.restore()
        }
    }
}
