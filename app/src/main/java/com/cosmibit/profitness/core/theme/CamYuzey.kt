package com.cosmibit.profitness.core.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/*
 * Cam yüzey: arkadaki ekranı bulanık gösterir, kenarda mercek gibi büker, ışık sol üstten vurur.
 * Yalnız yüzen şeylerde (alt menü, alttan açılan pencere, onay kartı); kaydırılan listede kullanma.
 * Arka görüntü ekran görüntüsü değil, [camKaynak] ile işaretlenen içeriğin çizim katmanı.
 * Kenar bükülmesi Android 13+; 12'de bulanıklık + ton + ışık çizgisi.
 */

/** Camın arkasında görünecek içerik. */
@Stable
class CamArka internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Unspecified)
}

/** null ise cam düz opak yüzey olarak çizilir (arkada doğru görüntü yoksa). */
val LocalCamArka = staticCompositionLocalOf<CamArka?> { null }

@Composable
fun rememberCamArka(): CamArka {
    val layer = rememberGraphicsLayer()
    return remember(layer) { CamArka(layer) }
}

/** Bu içeriği camın arka görüntüsü yapar. Cam yüzey bu içeriğin İÇİNDE aynı pencerede durmamalı. */
fun Modifier.camKaynak(arka: CamArka): Modifier = this
    .onGloballyPositioned { arka.origin = it.positionOnScreen() }
    .drawWithContent {
        arka.layer.record { this@drawWithContent.drawContent() }
        drawLayer(arka.layer)
    }

/**
 * [ton]: yüzey renginin arkaya karışma oranı; yazı okunurluğu buradan gelir (çok yazılı yüzeyde yüksek).
 * [koseYaricapi]: [shape] köşe yarıçapı (kenar bükülmesi için).
 */
fun Modifier.camYuzey(
    shape: Shape,
    koseYaricapi: Dp,
    arka: CamArka?,
    ton: Float,
    golge: Dp = 16.dp,
    renk: Color = Sinema.Surface
): Modifier = composed {
    val glass = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    this
        .shadow(golge, shape, ambientColor = Color.Black.copy(0.5f), spotColor = Color.Black.copy(0.6f))
        .clip(shape)
        .onGloballyPositioned { origin = it.positionOnScreen() }
        .drawWithCache {
            val blur = 18.dp.toPx()
            val bends = Build.VERSION.SDK_INT >= 33
            val size = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
            if (arka != null && size.width > 0 && size.height > 0) {
                glass.renderEffect = if (Build.VERSION.SDK_INT >= 33) {
                    bentGlass(this.size.width, this.size.height, koseYaricapi.toPx(), 1.dp.toPx(), blur, renk, ton)
                        .asComposeRenderEffect()
                } else {
                    RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP).asComposeRenderEffect()
                }
            }
            val outline = shape.createOutline(this.size, layoutDirection, this)
            // ışık sol üstten: orada parlak, ortada sönük, sağ altta ince yansıma
            val edge = Brush.linearGradient(
                0f to Color.White.copy(0.55f), 0.35f to Color.White.copy(0.12f),
                0.7f to Color.White.copy(0.05f), 1f to Color.White.copy(0.24f),
                start = Offset.Zero, end = Offset(this.size.width, this.size.height), tileMode = TileMode.Clamp
            )
            val stroke = Stroke(2.dp.toPx())   // yarısı clip ile kesilir: 1dp çizgi
            onDrawWithContent {
                val from = arka?.origin ?: Offset.Unspecified
                if (arka != null && from != Offset.Unspecified && origin != Offset.Unspecified) {
                    glass.record(size = size) {
                        drawRect(Sinema.Page)
                        translate(from.x - origin.x, from.y - origin.y) { drawLayer(arka.layer) }
                    }
                    drawLayer(glass)
                    if (!bends) drawRect(renk.copy(alpha = ton))
                } else {
                    drawRect(renk)
                }
                drawContent()
                drawOutline(outline, edge, style = stroke)
            }
        }
}

@RequiresApi(33)
private fun bentGlass(w: Float, h: Float, radius: Float, dp: Float, blur: Float, tint: Color, amount: Float): RenderEffect {
    val shader = RuntimeShader(CAM_AGSL)
    shader.setFloatUniform("size", w, h)
    shader.setFloatUniform("radius", radius)
    shader.setFloatUniform("dp", dp)
    shader.setFloatUniform("tint", tint.red, tint.green, tint.blue)
    shader.setFloatUniform("amount", amount)
    return RenderEffect.createChainEffect(
        RenderEffect.createRuntimeShaderEffect(shader, "content"),
        RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
    )
}

private const val CAM_AGSL = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float dp;
uniform float3 tint;
uniform float amount;

float edge(float2 p) {
    float2 d = abs(p - size * 0.5) - size * 0.5 + radius;
    return length(max(d, float2(0.0))) + min(max(d.x, d.y), 0.0) - radius;
}
half4 main(float2 p) {
    float d = edge(p);
    float2 n = float2(edge(p + float2(1.0, 0.0)) - edge(p - float2(1.0, 0.0)), edge(p + float2(0.0, 1.0)) - edge(p - float2(0.0, 1.0)));
    n = n / (length(n) + 0.0001);
    // kalın cam kenarı: arkasını içeri doğru büker
    float rim = 1.0 - clamp(-d / (22.0 * dp), 0.0, 1.0);
    float2 g = clamp(p - n * rim * rim * 32.0 * dp, float2(0.5), size - 0.5);
    float3 c = float3(content.eval(g).rgb);
    float gray = dot(c, float3(0.3, 0.59, 0.11));
    c = clamp(mix(float3(gray), c, 1.5), 0.0, 1.0);
    c = mix(c, tint, amount);
    float y = clamp(p.y / size.y, 0.0, 1.0);
    c += float3(0.045) * (1.0 - y) * (1.0 - y);
    float lit = max(dot(n, normalize(float2(-0.45, -1.0))), 0.0);
    c += float3(0.10) * exp(d / (5.0 * dp)) * lit;
    return half4(half3(clamp(c, 0.0, 1.0)), 1.0);
}
"""
