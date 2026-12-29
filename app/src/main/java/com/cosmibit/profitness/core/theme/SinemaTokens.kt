package com.cosmibit.profitness.core.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * SİNEMA ortak tokenları (.ekip/yon-cam-siyah.md "Tek koyu tema"). TEK KOYU TEMA: saf siyah/beyaz yok,
 * karartma/gölge siyah değil sayfa rengi (+alfa). Bileşene hex gömülmez, buradan okunur.
 * `t` parametreleri geriye uyum için durur; değer temaya bakmaz.
 */
object Sinema {
    /** Yalnız vurgu üstü yazı rengi (cam tinti DEĞİL). */
    val Ink = Color(0xFF0B0B0B)
    val White = Color.White
    var koyu by androidx.compose.runtime.mutableStateOf(true)

    // ── Tek koyu tema değerleri ────────────────────────────────────────────
    /** Zemin: nötr kömür siyahı, mavi/kahve çalmaz (kart katmanları bundan türer; deneme: .ekip/kanit/zemin-*). */
    val Page get() = if (koyu) Color(0xFF0F0F10) else Color(0xFFF3F4F6)
    val Surface get() = if (koyu) androidx.compose.ui.graphics.lerp(Page, Color.White, 0.07f) else Color(0xFFFFFFFF)
    val Elevated get() = if (koyu) androidx.compose.ui.graphics.lerp(Page, Color.White, 0.11f) else Color(0xFFFFFFFF)
    val Text get() = if (koyu) Color(0xFFF6F6F6) else Color(0xFF17181B)
    val TextSecondary get() = if (koyu) Color(0xFFD0D0D0) else Color(0xFF55585F)
    /** Üçüncül / pasif metin-ikon. */
    val TextTertiary get() = if (koyu) Color(0xFFB4B4B4) else Color(0xFF6E7178)
    val Line get() = if (koyu) Color.White.copy(0.09f) else Color.Black.copy(0.09f)

    // ── Temadan bağımsız sabitler (.ekip/yon-renk-v2.md) ──────────────────
    /** Ödül = vurgunun açık tonu (sarı/altın yok): kupa, rekor, seri, XP. */
    val Gold get() = SinemaPalette.Current.gold
    /** Yalnız gerçek altın madalya / altın rütbe işareti. */
    val Madalya = Color(0xFFFFD23F)
    /** Hata / silme / atlandı (her zaman ikon + metinle). */
    val Alert = Color(0xFFFF6680)

    // ── Glow disiplini: yalnız ekranın tek birincil düğmesi (+ birincil yoksa FAB) ──
    const val GlowAlpha = 0.22f
    val GlowBlur = 24.dp
    val GlowDy = 10.dp
    /** Renksiz yükseklik gölgesi (glow yerine): 0 4dp 12dp siyah α.35. */
    const val ShadeAlpha = 0.35f
    val ShadeBlur = 12.dp
    val ShadeDy = 4.dp

    fun page(@Suppress("UNUSED_PARAMETER") t: AppThemeState) = Page
    fun surface(@Suppress("UNUSED_PARAMETER") t: AppThemeState) = Surface
    fun elevated(@Suppress("UNUSED_PARAMETER") t: AppThemeState) = Elevated
    fun text(@Suppress("UNUSED_PARAMETER") t: AppThemeState) = Text
    fun textSecondary(@Suppress("UNUSED_PARAMETER") t: AppThemeState) = TextSecondary
    fun line(@Suppress("UNUSED_PARAMETER") t: AppThemeState) = Line

    /** Karartma rengi: sayfa rengi + alfa (siyah değil). */
    fun scrim(alpha: Float) = Page.copy(alpha = alpha)

    // ── Fotoğraf üstü karartma (alfalar kontrast hesabının dayanağı) ───────
    /** ALT: 0→%30H: 0 · %48H: .72 · %100H: .90 (sayfa rengi) */
    val BottomScrim: Brush get() = Brush.verticalGradient(
        0f to Color.Transparent,
        0.30f to Color.Transparent,
        0.48f to Page.copy(0.72f),
        1f to Page.copy(0.90f)
    )
    const val TopScrimStrongAlpha = 0.70f
    const val TopScrimMidAlpha = 0.60f

    // ── Tipografi (başlık/rakam: Barlow Condensed eğik; gövde: Sora; rakamlar tnum) ───────────────────────
    private const val TNUM = "tnum"
    val Display = TextStyle(
        fontFamily = BaslikFontFamily, fontWeight = FontWeight.Black, fontSize = 104.sp,
        lineHeight = 0.95.em, letterSpacing = (-0.02).em, fontFeatureSettings = TNUM
    )
    val Title = TextStyle(
        fontFamily = BaslikFontFamily, fontWeight = FontWeight.Black, fontSize = 34.sp,
        lineHeight = 1.0.em, letterSpacing = 0.em, fontFeatureSettings = TNUM
    )
    val ScreenTitle = TextStyle(
        fontFamily = BaslikFontFamily, fontWeight = FontWeight.Black, fontSize = 40.sp,
        lineHeight = 1.0.em, letterSpacing = 0.em
    )
    val Metric = TextStyle(
        fontFamily = BaslikFontFamily, fontWeight = FontWeight.Black, fontSize = 50.sp,
        lineHeight = 1.0.em, letterSpacing = (-0.01).em, fontFeatureSettings = TNUM
    )
    val Body = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp
    )
    val Label = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        lineHeight = 16.sp, letterSpacing = 0.10.em, fontFeatureSettings = TNUM
    )
    val Nav = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp
    )

    // ── Hareket süreleri (ms) ──────────────────────────────────────────────
    const val PagerSettleMs = 320
    const val KenBurnsMs = 14000
    const val SweepMs = 500
    const val NavMs = 200
}

/**
 * Tek tipografi ölçeği (sp). Satır içi `fontSize = N.sp` yerine bunlar kullanılır; ağırlık/renk çağrı yerinde kalır.
 * Ekran başlığı ve dev rakamlar Sinema.ScreenTitle/Display/Metric + SinemaFitText ile kalır. Stiller: SinemaType.*Style.
 */
object SinemaType {
    val Caption = 12.sp
    val BodySm = 13.sp
    val Body = 14.sp
    val BodyLg = 16.sp
    val Title = 18.sp
    val Headline = 22.sp

    val CaptionStyle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = Caption, lineHeight = 16.sp)
    val BodySmStyle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = BodySm, lineHeight = 18.sp)
    val BodyStyle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = Body, lineHeight = 20.sp)
    val BodyLgStyle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = BodyLg, lineHeight = 24.sp)
    val TitleStyle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = Title, lineHeight = 24.sp)
    val HeadlineStyle = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = Headline, lineHeight = 28.sp, letterSpacing = (-0.01).em)
}

/** Tek yarıçap ölçeği (sert: 8 / 10 / 14 / 16 / 18 / kapsül); adlar eski ölçüden kalma. */
object SinemaRadius {
    val R12 = 8.dp
    val R16 = 10.dp
    val R20 = 14.dp
    val R24 = 16.dp
    val R28 = 18.dp
    val Pill = RoundedCornerShape(percent = 50)
}

private val IngilizceSpor = setOf(
    "incline", "decline", "training", "fitness", "lifting", "lift", "deadlift", "hip", "kick", "kickback", "kickbacks", "raise", "raises", "side",
    "tricep", "triceps", "bicep", "biceps", "extension", "extensions", "climber", "climbers", "pike", "machine", "sit", "spider", "bird", "twist", "twists",
    "pistol", "russian", "romanian", "military", "running", "cardio", "mobility", "building", "bodybuilding", "weight", "weighted", "wide", "grip",
    "standing", "lying", "swing", "swings", "single", "stiff", "assisted", "alternating", "skipping", "resistance", "strength", "hiit", "intensity", "medicine", "push", "pull", "split"
)

/** Büyük harf başlık: Türkçe kelimede i→İ, bilinen İngilizce spor kelimesinde i→I (INCLINE, TRAINING). */
fun String.baslikUpper(theme: AppThemeState): String =
    split(" ").joinToString(" ") { k ->
        if (k.lowercase(java.util.Locale.ENGLISH).trim { !it.isLetter() } in IngilizceSpor) k.uppercase(java.util.Locale.ENGLISH) else k.sinemaUpper(theme)
    }

/** Label stili BÜYÜK HARF: Türkçe için i/İ doğru dönüşümü. */
fun String.sinemaUpper(theme: AppThemeState): String =
    uppercase(if (theme.language == AppLanguage.ENGLISH) java.util.Locale.ENGLISH else java.util.Locale.forLanguageTag("tr-TR"))
