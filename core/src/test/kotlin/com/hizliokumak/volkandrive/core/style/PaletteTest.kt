package com.hizliokumak.volkandrive.core.style

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun contrastMathMatchesWcagReferences() {
        assertEquals(21.0, Contrast.ratio(0xFF000000, 0xFFFFFFFF), 0.01)
        assertEquals(1.0, Contrast.ratio(0xFF777777, 0xFF777777), 0.0001)
    }

    @Test fun everyThemeHasReadableText() {
        val fails = ArrayList<String>()
        for (id in AppThemeId.entries) {
            val p = Palettes.of(id)
            fun need(label: String, fg: Long, bg: Long, min: Double) {
                val r = Contrast.ratio(fg, bg)
                if (r < min) fails += "$id $label %.2f < %.1f".format(r, min)
            }
            need("text/bg", p.text, p.bg, 7.0)
            need("text/s1", p.text, p.s1, 7.0)
            need("text/s2", p.text, p.s2, 7.0)
            need("muted/bg", p.muted, p.bg, 4.5)
            need("muted/hero", p.muted, p.hero, 4.5)
            need("muted/s1", p.muted, p.s1, 4.5)
            need("muted/s2", p.muted, p.s2, 4.5)
            need("onAcc/acc", p.onAcc, p.acc, 4.5)
            need("acc/s1", p.acc, p.s1, 3.0)
            need("acc/hero", p.acc, p.hero, 3.0)
            need("acc2/s1", p.acc2, p.s1, 3.0)
            need("acc/hudBg", p.acc, p.hudBg, 3.0)
            need("text/panel", p.text, p.panel or 0xFF000000, 1.0)
        }
        assertTrue(fails.joinToString("\n"), fails.isEmpty())
    }

    @Test fun sixThemesAndLightFlag() {
        assertEquals(6, AppThemeId.entries.size)
        assertEquals(listOf(AppThemeId.DAY), AppThemeId.entries.filter { Palettes.of(it).isLight })
    }
}
