package com.cosmibit.profitness.core.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Renk v4 "Tempo" (ateş kırmızısı): varsayılan vurgu, renk seçenekleri ve geriye uyum köprüsü. */
@Suppress("DEPRECATION")
class AccentTriadTest {
    private val theme = AppThemeState()

    @Test fun tempoTokensMatchDirection() {
        val p = SinemaPalette.Current
        assertEquals(AccentChoice.ATES.palette, p)
        assertEquals(Color(0xFFFF5529), p.c1)
        assertEquals(Color(0xFFE8461A), p.press)
        assertEquals(Color(0xFFFF5529), p.hi)
        assertEquals(Color(0xFFFF7A57), p.hiText)
        assertEquals(Color(0xFF36170F), p.soft)
        assertEquals(0.07f, p.glowAlpha)
        assertEquals(0.07f, SinemaBackdropTopAlpha)
    }

    @Test fun everyAccentKeepsDarkTextReadable() {
        AccentChoice.entries.forEach {
            assertEquals(it.name, Color.Black, it.palette.c1.readableOnAccentColor())
            assertEquals(3, it.palette.bulut.size)
        }
    }

    @Test fun publicApiReadsPalette() {
        assertEquals(AccentChoice.ATES.palette.c1, theme.accentColor)
        assertEquals(AccentChoice.ATES.palette.c1, theme.effectiveAccentColor)
        assertEquals(AccentChoice.ATES.palette.hi, theme.accentHi)
        assertEquals(AccentChoice.ATES.palette.press, theme.accentPress)
        assertEquals(Color(0xFFFF8A5C), theme.rewardGold)
        assertEquals(Color(0xFFFF7A57), theme.accentHiTextColor)
        assertEquals(theme.rewardGold, theme.rewardGoldTextColor)
        assertEquals(Sinema.Ink, theme.effectiveOnAccentColor)
    }

    @Test fun legacyBridgeHasNoSideHues() {
        // c2 → ölç (hi); c3 → nötr ikincil (lila/yeşil yan renk yok)
        assertEquals(theme.accentHi, theme.accent2Color)
        assertEquals(theme.accentHiTextColor, theme.accent2TextColor)
        assertEquals(Sinema.TextSecondary, theme.accent3Color)
        assertEquals(Sinema.TextSecondary, theme.accent3TextColor)
    }

    @Test fun singleSecondaryGrey() {
        assertEquals(Sinema.TextSecondary, theme.text1)
        assertEquals(Sinema.TextSecondary, theme.text2)
    }

    @Test fun glowDisciplineConstants() {
        assertEquals(0.22f, Sinema.GlowAlpha)
        assertTrue(Sinema.GlowBlur.value == 24f && Sinema.GlowDy.value == 10f)
    }
}
