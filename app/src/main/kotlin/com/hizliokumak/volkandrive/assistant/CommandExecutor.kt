package com.hizliokumak.volkandrive.assistant

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.core.stats.StatsCalc
import com.hizliokumak.volkandrive.core.stats.TripRecord
import com.hizliokumak.volkandrive.core.trip.TripFormat
import com.hizliokumak.volkandrive.core.voice.Command
import com.hizliokumak.volkandrive.core.voice.MusicApp
import com.hizliokumak.volkandrive.core.voice.Period
import com.hizliokumak.volkandrive.nav.NavLauncher
import com.hizliokumak.volkandrive.trip.RecordingState
import com.hizliokumak.volkandrive.trip.TripRecordingService
import com.hizliokumak.volkandrive.ui.Screen
import com.hizliokumak.volkandrive.ui.hasFineLocation
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId

/**
 * Komutu çalıştırır ve kullanıcıya söylenecek/yazılacak yanıtı döndürür.
 * Yapamadığını yapmış gibi söylemez: sonucu doğrulayamadığı işlerde ("müzik çal") bunu açıkça belirtir.
 */
class CommandExecutor(context: Context, private val container: AppContainer) {
    private val appContext = context.applicationContext

    suspend fun execute(command: Command, go: (Screen) -> Unit): String = when (command) {
        Command.StartTrip -> startTrip(go)
        Command.StopTrip -> stopTrip()
        is Command.AskDistance -> distance(command.period)

        Command.OpenSpeedometer -> open(Screen.SPEEDOMETER, go, "Hız göstergesi açılıyor.")
        Command.OpenTrips -> open(Screen.TRIPS, go, "Yolculuklar açılıyor.")
        Command.OpenStats -> open(Screen.STATS, go, "İstatistikler açılıyor.")
        Command.OpenFuel -> open(Screen.FUEL, go, "Yakıt kayıtları açılıyor.")
        Command.OpenMaintenance -> open(Screen.MAINTENANCE, go, "Bakım ekranı açılıyor.")
        Command.OpenReports -> open(Screen.REPORTS, go, "Raporlar açılıyor.")
        Command.OpenObd -> open(Screen.OBD, go, "OBD ekranı açılıyor.")
        Command.OpenMusic -> open(Screen.MUSIC, go, "Müzik ekranı açılıyor.")
        Command.OpenNavigation -> open(Screen.NAVIGATION, go, "Navigasyon ekranı açılıyor.")

        Command.MusicPlay -> { container.music.play(); "Oynat komutu gönderildi. Çalan bir müzik uygulaması yoksa tepki vermeyebilir." }
        Command.MusicPause -> { container.music.pause(); "Duraklat komutu gönderildi." }
        Command.MusicNext -> { container.music.next(); "Sonraki parça komutu gönderildi." }
        Command.MusicPrevious -> { container.music.previous(); "Önceki parça komutu gönderildi." }
        is Command.OpenMusicApp -> {
            val name = appName(command.app)
            if (container.music.launch(command.app)) "$name açılıyor." else "$name bu telefonda yüklü görünmüyor."
        }
        is Command.PlayQuery -> {
            if (container.music.playFromSearch(command.query, command.app)) {
                "${command.query} için müzik uygulamasına istek gönderdim. Çalıp çalmayacağına uygulama karar verir."
            } else {
                "Bu isteği alabilecek bir müzik uygulaması bulamadım."
            }
        }

        is Command.Navigate -> navigate(command.destination)
        Command.NavigateHome -> savedPlace(home = true, go = go)
        Command.NavigateWork -> savedPlace(home = false, go = go)

        Command.Help -> HELP
        is Command.Unknown -> if (command.heard.isBlank()) "Bir şey duymadım." else "Anlayamadım: ${command.heard}. \"Ne yapabilirsin\" diyebilirsiniz."
    }

    private fun open(screen: Screen, go: (Screen) -> Unit, reply: String): String {
        go(screen)
        return reply
    }

    private fun appName(app: MusicApp) = if (app == MusicApp.SPOTIFY) "Spotify" else "YouTube Music"

    private fun startTrip(go: (Screen) -> Unit): String {
        if (container.recording.value is RecordingState.Active) return "Yolculuk zaten kaydediliyor."
        if (!hasFineLocation(appContext)) {
            go(Screen.TRIPS)
            return "Önce konum izni vermeniz gerekiyor. Yolculuklar ekranını açıyorum."
        }
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val gpsOn = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        if (!gpsOn) return "Konum (GPS) kapalı. Telefon ayarlarından açın."
        ContextCompat.startForegroundService(appContext, TripRecordingService.startIntent(appContext))
        return "Yolculuk kaydı başlıyor."
    }

    private fun stopTrip(): String {
        if (container.recording.value !is RecordingState.Active) return "Şu anda kayıtlı bir yolculuk yok."
        appContext.startService(TripRecordingService.stopIntent(appContext))
        return "Yolculuk kaydı bitiriliyor."
    }

    private suspend fun distance(period: Period): String {
        val trips = container.database.tripDao().getAll()
        if (trips.isEmpty()) return "Henüz kayıtlı yolculuk yok."
        val zone = ZoneId.systemDefault()
        val records = trips.map { TripRecord(it.startedAtMs, it.endedAtMs, it.distanceMeters, it.maxSpeedMps) }
        val totals = StatsCalc.periodTotals(records, zone, LocalDate.now(zone))
        val (label, meters) = when (period) {
            Period.TODAY -> "Bugün" to totals.today
            Period.WEEK -> "Bu hafta" to totals.week
            Period.MONTH -> "Bu ay" to totals.month
            Period.YEAR -> "Bu yıl" to totals.year
            Period.ALL -> "Toplam" to totals.all
        }
        return "$label ${TripFormat.distanceKm(meters)} kilometre."
    }

    private fun navigate(destination: String): String =
        if (NavLauncher.navigate(appContext, destination)) {
            "$destination için navigasyon açılıyor."
        } else {
            "Navigasyon açabilecek bir uygulama bulamadım."
        }

    private suspend fun savedPlace(home: Boolean, go: (Screen) -> Unit): String {
        val places = container.settings.savedPlaces.first()
        val address = if (home) places.home else places.work
        val name = if (home) "Ev" else "İş"
        if (address.isBlank()) {
            go(Screen.NAVIGATION)
            return "$name adresi kayıtlı değil. Navigasyon ekranından ekleyebilirsiniz."
        }
        return navigate(address)
    }

    private companion object {
        const val HELP = "Şunları söyleyebilirsiniz: yolculuğu başlat, yolculuğu bitir, bugün kaç kilometre yaptım, " +
            "müziği çal, sonraki şarkı, Spotify aç, Tarkan çal, Kadıköy'e git, eve git, istatistikleri aç."
    }
}
