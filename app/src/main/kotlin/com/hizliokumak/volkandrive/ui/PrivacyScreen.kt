package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hizliokumak.volkandrive.R

/**
 * Aydınlatma metni: bilgilendirme amaçlıdır, onay kutusu/imza istemez (KVKK Kurul kararı 2026/347 yaklaşımı).
 * Bu sürüm veri toplamadığı için açık rıza da istenmez; rıza gerektiren özellikler eklendikçe ayrı ekranla sorulur.
 */
@Composable
fun PrivacyScreen(onAcknowledge: () -> Unit) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.headlineSmall)
                Section(R.string.privacy_sec1_title, R.string.privacy_sec1_body)
                Section(R.string.privacy_sec2_title, R.string.privacy_sec2_body)
                Section(R.string.privacy_sec3_title, R.string.privacy_sec3_body)
                Section(R.string.privacy_sec4_title, R.string.privacy_sec4_body)
            }
            Button(onClick = onAcknowledge, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.privacy_ack))
            }
        }
    }
}

@Composable
private fun Section(titleRes: Int, bodyRes: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(bodyRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
