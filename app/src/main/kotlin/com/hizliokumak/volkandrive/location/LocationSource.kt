package com.hizliokumak.volkandrive.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.location.LocationListenerCompat
import com.hizliokumak.volkandrive.core.speed.SpeedSample
import com.hizliokumak.volkandrive.core.trip.GpsPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface GpsEvent {
    data class ProviderState(val enabled: Boolean) : GpsEvent
    data class Fix(val sample: SpeedSample) : GpsEvent
}

/**
 * Yalnızca GPS sağlayıcısından hız okur. Akış toplanırken konum dinlenir, toplama bitince dinleme DURUR:
 * uygulama arka plandayken konum okunmaz. Konum hiçbir yere yazılmaz; yalnızca hız örneği geçer.
 */
class LocationSource(context: Context) {
    private val manager = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** İzin verilmeden ÇAĞIRILMAMALIDIR (arayüz izni kontrol eder). */
    @SuppressLint("MissingPermission")
    fun events(): Flow<GpsEvent> = callbackFlow {
        val listener = object : LocationListenerCompat {
            override fun onLocationChanged(location: Location) {
                trySend(GpsEvent.Fix(location.toSample()))
            }

            override fun onProviderEnabled(provider: String) {
                if (provider == LocationManager.GPS_PROVIDER) trySend(GpsEvent.ProviderState(true))
            }

            override fun onProviderDisabled(provider: String) {
                if (provider == LocationManager.GPS_PROVIDER) trySend(GpsEvent.ProviderState(false))
            }
        }

        val available = runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        trySend(GpsEvent.ProviderState(available))

        try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
        } catch (e: SecurityException) {
            trySend(GpsEvent.ProviderState(false))
        } catch (e: IllegalArgumentException) {
            trySend(GpsEvent.ProviderState(false))
        }

        awaitClose { manager.removeUpdates(listener) }
    }

    /**
     * Yolculuk kaydı için konum noktaları (yalnızca ön plan servisi çalışırken toplanır).
     * Noktalar bellekte mesafeye çevrilir; ham rota diske YAZILMAZ.
     */
    @SuppressLint("MissingPermission")
    fun points(): Flow<GpsPoint> = callbackFlow {
        val listener = object : LocationListenerCompat {
            override fun onLocationChanged(location: Location) {
                trySend(
                    GpsPoint(
                        lat = location.latitude,
                        lon = location.longitude,
                        accuracyM = if (location.hasAccuracy()) location.accuracy else null,
                        speedMps = if (location.hasSpeed()) location.speed else null,
                        timeMs = location.elapsedRealtimeMillis,
                    ),
                )
            }
        }
        try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
        } catch (e: SecurityException) {
            close()
        } catch (e: IllegalArgumentException) {
            close()
        }
        awaitClose { manager.removeUpdates(listener) }
    }

    private fun Location.toSample() = SpeedSample(
        // Cihaz hız vermiyorsa NaN: filtre reddeder; konumdan hız TÜRETİLMEZ.
        speedMps = if (hasSpeed()) speed else Float.NaN,
        speedAccuracyMps = if (hasSpeedAccuracy()) speedAccuracyMetersPerSecond else null,
        timeMs = SystemClock.elapsedRealtime(),
    )
}
