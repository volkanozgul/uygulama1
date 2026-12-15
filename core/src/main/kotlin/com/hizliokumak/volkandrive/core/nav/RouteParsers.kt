package com.hizliokumak.volkandrive.core.nav

import kotlin.math.abs

/** Sunucu yanıtlarını [Route]a çevirir. Alan eksik/bozuksa null: arayüz "rota bulunamadı" der, değer uydurmaz. */
object RouteParsers {

    /** OSRM: /route/v1/driving/{lon,lat;lon,lat}?overview=full&geometries=polyline&steps=true */
    fun osrm(json: String): Route? {
        val root = MiniJson.parse(json).asMap() ?: return null
        if (root["code"] != "Ok") return null
        val r = root["routes"].asList()?.firstOrNull().asMap() ?: return null
        val points = Polyline.decode(r["geometry"] as? String ?: return null)
        if (points.size < 2) return null
        val dist = r["distance"].asDouble() ?: return null
        val dur = r["duration"].asDouble() ?: return null

        val raw = ArrayList<Triple<Maneuver, String?, Pair<Double, LatLon?>>>()
        r["legs"].asList()?.forEach { leg ->
            leg.asMap()?.get("steps").asList()?.forEach { st ->
                val m = st.asMap() ?: return@forEach
                val man = m["maneuver"].asMap()
                val loc = man?.get("location").asList()
                val ll = if (loc != null && loc.size >= 2) {
                    val lo = loc[0].asDouble()
                    val la = loc[1].asDouble()
                    if (lo != null && la != null) LatLon(la, lo) else null
                } else null
                val name = (m["name"] as? String)?.takeIf { it.isNotBlank() }
                raw += Triple(osrmManeuver(man?.get("type") as? String, man?.get("modifier") as? String), name, (m["distance"].asDouble() ?: 0.0) to ll)
            }
        }
        return Route(points, dist, dur, placeSteps(points, raw))
    }

    private fun osrmManeuver(type: String?, modifier: String?): Maneuver = when (type) {
        "depart" -> Maneuver.DEPART
        "arrive" -> Maneuver.ARRIVE
        "roundabout", "rotary", "roundabout turn" -> Maneuver.ROUNDABOUT
        "merge" -> Maneuver.MERGE
        "on ramp", "off ramp" -> Maneuver.RAMP
        "fork" -> if (modifier?.contains("left") == true) Maneuver.FORK_LEFT else Maneuver.FORK_RIGHT
        else -> when (modifier) {
            "left" -> Maneuver.TURN_LEFT
            "right" -> Maneuver.TURN_RIGHT
            "slight left" -> Maneuver.SLIGHT_LEFT
            "slight right" -> Maneuver.SLIGHT_RIGHT
            "sharp left" -> Maneuver.SHARP_LEFT
            "sharp right" -> Maneuver.SHARP_RIGHT
            "uturn" -> Maneuver.U_TURN
            "straight" -> Maneuver.STRAIGHT
            else -> Maneuver.UNKNOWN
        }
    }

    /**
     * Google Routes API v2 (computeRoutes) yanıtı. Alan maskesi:
     * routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,
     * routes.legs.steps.navigationInstruction,routes.legs.steps.startLocation,routes.legs.steps.distanceMeters
     */
    fun googleRoutes(json: String): Route? {
        val root = MiniJson.parse(json).asMap() ?: return null
        val r = root["routes"].asList()?.firstOrNull().asMap() ?: return null
        val points = Polyline.decode(r["polyline"].asMap()?.get("encodedPolyline") as? String ?: return null)
        if (points.size < 2) return null
        val dist = r["distanceMeters"].asDouble() ?: return null
        val dur = (r["duration"] as? String)?.removeSuffix("s")?.toDoubleOrNull() ?: return null

        val raw = ArrayList<Triple<Maneuver, String?, Pair<Double, LatLon?>>>()
        r["legs"].asList()?.forEach { leg ->
            leg.asMap()?.get("steps").asList()?.forEach { st ->
                val m = st.asMap() ?: return@forEach
                val ll = m["startLocation"].asMap()?.get("latLng").asMap()?.let {
                    val la = it["latitude"].asDouble()
                    val lo = it["longitude"].asDouble()
                    if (la != null && lo != null) LatLon(la, lo) else null
                }
                val nav = m["navigationInstruction"].asMap()
                raw += Triple(googleManeuver(nav?.get("maneuver") as? String), null, (m["distanceMeters"].asDouble() ?: 0.0) to ll)
            }
        }
        return Route(points, dist, dur, placeSteps(points, raw))
    }

    private fun googleManeuver(m: String?): Maneuver = when (m) {
        "DEPART" -> Maneuver.DEPART
        "STRAIGHT", "NAME_CHANGE" -> Maneuver.STRAIGHT
        "TURN_LEFT" -> Maneuver.TURN_LEFT
        "TURN_RIGHT" -> Maneuver.TURN_RIGHT
        "TURN_SLIGHT_LEFT" -> Maneuver.SLIGHT_LEFT
        "TURN_SLIGHT_RIGHT" -> Maneuver.SLIGHT_RIGHT
        "TURN_SHARP_LEFT" -> Maneuver.SHARP_LEFT
        "TURN_SHARP_RIGHT" -> Maneuver.SHARP_RIGHT
        "UTURN_LEFT", "UTURN_RIGHT" -> Maneuver.U_TURN
        "ROUNDABOUT_LEFT", "ROUNDABOUT_RIGHT" -> Maneuver.ROUNDABOUT
        "MERGE" -> Maneuver.MERGE
        "FORK_LEFT" -> Maneuver.FORK_LEFT
        "FORK_RIGHT" -> Maneuver.FORK_RIGHT
        "RAMP_LEFT", "RAMP_RIGHT" -> Maneuver.RAMP
        null, "MANEUVER_UNSPECIFIED" -> Maneuver.UNKNOWN
        else -> Maneuver.UNKNOWN
    }

    /** Her manevranın konumunu rota noktalarına, ÖNCEKİ manevradan sonra olacak şekilde eşler. */
    private fun placeSteps(
        points: List<LatLon>,
        raw: List<Triple<Maneuver, String?, Pair<Double, LatLon?>>>,
    ): List<RouteStep> {
        val out = ArrayList<RouteStep>()
        var from = 0
        for ((man, name, dl) in raw) {
            val (dist, loc) = dl
            val idx = if (loc == null) from else nearestIndex(points, loc, from)
            from = idx
            out += RouteStep(man, name, dist, idx)
        }
        return out
    }

    private fun nearestIndex(points: List<LatLon>, p: LatLon, from: Int): Int {
        var best = from.coerceIn(0, points.lastIndex)
        var bestD = Double.MAX_VALUE
        for (i in best until points.size) {
            val d = abs(points[i].lat - p.lat) + abs(points[i].lon - p.lon)
            if (d < bestD) {
                bestD = d
                best = i
            }
        }
        return best
    }

    /** Nominatim JSON (format=jsonv2): [{"lat":"..","lon":"..","display_name":".."}] */
    fun nominatim(json: String): List<Place> =
        MiniJson.parse(json).asList().orEmpty().mapNotNull { e ->
            val m = e.asMap() ?: return@mapNotNull null
            val la = (m["lat"] as? String)?.toDoubleOrNull()
            val lo = (m["lon"] as? String)?.toDoubleOrNull()
            val name = m["display_name"] as? String
            if (la == null || lo == null || name == null) null else Place(name, LatLon(la, lo))
        }
}
