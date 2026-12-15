package com.hizliokumak.volkandrive.core.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsTest {
    private val ist = ZoneId.of("Europe/Istanbul")
    private val utc = ZoneId.of("UTC")

    private fun trip(date: LocalDate, km: Double, hour: Int = 12, durMin: Long? = 30, zone: ZoneId = ist, topMps: Float = 20f): TripRecord {
        val start = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return TripRecord(start, durMin?.let { start + it * 60_000 }, km * 1000, topMps)
    }

    private val today = LocalDate.of(2026, 12, 12) // Cumartesi

    @Test fun dailyIsOldestFirstAndZeroFilled() {
        val d = StatsCalc.dailyKm(listOf(trip(today, 10.0), trip(today.minusDays(2), 5.0)), ist, today, 4)
        assertEquals(4, d.size)
        assertEquals(today.minusDays(3), d[0].date)
        assertEquals(0.0, d[0].meters, 0.0)
        assertEquals(5000.0, d[1].meters, 0.001)
        assertEquals(0.0, d[2].meters, 0.0)
        assertEquals(10000.0, d[3].meters, 0.001)
    }

    @Test fun sameDayTripsAreSummed() {
        val d = StatsCalc.dailyKm(listOf(trip(today, 3.0, 8), trip(today, 4.0, 18)), ist, today, 1)
        assertEquals(7000.0, d[0].meters, 0.001)
    }

    @Test fun tripBelongsToLocalDayNotUtcDay() {
        // İstanbul'da 1 Ocak 00:30 = UTC'de 31 Aralık 21:30. Yerel güne (1 Ocak) yazılmalı.
        val t = trip(LocalDate.of(2027, 1, 1), 8.0, hour = 0, durMin = 10).copy(
            startedAtMs = LocalDate.of(2027, 1, 1).atTime(0, 30).atZone(ist).toInstant().toEpochMilli(),
        )
        val m27 = StatsCalc.monthlyKm(listOf(t), ist, 2027)
        val m26 = StatsCalc.monthlyKm(listOf(t), ist, 2026)
        assertEquals(8000.0, m27[0], 0.001)
        assertEquals(0.0, m26[11], 0.0)
    }

    @Test fun monthlyHas12EntriesForRequestedYearOnly() {
        val trips = listOf(trip(LocalDate.of(2026, 3, 5), 10.0), trip(LocalDate.of(2026, 3, 20), 5.0), trip(LocalDate.of(2025, 3, 5), 99.0))
        val m = StatsCalc.monthlyKm(trips, ist, 2026)
        assertEquals(12, m.size)
        assertEquals(15000.0, m[2], 0.001)
        assertEquals(15000.0, m.sum(), 0.001)
    }

    @Test fun weekStartsOnMonday() {
        // 12 Aralık 2026 Cumartesi; hafta Pazartesi 7 Aralık'ta başlar.
        val trips = listOf(
            trip(LocalDate.of(2026, 12, 6), 100.0), // önceki hafta Pazar
            trip(LocalDate.of(2026, 12, 7), 1.0),   // bu hafta Pazartesi
            trip(today, 2.0),
        )
        val p = StatsCalc.periodTotals(trips, ist, today)
        assertEquals(3000.0, p.week, 0.001)
        assertEquals(2000.0, p.today, 0.001)
        assertEquals(103000.0, p.month, 0.001)
        assertEquals(103000.0, p.all, 0.001)
    }

    @Test fun yearAndAllTimeSeparate() {
        val trips = listOf(trip(LocalDate.of(2025, 6, 1), 50.0), trip(today, 2.0))
        val p = StatsCalc.periodTotals(trips, ist, today)
        assertEquals(2000.0, p.year, 0.001)
        assertEquals(52000.0, p.all, 0.001)
        assertEquals(50000.0, StatsCalc.yearTotal(trips, ist, 2025), 0.001)
        assertEquals(listOf(2025, 2026), StatsCalc.yearsWithData(trips, ist))
    }

    @Test fun summaryIgnoresRunningTripDuration() {
        val trips = listOf(trip(today, 10.0, durMin = 60, topMps = 30f), trip(today, 4.0, durMin = null, topMps = 35f))
        val s = StatsCalc.summary(trips)
        assertEquals(2, s.tripCount)
        assertEquals(14000.0, s.meters, 0.001)
        assertEquals(3_600_000L, s.durationMs)
        assertEquals(10000.0, s.longestM, 0.001)
        assertEquals(35f, s.topSpeedMps)
        assertEquals(7000.0, s.avgTripM, 0.001)
    }

    @Test fun yearTotalUntilCutsAtGivenDay() {
        val trips = listOf(
            trip(LocalDate.of(2025, 3, 1), 10.0),
            trip(LocalDate.of(2025, 12, 12), 5.0),   // sınırın kendisi: dahil
            trip(LocalDate.of(2025, 12, 13), 100.0), // sınırdan sonra: hariç
            trip(LocalDate.of(2026, 1, 1), 7.0),     // başka yıl
        )
        val v = StatsCalc.yearTotalUntil(trips, ist, 2025, LocalDate.of(2025, 12, 12))
        assertEquals(15000.0, v, 0.001)
    }

    @Test fun emptyListIsAllZeros() {
        val s = StatsCalc.summary(emptyList())
        assertEquals(0, s.tripCount)
        assertEquals(0.0, s.avgTripM, 0.0)
        assertEquals(0.0, StatsCalc.periodTotals(emptyList(), utc, today).all, 0.0)
    }
}
