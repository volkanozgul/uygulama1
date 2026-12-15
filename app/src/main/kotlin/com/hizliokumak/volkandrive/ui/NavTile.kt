package com.hizliokumak.volkandrive.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.nav.LatLon
import com.hizliokumak.volkandrive.core.nav.Maneuver
import com.hizliokumak.volkandrive.core.nav.NavFormat
import com.hizliokumak.volkandrive.core.style.MapSource
import com.hizliokumak.volkandrive.data.settings.SavedPlaces
import com.hizliokumak.volkandrive.nav.NavLauncher
import com.hizliokumak.volkandrive.nav.NavUi
import com.hizliokumak.volkandrive.nav.RouteFailure
import com.hizliokumak.volkandrive.ui.map.GoogleRouteMap
import com.hizliokumak.volkandrive.ui.map.OsmMap
import com.hizliokumak.volkandrive.ui.theme.LocalCockpit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId

private fun Maneuver.glyph(): String = when (this) {
    Maneuver.TURN_LEFT -> "←"
    Maneuver.TURN_RIGHT -> "→"
    Maneuver.SLIGHT_LEFT, Maneuver.FORK_LEFT -> "↖"
    Maneuver.SLIGHT_RIGHT, Maneuver.FORK_RIGHT -> "↗"
    Maneuver.SHARP_LEFT -> "↙"
    Maneuver.SHARP_RIGHT -> "↘"
    Maneuver.U_TURN -> "↩"
    Maneuver.ROUNDABOUT -> "↻"
    Maneuver.ARRIVE -> "⚑"
    else -> "↑"
}

private fun RouteFailure.messageRes(): Int = when (this) {
    RouteFailure.NETWORK -> R.string.navtile_err_network
    RouteFailure.NOT_FOUND -> R.string.navtile_err_notfound
    RouteFailure.SERVER -> R.string.navtile_err_server
    RouteFailure.NO_KEY -> R.string.navtile_err_nokey
}

/**
 * Ana sayfanın alt kısmındaki navigasyon kutusu. Hedef yazılana kadar ağa HİÇBİR istek gitmez; harita karoları da
 * ancak rota başlatılınca yüklenir. Konum yalnızca kutu ekrandayken ve rota/başlatma sürerken dinlenir.
 */
@Composable
fun NavTile(container: AppContainer, mapSource: MapSource, modifier: Modifier = Modifier, compact: Boolean = false) {
    val c = LocalCockpit.current
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val session = container.navSession
    val ui by session.ui.collectAsStateWithLifecycle()
    val saved by container.settings.savedPlaces.collectAsStateWithLifecycle(initialValue = SavedPlaces())

    var query by rememberSaveable { mutableStateOf("") }
    var permOk by remember { mutableStateOf(hasFineLocation(context)) }
    var me by remember { mutableStateOf<LatLon?>(null) }
    var waitingFix by remember { mutableStateOf(false) }
    var pendingDest by remember { mutableStateOf<String?>(null) }
    var startDest by remember { mutableStateOf<String?>(null) }
    var localMsg by remember { mutableStateOf<Int?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permOk = hasFineLocation(context)
        val d = pendingDest
        pendingDest = null
        if (permOk && d != null) startDest = d else if (!permOk) localMsg = R.string.navtile_need_loc
    }

    fun request(dest: String) {
        val d = dest.trim()
        if (d.isEmpty()) return
        localMsg = null
        if (permOk) {
            startDest = d
        } else {
            pendingDest = d
            // Konum izni, kullanıcı rota isteyince (açıklama metni kutuda görünürken) istenir.
            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    // Tek seferlik konum: rotanın başlangıcı. GPS yalnızca bu bekleme sırasında dinlenir.
    LaunchedEffect(startDest) {
        val d = startDest ?: return@LaunchedEffect
        waitingFix = true
        val fix = withTimeoutOrNull(20_000L) { container.locationSource.points().first() }
        waitingFix = false
        startDest = null
        if (fix == null) {
            localMsg = R.string.navtile_wait_fix
        } else {
            val p = LatLon(fix.lat, fix.lon)
            me = p
            session.start(p, d, mapSource)
        }
    }

    // Rota sürerken konum takibi (yalnızca ekran görünürken).
    val active = ui as? NavUi.Active
    val isActive = active != null && permOk
    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            container.locationSource.points().collect { fix ->
                val p = LatLon(fix.lat, fix.lon)
                me = p
                session.onLocation(p)
            }
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(c.s1)
            .border(1.dp, c.line, RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Harita alanı
        Box(
            // Dikeyde sabit 200 dp; yatay araç modunda kalan yüksekliği doldurur (en az 120 dp).
            (if (compact) Modifier.weight(1f).heightIn(min = 120.dp) else Modifier.height(200.dp))
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.land),
        ) {
            if (active != null) {
                val desc = stringResource(R.string.navtile_map_desc)
                // TalkBack: harita görünümü tek bir adlandırılmış öğe olur.
                Box(Modifier.fillMaxSize().semantics { contentDescription = desc }) {
                    if (active.source == MapSource.GOOGLE) {
                        GoogleRouteMap(active.route, me, Modifier.fillMaxSize())
                    } else {
                        OsmMap(active.route, me, Modifier.fillMaxSize())
                    }
                }
                ManeuverCard(active, Modifier.align(Alignment.TopStart).padding(8.dp))
                Attribution(active.source, Modifier.align(Alignment.BottomStart).padding(6.dp))
            } else {
                MapPlaceholder(Modifier.fillMaxSize())
                val text = when {
                    waitingFix || ui is NavUi.Loading -> stringResource(R.string.navtile_loading)
                    ui is NavUi.Failed -> stringResource((ui as NavUi.Failed).reason.messageRes())
                    localMsg != null -> stringResource(localMsg!!)
                    else -> stringResource(R.string.navtile_idle)
                }
                Text(
                    text,
                    color = c.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.panel)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        if (active != null) {
            val now = System.currentTimeMillis()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat(stringResource(R.string.navtile_arrive), NavFormat.arrival(now, active.progress.remainingS, ZoneId.systemDefault()))
                Stat(stringResource(R.string.navtile_left), NavFormat.duration(active.progress.remainingS))
                Stat(stringResource(R.string.navtile_dist), NavFormat.distance(active.progress.remainingM))
            }
            if (active.rerouting) {
                Text(stringResource(R.string.navtile_rerouting), color = c.acc2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Pill(stringResource(R.string.navtile_end), primary = false, modifier = Modifier.weight(1f)) { session.stop() }
                Pill(stringResource(R.string.navtile_open_maps), primary = true, modifier = Modifier.weight(2f)) {
                    if (!NavLauncher.navigate(context, active.destinationLabel)) localMsg = R.string.nav_no_app
                }
            }
            localMsg?.let { Text(stringResource(it), color = c.muted, fontSize = 12.sp) }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.navtile_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { request(query) }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = c.text, unfocusedTextColor = c.text,
                    focusedBorderColor = c.acc, unfocusedBorderColor = c.line,
                    cursorColor = c.acc, focusedContainerColor = c.s2, unfocusedContainerColor = c.s2,
                    focusedPlaceholderColor = c.muted, unfocusedPlaceholderColor = c.muted,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Pill(stringResource(R.string.navtile_go), primary = true, modifier = Modifier.weight(1f)) { request(query) }
                Pill(stringResource(R.string.navtile_home), primary = false, modifier = Modifier.weight(1f)) {
                    if (saved.home.isBlank()) localMsg = R.string.navtile_no_saved else request(saved.home)
                }
                Pill(stringResource(R.string.navtile_work), primary = false, modifier = Modifier.weight(1f)) {
                    if (saved.work.isBlank()) localMsg = R.string.navtile_no_saved else request(saved.work)
                }
            }
        }
        Text(
            // Yatay modda yer dar: sesli yön notu atlanır, gizlilik notu (ağ kullanımı) her zaman kalır.
            (if (compact) "" else stringResource(R.string.navtile_no_voice) + " ") + stringResource(R.string.navtile_net_note),
            color = c.muted, fontSize = if (compact) 10.sp else 11.sp, lineHeight = 14.sp,
        )
    }
}

@Composable
private fun ManeuverCard(active: NavUi.Active, modifier: Modifier) {
    val c = LocalCockpit.current
    val step = active.progress.nextStep
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.panel)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(step?.maneuver?.glyph() ?: "⚑", color = c.acc, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Column {
            Text(
                active.progress.distToNextM?.let { NavFormat.distance(it) } ?: NavFormat.distance(active.progress.remainingM),
                color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                step?.let { NavFormat.maneuverText(it.maneuver) + (it.streetName?.let { s -> " · $s" } ?: "") }
                    ?: stringResource(R.string.navtile_arrive),
                color = c.muted, fontSize = 12.sp, maxLines = 1,
            )
        }
    }
}

@Composable
private fun Attribution(source: MapSource, modifier: Modifier) {
    val c = LocalCockpit.current
    Text(
        stringResource(if (source == MapSource.GOOGLE) R.string.navtile_attr_google else R.string.navtile_attr_osm),
        color = c.text, fontSize = 10.sp,
        modifier = modifier.clip(RoundedCornerShape(6.dp)).background(c.panel).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun Stat(label: String, value: String) {
    val c = LocalCockpit.current
    Column {
        Text(label, color = c.muted, fontSize = 11.sp)
        Text(value, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(text: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalCockpit.current
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) c.acc else c.s2)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = if (primary) c.onAcc else c.text, fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1,
        )
    }
}

/** Ağsız "harita" çizimi: gerçek harita değildir, yalnızca boş kutunun görünümü. */
@Composable
private fun MapPlaceholder(modifier: Modifier) {
    val c = LocalCockpit.current
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(c.water, radius = h * 0.55f, center = Offset(w * 0.9f, h * 1.05f))
        drawCircle(c.park, radius = h * 0.28f, center = Offset(w * 0.12f, h * 0.2f))
        fun road(x1: Float, y1: Float, x2: Float, y2: Float, wd: Float) =
            drawLine(c.road, Offset(w * x1, h * y1), Offset(w * x2, h * y2), strokeWidth = wd, cap = StrokeCap.Round)
        road(0f, 0.7f, 1f, 0.3f, 18f)
        road(0.3f, 0f, 0.55f, 1f, 14f)
        road(0f, 0.2f, 0.8f, 0.95f, 10f)
        val p = Path().apply {
            moveTo(w * 0.08f, h * 0.76f)
            cubicTo(w * 0.35f, h * 0.7f, w * 0.5f, h * 0.45f, w * 0.92f, h * 0.28f)
        }
        drawPath(
            p, c.acc.copy(alpha = 0.55f),
            style = Stroke(width = 8f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f))),
        )
    }
}
