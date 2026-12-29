package com.cosmibit.profitness.core.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Sayfa zemini: hız şeritleri. Kömür siyahı üstünde eğik, yumuşak kenarlı bantlar kendi yönünde çok yavaş akar;
 * yana ağır ağır süzülür, alta doğru zemine karışır. Çelik grisi + siyah + ateş vurgu.
 *
 * Ucuz tutma: bantlar 1/[KUCULTME] ölçekte ayrı katmana, saniyede en çok ~24 kez çizilir; kaydırma sırasında
 * yalnız hazır doku basılır. Gren tam çözünürlükte ayrı durur (bantlaşmayı kırar).
 * Android 12: gölgelendirici yok, aynı desen bir kez hesaplanıp sabit durur.
 */

/** Bir tam döngü (sn); her şerit [ARALIK] kadar yol alır: başa sararken sıçrama olmaz. */
private const val TUR_SN = 110f
private const val KUCULTME = 3
private const val KARE_ARASI_MS = 40L
/** Hareket kapalıyken / Android 12'de gösterilen an. */
private const val SABIT_FAZ = 0.05f

/** Bütün sayfalar aynı saati okur: üstüne sayfa açılınca desen atlamaz. */
private fun akisFazi(): Float =
    (SystemClock.uptimeMillis() % (TUR_SN * 1000f).toLong()) / (TUR_SN * 1000f)

@Composable
internal fun SporZemin(modifier: Modifier = Modifier) {
    val hareket = rememberSinemaMotionOn() && Build.VERSION.SDK_INT >= 33
    val faz = remember { mutableFloatStateOf(if (hareket) akisFazi() else SABIT_FAZ) }
    LaunchedEffect(hareket) {
        while (hareket) {
            withFrameNanos { faz.floatValue = akisFazi() }   // değer yalnız çizimde okunur
            delay(KARE_ARASI_MS)
        }
    }
    Box(modifier.fillMaxSize().clipToBounds()) {
        Spacer(
            Modifier
                .layout { m, c ->
                    val w = (c.maxWidth + KUCULTME - 1) / KUCULTME
                    val h = (c.maxHeight + KUCULTME - 1) / KUCULTME
                    val p = m.measure(Constraints.fixed(w, h))
                    layout(c.maxWidth, c.maxHeight) {
                        p.placeWithLayer(0, 0) {
                            scaleX = KUCULTME.toFloat(); scaleY = KUCULTME.toFloat()
                            transformOrigin = TransformOrigin(0f, 0f)
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                    }
                }
                .drawWithCache {
                    if (Build.VERSION.SDK_INT >= 33) {
                        val g = seritShader(size.width, size.height)
                        val firca = ShaderBrush(g)
                        onDrawBehind {
                            g.setFloatUniform("t", faz.floatValue)
                            drawRect(firca)
                        }
                    } else {
                        val resim = SabitResim.asImageBitmap()
                        val boy = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        onDrawBehind { drawImage(resim, dstSize = boy, filterQuality = FilterQuality.High) }
                    }
                }
        )
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val gren = ShaderBrush(BitmapShader(GrenResmi, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
            onDrawBehind { drawRect(gren) }
        })
    }
}

/** Neredeyse görünmez gren: 0-3/255 açıklık. */
private val GrenResmi: Bitmap by lazy {
    val n = 128
    val r = java.util.Random(7)
    Bitmap.createBitmap(IntArray(n * n) { (r.nextInt(4) shl 24) or 0xFFFFFF }, n, n, Bitmap.Config.ARGB_8888)
}

/** Koşu şeritlerinin yatayla açısı ve bir şeridin tekrar etme aralığı (genişlik = 1). */
private const val ACI = 58.0
private const val ARALIK = 3f
private val YonX = cos(Math.toRadians(ACI)).toFloat()
private val YonY = -sin(Math.toRadians(ACI)).toFloat()
/** Şerit kenar yumuşaklığı: kenarlar net çizgi gibi durmaz. */
private const val KENAR = 0.05f
/** Yana süzülme: genişliğin oranı; tur başına 4 salınım (~27 sn), başa sararken sıçrama olmaz. */
private const val SALINIM = 0.07f

/** Cam çubukların (üst sekmeler, alt menü) arkasındaki ışık: cam, arkası aydınlık olunca seçilir. */
private const val UST_ISIK = 0.09f
private const val ALT_ISIK = 0.91f
private val Isik = floatArrayOf(0.170f, 0.140f, 0.128f)

private val Gri = floatArrayOf(0.235f, 0.235f, 0.240f)
private val Vurgu = floatArrayOf(1f, 0.263f, 0.086f)
private val Siyah = floatArrayOf(0.012f, 0.012f, 0.012f)

/** Şerit: eksenden uzaklık, yarı genişlik, faz, boy (< [ARALIK]), güç; renk. Koordinat: ekran ortası 0, genişlik 1. */
private class Serit(val yer: Float, val yari: Float, val faz: Float, val boy: Float, val guc: Float, val renk: FloatArray)

/** Vurgu şeridi gücü .62'yi geçmesin: ikincil gri yazı şeridin üstünde de ~4.5:1 kalır. */
private val Seritler = arrayOf(
    Serit(-0.80f, 0.130f, 0.2f, 2.2f, 0.60f, Gri),
    Serit(-0.54f, 0.100f, 1.3f, 2.2f, 0.90f, Siyah),
    Serit(-0.36f, 0.055f, 0.4f, 2.7f, 0.60f, Vurgu),
    Serit(-0.13f, 0.140f, 0.9f, 2.4f, 0.65f, Gri),
    Serit(0.10f, 0.050f, 2.4f, 2.2f, 0.90f, Siyah),
    Serit(0.21f, 0.045f, 1.9f, 2.7f, 0.62f, Vurgu),
    Serit(0.42f, 0.130f, 2.6f, 2.5f, 0.65f, Gri),
    Serit(0.64f, 0.055f, 0.3f, 2.7f, 0.58f, Vurgu),
    Serit(0.84f, 0.120f, 1.6f, 2.3f, 0.60f, Gri)
)

@RequiresApi(33)
private fun seritShader(w: Float, h: Float) = RuntimeShader(SERIT_AGSL).apply {
    val zemin = Sinema.Page
    setFloatUniform("boyut", w, h)
    setFloatUniform("zemin", zemin.red, zemin.green, zemin.blue)
    setFloatUniform("yon", YonX, YonY)
    setFloatUniform("a", FloatArray(36) { val s = Seritler[it / 4]; when (it % 4) { 0 -> s.yer; 1 -> s.yari; 2 -> s.faz; else -> s.boy } })
    setFloatUniform("b", FloatArray(36) { val s = Seritler[it / 4]; if (it % 4 == 3) s.guc else s.renk[it % 4] })
}

private val SERIT_AGSL = """
uniform float2 boyut;
uniform float t;
uniform float3 zemin;
uniform float2 yon;
uniform float4 a[9];
uniform float4 b[9];

half4 main(float2 k) {
    float2 p = float2(k.x / boyut.x - 0.5, (k.y / boyut.y - 0.5) * 1.78);
    float boyuna = dot(p, yon);
    float enine = dot(p, float2(-yon.y, yon.x));
    float3 c = zemin;
    for (int i = 0; i < 9; i++) {
        float d = enine - a[i].x - $SALINIM * sin(6.28318 * 4.0 * t + a[i].z * 2.7);
        float w = a[i].y;
        // üst kenar belirgin, alta doğru biraz sönükleşir
        float en = smoothstep(-w - $KENAR, -w + $KENAR, d) * (1.0 - 0.6 * smoothstep(-w, w, d)) * (1.0 - smoothstep(w - $KENAR, w + $KENAR, d));
        // uzun çözülen kuyruk, yumuşak burun
        float q = mod(boyuna - (t + a[i].z / $ARALIK) * $ARALIK, $ARALIK);
        float boy = smoothstep(0.0, a[i].w * 0.72, q) * (1.0 - smoothstep(a[i].w * 0.72, a[i].w, q));
        c = mix(c, b[i].rgb, en * boy * b[i].a);
    }
    // üstte ve altta geniş, yumuşak ışık
    float2 uv = k / boyut;
    float2 ust = float2((uv.x - 0.5) / 0.75, (uv.y - $UST_ISIK) / 0.14);
    float2 alt = float2((uv.x - 0.5) / 0.75, (uv.y - $ALT_ISIK) / 0.13);
    c += float3(${Isik[0]}, ${Isik[1]}, ${Isik[2]}) * (exp(-dot(ust, ust)) + exp(-dot(alt, alt)));
    return half4(half3(c), 1.0);
}
"""

private val SabitResim: Bitmap by lazy { seritResmi(SABIT_FAZ) }

/** Android 12 yedeği: [SERIT_AGSL] ile aynı hesap, küçük resme bir kez. */
private fun seritResmi(t: Float): Bitmap {
    val w = 360
    val h = 640
    fun ss(a: Float, b: Float, v: Float): Float { val q = ((v - a) / (b - a)).coerceIn(0f, 1f); return q * q * (3f - 2f * q) }
    val zemin = Sinema.Page
    val c = FloatArray(3)
    val px = IntArray(w * h)
    for (j in 0 until h) for (i in 0 until w) {
        val x = (i + 0.5f) / w - 0.5f
        val y = ((j + 0.5f) / h - 0.5f) * 1.78f
        val boyuna = x * YonX + y * YonY
        val enine = -x * YonY + y * YonX
        c[0] = zemin.red; c[1] = zemin.green; c[2] = zemin.blue
        for (s in Seritler) {
            val d = enine - s.yer - SALINIM * sin(6.28318f * 4f * t + s.faz * 2.7f)
            val en = ss(-s.yari - KENAR, -s.yari + KENAR, d) * (1f - 0.6f * ss(-s.yari, s.yari, d)) * (1f - ss(s.yari - KENAR, s.yari + KENAR, d))
            if (en <= 0f) continue
            val q = (boyuna - t * ARALIK - s.faz).mod(ARALIK)
            val m = en * ss(0f, s.boy * 0.72f, q) * (1f - ss(s.boy * 0.72f, s.boy, q)) * s.guc
            for (n in 0..2) c[n] += (s.renk[n] - c[n]) * m
        }
        val ix = x / 0.75f
        val uy = (j + 0.5f) / h
        val ust = (uy - UST_ISIK) / 0.14f
        val alt = (uy - ALT_ISIK) / 0.13f
        val isik = exp(-(ix * ix + ust * ust)) + exp(-(ix * ix + alt * alt))
        for (n in 0..2) c[n] = (c[n] + Isik[n] * isik).coerceAtMost(1f)
        px[j * w + i] = android.graphics.Color.rgb(c[0], c[1], c[2])
    }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}
