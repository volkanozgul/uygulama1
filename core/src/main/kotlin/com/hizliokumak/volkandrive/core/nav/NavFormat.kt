package com.hizliokumak.volkandrive.core.nav

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object NavFormat {
    /** 450 m, 1,2 km, 19,5 km. Yakın mesafe 10 m'ye yuvarlanır (GPS hassasiyeti kadar). */
    fun distance(m: Double): String {
        val v = m.coerceAtLeast(0.0)
        return if (v < 1000.0) {
            val r = if (v < 100.0) (v / 5).roundToInt() * 5 else (v / 10).roundToInt() * 10
            "$r m"
        } else {
            String.format(Locale.ROOT, "%.1f", v / 1000.0).replace('.', ',') + " km"
        }
    }

    fun duration(s: Double): String {
        val mins = (s.coerceAtLeast(0.0) / 60.0).roundToInt()
        return if (mins < 60) "$mins dk" else "${mins / 60} sa ${(mins % 60).toString().padStart(2, '0')} dk"
    }

    fun arrival(nowMs: Long, remainingS: Double, zone: ZoneId): String =
        DateTimeFormatter.ofPattern("HH:mm").withZone(zone).format(Instant.ofEpochMilli(nowMs + (remainingS * 1000).toLong()))

    fun maneuverText(m: Maneuver): String = when (m) {
        Maneuver.DEPART -> "Yola çık"
        Maneuver.STRAIGHT -> "Düz devam et"
        Maneuver.TURN_LEFT -> "Sola dön"
        Maneuver.TURN_RIGHT -> "Sağa dön"
        Maneuver.SLIGHT_LEFT -> "Hafif sola"
        Maneuver.SLIGHT_RIGHT -> "Hafif sağa"
        Maneuver.SHARP_LEFT -> "Keskin sola dön"
        Maneuver.SHARP_RIGHT -> "Keskin sağa dön"
        Maneuver.U_TURN -> "U dönüşü yap"
        Maneuver.ROUNDABOUT -> "Kavşağa gir"
        Maneuver.MERGE -> "Yola katıl"
        Maneuver.FORK_LEFT -> "Ayrımda sola gir"
        Maneuver.FORK_RIGHT -> "Ayrımda sağa gir"
        Maneuver.RAMP -> "Rampaya gir"
        Maneuver.ARRIVE -> "Varış noktası"
        Maneuver.UNKNOWN -> "Devam et"
    }
}
