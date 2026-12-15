package com.hizliokumak.volkandrive.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.data.settings.SavedPlaces
import com.hizliokumak.volkandrive.nav.NavLauncher
import kotlinx.coroutines.launch

@Composable
fun NavigationScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by container.settings.savedPlaces.collectAsStateWithLifecycle(initialValue = SavedPlaces())

    var destination by remember { mutableStateOf("") }
    var home by remember(saved.home) { mutableStateOf(saved.home) }
    var work by remember(saved.work) { mutableStateOf(saved.work) }
    var error by remember { mutableStateOf<String?>(null) }

    fun go(address: String) {
        error = if (NavLauncher.navigate(context, address)) null else context.getString(R.string.nav_no_app)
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
            Text(stringResource(R.string.nav_title), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.nav_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                label = { Text(stringResource(R.string.nav_destination)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { go(destination.trim()) }, enabled = destination.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nav_go))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

            Text(stringResource(R.string.nav_saved_title), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = home,
                onValueChange = { home = it },
                label = { Text(stringResource(R.string.nav_home)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { scope.launch { container.settings.setHome(home) } }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nav_save))
                }
                Button(onClick = { go(saved.home) }, enabled = saved.home.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nav_go_home))
                }
            }
            OutlinedTextField(
                value = work,
                onValueChange = { work = it },
                label = { Text(stringResource(R.string.nav_work)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { scope.launch { container.settings.setWork(work) } }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nav_save))
                }
                Button(onClick = { go(saved.work) }, enabled = saved.work.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nav_go_work))
                }
            }
        }
    }
}
