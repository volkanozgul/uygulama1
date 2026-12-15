package com.hizliokumak.volkandrive.core.trip

/** Bir GPS noktası. [timeMs] tekdüze zamandır (elapsedRealtime). Hız bilinmiyorsa null. */
data class GpsPoint(
    val lat: Double,
    val lon: Double,
    val accuracyM: Float?,
    val speedMps: Float?,
    val timeMs: Long,
)

/**
 * GPS noktalarından yol mesafesini toplar. Amaç "gerçekçi km": gürültüyü sayma, ama yolu da uydurma.
 *  - doğruluğu kötü (> [maxAccuracyM]) veya bilinmeyen noktalar sayılmaz;
 *  - duruyorken (hız < [stationarySpeedMps]) mesafe eklenmez; ışıkta bekleyen araç km kazanmaz;
 *  - küçük adımlar ([minStepM], hız bilinmiyorsa doğruluk kadar) biriktirilir, atılmaz;
 *  - saniyede [sanityMaxSpeedMps]'den hızlı "atlamalar" GPS hatası sayılıp atılır;
 *  - [gapMs]'den uzun sinyal kopukluğunda (tünel) arada kalan yol EKLENMEZ: tahmin etmeyiz, yeniden başlarız.
 */
class TripAccumulator(
    private val maxAccuracyM: Float = 25f,
    private val minStepM: Double = 3.0,
    private val stationarySpeedMps: Float = 0.8f,
    private val sanityMaxSpeedMps: Float = 70f,
    private val gapMs: Long = 60_000L,
) {
    var distanceM: Double = 0.0
        private set
    var maxSpeedMps: Float = 0f
        private set

    private var anchor: GpsPoint? = null

    /** Mesafe arttıysa true. */
    fun add(p: GpsPoint): Boolean {
        val acc = p.accuracyM
        if (acc == null || acc.isNaN() || acc > maxAccuracyM) return false
        val speed = p.speedMps?.takeIf { !it.isNaN() && it >= 0f && it <= sanityMaxSpeedMps }

        val a = anchor
        if (a == null) {
            anchor = p
            return false
        }
        val dtMs = p.timeMs - a.timeMs
        if (dtMs <= 0L) return false
        if (dtMs > gapMs) {
            anchor = p
            return false
        }
        if (speed != null && speed < stationarySpeedMps) return false

        val d = GeoMath.distanceMeters(a.lat, a.lon, p.lat, p.lon)
        val threshold = if (speed == null) maxOf(minStepM, acc.toDouble()) else minStepM
        if (d < threshold) return false
        if (d / (dtMs / 1000.0) > sanityMaxSpeedMps) return false

        distanceM += d
        anchor = p
        if (speed != null && speed > maxSpeedMps) maxSpeedMps = speed
        return true
    }
}
