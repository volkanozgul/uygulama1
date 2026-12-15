package com.hizliokumak.volkandrive.core.entitlement

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FounderRuleTest {
    @Test
    fun installBeforeCutoffIsFounder() {
        assertTrue(FounderRule(cutoffEpochMs = 1_000L).isFounder(999L))
    }

    @Test
    fun installAtOrAfterCutoffIsNotFounder() {
        val rule = FounderRule(cutoffEpochMs = 1_000L)
        assertFalse(rule.isFounder(1_000L))
        assertFalse(rule.isFounder(2_000L))
    }

    @Test
    fun zeroCutoffMeansNobodyIsFounder() {
        assertFalse(FounderRule(cutoffEpochMs = 0L).isFounder(500L))
    }

    @Test
    fun invalidInstallTimeIsNotFounder() {
        assertFalse(FounderRule(cutoffEpochMs = 1_000L).isFounder(0L))
    }
}
