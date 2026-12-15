package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.stats.StatsCalc
import com.hizliokumak.volkandrive.core.stats.TripRecord
import com.hizliokumak.volkandrive.core.trip.TripFormat
import com.hizliokumak.volkandrive.data.db.TripEntity
import com.hizliokumak.volkandrive.ui.gauge.BarChart
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsScreen(trips: List<TripEntity>, onBack: () -> Unit) {
    // Ekran gece yarısını aşarak açık kalırsa veya saat dilimi değişirse "bugün" kendiliğinden yenilenir.
    var zone by remember { mutableStateOf(ZoneId.systemDefault()) }
    var today by remember { mutableStateOf(LocalDate.now(zone)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val z = ZoneId.systemDefault()
            val d = LocalDate.now(z)
            if (z != zone) zone = z
            if (d != today) today = d
        }
    }
    val records = remember(trips) {
        trips.map { TripRecord(it.startedAtMs, it.endedAtMs, it.distanceMeters, it.maxSpeedMps) }
    }
    val totals = remember(records, zone, today) { StatsCalc.periodTotals(records, zone, today) }
    val summary = remember(records) { StatsCalc.summary(records) }
    val daily = remember(records, zone, today) { StatsCalc.dailyKm(records, zone, today, 30) }
    val firstYear = remember(records, zone, today) { StatsCalc.yearsWithData(records, zone).firstOrNull() ?: today.year }
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    val monthly = remember(records, zone, year) { StatsCalc.monthlyKm(records, zone, year) }
    // Bu yıl devam ediyorsa karşılaştırma adil olsun: geçen yılın TAMAMI değil, aynı güne kadarki hali.
    val isCurrentYear = year == today.year
    val prevYearTotal = remember(records, zone, year, today) {
        if (isCurrentYear) {
            StatsCalc.yearTotalUntil(records, zone, year - 1, today.minusYears(1))
        } else {
            StatsCalc.yearTotal(records, zone, year - 1)
        }
    }
    val thisYearTotal = monthly.sum()

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.speed_back)) }
            Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.titleLarge)
        }

        if (records.isEmpty()) {
            Text(stringResource(R.string.stats_empty), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
            return@Column
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KmRow(R.string.stats_today, totals.today)
                        KmRow(R.string.stats_week, totals.week)
                        KmRow(R.string.stats_month, totals.month)
                        KmRow(R.string.stats_year, totals.year)
                        KmRow(R.string.stats_all, totals.all)
                    }
                }
            }
            item {
                Text(stringResource(R.string.stats_last30), style = MaterialTheme.typography.titleMedium)
            }
            item {
                val labels = daily.mapIndexed { i, d ->
                    if (i % 5 == 0 || i == daily.lastIndex) d.date.dayOfMonth.toString() else ""
                }
                BarChart(daily.map { it.meters }, labels, highlight = daily.lastIndex)
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { year -= 1 }, enabled = year > firstYear) { Text(stringResource(R.string.stats_prev_year_btn)) }
                    Text(
                        stringResource(R.string.stats_monthly_title, year),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { year += 1 }, enabled = year < today.year) { Text(stringResource(R.string.stats_next_year_btn)) }
                }
            }
            item {
                val names = stringArrayResource(R.array.month_short)
                BarChart(monthly, names.toList(), highlight = if (year == today.year) today.monthValue - 1 else null)
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.stats_year_total, year, TripFormat.distanceKm(thisYearTotal)),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        if (prevYearTotal > 0.0) {
                            val pct = ((thisYearTotal - prevYearTotal) / prevYearTotal * 100.0).roundToInt()
                            Text(
                                stringResource(
                                    if (isCurrentYear) R.string.stats_prev_year_same else R.string.stats_prev_year,
                                    year - 1,
                                    TripFormat.distanceKm(prevYearTotal),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                stringResource(R.string.stats_diff, String.format(Locale.ROOT, "%+d", pct)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                stringResource(R.string.stats_no_prev, year - 1),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextRow(R.string.stats_trip_count, summary.tripCount.toString())
                        TextRow(R.string.stats_total_time, TripFormat.duration(summary.durationMs))
                        TextRow(R.string.stats_avg_trip, stringResource(R.string.trips_distance_value, TripFormat.distanceKm(summary.avgTripM)))
                        TextRow(R.string.stats_longest, stringResource(R.string.trips_distance_value, TripFormat.distanceKm(summary.longestM)))
                        TextRow(R.string.stats_top_speed, stringResource(R.string.stats_speed_kmh, (summary.topSpeedMps * 3.6f).roundToInt()))
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.stats_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun KmRow(labelRes: Int, meters: Double) {
    TextRow(labelRes, stringResource(R.string.trips_distance_value, TripFormat.distanceKm(meters)))
}

@Composable
private fun TextRow(labelRes: Int, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
