package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Glyph { HOME, GAUGE, ROUTE, BARS, MORE, MIC, PLUG, FUEL, WRENCH, DOC, PREV, NEXT, PLAY, PAUSE, PALETTE }

/**
 * Küçük, tema rengini alan çizgi simgeleri (24x24 ızgarada). Ek simge kütüphanesi gerektirmez; çizim bilerek sade tutuldu.
 * Simgeler yalnızca süs içindir: erişilebilirlik adı, onları kullanan düğmede verilir.
 */
@Composable
fun GlyphIcon(glyph: Glyph, tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        val st = Stroke(width = 2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun o(x: Float, y: Float) = Offset(x * k, y * k)
        when (glyph) {
            Glyph.HOME -> drawPath(Path().apply {
                moveTo(4 * k, 11 * k); lineTo(12 * k, 4 * k); lineTo(20 * k, 11 * k)
                moveTo(6 * k, 10 * k); lineTo(6 * k, 20 * k); lineTo(18 * k, 20 * k); lineTo(18 * k, 10 * k)
            }, tint, style = st)
            Glyph.GAUGE -> {
                drawArc(tint, 150f, 240f, false, o(3f, 3f), Size(18 * k, 18 * k), style = st)
                drawLine(tint, o(12f, 13f), o(16.5f, 8.5f), strokeWidth = 2f * k, cap = StrokeCap.Round)
            }
            Glyph.ROUTE -> {
                drawCircle(tint, 2.4f * k, o(6f, 18f), style = st)
                drawCircle(tint, 2.4f * k, o(18f, 6f), style = st)
                drawPath(Path().apply {
                    moveTo(8.4f * k, 18f * k); lineTo(14f * k, 18f * k)
                    cubicTo(19f * k, 18f * k, 19f * k, 12f * k, 14f * k, 12f * k)
                    lineTo(10f * k, 12f * k)
                    cubicTo(5f * k, 12f * k, 5f * k, 6f * k, 10f * k, 6f * k)
                    lineTo(15.6f * k, 6f * k)
                }, tint, style = st)
            }
            Glyph.BARS -> {
                drawLine(tint, o(6f, 20f), o(6f, 12f), strokeWidth = 3.2f * k, cap = StrokeCap.Round)
                drawLine(tint, o(12f, 20f), o(12f, 5f), strokeWidth = 3.2f * k, cap = StrokeCap.Round)
                drawLine(tint, o(18f, 20f), o(18f, 9f), strokeWidth = 3.2f * k, cap = StrokeCap.Round)
            }
            Glyph.MORE -> listOf(6f, 12f, 18f).forEach { drawCircle(tint, 1.9f * k, o(it, 12f)) }
            Glyph.MIC -> {
                drawRoundRect(tint, o(9f, 3f), Size(6 * k, 11 * k), CornerRadius(3 * k), style = st)
                drawArc(tint, 0f, 180f, false, o(5.5f, 8f), Size(13 * k, 11 * k), style = st)
                drawLine(tint, o(12f, 19f), o(12f, 22f), strokeWidth = 2f * k, cap = StrokeCap.Round)
            }
            Glyph.PLUG -> {
                drawLine(tint, o(9f, 3f), o(9f, 8f), strokeWidth = 2f * k, cap = StrokeCap.Round)
                drawLine(tint, o(15f, 3f), o(15f, 8f), strokeWidth = 2f * k, cap = StrokeCap.Round)
                drawRoundRect(tint, o(6f, 8f), Size(12 * k, 6 * k), CornerRadius(2 * k), style = st)
                drawLine(tint, o(12f, 14f), o(12f, 21f), strokeWidth = 2f * k, cap = StrokeCap.Round)
            }
            Glyph.FUEL -> {
                drawRoundRect(tint, o(5f, 3f), Size(9 * k, 18 * k), CornerRadius(2 * k), style = st)
                drawLine(tint, o(5f, 10f), o(14f, 10f), strokeWidth = 2f * k)
                drawPath(Path().apply { moveTo(14f * k, 7f * k); lineTo(18f * k, 7f * k); lineTo(18f * k, 16f * k); lineTo(20f * k, 16f * k) }, tint, style = st)
            }
            Glyph.WRENCH -> {
                drawLine(tint, o(5f, 19f), o(13f, 11f), strokeWidth = 3f * k, cap = StrokeCap.Round)
                drawCircle(tint, 4.5f * k, o(15.5f, 8.5f), style = st)
            }
            Glyph.DOC -> {
                drawRoundRect(tint, o(5f, 3f), Size(14 * k, 18 * k), CornerRadius(2 * k), style = st)
                drawLine(tint, o(8.5f, 9f), o(15.5f, 9f), strokeWidth = 2f * k, cap = StrokeCap.Round)
                drawLine(tint, o(8.5f, 13f), o(15.5f, 13f), strokeWidth = 2f * k, cap = StrokeCap.Round)
                drawLine(tint, o(8.5f, 17f), o(12.5f, 17f), strokeWidth = 2f * k, cap = StrokeCap.Round)
            }
            Glyph.PREV -> media(tint, k, left = true)
            Glyph.NEXT -> media(tint, k, left = false)
            Glyph.PLAY -> drawPath(Path().apply { moveTo(8f * k, 5f * k); lineTo(19f * k, 12f * k); lineTo(8f * k, 19f * k); close() }, tint)
            Glyph.PAUSE -> {
                drawRoundRect(tint, o(6.5f, 5f), Size(4 * k, 14 * k), CornerRadius(1 * k))
                drawRoundRect(tint, o(13.5f, 5f), Size(4 * k, 14 * k), CornerRadius(1 * k))
            }
            Glyph.PALETTE -> {
                drawCircle(tint, 9f * k, o(12f, 12f), style = st)
                drawArc(tint, -90f, 180f, true, o(3f, 3f), Size(18 * k, 18 * k))
            }
        }
    }
}

private fun DrawScope.media(tint: Color, k: Float, left: Boolean) {
    if (left) {
        drawPath(Path().apply { moveTo(19f * k, 5f * k); lineTo(9f * k, 12f * k); lineTo(19f * k, 19f * k); close() }, tint)
        drawRoundRect(tint, Offset(5f * k, 5f * k), Size(2.6f * k, 14f * k), CornerRadius(1f * k))
    } else {
        drawPath(Path().apply { moveTo(5f * k, 5f * k); lineTo(15f * k, 12f * k); lineTo(5f * k, 19f * k); close() }, tint)
        drawRoundRect(tint, Offset(16.4f * k, 5f * k), Size(2.6f * k, 14f * k), CornerRadius(1f * k))
    }
}
