package com.hizliokumak.volkandrive.core.obd

/** Desteklenen OBD-II (mod 01) parametreleri. [hex] iki haneli PID, [dataBytes] yanıttaki veri bayt sayısı. */
enum class ObdPid(val hex: String, val dataBytes: Int, val unit: String) {
    ENGINE_LOAD("04", 1, "%"),
    COOLANT_TEMP("05", 1, "°C"),
    RPM("0C", 2, "dev/dk"),
    SPEED("0D", 1, "km/s"),
    INTAKE_TEMP("0F", 1, "°C"),
    THROTTLE("11", 1, "%"),
    FUEL_LEVEL("2F", 1, "%"),
    ;

    /** İstek metni, örn. "010C". */
    val request: String get() = "01$hex"

    fun compute(b: IntArray): Double = when (this) {
        ENGINE_LOAD, THROTTLE, FUEL_LEVEL -> b[0] * 100.0 / 255.0
        COOLANT_TEMP, INTAKE_TEMP -> b[0] - 40.0
        RPM -> (b[0] * 256 + b[1]) / 4.0
        SPEED -> b[0].toDouble()
    }
}

sealed interface ObdReading {
    data class Value(val value: Double) : ObdReading

    /** Araç bu parametreyi vermiyor ("NO DATA"). Değer UYDURULMAZ. */
    data object NoData : ObdReading

    data class Error(val message: String) : ObdReading
}

/**
 * ELM327 yanıtlarını çözer. Saf fonksiyonlardır: Bluetooth'a dokunmaz, bu yüzden bilgisayarda test edilebilir.
 */
object ObdParser {
    private val ERROR_MARKERS = listOf("UNABLETOCONNECT", "BUSINIT", "CANERROR", "BUSBUSY", "BUFFERFULL", "STOPPED", "ERROR")

    /** Boşluk, satır sonu, ">" istemi ve "SEARCHING..." gürültüsünü atar; büyük harfe çevirir. */
    fun clean(raw: String): String =
        raw.uppercase().replace("SEARCHING...", "").filter { it.isLetterOrDigit() || it == '?' }

    fun parse(pid: ObdPid, raw: String): ObdReading {
        val c = clean(raw)
        if (c.isEmpty()) return ObdReading.Error("Boş yanıt")
        if (c.contains("NODATA")) return ObdReading.NoData
        ERROR_MARKERS.firstOrNull { c.contains(it) }?.let { return ObdReading.Error(it) }
        if (c.contains("?")) return ObdReading.Error("Komut anlaşılmadı")

        val marker = "41" + pid.hex
        val at = c.indexOf(marker)
        if (at < 0) return ObdReading.Error("Beklenmeyen yanıt")
        val dataStart = at + marker.length
        val needed = pid.dataBytes * 2
        if (c.length < dataStart + needed) return ObdReading.Error("Eksik yanıt")
        val bytes = IntArray(pid.dataBytes) { i ->
            c.substring(dataStart + i * 2, dataStart + i * 2 + 2).toIntOrNull(16)
                ?: return ObdReading.Error("Geçersiz veri")
        }
        return ObdReading.Value(pid.compute(bytes))
    }

    /**
     * "0100" yanıtından araçın desteklediği PID'ler (01..20). Yanıt çözülemezse boş küme: hiçbir şey
     * "destekleniyor" varsayılmaz.
     */
    fun supportedPids(raw: String): Set<String> {
        val c = clean(raw)
        val at = c.indexOf("4100")
        if (at < 0 || c.length < at + 4 + 8) return emptySet()
        val hex = c.substring(at + 4, at + 12)
        val mask = hex.toLongOrNull(16) ?: return emptySet()
        val out = HashSet<String>()
        for (i in 0 until 32) {
            if ((mask shr (31 - i)) and 1L == 1L) out += String.format("%02X", i + 1)
        }
        return out
    }
}
