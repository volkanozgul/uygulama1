package com.hizliokumak.volkandrive.ui

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hizliokumak.volkandrive.AppContainer
import com.hizliokumak.volkandrive.R
import com.hizliokumak.volkandrive.core.trip.TripFormat
import com.hizliokumak.volkandrive.core.vehicle.CsvBuilder
import com.hizliokumak.volkandrive.core.vehicle.FuelCalc
import com.hizliokumak.volkandrive.core.vehicle.FuelEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)

private suspend fun buildCsv(container: AppContainer): String {
    val trips = container.database.tripDao().getAll()
    val fuel = container.database.vehicleDao().getFuel()
    val maint = container.database.vehicleDao().getMaintenance()
    val sb = StringBuilder(CsvBuilder.BOM)
    fun section(name: String, header: List<String>, rows: List<List<String>>) {
        sb.append(CsvBuilder.field(name)).append("\r\n")
        sb.append(CsvBuilder.build(header, rows).removePrefix(CsvBuilder.BOM)).append("\r\n")
    }
    section(
        "Yolculuklar",
        listOf("Başlangıç", "Bitiş", "Mesafe (km)", "En yüksek hız (km/sa)"),
        trips.map {
            listOf(
                dateTime.format(Date(it.startedAtMs)),
                it.endedAtMs?.let { e -> dateTime.format(Date(e)) } ?: "",
                CsvBuilder.number(it.distanceMeters / 1000.0),
                CsvBuilder.number(it.maxSpeedMps * 3.6),
            )
        },
    )
    section(
        "Yakıt",
        listOf("Tarih", "Gösterge km", "Litre", "Tutar", "Depo dolu"),
        fuel.map {
            listOf(dateTime.format(Date(it.dateMs)), CsvBuilder.number(it.odometerKm, 0), CsvBuilder.number(it.liters), CsvBuilder.number(it.totalCost), if (it.fullTank) "evet" else "hayır")
        },
    )
    section(
        "Bakım",
        listOf("Kalem", "Aralık km", "Aralık gün", "Son yapılan km", "Son yapılan tarih"),
        maint.map {
            listOf(it.title, it.intervalKm.toString(), it.intervalDays.toString(), CsvBuilder.number(it.lastDoneKm, 0), dateTime.format(Date(it.lastDoneMs)))
        },
    )
    return sb.toString()
}

private suspend fun buildPdfLines(container: AppContainer): List<String> {
    val trips = container.database.tripDao().getAll()
    val fuel = container.database.vehicleDao().getFuel()
    val maint = container.database.vehicleDao().getMaintenance()
    val lines = ArrayList<String>()
    lines += "volkanhocam hizliokumak.com - Sürüş raporu"
    lines += "Oluşturulma: " + dateTime.format(Date())
    lines += ""
    val totalM = trips.sumOf { it.distanceMeters }
    lines += "YOLCULUKLAR: ${trips.size} kayıt, toplam ${TripFormat.distanceKm(totalM)} km"
    trips.take(60).forEach {
        lines += "  " + dateTime.format(Date(it.startedAtMs)) + "  " + TripFormat.distanceKm(it.distanceMeters) + " km"
    }
    if (trips.size > 60) lines += "  ... (tamamı için CSV dışa aktarın)"
    lines += ""
    val segs = FuelCalc.segments(fuel.map { FuelEntry(it.dateMs, it.odometerKm, it.liters, it.totalCost, it.fullTank) })
    val avg = FuelCalc.averageLPer100(segs)
    lines += "YAKIT: ${fuel.size} alım" + (avg?.let { ", ortalama " + CsvBuilder.number(it, 1) + " L/100 km" } ?: ", ortalama için yeterli veri yok")
    fuel.take(40).forEach {
        lines += "  " + dateTime.format(Date(it.dateMs)) + "  " + CsvBuilder.number(it.odometerKm, 0) + " km  " + CsvBuilder.number(it.liters) + " L  " + CsvBuilder.number(it.totalCost) + " TL"
    }
    lines += ""
    lines += "BAKIM: ${maint.size} kalem"
    maint.forEach { lines += "  " + it.title + " (her " + it.intervalKm + " km / " + it.intervalDays + " gün)" }
    return lines
}

private fun writePdf(context: Context, uri: android.net.Uri, lines: List<String>) {
    val doc = PdfDocument()
    val paint = Paint().apply { textSize = 11f }
    val pageW = 595
    val pageH = 842
    val perPage = 50
    val chunks = lines.chunked(perPage).ifEmpty { listOf(emptyList()) }
    chunks.forEachIndexed { i, chunk ->
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
        var y = 40f
        chunk.forEach {
            page.canvas.drawText(it.take(95), 40f, y, paint)
            y += 15f
        }
        doc.finishPage(page)
    }
    try {
        context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
    } finally {
        doc.close()
    }
}

@Composable
fun ReportsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    val okText = stringResource(R.string.reports_ok)
    val failText = stringResource(R.string.reports_fail)

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                withContext(Dispatchers.IO) {
                    val text = buildCsv(container)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } ?: error("stream")
                }
                okText
            } catch (e: Exception) { failText }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                withContext(Dispatchers.IO) { writePdf(context, uri, buildPdfLines(container)) }
                okText
            } catch (e: Exception) { failText }
        }
    }
    val stamp = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(R.string.reports_title, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.reports_note), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { csvLauncher.launch("surus-raporu-$stamp.csv") }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.reports_csv))
            }
            Button(onClick = { pdfLauncher.launch("surus-raporu-$stamp.pdf") }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.reports_pdf))
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
