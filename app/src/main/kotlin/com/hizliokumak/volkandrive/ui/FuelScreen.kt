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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import com.hizliokumak.volkandrive.core.vehicle.FuelCalc
import com.hizliokumak.volkandrive.core.vehicle.FuelEntry
import com.hizliokumak.volkandrive.data.db.FuelEntity
import kotlinx.coroutines.launch

@Composable
fun FuelScreen(container: AppContainer, onBack: () -> Unit) {
    val dao = container.database.vehicleDao()
    val scope = rememberCoroutineScope()
    val entries by dao.observeFuel().collectAsState(initial = emptyList())
    val odo by container.odometerEstimate.collectAsState(initial = null)

    var baseText by remember { mutableStateOf("") }
    var odoText by remember { mutableStateOf("") }
    var litersText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var full by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val invalid = stringResource(R.string.fuel_invalid)

    val segments = FuelCalc.segments(entries.map { FuelEntry(it.dateMs, it.odometerKm, it.liters, it.totalCost, it.fullTank) })
    val avg = FuelCalc.averageLPer100(segments)

    LazyColumn(
        Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(R.string.fuel_title, onBack) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.fuel_odo_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        odo?.let { stringResource(R.string.fuel_odo_estimate, fmt0(it)) } ?: stringResource(R.string.fuel_odo_none),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(stringResource(R.string.fuel_odo_note), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = baseText, onValueChange = { baseText = it }, singleLine = true,
                        label = { Text(stringResource(R.string.fuel_odo_set_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = {
                        val v = parseNumber(baseText)
                        if (v == null || v < 0) error = invalid else {
                            error = null
                            scope.launch { container.settings.setOdometerBase(v, System.currentTimeMillis()) }
                            baseText = ""
                        }
                    }) { Text(stringResource(R.string.fuel_odo_set)) }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.fuel_add), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = odoText, onValueChange = { odoText = it }, singleLine = true,
                        label = { Text(stringResource(R.string.fuel_f_odo)) },
                        placeholder = { odo?.let { Text(fmt0(it)) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = litersText, onValueChange = { litersText = it }, singleLine = true,
                        label = { Text(stringResource(R.string.fuel_f_liters)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = costText, onValueChange = { costText = it }, singleLine = true,
                        label = { Text(stringResource(R.string.fuel_f_cost)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = full, onCheckedChange = { full = it })
                        Text(stringResource(R.string.fuel_f_full))
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = {
                        val km = parseNumber(odoText) ?: odo
                        val l = parseNumber(litersText)
                        val c = parseNumber(costText) ?: 0.0
                        if (km == null || km < 0 || l == null || l <= 0 || c < 0) {
                            error = invalid
                        } else {
                            error = null
                            scope.launch { dao.insertFuel(FuelEntity(dateMs = System.currentTimeMillis(), odometerKm = km, liters = l, totalCost = c, fullTank = full)) }
                            odoText = ""; litersText = ""; costText = ""; full = true
                        }
                    }) { Text(stringResource(R.string.fuel_save)) }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.fuel_avg_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        avg?.let { stringResource(R.string.fuel_avg_value, fmt1(it)) } ?: stringResource(R.string.fuel_avg_none),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    segments.lastOrNull()?.let {
                        Text(stringResource(R.string.fuel_last_segment, fmt1(it.lPer100Km), fmt0(it.km), fmt2(it.costPerKm)), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        items(entries, key = { it.id }) { e ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.fuel_row_main, dateText(e.dateMs), fmt0(e.odometerKm)), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(
                                if (e.fullTank) R.string.fuel_row_full else R.string.fuel_row_partial,
                                fmt2(e.liters), fmt2(e.totalCost),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = { scope.launch { dao.deleteFuel(e.id) } }) { Text(stringResource(R.string.trips_delete)) }
                }
            }
        }
    }
}
