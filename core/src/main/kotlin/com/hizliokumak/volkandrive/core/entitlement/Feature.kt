package com.hizliokumak.volkandrive.core.entitlement

/**
 * Ücretli/ücretsiz ayrımı yapılabilen her özelliğin kalıcı kimliği.
 * Modüller bir özelliğin hangi plana ait olduğunu bilmez, yalnızca bu kimlikle [FeatureGate]'e sorar.
 *
 * [stage]: özelliğin geliştirme planındaki aşama numarası (arayüzde "Aşama N'de eklenecek" göstermek için).
 */
enum class Feature(val stage: Int) {
    SPEEDOMETER_BASIC(3),
    SPEEDOMETER_ALL_DESIGNS(3),
    THEMES_BASIC(3),
    THEMES_ALL(3),
    TRIP_LOG(4),
    STATS_BASIC(5),
    STATS_ADVANCED(5),
    VOICE_BASIC(6),
    VOICE_CONTEXT(6),
    MEDIA_CONTROL(7),
    NAVIGATION_HANDOFF(8),
    OBD2_LIVE(9),
    FUEL_MAINTENANCE_MANUAL(10),
    EXPORT_CSV(10),
    REPORT_PDF(10),
}

enum class Plan { FREE, PRO }
