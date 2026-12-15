package com.hizliokumak.volkandrive.core.entitlement

/** Pro hakkının nereden geldiği. Yeni ödeme yolu eklemek yalnızca buraya bir değer eklemektir. */
enum class ProSource { PLAY_BILLING, WEB_PAYMENT, PROMO_CODE }

/** Kullanıcının sahip olduğu haklar. Bir kullanıcı aynı anda birden fazlasına sahip olabilir. */
sealed interface Entitlement {
    data object Free : Entitlement
    data class Trial(val untilEpochMs: Long) : Entitlement
    data class Pro(val source: ProSource) : Entitlement

    /** İlk kullanıcı (kurucu) işareti. Ne sağladığına [PlanPolicy.founderBenefit] karar verir. */
    data class Founder(val grantedAtEpochMs: Long) : Entitlement
}
