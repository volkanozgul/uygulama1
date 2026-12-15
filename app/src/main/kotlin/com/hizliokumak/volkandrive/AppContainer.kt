package com.hizliokumak.volkandrive

import android.content.Context
import com.hizliokumak.volkandrive.billing.EntitlementRepository
import com.hizliokumak.volkandrive.core.entitlement.FeatureGate
import com.hizliokumak.volkandrive.core.entitlement.FounderRule
import com.hizliokumak.volkandrive.core.entitlement.PlanPolicy
import com.hizliokumak.volkandrive.data.db.AppDatabase
import com.hizliokumak.volkandrive.data.settings.SettingsRepository
import com.hizliokumak.volkandrive.location.LocationSource
import com.hizliokumak.volkandrive.nav.NavSession
import com.hizliokumak.volkandrive.nav.RouteService
import com.hizliokumak.volkandrive.media.MusicController
import com.hizliokumak.volkandrive.location.SpeedTracker
import com.hizliokumak.volkandrive.trip.RecordingState
import com.hizliokumak.volkandrive.trip.TripRecordingService
import com.hizliokumak.volkandrive.core.vehicle.OdometerCalc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Elle kurulan bağımlılık kabı (Hilt yok: proje küçükken derleme süresi ve karmaşıklık düşük kalır). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.create(appContext)
    val settings = SettingsRepository(appContext)
    val locationSource = LocationSource(appContext)
    val speedTracker = SpeedTracker(locationSource)
    val music = MusicController(appContext)

    /** Uygulama içi harita/rota. User-Agent, OSM sunucularının (Nominatim/OSRM) kimlik şartı içindir. */
    val routeService = RouteService(
        userAgent = "volkanhocam-hizliokumak/0.13 (kisisel kullanim; hizliokumak.com)",
        googleKey = BuildConfig.MAPS_API_KEY,
    )
    val navSession = NavSession(CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), routeService)
    val entitlements = EntitlementRepository(appContext, FounderRule(PlanConfig.FOUNDER_CUTOFF_EPOCH_MS))

    /** Tahmini gösterge km'si: kullanıcının girdiği taban + o andan sonra GPS ile kaydedilen km. Taban yoksa null. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val odometerEstimate: Flow<Double?> = settings.odometerBase.flatMapLatest { base ->
        if (base == null) flowOf(null)
        else database.tripDao().observeDistanceBetween(base.atMs, Long.MAX_VALUE).map { OdometerCalc.estimate(base.km, it) }
    }

    /** Yolculuk kaydının anlık durumu; servis yazar, arayüz okur. */
    val recording = MutableStateFlow<RecordingState>(RecordingState.Idle)

    val planPolicy = PlanPolicy(
        requiredPlan = PlanPolicy.DEFAULT_REQUIRED,
        proEnforcedFromEpochMs = PlanConfig.PRO_ENFORCED_FROM_EPOCH_MS,
        founderBenefit = PlanConfig.FOUNDER_BENEFIT,
    )
    val featureGate = FeatureGate(planPolicy)

    init {
        // Çökme/zorla kapanma yüzünden açık kalan yolculukları kapat (sürmekte olan kayıt hariç).
        val bootMs = System.currentTimeMillis()
        appScope.launch { database.tripDao().closeOrphans(bootMs) }
    }

    /** KVKK: kullanıcı istediğinde cihazdaki tüm kişisel veriyi siler. Sürmekte olan kayıt önce durdurulur. */
    suspend fun eraseAllUserData() {
        navSession.stop()
        // Kayıt "başlıyor" aşamasında olabilir; bu yüzden durdurma isteği koşulsuz gönderilir.
        appContext.startService(TripRecordingService.stopIntent(appContext))
        withTimeoutOrNull(3_000L) { recording.first { it is RecordingState.Idle } }
        withContext(Dispatchers.IO) { database.clearAllTables() }
        settings.clearAll()
    }
}
