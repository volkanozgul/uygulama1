package com.hizliokumak.volkandrive.nav

import com.hizliokumak.volkandrive.core.nav.LatLon
import com.hizliokumak.volkandrive.core.nav.Maneuver
import com.hizliokumak.volkandrive.core.nav.Place
import com.hizliokumak.volkandrive.core.nav.Route
import com.hizliokumak.volkandrive.core.nav.RouteStep
import com.hizliokumak.volkandrive.core.style.MapSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sahte rota servisiyle NavSession mantığı: başlatma, hata, ilerleme, sapınca yeniden rota (30 sn kuralı), Google/OSM seçimi. */
private class FakeService : RouteService("t", "") {
    var geocodes = 0; var routes = 0; var googleRoutes = 0
    var failRoute: RouteFailure? = null
    var key = false
    override val googleAvailable get() = key
    private val pts = (0..10).map { LatLon(41.0, 29.0 + it * 0.001) }
    private fun route() = Route(pts, 1000.0, 120.0, listOf(RouteStep(Maneuver.DEPART, null, 0.0, 0), RouteStep(Maneuver.TURN_RIGHT, "X Cd.", 500.0, 5), RouteStep(Maneuver.ARRIVE, null, 0.0, 10)))
    override suspend fun geocodeOsm(query: String): RouteResult<Place> { geocodes++; return if (query == "yok") RouteResult.Fail(RouteFailure.NOT_FOUND) else RouteResult.Ok(Place(query, LatLon(41.0, 29.01))) }
    override suspend fun routeOsm(from: LatLon, to: LatLon): RouteResult<Route> { routes++; return failRoute?.let { RouteResult.Fail(it) } ?: RouteResult.Ok(route()) }
    override suspend fun routeGoogle(from: LatLon, destinationAddress: String): RouteResult<Route> { googleRoutes++; return RouteResult.Ok(route()) }
}


class NavSessionTest {
    private fun check(name: String, ok: Boolean) = assertTrue(name, ok)

    @Test
    fun sessionLifecycle() = runBlocking {
    val svc = FakeService()
    var now = 1_000_000L
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val s = NavSession(scope, svc) { now }
    suspend fun settle() { delay(300) }

    check("başlangıç Idle", s.ui.value is NavUi.Idle)
    s.start(LatLon(41.0, 29.0), "   ", MapSource.OSM); settle()
    check("boş hedef yok sayılır", s.ui.value is NavUi.Idle && svc.geocodes == 0)

    s.start(LatLon(41.0, 29.0), "yok", MapSource.OSM); settle()
    check("bulunamayan adres → Failed NOT_FOUND", (s.ui.value as? NavUi.Failed)?.reason == RouteFailure.NOT_FOUND)

    s.start(LatLon(41.0, 29.0), "Ev", MapSource.OSM); settle()
    var a = s.ui.value as? NavUi.Active
    check("OSM rota → Active", a != null && a.source == MapSource.OSM)
    check("başlangıç kalan ≈ 1000 m", a != null && a.progress.remainingM > 700 && a.progress.remainingM < 1100)

    s.onLocation(LatLon(41.0, 29.005)); a = s.ui.value as NavUi.Active
    check("yarıda kalan mesafe azalır", a.progress.remainingM < 600 && !a.progress.offRoute)

    // yeniden hesaplama: rotadan sapma
    val before = svc.routes
    s.onLocation(LatLon(41.01, 29.005)); settle()
    check("sapınca yeniden rota istenir (1 kez)", svc.routes == before + 1)
    check("yeniden hesaplamada geocode tekrarlanmaz", svc.geocodes == 2)
    s.onLocation(LatLon(41.01, 29.005)); settle()
    check("30 sn dolmadan tekrar istenmez", svc.routes == before + 1)
    now += 31_000
    s.onLocation(LatLon(41.01, 29.006)); settle()
    check("30 sn sonra tekrar istenir", svc.routes == before + 2)

    // yeniden hesaplama başarısız → eski rota kalır, takılı kalmaz
    svc.failRoute = RouteFailure.NETWORK
    now += 31_000
    s.onLocation(LatLon(41.02, 29.006)); settle()
    a = s.ui.value as NavUi.Active
    check("yeniden rota başarısız → Active kalır, rerouting söner", !a.rerouting)

    s.stop(); check("stop → Idle", s.ui.value is NavUi.Idle)
    s.onLocation(LatLon(41.0, 29.0)); check("Idle iken konum yok sayılır", s.ui.value is NavUi.Idle)

    // ağ hatası
    svc.failRoute = RouteFailure.NETWORK
    s.start(LatLon(41.0, 29.0), "Ev", MapSource.OSM); settle()
    check("ağ hatası → Failed NETWORK", (s.ui.value as? NavUi.Failed)?.reason == RouteFailure.NETWORK)
    svc.failRoute = null

    // Google anahtarsız → OSM'e düşer
    s.start(LatLon(41.0, 29.0), "Ev", MapSource.GOOGLE); settle()
    a = s.ui.value as NavUi.Active
    check("anahtar yokken Google seçilse de OSM kullanılır", a.source == MapSource.OSM && svc.googleRoutes == 0)
    s.stop()
    svc.key = true
    s.start(LatLon(41.0, 29.0), "Ev", MapSource.GOOGLE); settle()
    a = s.ui.value as NavUi.Active
    check("anahtar varken Google rotası", a.source == MapSource.GOOGLE && svc.googleRoutes == 1)

    scope.cancel()
}
}
