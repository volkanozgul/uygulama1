package com.hizliokumak.volkandrive.ui.gauge

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hizliokumak.volkandrive.core.trip.TripFormat
import kotlin.math.max

/**
 * Basit çubuk grafik. [values] metre; en büyük değer sağ üstte "x,y km" olarak yazılır, böylece ölçek bellidir.
 * [labels] değerlerle aynı uzunlukta; boş string = etiket yok. [highlight] ayrı renkle çizilir.
 */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, highlight: Int?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().height(190.dp)) {
        val n = values.size
        if (n == 0) return@Canvas
        val labelStyle = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp)
        val labelBand = 18.dp.toPx()
        val chartH = size.height - labelBand
        val gap = 3.dp.toPx()
        val barW = (size.width - gap * (n - 1)) / n
        val realPeak = values.maxOrNull() ?: 0.0
        val peak = realPeak.coerceAtLeast(1.0)
        val topBand = 16.dp.toPx() // sağ üstteki ölçek yazısı için ayrılan bant
        val barArea = chartH - topBand

        drawLine(
            color = colors.surfaceVariant,
            start = Offset(0f, chartH),
            end = Offset(size.width, chartH),
            strokeWidth = 1.dp.toPx(),
        )

        values.forEachIndexed { i, v ->
            if (v > 0.0) {
                val h = max((v / peak * barArea).toFloat(), 2.dp.toPx())
                drawRoundRect(
                    color = if (i == highlight) colors.primary else colors.primary.copy(alpha = 0.55f),
                    topLeft = Offset(i * (barW + gap), chartH - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
            val text = labels.getOrNull(i).orEmpty()
            if (text.isNotEmpty()) {
                val layout = measurer.measure(text, labelStyle)
                val x = (i * (barW + gap) + barW / 2f - layout.size.width / 2f)
                    .coerceIn(0f, max(0f, size.width - layout.size.width))
                drawText(layout, topLeft = Offset(x, chartH + 3.dp.toPx()))
            }
        }

        if (realPeak > 0.0) {
            // En yüksek çubuğun tepesine kesikli çizgi + değer: ölçek tam olarak o çizgidir.
            val y = chartH - barArea
            drawLine(
                color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
            )
            val text = if (realPeak < 1000.0) "${realPeak.toInt()} m" else "${TripFormat.distanceKm(realPeak)} km"
            val peakText = measurer.measure(text, labelStyle)
            drawText(peakText, topLeft = Offset(size.width - peakText.size.width, y - peakText.size.height))
        }
    }
}
