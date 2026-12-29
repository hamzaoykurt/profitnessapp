package com.cosmibit.profitness.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * RENK SİSTEMİ v4 "Tempo": TEK SABİT TEMA; kullanıcı seçimi yok. Tek vurgu: ateş kırmızısı, kömür siyahı üstünde.
 * c1 = hi = vurgu (ana eylem, seçili, ölçülen; üstünde siyah yazı ~5.7:1), press = c1 biraz koyu, soft = c1 dolgu izi,
 * ödül = açık ton [Sinema.Gold], hata = [Sinema.Alert].
 * Token'lar yalnız buradan okunur; ileride tema eklemek = yeni bir [SinemaPalette] değeri + [SinemaPalette.Current] seçimi.
 */
@Immutable
data class SinemaPalette(
    val name: String,
    /** Dokun: birincil düğme, seçili taş/gün, açık anahtar, link. */
    val c1: Color,
    /** Basılı hal. */
    val press: Color,
    /** c2 (mercan): ilerleme halkası/çubuk, grafik, ikon, tamamlanan set örtüsü, AI kıvılcımı. */
    val hi: Color,
    /** c2 açık: pembe METİN/rozet yazısı (Page/Surface/Elevated üstünde ≥4.5). */
    val hiText: Color,
    /** Kart üstü dolgu izi (c1 α.14'ün #15171C üstü bileşkesi). */
    val soft: Color,
    /** SinemaBackdrop tepe ışığı alfası. */
    val glowAlpha: Float
) {
    companion object {
        val Tempo = SinemaPalette(
            name = "Tempo",
            c1 = Color(0xFFFF5529),
            press = Color(0xFFE8461A),
            hi = Color(0xFFFF5529),
            hiText = Color(0xFFFF7A57),
            soft = Color(0xFF36170F),   // c1 α.14 üzeri kart rengi
            glowAlpha = 0.07f           // zemin ışığı: küçük ve soluk (v3 değerlendirme §1)
        )

        /** Uygulamanın tek teması. */
        val Current: SinemaPalette = Tempo
    }
}

/** Etkin palet (tek sabit tema; kayıtlı eski renk tercihi yok sayılır). */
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
