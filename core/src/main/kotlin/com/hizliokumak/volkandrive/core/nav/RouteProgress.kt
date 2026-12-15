package com.hizliokumak.volkandrive.core.nav

import kotlin.math.cos
import kotlin.math.hypot

/** Rota boyunca konum takibi: kalan mesafe/süre, sıradaki manevra, rotadan sapma. */
class RouteProgress(val route: Route) {
    private val cum: DoubleArray = DoubleArray(route.points.size).also { c ->
        for (i in 1 until route.points.size) c[i] = c[i - 1] + meters(route.points[i - 1], route.points[i])
    }
    private val totalPolyM = cum.last().coerceAtLeast(1.0)

    data class State(
        val alongM: Double,
        val remainingM: Double,
        val remainingS: Double,
        val crossTrackM: Double,
        val offRoute: Boolean,
        val nextStep: RouteStep?,
        val distToNextM: Double?,
    )

    /** [hintIndex]: önceki bulunan segment; aramayı hızlandırır ve geri sıçramayı önler (en çok 400 segment ileri bakar). */
    fun locate(pos: LatLon, hintIndex: Int = 0): Pair<State, Int> {
        val pts = route.points
        var bestSeg = hintIndex.coerceIn(0, pts.size - 2)
        var bestD = Double.MAX_VALUE
        var bestT = 0.0
        val end = minOf(pts.size - 2, bestSeg + 400)
        for (i in bestSeg..end) {
            val (d, t) = project(pos, pts[i], pts[i + 1])
            if (d < bestD) {
                bestD = d
                bestSeg = i
                bestT = t
            }
        }
        val along = cum[bestSeg] + (cum[bestSeg + 1] - cum[bestSeg]) * bestT
        val remainingM = (totalPolyM - along).coerceAtLeast(0.0)
        // Süre, polyline uzunluğuna orantılı bölünür (trafik/hız değişimi bilinmez; kaba tahmin).
        val remainingS = route.durationS * (remainingM / totalPolyM)
        val next = route.steps.firstOrNull { it.pointIndex > bestSeg && it.maneuver != Maneuver.DEPART }
        val distNext = next?.let { (cum[it.pointIndex.coerceIn(0, cum.lastIndex)] - along).coerceAtLeast(0.0) }
        return State(along, remainingM, remainingS, bestD, bestD > OFF_ROUTE_M, next, distNext) to bestSeg
    }

    /** Konum yokken: rotanın başındaki durum. */
    fun initial(): State {
        val next = route.steps.firstOrNull { it.pointIndex > 0 && it.maneuver != Maneuver.DEPART }
        return State(0.0, totalPolyM, route.durationS, 0.0, false, next, next?.let { cum[it.pointIndex.coerceIn(0, cum.lastIndex)] })
    }

    companion object {
        const val OFF_ROUTE_M = 60.0

        fun meters(a: LatLon, b: LatLon): Double {
            val kx = 111_320.0 * cos(Math.toRadians((a.lat + b.lat) / 2))
            return hypot((b.lon - a.lon) * kx, (b.lat - a.lat) * 110_540.0)
        }

        /** Noktanın doğru parçasına uzaklığı (m) ve parça üzerindeki konumu (0..1). Düz yerel düzlem yaklaşımı. */
        fun project(p: LatLon, a: LatLon, b: LatLon): Pair<Double, Double> {
            val kx = 111_320.0 * cos(Math.toRadians(a.lat))
            val ky = 110_540.0
            val bx = (b.lon - a.lon) * kx
            val by = (b.lat - a.lat) * ky
            val px = (p.lon - a.lon) * kx
            val py = (p.lat - a.lat) * ky
            val len2 = bx * bx + by * by
            val t = if (len2 == 0.0) 0.0 else ((px * bx + py * by) / len2).coerceIn(0.0, 1.0)
            return hypot(px - t * bx, py - t * by) to t
        }
    }
}
