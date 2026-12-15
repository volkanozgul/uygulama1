package com.hizliokumak.volkandrive.ui

import android.Manifest
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.assistant.CommandExecutor
import com.hizliokumak.volkandrive.assistant.Speaker
import com.hizliokumak.volkandrive.assistant.VoiceRecognizer
import com.hizliokumak.volkandrive.core.voice.CommandParser
import kotlinx.coroutines.launch

/**
 * VOLKAN AI. Mikrofon YALNIZCA "Dinle" düğmesine dokunulunca açılır, tek cümle dinler ve kapanır.
 * Ekran arka plana geçince dinleme kesilir. Yazarak komut verme her zaman mümkündür.
 */
@Composable
fun AssistantScreen(container: AppContainer, onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recognizer = remember { VoiceRecognizer(context) }
    val speaker = remember { Speaker(context) }
    val executor = remember { CommandExecutor(context, container) }

    var listening by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("") }
    var typed by remember { mutableStateOf("") }
    var speakReplies by remember { mutableStateOf(true) }
    var micDenied by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            recognizer.stop()
            speaker.shutdown()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        recognizer.stop()
        listening = false
    }

    fun handle(text: String) {
        heard = text
        scope.launch {
            val answer = executor.execute(CommandParser.parse(text), onNavigate)
            reply = answer
            if (speakReplies) speaker.speak(answer)
        }
    }

    fun startListening() {
        reply = ""
        heard = ""
        listening = true
        recognizer.start(
            onPartial = { heard = it },
            onFinal = {
                listening = false
                handle(it)
            },
            onFailure = { code ->
                listening = false
                reply = when (code) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        context.getString(R.string.assistant_err_nomatch)
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
                        context.getString(R.string.assistant_err_network)
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        context.getString(R.string.assistant_err_permission)
                    else -> context.getString(R.string.assistant_err_generic, code)
                }
            },
        )
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micDenied = !granted
        if (granted) startListening()
    }

    fun onMicClicked() {
        if (listening) {
            recognizer.stop()
            listening = false
            return
        }
        if (!recognizer.isAvailable) {
            reply = context.getString(R.string.assistant_err_unavailable)
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startListening() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
            Text(stringResource(R.string.assistant_title), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.assistant_disclosure),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (micDenied) {
                Text(
                    stringResource(R.string.assistant_mic_denied),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (heard.isNotBlank()) {
                Text(stringResource(R.string.assistant_heard), style = MaterialTheme.typography.labelLarge)
                Text(heard, style = MaterialTheme.typography.titleMedium)
            }
            if (reply.isNotBlank()) {
                Text(stringResource(R.string.assistant_reply), style = MaterialTheme.typography.labelLarge)
                Text(reply, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                stringResource(R.string.assistant_examples),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = speakReplies, onCheckedChange = { speakReplies = it })
            Text(stringResource(R.string.assistant_speak_replies), style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            label = { Text(stringResource(R.string.assistant_type_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = {
                if (typed.isNotBlank()) {
                    handle(typed)
                    typed = ""
                }
            }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { onMicClicked() }, modifier = Modifier.weight(1f)) {
                Text(stringResource(if (listening) R.string.assistant_stop else R.string.assistant_listen))
            }
            OutlinedButton(
                onClick = {
                    if (typed.isNotBlank()) {
                        handle(typed)
                        typed = ""
                    }
                },
                enabled = typed.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.assistant_send)) }
        }
    }
}
