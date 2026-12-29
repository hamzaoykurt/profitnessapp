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
 * Sayfa zemini: kömür siyahı üstünde geniş, yumuşak ışık bulutları; çok ağır süzülüp biçim değiştirir.
 * Kenar, çizgi, şerit yok: kartlar öne çıkar, cam arkasında renk bulur.
 *
 * Ucuz tutma: 1/[KUCULTME] ölçekte ayrı katmana, saniyede en çok ~24 kez çizilir; kaydırma sırasında
 * yalnız hazır doku basılır. Gren tam çözünürlükte ayrı durur (bantlaşmayı kırar).
 * Android 12: gölgelendirici yok, aynı desen bir kez hesaplanıp sabit durur.
 */

/** Bir tam döngü (sn); hareketler bunun tam katlarıdır: başa sararken sıçrama olmaz. */
private const val TUR_SN = 100f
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
                        val g = bulutShader(size.width, size.height)
                        val firca = ShaderBrush(g)
                        onDrawBehind {
                            g.setFloatUniform("t", faz.floatValue)
                            drawRect(firca)
                        }
                    } else {
                        val resim = sabitResim(SinemaPalette.Current).asImageBitmap()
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

/** Işık bulutlarının eğimi (yatayla, derece): hafif çapraz, hareket hissi verir. */
private const val ACI = 58.0
private val YonX = cos(Math.toRadians(ACI)).toFloat()
private val YonY = -sin(Math.toRadians(ACI)).toFloat()

/** Cam çubukların (üst sekmeler, alt menü) arkasındaki ışık: cam, arkası aydınlık olunca seçilir. */
private const val UST_ISIK = 0.09f
private const val ALT_ISIK = 0.91f
/** Üst/alt ışık: vurgu rengine hafif çalan beyaz. */
private fun isikTonu(p: SinemaPalette) = floatArrayOf(0.10f + 0.03f * p.c1.red, 0.10f + 0.03f * p.c1.green, 0.10f + 0.03f * p.c1.blue)

/** Bulut: merkez (ekran ortası 0, genişlik 1), uzun ve kısa yarıçap, faz, güç; renk. */
private class Bulut(val x: Float, val y: Float, val uzun: Float, val kisa: Float, val faz: Float, val guc: Float, val ton: Int)

/** Güçler düşük tutulur: ikincil gri yazı bulutun üstünde de okunur. */
private val Bulutlar = arrayOf(
    Bulut(-0.38f, -0.62f, 0.62f, 0.30f, 0.0f, 0.24f, 0),
    Bulut(0.46f, -0.14f, 0.70f, 0.26f, 1.7f, 0.17f, 2),
    Bulut(-0.42f, 0.32f, 0.66f, 0.28f, 3.1f, 0.18f, 1),
    Bulut(0.36f, 0.72f, 0.64f, 0.32f, 4.6f, 0.22f, 0)
)

@RequiresApi(33)
private fun bulutShader(w: Float, h: Float) = RuntimeShader(BULUT_AGSL).apply {
    val zemin = Sinema.Page
    val palet = SinemaPalette.Current
    val tonlar = palet.bulut.map { floatArrayOf(it.red, it.green, it.blue) }
    val isik = isikTonu(palet)
    setFloatUniform("boyut", w, h)
    setFloatUniform("zemin", zemin.red, zemin.green, zemin.blue)
    setFloatUniform("yon", YonX, YonY)
    setFloatUniform("isik", isik[0], isik[1], isik[2])
    setFloatUniform("a", FloatArray(16) { val b = Bulutlar[it / 4]; when (it % 4) { 0 -> b.x; 1 -> b.y; 2 -> b.uzun; else -> b.kisa } })
    setFloatUniform("f", FloatArray(4) { Bulutlar[it].faz })
    setFloatUniform("b", FloatArray(16) { val b = Bulutlar[it / 4]; if (it % 4 == 3) b.guc else tonlar[b.ton][it % 4] })
}

private const val BULUT_AGSL = """
uniform float2 boyut;
uniform float t;
uniform float3 zemin;
uniform float2 yon;
uniform float3 isik;
uniform float4 a[4];
uniform float4 f;
uniform float4 b[4];

half4 main(float2 k) {
    float2 uv = k / boyut;
    float2 p = float2(uv.x - 0.5, (uv.y - 0.5) * 1.78);
    float w = 6.28318 * t;
    // yumuşak bükülme: bulutlar yuvarlak leke gibi durmaz, ağır ağır biçim değiştirir
    float2 q = p + 0.11 * float2(sin(p.y * 3.1 + 2.0 * w), sin(p.x * 3.7 - 3.0 * w));
    float3 c = zemin;
    for (int i = 0; i < 4; i++) {
        float2 m = a[i].xy + float2(0.16 * sin(2.0 * w + f[i]), 0.12 * cos(3.0 * w + f[i]));
        float2 r = q - m;
        float2 e = float2(dot(r, yon) / a[i].z, dot(r, float2(-yon.y, yon.x)) / a[i].w);
        c = mix(c, b[i].rgb, exp(-dot(e, e)) * b[i].a);
    }
    // üstte ve altta geniş, yumuşak ışık
    float2 ust = float2((uv.x - 0.5) / 0.75, (uv.y - $UST_ISIK) / 0.14);
    float2 alt = float2((uv.x - 0.5) / 0.75, (uv.y - $ALT_ISIK) / 0.13);
    c += isik * (exp(-dot(ust, ust)) + exp(-dot(alt, alt)));
    return half4(half3(c), 1.0);
}
"""

private val SabitResimler = HashMap<SinemaPalette, Bitmap>()
private fun sabitResim(p: SinemaPalette) = SabitResimler.getOrPut(p) { bulutResmi(SABIT_FAZ, p) }

/** Android 12 yedeği: [BULUT_AGSL] ile aynı hesap, küçük resme bir kez. */
private fun bulutResmi(t: Float, palet: SinemaPalette): Bitmap {
    val tonlar = palet.bulut.map { floatArrayOf(it.red, it.green, it.blue) }
    val isikRengi = isikTonu(palet)
    val w = 360
    val h = 640
    val zemin = Sinema.Page
    val c = FloatArray(3)
    val px = IntArray(w * h)
    val donus = 6.28318f * t
    for (j in 0 until h) for (i in 0 until w) {
        val ux = (i + 0.5f) / w
        val uy = (j + 0.5f) / h
        val x = ux - 0.5f
        val y = (uy - 0.5f) * 1.78f
        val qx = x + 0.11f * sin(y * 3.1f + 2f * donus)
        val qy = y + 0.11f * sin(x * 3.7f - 3f * donus)
        c[0] = zemin.red; c[1] = zemin.green; c[2] = zemin.blue
        for (b in Bulutlar) {
            val rx = qx - b.x - 0.16f * sin(2f * donus + b.faz)
            val ry = qy - b.y - 0.12f * cos(3f * donus + b.faz)
            val boyuna = (rx * YonX + ry * YonY) / b.uzun
            val enine = (-rx * YonY + ry * YonX) / b.kisa
            val m = exp(-(boyuna * boyuna + enine * enine)) * b.guc
            for (n in 0..2) c[n] += (tonlar[b.ton][n] - c[n]) * m
        }
        val ix = (ux - 0.5f) / 0.75f
        val ust = (uy - UST_ISIK) / 0.14f
        val alt = (uy - ALT_ISIK) / 0.13f
        val isik = exp(-(ix * ix + ust * ust)) + exp(-(ix * ix + alt * alt))
        for (n in 0..2) c[n] = (c[n] + isikRengi[n] * isik).coerceAtMost(1f)
        px[j * w + i] = android.graphics.Color.rgb(c[0], c[1], c[2])
    }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}
