package com.hizliokumak.volkandrive.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.core.entitlement.Feature
import com.hizliokumak.volkandrive.core.entitlement.GateResult
import com.hizliokumak.volkandrive.core.entitlement.Plan
import com.hizliokumak.volkandrive.core.speed.SpeedUnit
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.core.style.MapSource
import com.hizliokumak.volkandrive.core.style.SpeedometerDesign
import com.hizliokumak.volkandrive.core.style.UserPrefs
import com.hizliokumak.volkandrive.data.db.TripEntity
import com.hizliokumak.volkandrive.data.settings.PrivacyNotice
import com.hizliokumak.volkandrive.trip.RecordingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FeatureRow(val feature: Feature, val requiredPlan: Plan, val gate: GateResult)

enum class Screen { HOME, SPEEDOMETER, STYLE, TRIPS, STATS, ASSISTANT, MUSIC, NAVIGATION, OBD, FUEL, MAINTENANCE, REPORTS }

sealed interface UiState {
    data object Loading : UiState
    data object NeedsPrivacyAck : UiState
    data class Ready(
        val features: List<FeatureRow>,
        val tripCount: Int,
        val launchPhase: Boolean,
        /** Kapı kurallarına göre uygulanan görünüm (kilitliyse varsayılana düşmüş hali). */
        val prefs: UserPrefs,
        val allowed: Set<Feature>,
    ) : UiState
}

class AppViewModel(private val container: AppContainer) : ViewModel() {

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    val state: StateFlow<UiState> = combine(
        container.settings.privacyAckVersion,
        container.entitlements.entitlements,
        container.database.tripDao().observeCount(),
        container.settings.userPrefs,
    ) { ackVersion, entitlements, tripCount, savedPrefs ->
        if (ackVersion < PrivacyNotice.VERSION) {
            UiState.NeedsPrivacyAck
        } else {
            val now = System.currentTimeMillis()
            val rows = Feature.entries.map { f ->
                FeatureRow(
                    feature = f,
                    requiredPlan = container.planPolicy.planFor(f),
                    gate = container.featureGate.check(f, entitlements, now),
                )
            }
            val allowed = rows.filter { it.gate.allowed }.map { it.feature }.toSet()
            UiState.Ready(
                features = rows,
                tripCount = tripCount,
                launchPhase = container.planPolicy.proEnforcedFromEpochMs == null,
                prefs = savedPrefs.effective { it in allowed },
                allowed = allowed,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val recording: StateFlow<RecordingState> = container.recording

    /** null = henüz okunmadı (yanlışlıkla "kayıt yok" gösterilmesin). */
    val trips: StateFlow<List<TripEntity>?> = container.database.tripDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun deleteTrip(id: Long) {
        viewModelScope.launch { container.database.tripDao().deleteById(id) }
    }

    fun go(screen: Screen) {
        _screen.value = screen
    }

    fun back() {
        _screen.value = when (_screen.value) {
            Screen.STYLE -> Screen.HOME
            else -> Screen.HOME
        }
    }

    fun acknowledgePrivacy() {
        viewModelScope.launch { container.settings.acknowledgePrivacy(PrivacyNotice.VERSION) }
    }

    fun setDesign(d: SpeedometerDesign) {
        viewModelScope.launch { container.settings.setDesign(d) }
    }

    fun setTheme(t: AppThemeId) {
        viewModelScope.launch { container.settings.setTheme(t) }
    }

    fun setUnit(u: SpeedUnit) {
        viewModelScope.launch { container.settings.setUnit(u) }
    }

    fun setMapSource(m: MapSource) {
        viewModelScope.launch { container.settings.setMapSource(m) }
    }

    fun eraseAllData() {
        _screen.value = Screen.HOME
        viewModelScope.launch { container.eraseAllUserData() }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AppViewModel(container) }
        }
    }
}
