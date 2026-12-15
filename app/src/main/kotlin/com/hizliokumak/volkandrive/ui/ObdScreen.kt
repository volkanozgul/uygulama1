package com.hizliokumak.volkandrive.ui

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.obd.ObdPid
import com.hizliokumak.volkandrive.core.obd.ObdReading
import com.hizliokumak.volkandrive.obd.ObdClient
import com.hizliokumak.volkandrive.obd.ObdUpdate
import kotlinx.coroutines.CancellationException
import java.util.Locale

private fun ObdPid.labelRes(): Int = when (this) {
    ObdPid.ENGINE_LOAD -> R.string.obd_load
    ObdPid.COOLANT_TEMP -> R.string.obd_coolant
    ObdPid.RPM -> R.string.obd_rpm
    ObdPid.SPEED -> R.string.obd_speed
    ObdPid.INTAKE_TEMP -> R.string.obd_intake
    ObdPid.THROTTLE -> R.string.obd_throttle
    ObdPid.FUEL_LEVEL -> R.string.obd_fuel
}

private fun needsBtPermission() = Build.VERSION.SDK_INT >= 31

private fun hasBtPermission(context: android.content.Context): Boolean =
    !needsBtPermission() ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun label(d: BluetoothDevice): String =
    try {
        d.name ?: d.address
    } catch (e: SecurityException) {
        d.address
    }

@Composable
fun ObdScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val client = remember { ObdClient(context) }

    var granted by remember { mutableStateOf(hasBtPermission(context)) }
    var devices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var selected by remember { mutableStateOf<BluetoothDevice?>(null) }
    var supported by remember { mutableStateOf<Set<ObdPid>?>(null) }
    var readings by remember { mutableStateOf<Map<ObdPid, ObdReading>>(emptyMap()) }
    var status by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) devices = client.pairedDevices()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = hasBtPermission(context)
        if (granted) devices = client.pairedDevices()
    }
    // Ekran görünmez olunca bağlantı kapanır (soket akışın iptaliyle kapatılır).
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { selected = null }

    LaunchedEffect(selected) {
        val device = selected ?: return@LaunchedEffect
        supported = null
        readings = emptyMap()
        status = context.getString(R.string.obd_connecting)
        try {
            client.session(device).collect { update ->
                when (update) {
                    is ObdUpdate.Connected -> {
                        supported = update.supported
                        status = null
                    }
                    is ObdUpdate.Values -> readings = update.readings
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            status = context.getString(R.string.obd_failed)
            selected = null
        }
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
            Text(stringResource(R.string.obd_title), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.obd_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!client.hasBluetooth) {
                Text(stringResource(R.string.obd_no_bt), color = MaterialTheme.colorScheme.error)
            } else if (!granted) {
                Text(stringResource(R.string.obd_perm_body), style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = { launcher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.speed_perm_grant)) }
            } else if (!client.isBluetoothOn) {
                Text(stringResource(R.string.obd_bt_off), color = MaterialTheme.colorScheme.error)
            } else if (selected == null) {
                Text(stringResource(R.string.obd_pick), style = MaterialTheme.typography.titleMedium)
                if (devices.isEmpty()) Text(stringResource(R.string.obd_no_paired), style = MaterialTheme.typography.bodyMedium)
                devices.forEach { d ->
                    OutlinedButton(onClick = { selected = d }, modifier = Modifier.fillMaxWidth()) { Text(label(d)) }
                }
            } else {
                OutlinedButton(onClick = { selected = null }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.obd_disconnect))
                }
            }

            status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

            val sup = supported
            if (sup != null) {
                if (sup.isEmpty()) {
                    Text(stringResource(R.string.obd_none_supported), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sup.forEach { pid ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stringResource(pid.labelRes()), style = MaterialTheme.typography.bodyMedium)
                                    Text(format(pid, readings[pid]), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Değer yoksa veya araç vermiyorsa "--": hiçbir değer uydurulmaz. */
private fun format(pid: ObdPid, r: ObdReading?): String = when (r) {
    is ObdReading.Value -> {
        val digits = if (pid == ObdPid.RPM || pid == ObdPid.SPEED) 0 else 1
        String.format(Locale.ROOT, "%.${digits}f %s", r.value, pid.unit).replace('.', ',')
    }
    else -> "--"
}
