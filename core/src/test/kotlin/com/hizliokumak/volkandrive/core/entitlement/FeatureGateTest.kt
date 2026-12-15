package com.hizliokumak.volkandrive.core.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureGateTest {
    private val enforceAt = 1_000L
    private val free: Set<Entitlement> = setOf(Entitlement.Free)

    private fun gate(
        benefit: FounderBenefit = FounderBenefit.NONE,
        enforced: Long? = enforceAt,
    ) = FeatureGate(PlanPolicy(PlanPolicy.DEFAULT_REQUIRED, enforced, benefit))

    @Test
    fun policyDefinesEveryFeature() {
        Feature.entries.forEach { assertTrue("Tabloda yok: $it", PlanPolicy.DEFAULT_REQUIRED.containsKey(it)) }
    }

    @Test
    fun launchPhaseAllowsEverything() {
        val g = FeatureGate(PlanPolicy.launchPhase())
        Feature.entries.forEach { assertTrue("$it", g.check(it, free, Long.MAX_VALUE).allowed) }
    }

    @Test
    fun beforeEnforcementProFeaturesAreOpen() {
        val r = gate().check(Feature.REPORT_PDF, free, enforceAt - 1)
        assertEquals(GateResult.Allowed(AllowReason.LAUNCH_PHASE), r)
    }

    @Test
    fun atEnforcementProFeaturesLockForFreeUsers() {
        val r = gate().check(Feature.REPORT_PDF, free, enforceAt)
        assertEquals(GateResult.Locked(Plan.PRO), r)
    }

    @Test
    fun freeFeaturesStayOpenAfterEnforcement() {
        val r = gate().check(Feature.EXPORT_CSV, free, enforceAt + 10)
        assertEquals(GateResult.Allowed(AllowReason.FREE_FEATURE), r)
    }

    @Test
    fun proEntitlementUnlocksProFeatures() {
        val e = setOf(Entitlement.Free, Entitlement.Pro(ProSource.PLAY_BILLING))
        val r = gate().check(Feature.OBD2_LIVE, e, enforceAt + 10)
        assertEquals(GateResult.Allowed(AllowReason.PRO), r)
    }

    @Test
    fun trialWorksUntilItEnds() {
        val e = setOf(Entitlement.Free, Entitlement.Trial(untilEpochMs = 5_000L))
        assertTrue(gate().check(Feature.THEMES_ALL, e, 4_999L).allowed)
        assertFalse(gate().check(Feature.THEMES_ALL, e, 5_000L).allowed)
    }

    @Test
    fun founderOnlyHelpsWhenBenefitIsSet() {
        val e = setOf(Entitlement.Free, Entitlement.Founder(grantedAtEpochMs = 10L))
        assertFalse(gate(FounderBenefit.NONE).check(Feature.STATS_ADVANCED, e, enforceAt + 1).allowed)
        assertEquals(
            GateResult.Allowed(AllowReason.FOUNDER),
            gate(FounderBenefit.PRO_FOREVER).check(Feature.STATS_ADVANCED, e, enforceAt + 1),
        )
    }

    @Test
    fun lockedResultNamesRequiredPlan() {
        val r = gate().check(Feature.VOICE_CONTEXT, free, enforceAt + 1)
        assertTrue(r is GateResult.Locked)
        assertEquals(Plan.PRO, (r as GateResult.Locked).requiredPlan)
    }
}
