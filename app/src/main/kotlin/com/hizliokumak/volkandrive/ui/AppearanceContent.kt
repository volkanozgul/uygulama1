package com.hizliokumak.volkandrive.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.entitlement.Feature
import com.hizliokumak.volkandrive.core.speed.SpeedUnit
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.core.style.MapSource
import com.hizliokumak.volkandrive.core.style.Palettes
import com.hizliokumak.volkandrive.core.style.SpeedometerDesign
import com.hizliokumak.volkandrive.core.style.UserPrefs
import com.hizliokumak.volkandrive.ui.theme.LocalCockpit

@StringRes
fun SpeedometerDesign.labelRes(): Int = when (this) {
    SpeedometerDesign.DIAL -> R.string.design_dial
    SpeedometerDesign.RING -> R.string.design_ring
    SpeedometerDesign.DIGITAL -> R.string.design_digital
    SpeedometerDesign.HUD -> R.string.design_hud
}

@StringRes
fun AppThemeId.labelRes(): Int = when (this) {
    AppThemeId.SUNSET -> R.string.theme_sunset
    AppThemeId.DAY -> R.string.theme_day
    AppThemeId.ICE -> R.string.theme_ice
    AppThemeId.EMERALD -> R.string.theme_emerald
    AppThemeId.AMBER -> R.string.theme_amber
    AppThemeId.CRIMSON -> R.string.theme_crimson
}

@StringRes
fun MapSource.labelRes(): Int = when (this) {
    MapSource.OSM -> R.string.map_osm
    MapSource.GOOGLE -> R.string.map_google
}

private fun SpeedUnit.labelRes() = if (this == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph

/**
 * Tema, gösterge modeli, harita kaynağı ve birim seçimi. Hem ana sayfadaki alt sayfada hem "Görünüm" ekranında kullanılır.
 * Kilitli (kapıdan geçmeyen) seçenekler pasif görünür; şu an bütün seçenekler açıktır.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceContent(
    prefs: UserPrefs,
    allowed: Set<Feature>,
    googleAvailable: Boolean,
    onDesign: (SpeedometerDesign) -> Unit,
    onTheme: (AppThemeId) -> Unit,
    onMapSource: (MapSource) -> Unit,
    onUnit: (SpeedUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalCockpit.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionLabel(R.string.style_theme_title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppThemeId.entries.forEach { t ->
                val p = Palettes.of(t)
                val enabled = t.feature in allowed
                val selected = t == prefs.theme
                val label = stringResource(t.labelRes())
                Column(
                    Modifier
                        .semantics(mergeDescendants = true) {
                            role = Role.RadioButton
                            this.selected = selected
                            contentDescription = label
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = enabled) { onTheme(t) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Önizleme: temanın kendi arka planı + vurgu rengi
                    Box(
                        Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(p.bg))
                            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) c.acc else c.line), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color(p.acc)))
                    }
                    Text(
                        label, color = if (selected) c.text else c.muted, fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        SectionLabel(R.string.style_design_title)
        Segmented(
            items = SpeedometerDesign.entries,
            selected = prefs.design,
            label = { stringResource(it.labelRes()) },
            enabled = { it.feature in allowed },
            onSelect = onDesign,
        )

        SectionLabel(R.string.style_map_title)
        Segmented(
            items = MapSource.entries,
            selected = prefs.mapSource,
            label = { stringResource(it.labelRes()) },
            enabled = { it == MapSource.OSM || googleAvailable },
            onSelect = onMapSource,
        )
        if (!googleAvailable) {
            Text(stringResource(R.string.map_google_nokey), color = c.muted, fontSize = 12.sp)
        }

        SectionLabel(R.string.style_unit_title)
        Segmented(
            items = SpeedUnit.entries,
            selected = prefs.unit,
            label = { stringResource(it.labelRes()) },
            enabled = { true },
            onSelect = onUnit,
        )
    }
}

@Composable
private fun SectionLabel(@StringRes res: Int) {
    val c = LocalCockpit.current
    Text(
        stringResource(res).uppercase(), color = c.muted, fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Segmented(
    items: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    enabled: (T) -> Boolean,
    onSelect: (T) -> Unit,
) {
    val c = LocalCockpit.current
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            val on = item == selected
            val isEnabled = enabled(item)
            val text = label(item)
            Box(
                Modifier
                    .semantics(mergeDescendants = true) { role = Role.RadioButton; this.selected = on }
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) c.acc else c.s2)
                    .clickable(enabled = isEnabled) { onSelect(item) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text,
                    color = if (on) c.onAcc else if (isEnabled) c.text else c.muted.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
