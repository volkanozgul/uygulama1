package com.hizliokumak.volkandrive.trip

sealed interface RecordingState {
    data object Idle : RecordingState
    data class Active(
        val tripId: Long,
        val startedAtMs: Long,
        val distanceM: Double,
        val lastSpeedMps: Float?,
        /** Son GPS noktasının duvar saati zamanı; uzun süre yenilenmezse arayüz "sinyal aranıyor" der. */
        val lastPointAtMs: Long,
    ) : RecordingState
}
