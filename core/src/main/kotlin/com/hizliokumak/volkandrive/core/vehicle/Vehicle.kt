package com.hizliokumak.volkandrive.core.vehicle

import java.util.Locale

/** Yakıt alımı. [odometerKm] kullanıcının girdiği gösterge km'si. */
data class FuelEntry(
    val dateMs: Long,
    val odometerKm: Double,
    val liters: Double,
    val totalCost: Double,
    val fullTank: Boolean,
)

/** Bir depo-dolu aralığının ölçülmüş tüketimi. */
data class FuelSegment(val fromKm: Double, val toKm: Double, val liters: Double, val cost: Double) {
    val km: Double get() = toKm - fromKm
    val lPer100Km: Double get() = liters / km * 100.0
    val costPerKm: Double get() = cost / km
}

object FuelCalc {
    /**
     * Yalnızca iki "depo dolu" alım arasını ölçer. Ara alımların litresi/ücreti sonraki dolu alıma eklenir.
     * İlk dolu alımın kendisi başlangıç noktasıdır (öncesi bilinmediği için hesaba katılmaz).
     * Km ilerlemesi olmayan (≤0) aralıklar atlanır; veri uydurulmaz.
     */
    fun segments(entries: List<FuelEntry>): List<FuelSegment> {
        val sorted = entries.sortedWith(compareBy({ it.odometerKm }, { it.dateMs }))
        val out = ArrayList<FuelSegment>()
        var anchor: FuelEntry? = null
        var liters = 0.0
        var cost = 0.0
        for (e in sorted) {
            val a = anchor
            if (a == null) {
                if (e.fullTank) anchor = e
                continue
            }
            liters += e.liters
            cost += e.totalCost
            if (e.fullTank) {
                if (e.odometerKm > a.odometerKm && liters > 0.0) {
                    out += FuelSegment(a.odometerKm, e.odometerKm, liters, cost)
                }
                anchor = e
                liters = 0.0
                cost = 0.0
            }
        }
        return out
    }

    /** Tüm ölçülmüş aralıkların ağırlıklı ortalaması (toplam litre / toplam km); veri yoksa null. */
    fun averageLPer100(segments: List<FuelSegment>): Double? {
        val km = segments.sumOf { it.km }
        if (km <= 0.0) return null
        return segments.sumOf { it.liters } / km * 100.0
    }
}

object OdometerCalc {
    /**
     * Tahmini gösterge km = kullanıcının verdiği taban km + taban anından sonra GPS ile kaydedilen km.
     * GPS km'si gerçek göstergeden sapabilir; bu yüzden "tahmin" olarak sunulur.
     */
    fun estimate(baseKm: Double, gpsMetersSinceBase: Double): Double = baseKm + gpsMetersSinceBase / 1000.0
}

/** Bakım kalemi. Aralık 0 = o ölçüt kullanılmaz. */
data class MaintenanceItem(
    val title: String,
    val intervalKm: Int,
    val intervalDays: Int,
    val lastDoneKm: Double,
    val lastDoneMs: Long,
)

enum class DueState { OK, SOON, DUE, NO_RULE }

data class DueStatus(val state: DueState, val kmLeft: Double?, val daysLeft: Long?)

object MaintenanceCalc {
    private const val DAY_MS = 86_400_000L

    /** Yaklaşma eşiği: km aralığının %10'u veya 30 gün'ün küçüğü kadar kala SOON. */
    fun status(item: MaintenanceItem, currentKm: Double?, nowMs: Long): DueStatus {
        var worst = DueState.NO_RULE
        var kmLeft: Double? = null
        var daysLeft: Long? = null
        if (item.intervalKm > 0 && currentKm != null) {
            val left = item.lastDoneKm + item.intervalKm - currentKm
            kmLeft = left
            worst = worse(worst, if (left <= 0) DueState.DUE else if (left <= item.intervalKm * 0.10) DueState.SOON else DueState.OK)
        }
        if (item.intervalDays > 0) {
            val left = (item.lastDoneMs + item.intervalDays * DAY_MS - nowMs).floorDiv(DAY_MS)
            daysLeft = left
            worst = worse(worst, if (left <= 0) DueState.DUE else if (left <= 30) DueState.SOON else DueState.OK)
        }
        return DueStatus(worst, kmLeft, daysLeft)
    }

    private fun worse(a: DueState, b: DueState): DueState {
        fun rank(s: DueState) = when (s) { DueState.NO_RULE -> 0; DueState.OK -> 1; DueState.SOON -> 2; DueState.DUE -> 3 }
        return if (rank(b) > rank(a)) b else a
    }
}

/** Excel (Türkçe yerel ayar) ile açılan CSV: UTF-8 BOM, ';' ayırıcı, ondalık virgül. */
object CsvBuilder {
    const val BOM = "﻿"

    fun field(v: String): String {
        val needs = v.any { it == ';' || it == '"' || it == '\n' || it == '\r' }
        // Formül enjeksiyonuna karşı: =,+,-,@ ile başlayan metni kesme işaretiyle başlat
        val safe = if (v.isNotEmpty() && v[0] in "=+-@") "'$v" else v
        val q = safe.replace("\"", "\"\"")
        return if (needs || safe != v) "\"$q\"" else q
    }

    fun number(d: Double, digits: Int = 2): String = String.format(Locale.ROOT, "%.${digits}f", d).replace('.', ',')

    fun build(header: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder(BOM)
        sb.append(header.joinToString(";") { field(it) }).append("\r\n")
        rows.forEach { r -> sb.append(r.joinToString(";") { field(it) }).append("\r\n") }
        return sb.toString()
    }
}
