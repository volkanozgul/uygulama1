package com.hizliokumak.volkandrive.core.style

import com.hizliokumak.volkandrive.core.entitlement.Feature
import com.hizliokumak.volkandrive.core.speed.SpeedUnit

/** Gösterge modelleri: Kadran (analog yay), Halka (hız + devir), Dijital (dev rakam + LED çubuk), HUD (ayna). */
enum class SpeedometerDesign(val feature: Feature) {
    DIAL(Feature.SPEEDOMETER_BASIC),
    RING(Feature.SPEEDOMETER_ALL_DESIGNS),
    DIGITAL(Feature.SPEEDOMETER_ALL_DESIGNS),
    HUD(Feature.SPEEDOMETER_ALL_DESIGNS),
}

/** 6 renk teması (renk değerleri [Palettes] içinde). */
enum class AppThemeId(val feature: Feature) {
    SUNSET(Feature.THEMES_BASIC),
    DAY(Feature.THEMES_BASIC),
    ICE(Feature.THEMES_ALL),
    EMERALD(Feature.THEMES_ALL),
    AMBER(Feature.THEMES_ALL),
    CRIMSON(Feature.THEMES_ALL),
}

/** Harita ve rota kaynağı. OSM anahtarsızdır; GOOGLE için derleme anında bir API anahtarı gerekir. */
enum class MapSource { OSM, GOOGLE }

data class UserPrefs(
    val design: SpeedometerDesign = SpeedometerDesign.DIAL,
    val theme: AppThemeId = AppThemeId.SUNSET,
    val unit: SpeedUnit = SpeedUnit.KMH,
    val mapSource: MapSource = MapSource.OSM,
) {
    /** Seçili öğe kilitliyse (örn. Pro bitti) güvenli varsayılana döner; kullanıcının seçimi silinmez. */
    fun effective(isAllowed: (Feature) -> Boolean): UserPrefs = copy(
        design = if (isAllowed(design.feature)) design else SpeedometerDesign.DIAL,
        theme = if (isAllowed(theme.feature)) theme else AppThemeId.SUNSET,
    )
}
