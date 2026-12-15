package com.hizliokumak.volkandrive.core.nav

data class LatLon(val lat: Double, val lon: Double)

enum class Maneuver {
    DEPART, STRAIGHT, TURN_LEFT, TURN_RIGHT, SLIGHT_LEFT, SLIGHT_RIGHT, SHARP_LEFT, SHARP_RIGHT,
    U_TURN, ROUNDABOUT, MERGE, FORK_LEFT, FORK_RIGHT, RAMP, ARRIVE, UNKNOWN,
}

/** [pointIndex]: manevranın gerçekleştiği, rota noktaları listesindeki sıra. */
data class RouteStep(val maneuver: Maneuver, val streetName: String?, val distanceM: Double, val pointIndex: Int)

data class Route(
    val points: List<LatLon>,
    val distanceM: Double,
    val durationS: Double,
    val steps: List<RouteStep>,
)

/** Adres arama sonucu. */
data class Place(val name: String, val position: LatLon)
