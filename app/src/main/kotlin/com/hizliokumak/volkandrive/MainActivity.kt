package com.hizliokumak.volkandrive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.ui.AppViewModel
import com.hizliokumak.volkandrive.ui.AssistantScreen
import com.hizliokumak.volkandrive.ui.MusicScreen
import com.hizliokumak.volkandrive.ui.NavigationScreen
import com.hizliokumak.volkandrive.ui.ObdScreen
import com.hizliokumak.volkandrive.ui.FuelScreen
import com.hizliokumak.volkandrive.ui.MaintenanceScreen
import com.hizliokumak.volkandrive.ui.ReportsScreen
import com.hizliokumak.volkandrive.ui.HomeScreen
import com.hizliokumak.volkandrive.ui.PrivacyScreen
import com.hizliokumak.volkandrive.ui.Screen
import com.hizliokumak.volkandrive.ui.SpeedometerScreen
import com.hizliokumak.volkandrive.ui.StatsScreen
import com.hizliokumak.volkandrive.ui.StyleScreen
import com.hizliokumak.volkandrive.ui.TripsScreen
import com.hizliokumak.volkandrive.ui.UiState
import com.hizliokumak.volkandrive.ui.theme.VolkanTheme
import com.hizliokumak.volkandrive.ui.theme.isLight

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VolkanApplication).container
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(container))
            val state by vm.state.collectAsStateWithLifecycle()
            val themeId = (state as? UiState.Ready)?.prefs?.theme ?: AppThemeId.SUNSET

            // Sistem çubuğu simgeleri seçili temaya uysun (Gündüz temasında koyu simge).
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = themeId.isLight()
                controller.isAppearanceLightNavigationBars = themeId.isLight()
            }

            VolkanTheme(themeId) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot(vm, state, container)
                }
            }
        }
    }
}

@Composable
private fun AppRoot(vm: AppViewModel, state: UiState, container: AppContainer) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    BackHandler(enabled = screen != Screen.HOME && state is UiState.Ready) { vm.back() }

    when (state) {
        UiState.Loading -> LoadingBox()
        UiState.NeedsPrivacyAck -> PrivacyScreen(onAcknowledge = vm::acknowledgePrivacy)
        is UiState.Ready -> when (screen) {
            Screen.HOME -> {
                val trips by vm.trips.collectAsStateWithLifecycle()
                HomeScreen(
                    state = state,
                    container = container,
                    trips = trips,
                    onOpen = vm::go,
                    onDesign = vm::setDesign,
                    onTheme = vm::setTheme,
                    onMapSource = vm::setMapSource,
                    onUnit = vm::setUnit,
                    onEraseData = vm::eraseAllData,
                )
            }
            Screen.SPEEDOMETER -> SpeedometerScreen(
                tracker = container.speedTracker,
                prefs = state.prefs,
                onBack = vm::back,
                onOpenStyle = { vm.go(Screen.STYLE) },
            )
            Screen.STATS -> {
                val trips by vm.trips.collectAsStateWithLifecycle()
                val list = trips
                if (list == null) LoadingBox() else StatsScreen(trips = list, onBack = vm::back)
            }
            Screen.TRIPS -> {
                val trips by vm.trips.collectAsStateWithLifecycle()
                val recording by vm.recording.collectAsStateWithLifecycle()
                val list = trips
                if (list == null) {
                    LoadingBox()
                } else {
                    TripsScreen(
                        trips = list,
                        recording = recording,
                        onDelete = vm::deleteTrip,
                        onBack = vm::back,
                    )
                }
            }
            Screen.ASSISTANT -> AssistantScreen(container = container, onNavigate = vm::go, onBack = vm::back)
            Screen.MUSIC -> MusicScreen(container = container, onBack = vm::back)
            Screen.NAVIGATION -> NavigationScreen(container = container, onBack = vm::back)
            Screen.OBD -> ObdScreen(onBack = vm::back)
            Screen.FUEL -> FuelScreen(container = container, onBack = vm::back)
            Screen.MAINTENANCE -> MaintenanceScreen(container = container, onBack = vm::back)
            Screen.REPORTS -> ReportsScreen(container = container, onBack = vm::back)
            Screen.STYLE -> StyleScreen(
                prefs = state.prefs,
                allowed = state.allowed,
                googleAvailable = container.navSession.googleAvailable,
                onDesign = vm::setDesign,
                onTheme = vm::setTheme,
                onMapSource = vm::setMapSource,
                onUnit = vm::setUnit,
                onBack = vm::back,
            )
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
