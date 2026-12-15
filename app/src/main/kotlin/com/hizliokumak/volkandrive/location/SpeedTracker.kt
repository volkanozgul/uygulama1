package com.hizliokumak.volkandrive.location

import android.os.SystemClock
import com.hizliokumak.volkandrive.core.speed.SpeedFilter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

sealed interface SpeedUiState {
    data object Searching : SpeedUiState
    data object GpsOff : SpeedUiState
    data object Weak : SpeedUiState
    data class Speed(val mps: Float) : SpeedUiState
}

/** GPS olaylarını ekranın göstereceği duruma çevirir. Güvenilmez veri varsa değer göstermez ("--"). */
class SpeedTracker(private val source: LocationSource, private val staleAfterMs: Long = 3_000L) {

    fun states(): Flow<SpeedUiState> = channelFlow {
        val filter = SpeedFilter()
        var current: SpeedUiState = SpeedUiState.Searching
        var lastFixAt = 0L
        send(current)

        val watchdog = launch {
            while (true) {
                delay(1_000L)
                val live = current is SpeedUiState.Speed || current is SpeedUiState.Weak
                if (live && SpeedFilter.isStale(lastFixAt, SystemClock.elapsedRealtime(), staleAfterMs)) {
                    filter.reset()
                    current = SpeedUiState.Searching
                    send(current)
                }
            }
        }

        try {
            source.events().collect { event ->
                when (event) {
                    is GpsEvent.ProviderState -> {
                        if (!event.enabled) {
                            filter.reset()
                            current = SpeedUiState.GpsOff
                            send(current)
                        } else if (current == SpeedUiState.GpsOff) {
                            current = SpeedUiState.Searching
                            send(current)
                        }
                    }
                    is GpsEvent.Fix -> {
                        lastFixAt = event.sample.timeMs
                        val v = filter.accept(event.sample)
                        current = if (v == null) SpeedUiState.Weak else SpeedUiState.Speed(v)
                        send(current)
                    }
                }
            }
        } finally {
            watchdog.cancel()
        }
    }
}
