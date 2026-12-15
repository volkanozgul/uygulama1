package com.hizliokumak.volkandrive.core.style

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroGeometryTest {
    @Test fun dialHas25TicksAnd7Labels() {
        val t = HeroGeometry.dialTicks(64.0)
        assertEquals(25, t.size)
        assertEquals(7, t.count { it.major })
        assertEquals(listOf("0", "40", "80", "120", "160", "200", "240"), t.mapNotNull { it.label })
        assertEquals(150f, t.first().angleDeg, 0.001f)
        assertEquals(390f, t.last().angleDeg, 0.001f)
    }

    @Test fun litTicksFollowSpeed() {
        val t = HeroGeometry.dialTicks(64.0)
        assertEquals(7, t.count { it.lit }) // 0,10,...,60
        assertEquals(0, HeroGeometry.dialTicks(-5.0).count { it.lit })
        assertEquals(25, HeroGeometry.dialTicks(500.0).count { it.lit })
    }

    @Test fun sweepsAreClampedAndNanSafe() {
        assertEquals(64f, HeroGeometry.dialSweep(64.0), 0.001f)
        assertEquals(240f, HeroGeometry.dialSweep(999.0), 0.001f)
        assertEquals(0f, HeroGeometry.dialSweep(Double.NaN), 0.001f)
        assertEquals(135f, HeroGeometry.ringSpeedSweep(120.0), 0.001f)
    }

    @Test fun rpmRingIsHiddenWithoutObd() {
        assertNull(HeroGeometry.ringRpmSweep(null))
        assertEquals(270f * 2400 / 8000, HeroGeometry.ringRpmSweep(2400.0)!!, 0.001f)
    }

    @Test fun ledSegments() {
        val s = HeroGeometry.segments(120.0)
        assertEquals(30, s.size)
        assertTrue(s.first().lit)
        assertTrue(!s.last().lit)
        assertTrue(s.last().warm && !s.first().warm)
        assertTrue(s.zipWithNext().all { (a, b) -> b.heightFraction > a.heightFraction })
        assertTrue(s.none { it.heightFraction > 1f })
    }
}
