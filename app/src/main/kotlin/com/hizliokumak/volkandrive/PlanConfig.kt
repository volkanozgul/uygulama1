package com.hizliokumak.volkandrive

import com.hizliokumak.volkandrive.core.entitlement.FounderBenefit

/**
 * Ücretli geçişin TEK ayar yeri. Değerleri değiştirmek bir sürüm güncellemesidir; başka kod değişmez.
 * ŞU AN DEVRE DIŞI: uygulama özel kullanımda; hiçbir özellik kilitli değil ve arayüzde ücretli/Pro ifadesi yok.
 */
object PlanConfig {
    /** Bu tarihten ÖNCE kurulum yapanlar "kurucu" sayılır. 0 = kimse kurucu değil (karar verilmedi). */
    const val FOUNDER_CUTOFF_EPOCH_MS: Long = 0L

    /** null = lansman dönemi, her özellik herkese açık. Tarih verilirse Pro özellikler o andan sonra kilitlenir. */
    val PRO_ENFORCED_FROM_EPOCH_MS: Long? = null

    /** Kurucuya ne verileceği henüz karara bağlanmadı. */
    val FOUNDER_BENEFIT: FounderBenefit = FounderBenefit.NONE
}
