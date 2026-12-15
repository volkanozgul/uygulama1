package com.hizliokumak.volkandrive.core.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTest {
    private fun p(lat: Double, t: Long, speed: Float? = 10f, acc: Float? = 5f, lon: Double = 29.0) =
        GpsPoint(lat, lon, acc, speed, t)

    @Test fun oneDegreeLatitudeIsAbout111Km() {
        val d = GeoMath.distanceMeters(40.0, 29.0, 41.0, 29.0)
        assertTrue("d=$d", d in 111_000.0..111_400.0)
    }

    @Test fun samePointIsZero() = assertEquals(0.0, GeoMath.distanceMeters(40.0, 29.0, 40.0, 29.0), 1e-9)

    @Test fun straightDriveAccumulates() {
        val a = TripAccumulator()
        var lat = 40.0
        a.add(p(lat, 0))
        for (i in 1..10) { lat += 0.0001; a.add(p(lat, i * 1000L)) }
        assertEquals(111.2, a.distanceM, 3.0)
        assertEquals(10f, a.maxSpeedMps)
    }

    @Test fun poorAccuracyIsIgnored() {
        val a = TripAccumulator()
        a.add(p(40.0, 0))
        assertFalse(a.add(p(40.001, 1000, acc = 80f)))
        assertFalse(a.add(p(40.001, 2000, acc = null)))
        assertEquals(0.0, a.distanceM, 0.0)
    }

    @Test fun standingStillAddsNothing() {
        val a = TripAccumulator()
        a.add(p(40.0, 0, speed = 0f))
        repeat(20) { i -> a.add(p(40.0 + (i % 2) * 0.00005, (i + 1) * 1000L, speed = 0.1f)) }
        assertEquals(0.0, a.distanceM, 0.0)
    }

    @Test fun unknownSpeedJitterBelowAccuracyIsIgnored() {
        val a = TripAccumulator()
        a.add(p(40.0, 0, speed = null, acc = 10f))
        // ~5.5 m sapma, doğruluk 10 m: gürültü sayılır
        assertFalse(a.add(p(40.00005, 1000, speed = null, acc = 10f)))
        assertEquals(0.0, a.distanceM, 0.0)
    }

    @Test fun smallStepsAreAccumulatedNotLost() {
        val a = TripAccumulator()
        a.add(p(40.0, 0))
        // 1,1 m adımlar eşik altı: anchor kalır; toplam 3 m'yi aşınca (3. nokta, ~3,3 m) tek adım eklenir.
        // Sonraki 2 nokta yeni eşiğin altında bekler (kayıp en fazla 3 m, hata birikmez).
        for (i in 1..5) a.add(p(40.0 + i * 0.00001, i * 1000L))
        assertEquals(3.34, a.distanceM, 0.1)
    }

    @Test fun teleportIsRejected() {
        val a = TripAccumulator()
        a.add(p(40.0, 0))
        assertFalse(a.add(p(40.1, 1000)))
        assertEquals(0.0, a.distanceM, 0.0)
    }

    @Test fun signalGapDoesNotInventDistance() {
        val a = TripAccumulator()
        a.add(p(40.0, 0))
        // 2 dakika sonra 5 km ileride: arası eklenmez, yeniden başlanır
        assertFalse(a.add(p(40.045, 120_000)))
        assertEquals(0.0, a.distanceM, 0.0)
        assertTrue(a.add(p(40.0451, 121_000)))
        assertEquals(11.1, a.distanceM, 1.0)
    }

    @Test fun outOfOrderPointIsIgnored() {
        val a = TripAccumulator()
        a.add(p(40.0, 5000))
        assertFalse(a.add(p(40.001, 4000)))
    }

    @Test fun formatting() {
        assertEquals("1,2", TripFormat.distanceKm(1234.0))
        assertEquals("0,0", TripFormat.distanceKm(-5.0))
        assertEquals("1:02:05", TripFormat.duration(3_725_000))
        assertEquals("0:00:00", TripFormat.duration(-1))
    }
}
