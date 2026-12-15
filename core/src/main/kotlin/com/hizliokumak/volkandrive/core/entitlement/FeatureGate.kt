package com.hizliokumak.volkandrive.core.entitlement

enum class AllowReason { FREE_FEATURE, LAUNCH_PHASE, PRO, TRIAL, FOUNDER }

sealed interface GateResult {
    val allowed: Boolean

    data class Allowed(val reason: AllowReason) : GateResult {
        override val allowed: Boolean get() = true
    }

    data class Locked(val requiredPlan: Plan) : GateResult {
        override val allowed: Boolean get() = false
    }
}

/**
 * "Bu kullanıcı bu özelliği kullanabilir mi?" sorusunun tek yanıt yeri.
 * Arayüz, sesli asistan ve (ileride) Android Auto yüzeyi aynı kapıdan geçer.
 */
class FeatureGate(private val policy: PlanPolicy) {

    fun check(feature: Feature, entitlements: Set<Entitlement>, nowEpochMs: Long): GateResult {
        if (policy.planFor(feature) == Plan.FREE) return GateResult.Allowed(AllowReason.FREE_FEATURE)

        val enforcedFrom = policy.proEnforcedFromEpochMs
        if (enforcedFrom == null || nowEpochMs < enforcedFrom) {
            return GateResult.Allowed(AllowReason.LAUNCH_PHASE)
        }
        if (entitlements.any { it is Entitlement.Pro }) return GateResult.Allowed(AllowReason.PRO)
        if (entitlements.any { it is Entitlement.Trial && nowEpochMs < it.untilEpochMs }) {
            return GateResult.Allowed(AllowReason.TRIAL)
        }
        if (policy.founderBenefit == FounderBenefit.PRO_FOREVER &&
            entitlements.any { it is Entitlement.Founder }
        ) {
            return GateResult.Allowed(AllowReason.FOUNDER)
        }
        return GateResult.Locked(Plan.PRO)
    }
}
