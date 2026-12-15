package com.hizliokumak.volkandrive.core.entitlement

enum class FounderBenefit {
    /** Kurucu işareti tutulur ama ek hak vermez (karar verilene kadar varsayılan). */
    NONE,

    /** Kurucu kullanıcılar Pro özellikleri süresiz kullanır. */
    PRO_FOREVER,
}

/**
 * Hangi özelliğin hangi plana ait olduğunu tutan tek tablo.
 *
 * [proEnforcedFromEpochMs] null ise lansman dönemidir: herkes her özelliği kullanır.
 * Bir tarih verilirse o andan itibaren Pro özellikler yalnızca hak sahiplerine açılır.
 */
data class PlanPolicy(
    val requiredPlan: Map<Feature, Plan>,
    val proEnforcedFromEpochMs: Long?,
    val founderBenefit: FounderBenefit = FounderBenefit.NONE,
) {
    fun planFor(feature: Feature): Plan = requiredPlan[feature] ?: Plan.FREE

    companion object {
        /** Önerilen dağılım (rapor, 6. bölüm). Ürün kararı verilince yalnızca bu tablo değişir. */
        val DEFAULT_REQUIRED: Map<Feature, Plan> = mapOf(
            Feature.SPEEDOMETER_BASIC to Plan.FREE,
            Feature.SPEEDOMETER_ALL_DESIGNS to Plan.PRO,
            Feature.THEMES_BASIC to Plan.FREE,
            Feature.THEMES_ALL to Plan.PRO,
            Feature.TRIP_LOG to Plan.FREE,
            Feature.STATS_BASIC to Plan.FREE,
            Feature.STATS_ADVANCED to Plan.PRO,
            Feature.VOICE_BASIC to Plan.FREE,
            Feature.VOICE_CONTEXT to Plan.PRO,
            Feature.MEDIA_CONTROL to Plan.FREE,
            Feature.NAVIGATION_HANDOFF to Plan.FREE,
            Feature.OBD2_LIVE to Plan.PRO,
            Feature.FUEL_MAINTENANCE_MANUAL to Plan.FREE,
            Feature.EXPORT_CSV to Plan.FREE,
            Feature.REPORT_PDF to Plan.PRO,
        )

        /** Lansman dönemi: tablo hazır ama hiçbir şey kilitli değil. */
        fun launchPhase(): PlanPolicy = PlanPolicy(DEFAULT_REQUIRED, proEnforcedFromEpochMs = null)
    }
}

/** İlk kurulum zamanı kesim tarihinden önceyse kullanıcı kurucudur. */
class FounderRule(private val cutoffEpochMs: Long) {
    fun isFounder(firstInstallEpochMs: Long): Boolean =
        cutoffEpochMs > 0L && firstInstallEpochMs in 1L until cutoffEpochMs
}
