package com.hizliokumak.volkandrive.ui.gauge

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.speed.SpeedUnit
import com.hizliokumak.volkandrive.core.style.HeroGeometry
import com.hizliokumak.volkandrive.core.style.SpeedometerDesign
import com.hizliokumak.volkandrive.location.SpeedUiState
import com.hizliokumak.volkandrive.ui.theme.Cockpit
import com.hizliokumak.volkandrive.ui.theme.LocalCockpit
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun unitLabel(unit: SpeedUnit): String =
    stringResource(if (unit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph)

private val NumWeight = FontWeight.Bold

/** HUD zemini her temada koyu olduğundan başlık açık gri. */
private val HudCaption = androidx.compose.ui.graphics.Color(0xFFB4BCCB)

/**
 * Seçilen modelde hızı çizer. Veri yoksa (arama/zayıf sinyal/GPS kapalı) sayı yerine "--" gösterilir.
 * [rpm] yalnızca OBD2 gerçekten devir bildirirse verilir; null ise Halka modelinde iç halka ÇİZİLMEZ (değer uydurulmaz).
 */
@Composable
fun SpeedGauge(
    design: SpeedometerDesign,
    unit: SpeedUnit,
    state: SpeedUiState,
    modifier: Modifier = Modifier,
    rpm: Double? = null,
) {
    val c = LocalCockpit.current
    val mps = (state as? SpeedUiState.Speed)?.mps
    val target = if (mps != null) unit.fromMps(mps).coerceAtLeast(0.0).toFloat() else 0f
    val value by animateFloatAsState(targetValue = target, animationSpec = tween(350), label = "speed")
    val valueText = if (mps != null) unit.displayValue(mps).toString() else stringResource(R.string.speed_none)
    val unitText = unitLabel(unit)
    val desc = stringResource(R.string.gauge_desc, valueText, unitText)

    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
        val scale = (maxWidth.value / 300f).coerceIn(0.7f, 1.8f)
        when (design) {
            SpeedometerDesign.DIAL -> Dial(c, value.toDouble(), unit.gaugeMax, valueText, unitText, scale)
            SpeedometerDesign.RING -> Ring(c, value.toDouble(), unit.gaugeMax, rpm, valueText, unitText, scale)
            SpeedometerDesign.DIGITAL -> Digital(c, value.toDouble(), unit.gaugeMax, valueText, unitText, scale)
            SpeedometerDesign.HUD -> Hud(c, valueText, unitText, scale)
        }
    }
}

@Composable
private fun Dial(c: Cockpit, value: Double, max: Int, valueText: String, unitText: String, scale: Float) {
    val tm = rememberTextMeasurer()
    val step = 10
    val ticks = HeroGeometry.dialTicks(value, max, step = step, majorEvery = if (max >= 200) 4 else 3)
    Box(Modifier.width((280 * scale).dp).height((215 * scale).dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 260f
            val center = Offset(130f * k, 130f * k)
            val r = 100f * k
            val topLeft = Offset(center.x - r, center.y - r)
            val arcSize = Size(2 * r, 2 * r)
            val stroke = Stroke(width = 14f * k, cap = StrokeCap.Round)
            drawArc(c.track, HeroGeometry.DIAL_START, HeroGeometry.DIAL_SWEEP, false, topLeft, arcSize, style = stroke)
            val sweep = HeroGeometry.dialSweep(value, max)
            if (sweep > 0.5f) drawArc(c.acc, HeroGeometry.DIAL_START, sweep, false, topLeft, arcSize, style = stroke)
            for (t in ticks) {
                val a = Math.toRadians(t.angleDeg.toDouble())
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                val inner = if (t.major) 72f else 80f
                drawLine(
                    color = if (t.lit) c.acc else c.track,
                    start = Offset(center.x + dx * 87f * k, center.y + dy * 87f * k),
                    end = Offset(center.x + dx * inner * k, center.y + dy * inner * k),
                    strokeWidth = (if (t.major) 2.4f else 1.4f) * k,
                    cap = StrokeCap.Round,
                )
                val label = t.label
                if (label != null) {
                    val layout = tm.measure(label, TextStyle(fontSize = (9f * k).toSp(), color = c.muted))
                    drawText(
                        layout,
                        topLeft = Offset(
                            center.x + dx * 117f * k - layout.size.width / 2f,
                            center.y + dy * 117f * k - layout.size.height / 2f,
                        ),
                    )
                }
            }
            val end = Math.toRadians((HeroGeometry.DIAL_START + sweep).toDouble())
            val dot = Offset(center.x + cos(end).toFloat() * r, center.y + sin(end).toFloat() * r)
            drawCircle(c.acc.copy(alpha = 0.28f), 9f * k, dot)
            drawCircle(c.text, 5f * k, dot)
        }
        Column(Modifier.fillMaxWidth().padding(top = (66 * scale).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valueText, color = c.text, fontSize = (78 * scale).sp, fontWeight = NumWeight, letterSpacing = (-2).sp, lineHeight = (78 * scale).sp)
            Text(unitText.uppercase(), color = c.muted, fontSize = (13 * scale).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun Ring(c: Cockpit, value: Double, max: Int, rpm: Double?, valueText: String, unitText: String, scale: Float) {
    val rpmSweep = HeroGeometry.ringRpmSweep(rpm)
    Box(Modifier.width((280 * scale).dp).height((215 * scale).dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 260f
            val center = Offset(130f * k, 105f * k)
            fun arc(color: androidx.compose.ui.graphics.Color, radius: Float, sweep: Float, width: Float) {
                val r = radius * k
                drawArc(color, HeroGeometry.RING_START, sweep, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(width * k, cap = StrokeCap.Round))
            }
            arc(c.track, 100f, HeroGeometry.RING_SWEEP, 12f)
            val s = HeroGeometry.ringSpeedSweep(value, max)
            if (s > 0.5f) arc(c.acc, 100f, s, 12f)
            if (rpmSweep != null) {
                arc(c.track, 82f, HeroGeometry.RING_SWEEP, 8f)
                if (rpmSweep > 0.5f) arc(c.acc2, 82f, rpmSweep, 8f)
            }
            val end = Math.toRadians((HeroGeometry.RING_START + s).toDouble())
            drawCircle(c.text, 4.5f * k, Offset(center.x + cos(end).toFloat() * 100f * k, center.y + sin(end).toFloat() * 100f * k))
        }
        Column(Modifier.fillMaxWidth().padding(top = (56 * scale).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valueText, color = c.text, fontSize = (72 * scale).sp, fontWeight = NumWeight, letterSpacing = (-2).sp, lineHeight = (72 * scale).sp)
            Text(unitText.uppercase(), color = c.muted, fontSize = (12 * scale).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
            Text(
                text = if (rpm != null) stringResource(R.string.gauge_rpm, rpm.toInt()) else stringResource(R.string.gauge_rpm_none),
                color = if (rpm != null) c.acc2 else c.muted,
                fontSize = (12 * scale).sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Digital(c: Cockpit, value: Double, max: Int, valueText: String, unitText: String, scale: Float) {
    val segs = HeroGeometry.segments(value, max)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy((14 * scale).dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valueText, color = c.text, fontSize = (112 * scale).sp, fontWeight = NumWeight, letterSpacing = (-4).sp, lineHeight = (112 * scale).sp)
        Text(unitText.uppercase(), color = c.muted, fontSize = (14 * scale).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
        Row(Modifier.fillMaxWidth().height((34 * scale).dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            segs.forEach { s ->
                Box(
                    Modifier
                        .weight(1f)
                        .height((34 * scale * s.heightFraction).dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (s.lit) (if (s.warm) c.acc2 else c.acc) else c.track),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0, max / 4, max / 2, max * 3 / 4, max).forEach {
                Text(it.toString(), color = c.muted, fontSize = 10.sp)
            }
        }
    }
}

/** Telefon torpido üstüne konup ön cama yansıyınca doğru okunsun diye rakamlar AYNA görüntüsüyle çizilir. */
@Composable
private fun Hud(c: Cockpit, valueText: String, unitText: String, scale: Float) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.hudBg)
            .padding(vertical = (16 * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.gauge_hud_caption), color = HudCaption, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
        Column(Modifier.graphicsLayer { scaleX = -1f }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                valueText,
                style = TextStyle(
                    color = c.acc,
                    fontSize = (128 * scale).sp,
                    fontWeight = NumWeight,
                    letterSpacing = (-4).sp,
                    lineHeight = (128 * scale).sp,
                    shadow = Shadow(color = c.glow, blurRadius = 28f),
                ),
            )
            Text(unitText.uppercase(), color = c.acc, fontSize = (14 * scale).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp)
        }
    }
}

private fun Color2(c: Cockpit) = androidx.compose.ui.graphics.Color(0xFFB4BCCB)
