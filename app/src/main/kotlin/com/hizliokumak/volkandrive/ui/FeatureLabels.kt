package com.hizliokumak.volkandrive.ui

import androidx.annotation.StringRes
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.entitlement.Feature

/** Kodu yazılmış özellikler. Bir özellik gerçekten eklenince buraya girer; liste ekranda "çalışıyor" iddiasının tek kaynağıdır. */
val IMPLEMENTED_FEATURES: Set<Feature> = setOf(
    Feature.SPEEDOMETER_BASIC,
    Feature.SPEEDOMETER_ALL_DESIGNS,
    Feature.THEMES_BASIC,
    Feature.THEMES_ALL,
    Feature.TRIP_LOG,
    Feature.STATS_BASIC,
    Feature.STATS_ADVANCED,
    Feature.VOICE_BASIC,
    Feature.MEDIA_CONTROL,
    Feature.NAVIGATION_HANDOFF,
    Feature.OBD2_LIVE,
    Feature.FUEL_MAINTENANCE_MANUAL,
    Feature.EXPORT_CSV,
    Feature.REPORT_PDF,
)

@StringRes
fun Feature.labelRes(): Int = when (this) {
    Feature.SPEEDOMETER_BASIC -> R.string.feature_speedometer_basic
    Feature.SPEEDOMETER_ALL_DESIGNS -> R.string.feature_speedometer_all_designs
    Feature.THEMES_BASIC -> R.string.feature_themes_basic
    Feature.THEMES_ALL -> R.string.feature_themes_all
    Feature.TRIP_LOG -> R.string.feature_trip_log
    Feature.STATS_BASIC -> R.string.feature_stats_basic
    Feature.STATS_ADVANCED -> R.string.feature_stats_advanced
    Feature.VOICE_BASIC -> R.string.feature_voice_basic
    Feature.VOICE_CONTEXT -> R.string.feature_voice_context
    Feature.MEDIA_CONTROL -> R.string.feature_media_control
    Feature.NAVIGATION_HANDOFF -> R.string.feature_navigation_handoff
    Feature.OBD2_LIVE -> R.string.feature_obd2_live
    Feature.FUEL_MAINTENANCE_MANUAL -> R.string.feature_fuel_maintenance_manual
    Feature.EXPORT_CSV -> R.string.feature_export_csv
    Feature.REPORT_PDF -> R.string.feature_report_pdf
}
