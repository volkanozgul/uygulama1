package com.hizliokumak.volkandrive.ui

import android.Manifest
import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.trip.TripFormat
import com.hizliokumak.volkandrive.data.db.TripEntity
import com.hizliokumak.volkandrive.trip.RecordingState
import com.hizliokumak.volkandrive.trip.TripRecordingService
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun TripsScreen(
    trips: List<TripEntity>,
    recording: RecordingState,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    LocationPermissionGate(bodyRes = R.string.trips_perm_body, onBack = onBack) {
        TripsContent(trips, recording, onDelete, onBack)
    }
}

@Composable
private fun TripsContent(
    trips: List<TripEntity>,
    recording: RecordingState,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var deleteId by remember { mutableStateOf<Long?>(null) }
    var starting by remember { mutableStateOf(false) }
    var gpsOff by remember { mutableStateOf(false) }

    // Başlatma bir şekilde sonuçsuz kalırsa düğme sonsuza dek kilitli kalmasın.
    LaunchedEffect(starting) {
        if (starting) {
            delay(5_000L)
            starting = false
        }
    }

    fun startService() {
        ContextCompat.startForegroundService(context, TripRecordingService.startIntent(context))
    }

    // Android 13+: bildirim izni yalnızca bildirimin görünmesi içindir; reddedilse de kayıt başlar.
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        startService()
    }

    fun onStartClicked() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
            gpsOff = true
            return
        }
        gpsOff = false
        starting = true
        val needsAsk = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (needsAsk) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else startService()
    }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.speed_back)) }
            Text(stringResource(R.string.trips_title), style = MaterialTheme.typography.titleLarge)
        }

        RecordingPanel(
            recording = recording,
            startEnabled = !starting,
            onStart = { onStartClicked() },
            onStop = { context.startService(TripRecordingService.stopIntent(context)) },
        )

        if (gpsOff) {
            Text(
                stringResource(R.string.speed_gps_off),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Text(
            stringResource(R.string.trips_accuracy_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (trips.isEmpty()) {
            Text(stringResource(R.string.trips_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(trips, key = { it.id }) { t ->
                    TripCard(t, isActive = (recording as? RecordingState.Active)?.tripId == t.id) { deleteId = t.id }
                }
            }
        }
    }

    deleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text(stringResource(R.string.trips_delete_title)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteId = null
                    onDelete(id)
                }) { Text(stringResource(R.string.trips_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) { Text(stringResource(R.string.erase_cancel)) }
            },
        )
    }
}

@Composable
private fun RecordingPanel(recording: RecordingState, startEnabled: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (recording) {
                RecordingState.Idle -> {
                    // Her açılışta gösterilir: izin başka ekrandan verilmiş olsa bile kullanıcı ne olacağını görür.
                    Text(stringResource(R.string.trips_perm_body), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = onStart, enabled = startEnabled, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.trips_start))
                    }
                }
                is RecordingState.Active -> {
                    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(recording.startedAtMs) {
                        while (true) {
                            nowMs = System.currentTimeMillis()
                            delay(1_000L)
                        }
                    }
                    Text(stringResource(R.string.trips_recording), style = MaterialTheme.typography.labelLarge)
                    Text(
                        stringResource(R.string.trips_distance_value, TripFormat.distanceKm(recording.distanceM)),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(TripFormat.duration(nowMs - recording.startedAtMs), style = MaterialTheme.typography.titleMedium)
                    if (nowMs - recording.lastPointAtMs > 10_000L) {
                        Text(
                            stringResource(R.string.speed_searching),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(onClick = onStop, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.trips_stop))
                    }
                }
            }
        }
    }
}

@Composable
private fun TripCard(trip: TripEntity, isActive: Boolean, onDelete: () -> Unit) {
    val dateText = remember(trip.startedAtMs) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(trip.startedAtMs))
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(dateText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(R.string.trips_distance_value, TripFormat.distanceKm(trip.distanceMeters)),
                    style = MaterialTheme.typography.titleMedium,
                )
                val end = trip.endedAtMs
                val durationText = if (end != null) TripFormat.duration(end - trip.startedAtMs) else stringResource(R.string.trips_in_progress)
                Text(durationText, style = MaterialTheme.typography.bodyMedium)
                if (trip.maxSpeedMps > 0f) {
                    Text(
                        stringResource(R.string.trips_speed_value, (trip.maxSpeedMps * 3.6f).roundToInt().toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!isActive) TextButton(onClick = onDelete) { Text(stringResource(R.string.trips_delete)) }
        }
    }
}
