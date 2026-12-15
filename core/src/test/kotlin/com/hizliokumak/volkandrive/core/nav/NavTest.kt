package com.hizliokumak.volkandrive.core.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class NavTest {
    // Google'ın belgelerindeki örnek: (38.5,-120.2) (40.7,-120.95) (43.252,-126.453)
    private val enc = "_p~iF~ps|U_ulLnnqC_mqNvxq`@"

    @Test fun polylineDecodesGoogleReference() {
        val p = Polyline.decode(enc)
        assertEquals(3, p.size)
        assertEquals(38.5, p[0].lat, 1e-6)
        assertEquals(-120.2, p[0].lon, 1e-6)
        assertEquals(40.7, p[1].lat, 1e-6)
        assertEquals(-120.95, p[1].lon, 1e-6)
        assertEquals(43.252, p[2].lat, 1e-6)
        assertEquals(-126.453, p[2].lon, 1e-6)
    }

    @Test fun polylineSurvivesTruncation() {
        assertTrue(Polyline.decode("_p~iF~ps|U_ulL").size <= 2)
        assertTrue(Polyline.decode("").isEmpty())
    }

    @Test fun jsonParsesAndRejectsGarbage() {
        val m = MiniJson.parse("""{"a":[1,2.5,-3e2],"b":"x\"yç\n","c":true,"d":null,"e":{}}""") as Map<*, *>
        assertEquals(listOf(1.0, 2.5, -300.0), m["a"])
        assertEquals("x\"yç\n", m["b"])
        assertEquals(true, m["c"])
        assertNull(m["d"])
        assertNull(MiniJson.parse("{\"a\":"))
        assertNull(MiniJson.parse("{\"a\":1} extra"))
        assertNull(MiniJson.parse("[1,2,"))
        assertNull(MiniJson.parse(""))
        assertNull(MiniJson.parse("[".repeat(500)))
    }

    private val osrm = """{"code":"Ok","routes":[{"distance":600000.0,"duration":21600.0,"geometry":"$enc","legs":[{"steps":[
      {"distance":280000.0,"name":"Ana Cadde","maneuver":{"type":"depart","modifier":"right","location":[-120.2,38.5]}},
      {"distance":320000.0,"name":"","maneuver":{"type":"turn","modifier":"right","location":[-120.95,40.7]}},
      {"distance":0.0,"name":"Hedef","maneuver":{"type":"arrive","location":[-126.453,43.252]}}]}]}]}"""

    @Test fun osrmRouteParses() {
        val r = RouteParsers.osrm(osrm)!!
        assertEquals(600000.0, r.distanceM, 0.1)
        assertEquals(21600.0, r.durationS, 0.1)
        assertEquals(3, r.points.size)
        assertEquals(listOf(Maneuver.DEPART, Maneuver.TURN_RIGHT, Maneuver.ARRIVE), r.steps.map { it.maneuver })
        assertEquals(listOf(0, 1, 2), r.steps.map { it.pointIndex })
        assertEquals("Ana Cadde", r.steps[0].streetName)
        assertNull(r.steps[1].streetName)
    }

    @Test fun osrmErrorsGiveNull() {
        assertNull(RouteParsers.osrm("""{"code":"NoRoute","routes":[]}"""))
        assertNull(RouteParsers.osrm("not json"))
        assertNull(RouteParsers.osrm("""{"code":"Ok","routes":[{"distance":1}]}"""))
    }

    private val google = """{"routes":[{"duration":"1560s","distanceMeters":19500,"polyline":{"encodedPolyline":"$enc"},
      "legs":[{"steps":[
       {"distanceMeters":100,"startLocation":{"latLng":{"latitude":38.5,"longitude":-120.2}},"navigationInstruction":{"maneuver":"DEPART"}},
       {"distanceMeters":200,"startLocation":{"latLng":{"latitude":40.7,"longitude":-120.95}},"navigationInstruction":{"maneuver":"TURN_LEFT","instructions":"Sola dön"}},
       {"distanceMeters":0,"startLocation":{"latLng":{"latitude":43.252,"longitude":-126.453}},"navigationInstruction":{"maneuver":"ROUNDABOUT_RIGHT"}}]}]}]}"""

    @Test fun googleRouteParses() {
        val r = RouteParsers.googleRoutes(google)!!
        assertEquals(1560.0, r.durationS, 0.001)
        assertEquals(19500.0, r.distanceM, 0.001)
        assertEquals(listOf(Maneuver.DEPART, Maneuver.TURN_LEFT, Maneuver.ROUNDABOUT), r.steps.map { it.maneuver })
        assertEquals(listOf(0, 1, 2), r.steps.map { it.pointIndex })
    }

    @Test fun googleMissingFieldsGiveNull() {
        assertNull(RouteParsers.googleRoutes("""{"routes":[]}"""))
        assertNull(RouteParsers.googleRoutes("""{"error":{"code":403}}"""))
        assertNull(RouteParsers.googleRoutes("""{"routes":[{"distanceMeters":5,"polyline":{"encodedPolyline":"$enc"}}]}"""))
    }

    @Test fun nominatimParses() {
        val l = RouteParsers.nominatim("""[{"lat":"40.19","lon":"29.06","display_name":"Bursa, Türkiye"},{"lat":"x","lon":"1","display_name":"bad"}]""")
        assertEquals(1, l.size)
        assertEquals("Bursa, Türkiye", l[0].name)
        assertEquals(40.19, l[0].position.lat, 1e-9)
        assertTrue(RouteParsers.nominatim("{}").isEmpty())
    }

    // Düz bir doğu-batı yolu: ~1000 m uzunluk, ortada bir sağa dönüş yerine STRAIGHT manevra
    private fun line(): Route {
        val a = LatLon(40.0, 29.0)
        val b = LatLon(40.0, 29.0 + 1000.0 / (111_320.0 * Math.cos(Math.toRadians(40.0))))
        val c = LatLon(40.0 + 1000.0 / 110_540.0, b.lon)
        return Route(
            listOf(a, b, c), 2000.0, 240.0,
            listOf(RouteStep(Maneuver.DEPART, null, 1000.0, 0), RouteStep(Maneuver.TURN_LEFT, "Yan Sokak", 1000.0, 1), RouteStep(Maneuver.ARRIVE, null, 0.0, 2)),
        )
    }

    @Test fun progressAtStart() {
        val rp = RouteProgress(line())
        val (s, _) = rp.locate(LatLon(40.0, 29.0))
        assertEquals(0.0, s.alongM, 1.0)
        assertEquals(2000.0, s.remainingM, 5.0)
        assertEquals(240.0, s.remainingS, 1.0)
        assertTrue(!s.offRoute)
        assertEquals(Maneuver.TURN_LEFT, s.nextStep!!.maneuver)
        assertEquals(1000.0, s.distToNextM!!, 5.0)
    }

    @Test fun progressMidFirstLeg() {
        val rp = RouteProgress(line())
        val p = LatLon(40.0, 29.0 + 500.0 / (111_320.0 * Math.cos(Math.toRadians(40.0))))
        val (s, seg) = rp.locate(p)
        assertEquals(0, seg)
        assertEquals(500.0, s.alongM, 5.0)
        assertEquals(1500.0, s.remainingM, 8.0)
        assertEquals(180.0, s.remainingS, 3.0)
        assertEquals(500.0, s.distToNextM!!, 5.0)
    }

    @Test fun progressSecondLegAndOffRoute() {
        val r = line()
        val rp = RouteProgress(r)
        val onSecond = LatLon(r.points[1].lat + 300.0 / 110_540.0, r.points[1].lon)
        val (s, seg) = rp.locate(onSecond, 0)
        assertEquals(1, seg)
        assertEquals(1300.0, s.alongM, 8.0)
        assertEquals(Maneuver.ARRIVE, s.nextStep!!.maneuver)
        val far = LatLon(40.01, 29.0)
        val (o, _) = rp.locate(far)
        assertTrue(o.offRoute)
        assertTrue(o.crossTrackM > 60.0)
    }

    @Test fun formats() {
        assertEquals("450 m", NavFormat.distance(448.0))
        assertEquals("45 m", NavFormat.distance(44.0))
        assertEquals("1,2 km", NavFormat.distance(1234.0))
        assertEquals("19,5 km", NavFormat.distance(19_500.0))
        assertEquals("0 m", NavFormat.distance(-3.0))
        assertEquals("26 dk", NavFormat.duration(1560.0))
        assertEquals("1 sa 05 dk", NavFormat.duration(3900.0))
        assertEquals("21:42", NavFormat.arrival(0L, 21.0 * 3600 + 42 * 60, ZoneId.of("UTC")))
        assertEquals("Sağa dön", NavFormat.maneuverText(Maneuver.TURN_RIGHT))
        assertNotNull(Maneuver.entries.map { NavFormat.maneuverText(it) })
    }
}
