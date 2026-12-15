package com.hizliokumak.volkandrive.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.hizliokumak.volkandrive.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScreenHeader(titleRes: Int, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.speed_back)) }
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
    }
}

/** Kullanıcının yazdığı sayıyı ("12,5" veya "12.5") okur; geçersizse null. */
fun parseNumber(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

fun fmt1(d: Double): String = String.format(Locale.forLanguageTag("tr-TR"), "%.1f", d)
fun fmt2(d: Double): String = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", d)
fun fmt0(d: Double): String = String.format(Locale.forLanguageTag("tr-TR"), "%.0f", d)
fun dateText(ms: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.forLanguageTag("tr-TR")).format(Date(ms))
