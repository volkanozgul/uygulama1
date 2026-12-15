package com.hizliokumak.volkandrive.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.hizliokumak.volkandrive.core.nav.LatLon
import com.hizliokumak.volkandrive.core.nav.Route
import com.hizliokumak.volkandrive.ui.theme.LocalCockpit

/** Koyu temalar için kısa bir Google harita stili (yalnızca ana renkler; ayrıntı stilleri gerekmez). */
private const val NIGHT_STYLE = """[
 {"elementType":"geometry","stylers":[{"color":"#1d2330"}]},
 {"elementType":"labels.text.fill","stylers":[{"color":"#9aa4b5"}]},
 {"elementType":"labels.text.stroke","stylers":[{"color":"#10141c"}]},
 {"featureType":"road","elementType":"geometry","stylers":[{"color":"#2c3446"}]},
 {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0d1a2b"}]},
 {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#173226"}]}
]"""

/**
 * Google Haritalar (Maps SDK). "Google" logosu SDK tarafından haritanın köşesinde çizilir; gizlenmez.
 * Navigation SDK KULLANILMAZ (yalnızca ticari uygulamalara izinlidir); rota Routes API'den gelen çizgidir.
 */
@Composable
fun GoogleRouteMap(route: Route, me: LatLon?, modifier: Modifier = Modifier) {
    val c = LocalCockpit.current
    val start = route.points.first()
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(start.lat, start.lon), 14f)
    }
    var loaded by remember { mutableStateOf(false) }
    val line = remember(route) { route.points.map { LatLng(it.lat, it.lon) } }

    LaunchedEffect(route, loaded) {
        if (!loaded || line.size < 2) return@LaunchedEffect
        runCatching {
            val b = LatLngBounds.builder().apply { line.forEach { include(it) } }.build()
            camera.animate(CameraUpdateFactory.newLatLngBounds(b, 90))
        }
    }
    LaunchedEffect(me) {
        val m = me ?: return@LaunchedEffect
        if (loaded) runCatching { camera.animate(CameraUpdateFactory.newLatLngZoom(LatLng(m.lat, m.lon), 16f)) }
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = camera,
        properties = MapProperties(mapStyleOptions = if (c.isLight) null else MapStyleOptions(NIGHT_STYLE)),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            compassEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false,
        ),
        onMapLoaded = { loaded = true },
    ) {
        Polyline(points = line, color = c.acc, width = 14f)
        Marker(state = rememberMarkerState(key = "dest-${line.last()}", position = line.last()))
        me?.let { Circle(center = LatLng(it.lat, it.lon), radius = 10.0, fillColor = c.acc, strokeColor = Color.White, strokeWidth = 4f) }
    }
}
