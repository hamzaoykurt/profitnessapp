package com.cosmibit.profitness.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color

/**
 * RENK SİSTEMİ v5: koyu tema tek, vurgu rengini kullanıcı Ayarlar'dan seçer ([AccentChoice]).
 * c1 = hi = vurgu (ana eylem, seçili, ölçülen; üstünde siyah yazı), press = c1 biraz koyu, soft = c1 dolgu izi,
 * ödül = açık ton [Sinema.Gold], hata = [Sinema.Alert]. Zemin ışık bulutları da bu renkten gelir.
 */
@Immutable
data class SinemaPalette(
    val name: String,
    /** Dokun: birincil düğme, seçili taş/gün, açık anahtar, link. */
    val c1: Color,
    /** Basılı hal. */
    val press: Color,
    /** c2: ilerleme halkası/çubuk, grafik, ikon, tamamlanan set örtüsü, AI kıvılcımı. */
    val hi: Color,
    /** c2 açık: vurgu METNİ/rozet yazısı (Page/Surface/Elevated üstünde >=4.5). */
    val hiText: Color,
    /** Kart üstü dolgu izi (c1 α.14'ün #15171C üstü bileşkesi). */
    val soft: Color,
    /** Ödül tonu: kupa, rekor, seri, XP. */
    val gold: Color,
    /** Zemin bulutlarının üç tonu: ana, ikinci, koyu. */
    val bulut: List<Color>,
    /** SinemaBackdrop tepe ışığı alfası. */
    val glowAlpha: Float = 0.07f
) {
    companion object {
        /** Etkin palet; MainActivity kayıtlı seçime göre yazar, okuyan her yer kendini yeniler. */
        var Current: SinemaPalette
            get() = secilen ?: AtesPaleti
            set(value) { secilen = value }

        private var secilen by mutableStateOf<SinemaPalette?>(null)
    }
}

private fun palet(name: String, c1: Long, press: Long, hiText: Long, soft: Long, gold: Long = hiText, bulut: List<Color>? = null): SinemaPalette {
    val ana = Color(c1)
    return SinemaPalette(
        name = name, c1 = ana, press = Color(press), hi = ana, hiText = Color(hiText), soft = Color(soft), gold = Color(gold),
        bulut = bulut ?: listOf(ana, lerp(ana, Color(hiText), 0.6f), lerp(ana, Color(0xFF0F0F10), 0.4f))
    )
}

/** Varsayılan. Enum dışında durur: [SinemaPalette.Current] ile enum birbirini beklemesin. */
private val AtesPaleti = palet("Ateş", 0xFFFF5529, 0xFFE8461A, 0xFFFF7A57, 0xFF36170F, gold = 0xFFFF8A5C,
        bulut = listOf(Color(1f, 0.36f, 0.20f), Color(0.98f, 0.52f, 0.30f), Color(0.62f, 0.30f, 0.26f)))

/** Ayarlardaki vurgu rengi seçenekleri; [name] ile saklanır. */
enum class AccentChoice(val tr: String, val en: String, val palette: SinemaPalette) {
    ATES("Ateş", "Fire", AtesPaleti),
    MAVI("Mavi", "Blue", palet("Mavi", 0xFF3DA5FF, 0xFF2A8FE8, 0xFF7CC1FF, 0xFF102436)),
    YESIL("Neon", "Neon", palet("Neon", 0xFFB4F13A, 0xFF9DD62A, 0xFFC9F76E, 0xFF222C10)),
    TURKUAZ("Turkuaz", "Teal", palet("Turkuaz", 0xFF22D3C0, 0xFF16B9A8, 0xFF6BE5D8, 0xFF0E2C29)),
    MOR("Mor", "Purple", palet("Mor", 0xFFA98BFF, 0xFF9274EC, 0xFFC0AAFF, 0xFF211B36)),
    PEMBE("Pembe", "Pink", palet("Pembe", 0xFFFF5C93, 0xFFE84A7F, 0xFFFF8AB2, 0xFF36131F))
}

/** Etkin palet (kullanıcının seçtiği vurgu rengi). */
@Suppress("UnusedReceiverParameter")
val AppThemeState.palette: SinemaPalette get() = SinemaPalette.Current

/** c1 = DOKUN. [effectiveAccentColor] ile aynı değer. */
val AppThemeState.accentColor: Color get() = palette.c1
val AppThemeState.accentPress: Color get() = palette.press
/** hi = c1 ile aynı vurgu (ölç + ikon). */
val AppThemeState.accentHi: Color get() = palette.hi
val AppThemeState.accentSoft: Color get() = palette.soft
/** Ödül = vurgunun açık tonu (sarı yok): kupa, rekor, seri, XP. Dolgu düğme/zemin olmaz. */
@Suppress("UnusedReceiverParameter")
val AppThemeState.rewardGold: Color get() = Sinema.Gold

/** Metin varyantları: pembe metin = c2 açık (#FFB0CE), altın metin = #FFE29A; ikisi de Elevated üstünde ≥4.5. */
val AppThemeState.accentHiTextColor: Color get() = if (Sinema.koyu) palette.hiText else palette.hi.darkenForContrast(Sinema.Page)
val AppThemeState.rewardGoldTextColor: Color get() = rewardGold.lightenForTextContrast(Sinema.Elevated)

// ── Geriye uyum köprüsü (çağrı yerleri rolüne göre ayrılınca silinecek) ─────────────────────────

@Deprecated("c2 kalktı: ölç rolü için accentHi kullan.", ReplaceWith("accentHi"))
val AppThemeState.accent2Color: Color get() = accentHi

@Deprecated("c2 kalktı: ölç rolü için accentHiTextColor kullan.", ReplaceWith("accentHiTextColor"))
val AppThemeState.accent2TextColor: Color get() = accentHiTextColor

/** Köprü: c3 yok; nötr ikincil. Yeni kodda rol: ikon/çip = accentHi. */
@Deprecated("c3 kalktı: ödülse rewardGold, değilse nötr (Sinema.TextSecondary / Sinema.Text) kullan.")
@Suppress("UnusedReceiverParameter")
val AppThemeState.accent3Color: Color get() = Sinema.TextSecondary

@Deprecated("c3 kalktı: ödülse rewardGoldTextColor, değilse nötr (Sinema.TextSecondary) kullan.")
@Suppress("UnusedReceiverParameter")
val AppThemeState.accent3TextColor: Color get() = Sinema.TextSecondary
