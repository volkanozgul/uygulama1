package com.hizliokumak.volkandrive.core.trip

import java.util.Locale

object TripFormat {
    /** 1234 m → "1,2" (Türkçe ondalık virgül; yerel ayar verisine bağlı değildir). */
    fun distanceKm(meters: Double): String =
        String.format(Locale.ROOT, "%.1f", meters.coerceAtLeast(0.0) / 1000.0).replace('.', ',')

    /** 3 725 000 ms → "1:02:05". */
    fun duration(ms: Long): String {
        val total = (ms.coerceAtLeast(0L)) / 1000L
        return String.format(Locale.ROOT, "%d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60)
    }
}
