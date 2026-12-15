package com.hizliokumak.volkandrive.trip

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.MainActivity
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.VolkanApplication
import com.hizliokumak.volkandrive.core.trip.TripAccumulator
import com.hizliokumak.volkandrive.core.trip.TripFormat
import com.hizliokumak.volkandrive.data.db.TripEntity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Yolculuk kaydı. YALNIZCA kullanıcı "Başlat" dokununca (uygulama görünürken) başlatılır ve bildirimle görünür.
 * START_NOT_STICKY: sistem öldürürse kendiliğinden yeniden başlamaz; açık kalan kayıt bir sonraki açılışta
 * son bilinen anda kapatılır. Ham rota saklanmaz; yalnızca toplam mesafe, süre, en yüksek hız.
 */
class TripRecordingService : Service() {

    // Beklenmeyen hata (disk dolu vb.) uygulamayı çökertmesin: kayıt düzgünce bitirilir.
    private val errorHandler = CoroutineExceptionHandler { _, _ -> finishTrip() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + errorHandler)
    private lateinit var container: AppContainer
    private var job: Job? = null
    private var stopping = false
    private var trip: TripEntity? = null
    private var acc: TripAccumulator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        container = (application as VolkanApplication).container
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            finishTrip()
        } else if (job == null && !stopping) {
            begin()
        }
        return START_NOT_STICKY
    }

    private fun begin() {
        createChannel()
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(0.0),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } catch (e: Exception) {
            // İzin yok / sistem ön plan servisine izin vermedi: kayıt başlamaz, sahte kayıt oluşturulmaz.
            stopSelf()
            return
        }

        job = scope.launch {
            val dao = container.database.tripDao()
            val startedAt = System.currentTimeMillis()
            // Ekleme iptal edilemez: hemen "Durdur" gelse bile satır sonradan düzgün kapatılabilsin.
            val inserted = withContext(NonCancellable) {
                dao.insert(TripEntity(startedAtMs = startedAt, lastUpdateMs = startedAt))
            }
            val current = TripEntity(id = inserted, startedAtMs = startedAt, lastUpdateMs = startedAt)
            val accumulator = TripAccumulator()
            trip = current
            acc = accumulator
            container.recording.value = RecordingState.Active(inserted, startedAt, 0.0, null, startedAt)

            var lastSaveAt = SystemClock.elapsedRealtime()
            container.locationSource.points().collect { point ->
                val moved = accumulator.add(point)
                container.recording.value =
                    RecordingState.Active(inserted, startedAt, accumulator.distanceM, point.speedMps, System.currentTimeMillis())
                val now = SystemClock.elapsedRealtime()
                if (moved && now - lastSaveAt >= SAVE_EVERY_MS) {
                    lastSaveAt = now
                    val saved = (trip ?: current).copy(
                        distanceMeters = accumulator.distanceM,
                        maxSpeedMps = accumulator.maxSpeedMps,
                        lastUpdateMs = System.currentTimeMillis(),
                    )
                    trip = saved
                    runCatching { dao.update(saved) } // geçici bir yazma hatası kaydı bitirmesin
                    notify(buildNotification(accumulator.distanceM))
                }
            }
            // Akış kendiliğinden bittiyse (izin geri alındı, GPS sağlayıcısı yok) kayıt da düzgünce bitsin.
            finishTrip()
        }
    }

    private fun finishTrip() {
        if (stopping) return
        stopping = true
        scope.launch {
            job?.cancelAndJoin()
            job = null
            val t = trip
            val a = acc
            if (t != null && a != null) {
                val end = System.currentTimeMillis()
                withContext(NonCancellable) {
                    container.database.tripDao().update(
                        t.copy(
                            distanceMeters = a.distanceM,
                            maxSpeedMps = a.maxSpeedMps,
                            endedAtMs = end,
                            lastUpdateMs = end,
                        ),
                    )
                }
            }
            container.recording.value = RecordingState.Idle
            ServiceCompat.stopForeground(this@TripRecordingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (container.recording.value is RecordingState.Active) container.recording.value = RecordingState.Idle
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = getString(R.string.notif_channel_desc) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun notify(n: Notification) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, n)
    }

    private fun buildNotification(distanceM: Double): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(this, 1, stopIntent(this), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_trip)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text, TripFormat.distanceKm(distanceM)))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .addAction(0, getString(R.string.notif_stop), stop)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "trip_recording"
        private const val NOTIFICATION_ID = 41
        private const val SAVE_EVERY_MS = 10_000L
        private const val ACTION_STOP = "com.hizliokumak.volkandrive.action.STOP_TRIP"

        fun startIntent(context: Context): Intent = Intent(context, TripRecordingService::class.java)

        fun stopIntent(context: Context): Intent =
            Intent(context, TripRecordingService::class.java).setAction(ACTION_STOP)
    }
}
