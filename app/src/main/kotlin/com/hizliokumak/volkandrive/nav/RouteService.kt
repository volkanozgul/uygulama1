package com.hizliokumak.volkandrive.nav

import com.hizliokumak.volkandrive.core.nav.LatLon
import com.hizliokumak.volkandrive.core.nav.Place
import com.hizliokumak.volkandrive.core.nav.Route
import com.hizliokumak.volkandrive.core.nav.RouteParsers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class RouteFailure { NETWORK, NOT_FOUND, SERVER, NO_KEY }

sealed interface RouteResult<out T> {
    data class Ok<T>(val value: T) : RouteResult<T>
    data class Fail(val reason: RouteFailure) : RouteResult<Nothing>
}

/**
 * Rota/adres sorguları. Yalnızca kullanıcı "Rota" dediğinde çağrılır (arka planda sessiz istek yoktur).
 *
 * Gizlilik: istek, başlangıç koordinatını ve hedef adresi ilgili sunucuya (OSRM/Nominatim veya Google) gönderir.
 * OSRM ve Nominatim ortak DEMO sunucularıdır: kişisel/hafif kullanım içindir, saniyede 1 istek sınırı vardır,
 * kullanım politikaları değişebilir. Yoğun veya ticari kullanımda kendi sunucunuzu kurun.
 */
open class RouteService(private val userAgent: String, private val googleKey: String) {

    open val googleAvailable: Boolean get() = googleKey.isNotBlank()

    open suspend fun geocodeOsm(query: String): RouteResult<Place> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&accept-language=tr&q=$q"
        return when (val r = http(url)) {
            is RouteResult.Fail -> r
            is RouteResult.Ok -> RouteParsers.nominatim(r.value).firstOrNull()
                ?.let { RouteResult.Ok(it) } ?: RouteResult.Fail(RouteFailure.NOT_FOUND)
        }
    }

    open suspend fun routeOsm(from: LatLon, to: LatLon): RouteResult<Route> {
        val coords = String.format(Locale.ROOT, "%.6f,%.6f;%.6f,%.6f", from.lon, from.lat, to.lon, to.lat)
        val url = "https://router.project-osrm.org/route/v1/driving/$coords?overview=full&geometries=polyline&steps=true"
        return when (val r = http(url)) {
            is RouteResult.Fail -> r
            is RouteResult.Ok -> RouteParsers.osrm(r.value)
                ?.let { RouteResult.Ok(it) } ?: RouteResult.Fail(RouteFailure.NOT_FOUND)
        }
    }

    /** Google Routes API v2. Hedef adres doğrudan gönderilir; ayrıca adres çözümleme isteği gerekmez. */
    open suspend fun routeGoogle(from: LatLon, destinationAddress: String): RouteResult<Route> {
        if (!googleAvailable) return RouteResult.Fail(RouteFailure.NO_KEY)
        val body = """{"origin":{"location":{"latLng":{"latitude":${from.lat},"longitude":${from.lon}}}},""" +
            """"destination":{"address":${jsonString(destinationAddress)}},"travelMode":"DRIVE","languageCode":"tr-TR","units":"METRIC"}"""
        val headers = mapOf(
            "X-Goog-Api-Key" to googleKey,
            "X-Goog-FieldMask" to "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline," +
                "routes.legs.steps.navigationInstruction,routes.legs.steps.startLocation,routes.legs.steps.distanceMeters",
            "Content-Type" to "application/json",
        )
        return when (val r = http("https://routes.googleapis.com/directions/v2:computeRoutes", body, headers)) {
            is RouteResult.Fail -> r
            is RouteResult.Ok -> RouteParsers.googleRoutes(r.value)
                ?.let { RouteResult.Ok(it) } ?: RouteResult.Fail(RouteFailure.NOT_FOUND)
        }
    }

    private fun jsonString(s: String): String = buildString {
        append('"')
        for (ch in s) when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch < ' ') append(String.format("\\u%04x", ch.code)) else append(ch)
        }
        append('"')
    }

    private suspend fun http(
        url: String,
        postBody: String? = null,
        headers: Map<String, String> = emptyMap(),
    ): RouteResult<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (postBody != null) {
                    requestMethod = "POST"
                    doOutput = true
                    outputStream.use { it.write(postBody.toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = conn.responseCode
            when {
                code in 200..299 -> RouteResult.Ok(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                code == 404 -> RouteResult.Fail(RouteFailure.NOT_FOUND)
                else -> RouteResult.Fail(RouteFailure.SERVER)
            }
        } catch (e: IOException) {
            RouteResult.Fail(RouteFailure.NETWORK)
        } catch (e: SecurityException) {
            RouteResult.Fail(RouteFailure.NETWORK)
        } finally {
            conn?.disconnect()
        }
    }
}
