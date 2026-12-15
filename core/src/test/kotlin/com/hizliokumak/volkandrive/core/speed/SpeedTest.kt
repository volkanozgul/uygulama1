package com.hizliokumak.volkandrive.core.speed

import com.hizliokumak.volkandrive.core.entitlement.Feature
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.core.style.SpeedometerDesign
import com.hizliokumak.volkandrive.core.style.UserPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedTest {
    private fun s(v: Float, acc: Float? = null, t: Long = 0) = SpeedSample(v, acc, t)

    @Test fun tenMpsIs36Kmh() = assertEquals(36, SpeedUnit.KMH.displayValue(10f))
    @Test fun tenMpsIs22Mph() = assertEquals(22, SpeedUnit.MPH.displayValue(10f))
    @Test fun invalidDisplaysZero() {
        assertEquals(0, SpeedUnit.KMH.displayValue(Float.NaN))
        assertEquals(0, SpeedUnit.KMH.displayValue(-3f))
    }

    @Test fun firstSampleIsNotSmoothedAway() = assertEquals(20f, SpeedFilter().accept(s(20f)))

    @Test fun nanAndNegativeAreRejected() {
        val f = SpeedFilter()
        assertEquals(null, f.accept(s(Float.NaN)))
        assertEquals(null, f.accept(s(-1f)))
    }

    @Test fun poorAccuracyIsRejectedNotHeld() {
        val f = SpeedFilter()
        f.accept(s(20f))
        assertEquals(null, f.accept(s(25f, acc = 5f)))
    }

    @Test fun goodAccuracyIsAccepted() = assertEquals(10f, SpeedFilter().accept(s(10f, acc = 1f)))

    @Test fun standstillJitterBecomesZero() = assertEquals(0f, SpeedFilter().accept(s(0.3f)))

    @Test fun smoothingMovesTowardNewValue() {
        val f = SpeedFilter(alpha = 0.5f)
        f.accept(s(10f))
        assertEquals(15f, f.accept(s(20f)))
    }

    @Test fun decaysToZeroAfterStop() {
        val f = SpeedFilter()
        f.accept(s(10f))
        var last = 10f
        repeat(6) { last = f.accept(s(0f))!! }
        assertEquals(0f, last)
    }

    @Test fun resetForgetsHistory() {
        val f = SpeedFilter(alpha = 0.5f)
        f.accept(s(10f)); f.reset()
        assertEquals(30f, f.accept(s(30f)))
    }

    @Test fun staleDetection() {
        assertFalse(SpeedFilter.isStale(1000, 3999, 3000))
        assertTrue(SpeedFilter.isStale(1000, 4001, 3000))
    }

    @Test fun gaugeFractionClamps() {
        assertEquals(0f, GaugeMath.fraction(-5.0, 240))
        assertEquals(1f, GaugeMath.fraction(999.0, 240))
        assertEquals(0.5f, GaugeMath.fraction(120.0, 240))
        assertEquals(0f, GaugeMath.fraction(10.0, 0))
    }

    @Test fun gaugeAngles() {
        assertEquals(150f, GaugeMath.angleDeg(0f))
        assertEquals(270f, GaugeMath.angleDeg(0.5f))
        assertEquals(390f, GaugeMath.angleDeg(1f))
    }

    @Test fun lockedStyleFallsBackToDefaults() {
        val prefs = UserPrefs(SpeedometerDesign.HUD, AppThemeId.ICE, SpeedUnit.MPH)
        val eff = prefs.effective { it != Feature.SPEEDOMETER_ALL_DESIGNS && it != Feature.THEMES_ALL }
        assertEquals(SpeedometerDesign.DIAL, eff.design)
        assertEquals(AppThemeId.SUNSET, eff.theme)
        assertEquals(SpeedUnit.MPH, eff.unit)
    }

    @Test fun everyDesignAndThemeMapsToSpeedFeature() {
        assertTrue(SpeedometerDesign.entries.all { it.feature.stage == 3 })
        assertTrue(AppThemeId.entries.all { it.feature.stage == 3 })
    }
}
