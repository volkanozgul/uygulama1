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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.voice.MusicApp
import com.hizliokumak.volkandrive.media.NowPlaying

@Composable
fun MusicScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val music = container.music
    var hasAccess by remember { mutableStateOf(music.hasNotificationAccess()) }
    var note by remember { mutableStateOf<String?>(null) }

    // Bildirim erişimi ayarlardan verilip dönüldüğünde yeniden kontrol et.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasAccess = music.hasNotificationAccess() }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.speed_back)) }
            Text(stringResource(R.string.music_title), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasAccess) {
                val flow = remember(music) { music.nowPlaying() }
                val now by flow.collectAsStateWithLifecycle(initialValue = null)
                NowPlayingCard(now)
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.music_access_body), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(
                            onClick = { context.startActivity(music.notificationAccessSettingsIntent()) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.music_access_button)) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { music.previous() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.music_prev)) }
                Button(onClick = { music.playPause() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.music_play_pause)) }
                OutlinedButton(onClick = { music.next() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.music_next)) }
            }
            OutlinedButton(
                onClick = {
                    note = if (music.launch(MusicApp.SPOTIFY)) null else context.getString(R.string.music_not_installed, "Spotify")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.music_open_spotify)) }
            OutlinedButton(
                onClick = {
                    note = if (music.launch(MusicApp.YOUTUBE_MUSIC)) null else context.getString(R.string.music_not_installed, "YouTube Music")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.music_open_ytmusic)) }
            note?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

            Text(
                stringResource(R.string.music_limits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NowPlayingCard(now: NowPlaying?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (now == null) {
                Text(stringResource(R.string.music_nothing_playing), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(
                    now.title ?: stringResource(R.string.music_unknown_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                now.artist?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(
                    stringResource(if (now.playing) R.string.music_state_playing else R.string.music_state_paused),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
