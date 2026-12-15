package com.hizliokumak.volkandrive.ui.map

import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hizliokumak.volkandrive.core.nav.LatLon
import com.hizliokumak.volkandrive.core.nav.Route
import com.hizliokumak.volkandrive.ui.theme.LocalCockpit
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File

/** Haritanın hangi rota için en son sığdırıldığını MapView üzerinde tutar (kendi yeniden çizimlerimizde kamera zıplamasın). */
private class MapMemo(var fittedRoute: Route? = null, var zoomedToMe: Boolean = false)

/**
 * OpenStreetMap haritası (osmdroid). Karolar YALNIZCA bu görünüm ekrandayken, yani kullanıcı rota başlattıktan sonra indirilir.
 * Koyu temalarda karolar ters çevrilerek koyu görünüm elde edilir (OSM'nin resmi bir koyu karosu yoktur).
 */
@Composable
fun OsmMap(route: Route, me: LatLon?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val c = LocalCockpit.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val accent = c.acc.toArgb()

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            val base = File(context.cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            controller.setZoom(15.0)
            tag = MapMemo()
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        // Görünüm, gözlemci eklendiğinde zaten RESUMED ise ON_RESUME tekrar gelmez; elle başlat.
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView as View },
        update = { mv ->
            val mv = mv as MapView
            val memo = mv.tag as MapMemo
            mv.overlayManager.tilesOverlay.setColorFilter(if (c.isLight) null else TilesOverlay.INVERT_COLORS)

            mv.overlays.clear()
            val pts = route.points.map { GeoPoint(it.lat, it.lon) }
            mv.overlays.add(
                Polyline(mv).apply {
                    setPoints(pts)
                    outlinePaint.color = accent
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                },
            )
            pts.lastOrNull()?.let { end ->
                mv.overlays.add(Marker(mv).apply { position = end; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM) })
            }
            me?.let { m ->
                mv.overlays.add(
                    Marker(mv).apply {
                        position = GeoPoint(m.lat, m.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(accent)
                            setStroke(5, android.graphics.Color.WHITE)
                            setSize(34, 34)
                        }
                    },
                )
            }

            if (memo.fittedRoute !== route && pts.size >= 2) {
                memo.fittedRoute = route
                memo.zoomedToMe = false
                // Yerleşim bitmeden zoomToBoundingBox çalışmaz; post ile ölçüler hazır olunca uygula.
                mv.post { runCatching { mv.zoomToBoundingBox(BoundingBox.fromGeoPoints(pts), false, 48) } }
            } else if (me != null) {
                val p = GeoPoint(me.lat, me.lon)
                if (!memo.zoomedToMe) {
                    memo.zoomedToMe = true
                    mv.controller.setZoom(16.0)
                }
                mv.controller.animateTo(p)
            }
            mv.invalidate()
        },
    )
}
