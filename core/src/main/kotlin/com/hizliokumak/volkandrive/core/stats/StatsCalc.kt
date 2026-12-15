package com.hizliokumak.volkandrive.core.stats

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** İstatistik için yolculuk özeti. [endedAtMs] null ise yolculuk sürüyor (süreye katılmaz). */
data class TripRecord(
    val startedAtMs: Long,
    val endedAtMs: Long?,
    val distanceM: Double,
    val maxSpeedMps: Float,
)

data class DayTotal(val date: LocalDate, val meters: Double)

data class PeriodTotals(val today: Double, val week: Double, val month: Double, val year: Double, val all: Double)

data class Summary(
    val tripCount: Int,
    val meters: Double,
    val durationMs: Long,
    val longestM: Double,
    val topSpeedMps: Float,
) {
    val avgTripM: Double get() = if (tripCount == 0) 0.0 else meters / tripCount
}

/**
 * Tüm hesaplar cihazın saat diliminde yapılır. Bir yolculuk BAŞLADIĞI güne yazılır
 * (gece yarısını aşan yolculuk iki güne bölünmez; ham rota saklanmadığı için bölmek mümkün de değildir).
 * Haftanın ilk günü Pazartesi'dir.
 */
object StatsCalc {

    private fun TripRecord.date(zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(startedAtMs).atZone(zone).toLocalDate()

    /** Bugün dahil son [days] gün, eskiden yeniye; yolculuk olmayan günler 0 ile doldurulur. */
    fun dailyKm(trips: List<TripRecord>, zone: ZoneId, today: LocalDate, days: Int): List<DayTotal> {
        val byDay = HashMap<LocalDate, Double>()
        trips.forEach { byDay.merge(it.date(zone), it.distanceM, Double::plus) }
        return (days - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            DayTotal(d, byDay[d] ?: 0.0)
        }
    }

    /** [year] yılının 12 ayı (Ocak..Aralık), metre. */
    fun monthlyKm(trips: List<TripRecord>, zone: ZoneId, year: Int): List<Double> {
        val months = DoubleArray(12)
        trips.forEach {
            val d = it.date(zone)
            if (d.year == year) months[d.monthValue - 1] += it.distanceM
        }
        return months.toList()
    }

    fun yearTotal(trips: List<TripRecord>, zone: ZoneId, year: Int): Double =
        trips.filter { it.date(zone).year == year }.sumOf { it.distanceM }

    /** [year] yılının [until] gününe (dahil) kadarki toplamı: yıl-başından-bugüne karşılaştırması için. */
    fun yearTotalUntil(trips: List<TripRecord>, zone: ZoneId, year: Int, until: LocalDate): Double =
        trips.filter { val d = it.date(zone); d.year == year && !d.isAfter(until) }.sumOf { it.distanceM }

    fun yearsWithData(trips: List<TripRecord>, zone: ZoneId): List<Int> =
        trips.map { it.date(zone).year }.distinct().sorted()

    fun periodTotals(trips: List<TripRecord>, zone: ZoneId, today: LocalDate): PeriodTotals {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var d = 0.0; var w = 0.0; var m = 0.0; var y = 0.0; var all = 0.0
        trips.forEach {
            val date = it.date(zone)
            all += it.distanceM
            if (date.year == today.year) y += it.distanceM
            if (date.year == today.year && date.month == today.month) m += it.distanceM
            if (!date.isBefore(weekStart) && !date.isAfter(today)) w += it.distanceM
            if (date == today) d += it.distanceM
        }
        return PeriodTotals(d, w, m, y, all)
    }

    fun summary(trips: List<TripRecord>): Summary {
        val duration = trips.sumOf { t -> t.endedAtMs?.let { (it - t.startedAtMs).coerceAtLeast(0L) } ?: 0L }
        return Summary(
            tripCount = trips.size,
            meters = trips.sumOf { it.distanceM },
            durationMs = duration,
            longestM = trips.maxOfOrNull { it.distanceM } ?: 0.0,
            topSpeedMps = trips.maxOfOrNull { it.maxSpeedMps } ?: 0f,
        )
    }
}
