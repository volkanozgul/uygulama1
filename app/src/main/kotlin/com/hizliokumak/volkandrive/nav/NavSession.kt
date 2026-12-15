package com.hizliokumak.volkandrive.nav

import com.hizliokumak.volkandrive.core.nav.LatLon
import com.hizliokumak.volkandrive.core.nav.Route
import com.hizliokumak.volkandrive.core.nav.RouteProgress
import com.hizliokumak.volkandrive.core.style.MapSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface NavUi {
    /** Hedef yok: harita kutusu bekleme halinde. */
    data object Idle : NavUi
    data object Loading : NavUi
    data class Failed(val reason: RouteFailure) : NavUi
    data class Active(
        val destinationLabel: String,
        val route: Route,
        val progress: RouteProgress.State,
        val source: MapSource,
        val rerouting: Boolean,
    ) : NavUi
}

/**
 * Uygulama içi navigasyon oturumu. Ağ yalnızca [start] ve (rotadan çıkınca, en çok 30 sn'de bir) yeniden hesaplamada kullanılır.
 * Sesli yönlendirme YOKTUR; ekran yalnızca haritayı, kalan mesafeyi/süreyi ve sıradaki manevrayı gösterir.
 */
class NavSession(
    private val scope: CoroutineScope,
    private val service: RouteService,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private val _ui = MutableStateFlow<NavUi>(NavUi.Idle)
    val ui: StateFlow<NavUi> = _ui.asStateFlow()

    private var job: Job? = null
    private var tracker: RouteProgress? = null
    private var segHint = 0
    private var source = MapSource.OSM
    private var destText = ""
    private var destPos: LatLon? = null
    private var lastRerouteMs = 0L

    val googleAvailable: Boolean get() = service.googleAvailable

    fun start(from: LatLon, destination: String, src: MapSource) {
        val text = destination.trim()
        if (text.isEmpty()) return
        job?.cancel()
        source = if (src == MapSource.GOOGLE && !service.googleAvailable) MapSource.OSM else src
        destText = text
        _ui.value = NavUi.Loading
        job = scope.launch {
            when (val r = fetch(from)) {
                is RouteResult.Fail -> _ui.value = NavUi.Failed(r.reason)
                is RouteResult.Ok -> install(r.value, rerouting = false)
            }
        }
    }

    fun stop() {
        job?.cancel()
        tracker = null
        segHint = 0
        destPos = null
        _ui.value = NavUi.Idle
    }

    /** Konum geldikçe çağrılır; yalnızca aktif rota varken iş yapar. */
    fun onLocation(pos: LatLon) {
        val t = tracker ?: return
        val cur = _ui.value as? NavUi.Active ?: return
        val (state, seg) = t.locate(pos, segHint)
        segHint = seg
        _ui.value = cur.copy(progress = state, rerouting = cur.rerouting && state.offRoute)
        if (state.offRoute && !cur.rerouting && nowMs() - lastRerouteMs >= REROUTE_MIN_GAP_MS) {
            lastRerouteMs = nowMs()
            _ui.value = (_ui.value as NavUi.Active).copy(rerouting = true)
            job?.cancel()
            job = scope.launch {
                when (val r = fetch(pos)) {
                    // Yeniden hesaplama başarısızsa eski rota kalır; ekranda "yeniden hesaplanıyor" sönmez ama sonsuza dek takılmaz.
                    is RouteResult.Fail -> (_ui.value as? NavUi.Active)?.let { _ui.value = it.copy(rerouting = false) }
                    is RouteResult.Ok -> install(r.value, rerouting = false)
                }
            }
        }
    }

    private suspend fun fetch(from: LatLon): RouteResult<Route> = when (source) {
        MapSource.GOOGLE -> service.routeGoogle(from, destText)
        MapSource.OSM -> {
            val pos = destPos
            if (pos != null) {
                service.routeOsm(from, pos)
            } else when (val g = service.geocodeOsm(destText)) {
                is RouteResult.Fail -> g
                is RouteResult.Ok -> {
                    destPos = g.value.position
                    service.routeOsm(from, g.value.position)
                }
            }
        }
    }

    private fun install(route: Route, rerouting: Boolean) {
        if (route.points.size < 2) {
            _ui.value = NavUi.Failed(RouteFailure.NOT_FOUND)
            return
        }
        val t = RouteProgress(route)
        tracker = t
        segHint = 0
        _ui.value = NavUi.Active(destText, route, t.initial(), source, rerouting)
    }

    private companion object {
        const val REROUTE_MIN_GAP_MS = 30_000L
    }
}
