package com.hizliokumak.volkandrive.auto

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.lifecycleScope
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.VolkanApplication
import com.hizliokumak.volkandrive.core.stats.PeriodTotals
import com.hizliokumak.volkandrive.core.stats.StatsCalc
import com.hizliokumak.volkandrive.core.stats.TripRecord
import com.hizliokumak.volkandrive.core.trip.TripFormat
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Android Auto'da yalnızca SABİT bir özet gösterir: bugün/hafta/ay km. Video, oyun, canlı hız yok.
 * Ekran kendiliğinden yenilenmez (sürücüyü oyalamamak için); "Yenile" düğmesi ile yenilenir.
 * DİKKAT: Android Auto'da "sürüş istatistiği" kategorisi yoktur; bu uygulama POI kategorisini yalnızca
 * geliştirici/test amacıyla kullanır. Gerçek araçta ve Desktop Head Unit'te denenmemiştir.
 */
class VolkanCarAppService : CarAppService() {
    // Yalnızca test: üretimde Google'ın imza listesiyle doğrulama gerekir (bkz. docs/ANDROID_AUTO.md).
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = SummaryScreen(carContext)
    }
}

private class SummaryScreen(carContext: CarContext) : Screen(carContext) {
    private var totals: PeriodTotals? = null
    private var failed = false

    init {
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                val container = (carContext.applicationContext as VolkanApplication).container
                val trips = container.database.tripDao().getAll().map {
                    TripRecord(it.startedAtMs, it.endedAtMs, it.distanceMeters, it.maxSpeedMps)
                }
                totals = StatsCalc.periodTotals(trips, ZoneId.systemDefault(), LocalDate.now())
                failed = false
            } catch (e: Exception) {
                failed = true
            }
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        val pane = Pane.Builder()
        val t = totals
        if (t == null && !failed) {
            pane.setLoading(true)
        } else if (t == null) {
            pane.addRow(Row.Builder().setTitle(carContext.getString(R.string.auto_error)).build())
        } else {
            pane.addRow(Row.Builder().setTitle(carContext.getString(R.string.auto_today)).addText(km(t.today)).build())
            pane.addRow(Row.Builder().setTitle(carContext.getString(R.string.auto_week)).addText(km(t.week)).build())
            pane.addRow(Row.Builder().setTitle(carContext.getString(R.string.auto_month)).addText(km(t.month)).build())
            pane.addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.auto_refresh))
                    .setOnClickListener { load() }
                    .build(),
            )
        }
        return PaneTemplate.Builder(pane.build())
            .setHeader(
                Header.Builder()
                    .setTitle(carContext.getString(R.string.auto_title))
                    .setStartHeaderAction(Action.APP_ICON)
                    .build(),
            )
            .build()
    }

    private fun km(meters: Double) = TripFormat.distanceKm(meters) + " km"
}
