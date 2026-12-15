package com.hizliokumak.volkandrive.core.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleTest {
    private fun fe(km: Double, l: Double, c: Double, full: Boolean = true, d: Long = 0) = FuelEntry(d, km, l, c, full)

    @Test fun twoFullTanksGiveConsumption() {
        val s = FuelCalc.segments(listOf(fe(1000.0, 40.0, 0.0), fe(1500.0, 35.0, 1400.0)))
        assertEquals(1, s.size)
        assertEquals(7.0, s[0].lPer100Km, 0.0001)
        assertEquals(2.8, s[0].costPerKm, 0.0001)
    }

    @Test fun partialFillIsAddedToNextFull() {
        val s = FuelCalc.segments(listOf(fe(1000.0, 40.0, 0.0), fe(1200.0, 10.0, 100.0, false), fe(1500.0, 25.0, 250.0)))
        assertEquals(1, s.size)
        assertEquals(35.0, s[0].liters, 0.0001)
        assertEquals(350.0, s[0].cost, 0.0001)
    }

    @Test fun noFullPairMeansNoData() {
        assertTrue(FuelCalc.segments(listOf(fe(1000.0, 40.0, 0.0))).isEmpty())
        assertTrue(FuelCalc.segments(listOf(fe(1000.0, 40.0, 0.0, false), fe(1500.0, 30.0, 0.0, false))).isEmpty())
        assertNull(FuelCalc.averageLPer100(emptyList()))
    }

    @Test fun zeroKmSegmentSkipped() {
        assertTrue(FuelCalc.segments(listOf(fe(1000.0, 40.0, 0.0), fe(1000.0, 10.0, 0.0))).isEmpty())
    }

    @Test fun weightedAverage() {
        val segs = FuelCalc.segments(listOf(fe(0.0, 1.0, 0.0), fe(100.0, 5.0, 0.0), fe(400.0, 24.0, 0.0)))
        assertEquals(29.0 / 400.0 * 100.0, FuelCalc.averageLPer100(segs)!!, 0.0001)
    }

    @Test fun odometerEstimate() {
        assertEquals(12345.5, OdometerCalc.estimate(12000.0, 345_500.0), 0.0001)
    }

    private val day = 86_400_000L

    @Test fun maintenanceByKm() {
        val it = MaintenanceItem("Yağ", 10000, 0, 50000.0, 0)
        assertEquals(DueState.OK, MaintenanceCalc.status(it, 55000.0, 0).state)
        assertEquals(DueState.SOON, MaintenanceCalc.status(it, 59500.0, 0).state)
        assertEquals(DueState.DUE, MaintenanceCalc.status(it, 60000.0, 0).state)
        assertEquals(500.0, MaintenanceCalc.status(it, 59500.0, 0).kmLeft!!, 0.0001)
    }

    @Test fun maintenanceByDaysAndWorstWins() {
        val it = MaintenanceItem("Muayene", 0, 365, 0.0, 0)
        assertEquals(DueState.OK, MaintenanceCalc.status(it, null, 100 * day).state)
        assertEquals(DueState.SOON, MaintenanceCalc.status(it, null, 340 * day).state)
        assertEquals(DueState.DUE, MaintenanceCalc.status(it, null, 366 * day).state)
        val both = MaintenanceItem("Lastik", 10000, 365, 0.0, 0)
        assertEquals(DueState.DUE, MaintenanceCalc.status(both, 100.0, 400 * day).state)
    }

    @Test fun kmRuleWithoutOdometerIsNoRule() {
        assertEquals(DueState.NO_RULE, MaintenanceCalc.status(MaintenanceItem("x", 5000, 0, 0.0, 0), null, 0).state)
    }

    @Test fun csvFormat() {
        val c = CsvBuilder.build(listOf("a", "b"), listOf(listOf("x;y", "=1+1"), listOf("say \"hi\"", CsvBuilder.number(1.5))))
        assertTrue(c.startsWith("﻿"))
        assertEquals("﻿a;b\r\n\"x;y\";\"'=1+1\"\r\n\"say \"\"hi\"\"\";1,50\r\n", c)
    }
}
