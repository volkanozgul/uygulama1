package com.hizliokumak.volkandrive.core.style

import kotlin.math.pow

/** Bir temanın tüm renkleri (0xAARRGGBB). Arayüz bunları Compose Color'a çevirir; burada tutulması kontrast testini mümkün kılar. */
data class Palette(
    val name: String,
    val isLight: Boolean,
    val bg: Long,
    val hero: Long,
    val s1: Long,
    val s2: Long,
    val line: Long,
    val track: Long,
    val text: Long,
    val muted: Long,
    val acc: Long,
    val acc2: Long,
    val onAcc: Long,
    val land: Long,
    val road: Long,
    val water: Long,
    val park: Long,
    val panel: Long,
    val glow: Long,
    val glowSoft: Long,
    val hudBg: Long,
)

object Palettes {
    private val sunset = Palette(
        "Turuncu Gece", false, 0xFF0B0F17, 0xFF111826, 0xFF131A26, 0xFF1B2434, 0xFF26324A, 0xFF222D42,
        0xFFE8EDF5, 0xFF9AA8BD, 0xFFFF8A1F, 0xFF4DA3FF, 0xFF1A0E00, 0xFF0E1522, 0xFF26324A, 0xFF10243F, 0xFF12261E,
        0xDB0B0F17, 0x66FF8A1F, 0x29FF8A1F, 0xFF000000,
    )
    private val ice = Palette(
        "Buz Mavisi", false, 0xFF071018, 0xFF0C1824, 0xFF0E1B28, 0xFF15283A, 0xFF1F3A52, 0xFF18304A,
        0xFFE6F3FF, 0xFF8FB0C8, 0xFF3FD0FF, 0xFF9B8CFF, 0xFF03212B, 0xFF0A1722, 0xFF1F3A52, 0xFF0C2D4A, 0xFF0F2A2E,
        0xDB071018, 0x613FD0FF, 0x263FD0FF, 0xFF000000,
    )
    private val emerald = Palette(
        "Zümrüt", false, 0xFF06110D, 0xFF0A1812, 0xFF0C1D17, 0xFF13291F, 0xFF1C3D30, 0xFF17332A,
        0xFFE4F5EC, 0xFF8DB5A2, 0xFF2EE59D, 0xFFF5C451, 0xFF022015, 0xFF08150F, 0xFF1C3D30, 0xFF0B2A33, 0xFF0E2F1F,
        0xDB06110D, 0x5C2EE59D, 0x232EE59D, 0xFF000000,
    )
    private val amber = Palette(
        "Kehribar", false, 0xFF100C05, 0xFF18120A, 0xFF1A140A, 0xFF251D0F, 0xFF3A2E16, 0xFF2F2512,
        0xFFF7EBD2, 0xFFBBA77E, 0xFFFFC21A, 0xFFFF6A3D, 0xFF241800, 0xFF130E06, 0xFF3A2E16, 0xFF1D2630, 0xFF1E2410,
        0xDB100C05, 0x5CFFC21A, 0x23FFC21A, 0xFF000000,
    )
    private val crimson = Palette(
        "Kırmızı Ateş", false, 0xFF12070A, 0xFF1A0A0F, 0xFF1E0D12, 0xFF2A1319, 0xFF45202A, 0xFF37171F,
        0xFFFBE9EC, 0xFFC79AA3, 0xFFFF3B5C, 0xFFFFB020, 0xFF2B0008, 0xFF14080C, 0xFF45202A, 0xFF1A2236, 0xFF1E1A0E,
        0xDB12070A, 0x61FF3B5C, 0x26FF3B5C, 0xFF000000,
    )
    private val day = Palette(
        "Gündüz", true, 0xFFEEF2F7, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9EEF5, 0xFFCBD5E3, 0xFFDCE4EF,
        0xFF0E1726, 0xFF516078, 0xFFC2410C, 0xFF1971C2, 0xFFFFFFFF, 0xFFE9EEF4, 0xFFFFFFFF, 0xFFBFD9F2, 0xFFCFE8D2,
        0xEBFFFFFF, 0x40C2410C, 0x14C2410C, 0xFF10151F,
    )

    fun of(id: AppThemeId): Palette = when (id) {
        AppThemeId.SUNSET -> sunset
        AppThemeId.ICE -> ice
        AppThemeId.EMERALD -> emerald
        AppThemeId.AMBER -> amber
        AppThemeId.CRIMSON -> crimson
        AppThemeId.DAY -> day
    }
}

/** WCAG kontrast oranı (alfa yok sayılır). Okunabilirlik testi için. */
object Contrast {
    private fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    fun luminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }
}
