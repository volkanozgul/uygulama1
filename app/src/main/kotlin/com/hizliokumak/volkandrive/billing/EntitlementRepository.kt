package com.hizliokumak.volkandrive.billing

import android.content.Context
import com.hizliokumak.volkandrive.core.entitlement.Entitlement
import com.hizliokumak.volkandrive.core.entitlement.FounderRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Kullanıcının haklarının tek kaynağı.
 *
 * Şimdi: herkes Free; ilk kurulum kesim tarihinden önceyse ayrıca Founder.
 * Aşama 10'da buraya Play Billing (abonelik) ve istenirse web ödemesi/promosyon kodu kaynakları eklenecek.
 * Şu an hiçbir ödeme kodu YOKTUR.
 */
class EntitlementRepository(context: Context, founderRule: FounderRule) {

    @Suppress("DEPRECATION")
    private val firstInstallMs: Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
    }.getOrDefault(0L)

    val entitlements: Flow<Set<Entitlement>> = flowOf(
        buildSet<Entitlement> {
            add(Entitlement.Free)
            if (founderRule.isFounder(firstInstallMs)) add(Entitlement.Founder(firstInstallMs))
        },
    )
}
