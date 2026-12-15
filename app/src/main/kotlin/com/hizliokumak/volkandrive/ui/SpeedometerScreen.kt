package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.style.UserPrefs
import com.hizliokumak.volkandrive.location.SpeedTracker
import com.hizliokumak.volkandrive.location.SpeedUiState
import com.hizliokumak.volkandrive.ui.gauge.SpeedGauge

@Composable
fun SpeedometerScreen(tracker: SpeedTracker, prefs: UserPrefs, onBack: () -> Unit, onOpenStyle: () -> Unit) {
    LocationPermissionGate(bodyRes = R.string.speed_perm_body, onBack = onBack) {
        LiveSpeedometer(tracker, prefs, onBack, onOpenStyle)
    }
}

@Composable
private fun LiveSpeedometer(tracker: SpeedTracker, prefs: UserPrefs, onBack: () -> Unit, onOpenStyle: () -> Unit) {
    // Akış yalnızca ekran görünürken toplanır; uygulama arka plana geçince GPS dinlemesi durur.
    val flow = remember(tracker) { tracker.states() }
    val state by flow.collectAsStateWithLifecycle(initialValue = SpeedUiState.Searching)

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.speed_back)) }
            TextButton(onClick = onOpenStyle) { Text(stringResource(R.string.speed_style)) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            SpeedGauge(prefs.design, prefs.unit, state, Modifier.align(Alignment.Center))
        }
        val message = when (state) {
            SpeedUiState.Searching -> R.string.speed_searching
            SpeedUiState.GpsOff -> R.string.speed_gps_off
            SpeedUiState.Weak -> R.string.speed_weak
            is SpeedUiState.Speed -> null
        }
        Text(
            text = if (message != null) stringResource(message) else "",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
