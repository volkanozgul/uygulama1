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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.entitlement.Feature
import com.hizliokumak.volkandrive.core.speed.SpeedUnit
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.core.style.MapSource
import com.hizliokumak.volkandrive.core.style.SpeedometerDesign
import com.hizliokumak.volkandrive.core.style.UserPrefs

@Composable
fun StyleScreen(
    prefs: UserPrefs,
    allowed: Set<Feature>,
    googleAvailable: Boolean,
    onDesign: (SpeedometerDesign) -> Unit,
    onTheme: (AppThemeId) -> Unit,
    onMapSource: (MapSource) -> Unit,
    onUnit: (SpeedUnit) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.speed_back)) }
            Text(stringResource(R.string.style_title), style = MaterialTheme.typography.titleLarge)
        }
        Text(
            stringResource(R.string.style_safety),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            AppearanceContent(prefs, allowed, googleAvailable, onDesign, onTheme, onMapSource, onUnit)
        }
    }
}
