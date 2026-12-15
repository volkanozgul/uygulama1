package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.vehicle.DueState
import com.hizliokumak.volkandrive.core.vehicle.MaintenanceCalc
import com.hizliokumak.volkandrive.core.vehicle.MaintenanceItem
import com.hizliokumak.volkandrive.data.db.MaintenanceEntity
import kotlinx.coroutines.launch

@Composable
fun MaintenanceScreen(container: AppContainer, onBack: () -> Unit) {
    val dao = container.database.vehicleDao()
    val scope = rememberCoroutineScope()
    val items by dao.observeMaintenance().collectAsState(initial = emptyList())
    val odo by container.odometerEstimate.collectAsState(initial = null)

    var title by remember { mutableStateOf("") }
    var kmText by remember { mutableStateOf("") }
    var daysText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val invalid = stringResource(R.string.maint_invalid)
    val now = System.currentTimeMillis()

    LazyColumn(
        Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(R.string.maint_title, onBack) }
        item {
            Text(
                if (odo == null) stringResource(R.string.maint_no_odo) else stringResource(R.string.maint_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(items, key = { it.id }) { m ->
            val st = MaintenanceCalc.status(MaintenanceItem(m.title, m.intervalKm, m.intervalDays, m.lastDoneKm, m.lastDoneMs), odo, now)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(m.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            when (st.state) {
                                DueState.DUE -> R.string.maint_state_due
                                DueState.SOON -> R.string.maint_state_soon
                                DueState.OK -> R.string.maint_state_ok
                                DueState.NO_RULE -> R.string.maint_state_unknown
                            },
                        ),
                        color = if (st.state == DueState.DUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    st.kmLeft?.let {
                        Text(
                            if (it >= 0) stringResource(R.string.maint_km_left, fmt0(it)) else stringResource(R.string.maint_km_over, fmt0(-it)),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    st.daysLeft?.let {
                        Text(
                            if (it >= 0) stringResource(R.string.maint_days_left, it.toString()) else stringResource(R.string.maint_days_over, (-it).toString()),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            scope.launch { dao.updateMaintenance(m.copy(lastDoneKm = odo ?: m.lastDoneKm, lastDoneMs = System.currentTimeMillis())) }
                        }) { Text(stringResource(R.string.maint_done_now)) }
                        TextButton(onClick = { scope.launch { dao.deleteMaintenance(m.id) } }) { Text(stringResource(R.string.trips_delete)) }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.maint_add), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = title, onValueChange = { title = it }, singleLine = true,
                        label = { Text(stringResource(R.string.maint_f_title)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = kmText, onValueChange = { kmText = it }, singleLine = true,
                        label = { Text(stringResource(R.string.maint_f_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = daysText, onValueChange = { daysText = it }, singleLine = true,
                        label = { Text(stringResource(R.string.maint_f_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = {
                        val km = if (kmText.isBlank()) 0 else kmText.trim().toIntOrNull()
                        val days = if (daysText.isBlank()) 0 else daysText.trim().toIntOrNull()
                        if (title.isBlank() || km == null || days == null || km < 0 || days < 0 || (km == 0 && days == 0)) {
                            error = invalid
                        } else {
                            error = null
                            scope.launch {
                                dao.insertMaintenance(
                                    MaintenanceEntity(
                                        title = title.trim(), intervalKm = km, intervalDays = days,
                                        lastDoneKm = odo ?: 0.0, lastDoneMs = System.currentTimeMillis(),
                                    ),
                                )
                            }
                            title = ""; kmText = ""; daysText = ""
                        }
                    }) { Text(stringResource(R.string.fuel_save)) }
                }
            }
        }
    }
}
