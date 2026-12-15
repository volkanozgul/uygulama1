package com.hizliokumak.volkandrive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.core.style.Palette
import com.hizliokumak.volkandrive.core.style.Palettes

/** Temanın tüm renkleri Compose Color olarak. Değerler :core içindeki [Palettes]'ten gelir (kontrastı testlidir). */
class Cockpit(val palette: Palette) {
    val isLight = palette.isLight
    val bg = Color(palette.bg)
    val hero = Color(palette.hero)
    val s1 = Color(palette.s1)
    val s2 = Color(palette.s2)
    val line = Color(palette.line)
    val track = Color(palette.track)
    val text = Color(palette.text)
    val muted = Color(palette.muted)
    val acc = Color(palette.acc)
    val acc2 = Color(palette.acc2)
    val onAcc = Color(palette.onAcc)
    val land = Color(palette.land)
    val road = Color(palette.road)
    val water = Color(palette.water)
    val park = Color(palette.park)
    val panel = Color(palette.panel)
    val glow = Color(palette.glow)
    val glowSoft = Color(palette.glowSoft)
    val hudBg = Color(palette.hudBg)
}

val LocalCockpit = staticCompositionLocalOf { Cockpit(Palettes.of(AppThemeId.SUNSET)) }

fun AppThemeId.isLight(): Boolean = Palettes.of(this).isLight

@Composable
fun VolkanTheme(themeId: AppThemeId, content: @Composable () -> Unit) {
    val c = Cockpit(Palettes.of(themeId))
    val scheme = if (c.isLight) {
        lightColorScheme(
            primary = c.acc, onPrimary = c.onAcc, background = c.bg, onBackground = c.text,
            surface = c.s1, onSurface = c.text, surfaceVariant = c.s2, onSurfaceVariant = c.muted,
            outline = c.line, error = Color(0xFFB3261E),
        )
    } else {
        darkColorScheme(
            primary = c.acc, onPrimary = c.onAcc, background = c.bg, onBackground = c.text,
            surface = c.s1, onSurface = c.text, surfaceVariant = c.s2, onSurfaceVariant = c.muted,
            outline = c.line, error = Color(0xFFFF6B6B),
        )
    }
    CompositionLocalProvider(LocalCockpit provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
