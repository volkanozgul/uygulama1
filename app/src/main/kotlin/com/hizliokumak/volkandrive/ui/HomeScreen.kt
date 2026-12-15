package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.BuildConfig
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.stats.StatsCalc
import com.hizliokumak.volkandrive.core.stats.TripRecord
import com.hizliokumak.volkandrive.core.trip.TripFormat
import com.hizliokumak.volkandrive.core.vehicle.FuelCalc
import com.hizliokumak.volkandrive.core.vehicle.FuelEntry
import com.hizliokumak.volkandrive.data.db.TripEntity
import com.hizliokumak.volkandrive.location.SpeedUiState
import com.hizliokumak.volkandrive.ui.gauge.SpeedGauge
import com.hizliokumak.volkandrive.ui.theme.LocalCockpit
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private enum class Sheet { APPEARANCE, MORE }

/**
 * Ana sayfa: üstte marka/GPS/görünüm, büyük kadran (seçili model), müzik şeridi, 5 araç kutucuğu,
 * ALTTA navigasyon kutusu, en altta sekme çubuğu. Hiçbir sayı uydurulmaz: veri yoksa "–" veya "--" görünür.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState.Ready,
    container: AppContainer,
    trips: List<TripEntity>?,
    onOpen: (Screen) -> Unit,
    onDesign: (com.hizliokumak.volkandrive.core.style.SpeedometerDesign) -> Unit,
    onTheme: (com.hizliokumak.volkandrive.core.style.AppThemeId) -> Unit,
    onMapSource: (com.hizliokumak.volkandrive.core.style.MapSource) -> Unit,
    onUnit: (com.hizliokumak.volkandrive.core.speed.SpeedUnit) -> Unit,
    onEraseData: () -> Unit,
) {
    val c = LocalCockpit.current
    val context = LocalContext.current
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var confirmErase by remember { mutableStateOf(false) }

    // --- canlı hız (yalnızca konum izni varsa dinlenir) ---
    val permOk = remember { hasFineLocation(context) }
    val speedFlow = remember(permOk) { if (permOk) container.speedTracker.states() else flowOf(SpeedUiState.Searching) }
    val speed by speedFlow.collectAsStateWithLifecycle(initialValue = SpeedUiState.Searching)

    // --- bugünün özeti ---
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val todayStats = remember(trips) {
        val list = trips ?: return@remember null
        val records = list.map { TripRecord(it.startedAtMs, it.endedAtMs, it.distanceMeters, it.maxSpeedMps) }
        val meters = StatsCalc.periodTotals(records, zone, today).today
        val ms = list.filter { t ->
            t.endedAtMs != null && Instant.ofEpochMilli(t.startedAtMs).atZone(zone).toLocalDate() == today
        }.sumOf { (it.endedAtMs ?: it.startedAtMs) - it.startedAtMs }
        meters to ms
    }
    val fuel by container.database.vehicleDao().observeFuel().collectAsStateWithLifecycle(initialValue = emptyList())
    val avgL100 = remember(fuel) {
        FuelCalc.averageLPer100(FuelCalc.segments(fuel.map { FuelEntry(it.dateMs, it.odometerKm, it.liters, it.totalCost, it.fullTank) }))
    }

    val km = todayStats?.let { TripFormat.distanceKm(it.first) }
    val dur = todayStats?.let { hm(it.second) }
    val cons = avgL100?.let { String.format(Locale.ROOT, "%.1f", it).replace('.', ',') }
    val openAppearance = { sheet = Sheet.APPEARANCE }
    val openMore = { sheet = Sheet.MORE }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg)) {
        // Yatay geniş ekran (araç ekranı / AI Box / tablet): 3 sütun. Dikey telefon: tek sütun + alt sekme çubuğu.
        val landscape = maxWidth > maxHeight && maxWidth >= 600.dp
        if (landscape) {
            Row(
                Modifier.fillMaxSize().statusBarsPadding().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    Modifier.weight(0.9f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TopBar(speed, permOk, onAppearance = openAppearance)
                    HeroCard(state, speed, km, dur, cons) { onOpen(Screen.SPEEDOMETER) }
                    MusicStrip(container, onOpenMusic = { onOpen(Screen.MUSIC) })
                    ToolsRow(onOpen)
                }
                NavTile(container, state.prefs.mapSource, Modifier.weight(1.3f).fillMaxHeight(), compact = true)
                SideRail(onOpen = onOpen, onMore = openMore)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TopBar(speed, permOk, onAppearance = openAppearance)
                    HeroCard(state, speed, km, dur, cons) { onOpen(Screen.SPEEDOMETER) }
                    MusicStrip(container, onOpenMusic = { onOpen(Screen.MUSIC) })
                    ToolsRow(onOpen)
                    NavTile(container, state.prefs.mapSource)
                }
                BottomBar(onOpen = onOpen, onMore = openMore)
            }
        }
    }
    if (sheet != null) {
        ModalBottomSheet(
            onDismissRequest = { sheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = sheet == Sheet.APPEARANCE),
            containerColor = c.s1,
            contentColor = c.text,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (sheet) {
                    Sheet.APPEARANCE -> {
                        Text(stringResource(R.string.appearance_title), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        AppearanceContent(
                            prefs = state.prefs,
                            allowed = state.allowed,
                            googleAvailable = container.navSession.googleAvailable,
                            onDesign = onDesign, onTheme = onTheme, onMapSource = onMapSource, onUnit = onUnit,
                        )
                    }
                    Sheet.MORE -> {
                        Text(stringResource(R.string.more_title), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        MoreRow(R.string.home_open_music) { sheet = null; onOpen(Screen.MUSIC) }
                        MoreRow(R.string.home_open_navigation) { sheet = null; onOpen(Screen.NAVIGATION) }
                        MoreRow(R.string.home_appearance) { sheet = Sheet.APPEARANCE }
                        MoreRow(R.string.erase_button) { sheet = null; confirmErase = true }
                    }
                    null -> Unit
                }
                Box(Modifier.height(12.dp))
            }
        }
    }

    if (confirmErase) {
        AlertDialog(
            onDismissRequest = { confirmErase = false },
            title = { Text(stringResource(R.string.erase_title)) },
            text = { Text(stringResource(R.string.erase_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmErase = false
                    onEraseData()
                }) { Text(stringResource(R.string.erase_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmErase = false }) { Text(stringResource(R.string.erase_cancel)) }
            },
        )
    }
}

private fun hm(ms: Long): String {
    val mins = (ms.coerceAtLeast(0L) / 60_000L).toInt()
    return if (mins < 60) "$mins dk" else "${mins / 60} sa ${(mins % 60).toString().padStart(2, '0')}"
}

@Composable
private fun TopBar(speed: SpeedUiState, permOk: Boolean, onAppearance: () -> Unit) {
    val c = LocalCockpit.current
    val (gpsText, gpsGood) = when {
        !permOk -> R.string.home_gps_noperm to false
        speed is SpeedUiState.Speed -> R.string.home_gps_ok to true
        speed is SpeedUiState.GpsOff -> R.string.home_gps_off to false
        else -> R.string.home_gps_search to false
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("volkanhocam", color = c.acc, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("hizliokumak.com · v" + BuildConfig.VERSION_NAME, color = c.muted, fontSize = 11.sp, letterSpacing = 1.sp)
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(c.s2)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (gpsGood) c.acc2 else c.muted))
            Text(stringResource(gpsText), color = c.text, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
        }
        val desc = stringResource(R.string.home_appearance)
        Box(
            Modifier
                .padding(start = 8.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(c.s2)
                .semantics { contentDescription = desc; role = Role.Button }
                .clickable(onClick = onAppearance),
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyph.PALETTE, c.acc, 22.dp) }
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    val c = LocalCockpit.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(label, color = c.muted, fontSize = 10.sp)
    }
}

@Composable
private fun MusicStrip(container: AppContainer, onOpenMusic: () -> Unit) {
    val c = LocalCockpit.current
    val music = container.music
    // Parça adı yalnızca kullanıcı bildirim erişimini açtıysa okunur; yoksa uydurma bilgi gösterilmez.
    val hasAccess = remember { music.hasNotificationAccess() }
    val nowFlow = remember(hasAccess) { if (hasAccess) music.nowPlaying() else flowOf(null) }
    val now by nowFlow.collectAsStateWithLifecycle(initialValue = null)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.s1)
            .border(1.dp, c.line, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpenMusic)) {
            Text(
                now?.title ?: stringResource(R.string.music_idle),
                color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            )
            Text(
                now?.artist ?: stringResource(if (hasAccess) R.string.music_idle else R.string.music_idle_hint),
                color = c.muted, fontSize = 12.sp, maxLines = 1,
            )
        }
        MediaButton(Glyph.PREV, R.string.music_prev) { music.previous() }
        MediaButton(if (now?.playing == true) Glyph.PAUSE else Glyph.PLAY, R.string.music_play_pause, primary = true) { music.playPause() }
        MediaButton(Glyph.NEXT, R.string.music_next) { music.next() }
    }
}

@Composable
private fun MediaButton(glyph: Glyph, descRes: Int, primary: Boolean = false, onClick: () -> Unit) {
    val c = LocalCockpit.current
    val desc = stringResource(descRes)
    Box(
        Modifier
            .padding(start = 6.dp)
            .size(44.dp)
            .clip(CircleShape)
            .background(if (primary) c.acc else Color.Transparent)
            .semantics { contentDescription = desc; role = Role.Button }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, if (primary) c.onAcc else c.text, 22.dp) }
}

@Composable
private fun Tool(glyph: Glyph, labelRes: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalCockpit.current
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(c.s1)
            .border(1.dp, c.line, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GlyphIcon(glyph, c.acc, 24.dp)
        Text(stringResource(labelRes), color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun BottomBar(onOpen: (Screen) -> Unit, onMore: () -> Unit) {
    val c = LocalCockpit.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.s1)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab(Glyph.HOME, R.string.tab_home, selected = true, Modifier.weight(1f)) {}
        Tab(Glyph.GAUGE, R.string.tab_speed, selected = false, Modifier.weight(1f)) { onOpen(Screen.SPEEDOMETER) }
        Tab(Glyph.ROUTE, R.string.tab_trips, selected = false, Modifier.weight(1f)) { onOpen(Screen.TRIPS) }
        Tab(Glyph.BARS, R.string.tab_stats, selected = false, Modifier.weight(1f)) { onOpen(Screen.STATS) }
        Tab(Glyph.MORE, R.string.tab_more, selected = false, Modifier.weight(1f), onClick = onMore)
    }
}

@Composable
private fun Tab(glyph: Glyph, labelRes: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalCockpit.current
    val tint = if (selected) c.acc else c.muted
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        GlyphIcon(glyph, tint, 24.dp)
        Text(stringResource(labelRes), color = tint, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun MoreRow(labelRes: Int, onClick: () -> Unit) {
    val c = LocalCockpit.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.s2)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) { Text(stringResource(labelRes), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}


/** Büyük kadran kartı + bugünün özeti. Veri yoksa "–" gösterilir. */
@Composable
private fun HeroCard(
    state: UiState.Ready,
    speed: SpeedUiState,
    km: String?,
    dur: String?,
    cons: String?,
    onClick: () -> Unit,
) {
    val c = LocalCockpit.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(c.hero)
            .background(Brush.radialGradient(listOf(c.glow, Color.Transparent), radius = 700f))
            .border(1.dp, c.line, RoundedCornerShape(28.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(top = 14.dp, bottom = 10.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SpeedGauge(state.prefs.design, state.prefs.unit, speed)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat(km ?: stringResource(R.string.home_stat_none), stringResource(R.string.home_today) + " · " + stringResource(R.string.home_stat_km))
            MiniStat(dur ?: stringResource(R.string.home_stat_none), stringResource(R.string.home_stat_time))
            MiniStat(cons ?: stringResource(R.string.home_stat_none), stringResource(R.string.home_stat_cons))
        }
    }
}

@Composable
private fun ToolsRow(onOpen: (Screen) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tool(Glyph.MIC, R.string.tool_ai, Modifier.weight(1f)) { onOpen(Screen.ASSISTANT) }
        Tool(Glyph.PLUG, R.string.tool_obd, Modifier.weight(1f)) { onOpen(Screen.OBD) }
        Tool(Glyph.FUEL, R.string.tool_fuel, Modifier.weight(1f)) { onOpen(Screen.FUEL) }
        Tool(Glyph.WRENCH, R.string.tool_maint, Modifier.weight(1f)) { onOpen(Screen.MAINTENANCE) }
        Tool(Glyph.DOC, R.string.tool_report, Modifier.weight(1f)) { onOpen(Screen.REPORTS) }
    }
}

/** Yatay modda sağdaki dikey sekme çubuğu (dokunma hedefleri araç ekranı için büyük). */
@Composable
private fun SideRail(onOpen: (Screen) -> Unit, onMore: () -> Unit) {
    val c = LocalCockpit.current
    Column(
        Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .background(c.s1)
            .border(1.dp, c.line, RoundedCornerShape(20.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab(Glyph.HOME, R.string.tab_home, selected = true, Modifier.widthIn(min = 64.dp)) {}
        Tab(Glyph.GAUGE, R.string.tab_speed, selected = false, Modifier.widthIn(min = 64.dp)) { onOpen(Screen.SPEEDOMETER) }
        Tab(Glyph.ROUTE, R.string.tab_trips, selected = false, Modifier.widthIn(min = 64.dp)) { onOpen(Screen.TRIPS) }
        Tab(Glyph.BARS, R.string.tab_stats, selected = false, Modifier.widthIn(min = 64.dp)) { onOpen(Screen.STATS) }
        Tab(Glyph.MORE, R.string.tab_more, selected = false, Modifier.widthIn(min = 64.dp), onClick = onMore)
    }
}
