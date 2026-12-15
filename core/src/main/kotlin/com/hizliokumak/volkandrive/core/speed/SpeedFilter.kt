package com.hizliokumak.volkandrive.core.speed

/**
 * GPS'ten gelen ham bir hız örneği. [timeMs] saat bağımsız, tekdüze bir zamandır (elapsedRealtime).
 * [speedMps] cihaz hız bilgisi vermiyorsa NaN olmalıdır; hız uydurulmaz ve konumdan türetilmez.
 */
data class SpeedSample(val speedMps: Float, val speedAccuracyMps: Float?, val timeMs: Long)

/**
 * Hız göstergesini sakinleştirir ama gerçeği değiştirmez:
 *  - güvenilmez örnekleri (NaN, negatif, doğruluğu kötü) REDDEDER (null döner); eski değer gösterilmez.
 *  - duran araçtaki GPS titreşimini ölü bölgeyle sıfıra indirir.
 *  - üstel yumuşatma uygular.
 */
class SpeedFilter(
    private val alpha: Float = 0.6f,
    private val deadbandMps: Float = 0.5f,
    private val maxAccuracyMps: Float = 3f,
) {
    private var smoothed: Float? = null

    /** Gösterilecek hız (m/s) veya örnek güvenilmezse null. */
    fun accept(sample: SpeedSample): Float? {
        val v = sample.speedMps
        if (v.isNaN() || v < 0f) return null
        val acc = sample.speedAccuracyMps
        if (acc != null && acc > maxAccuracyMps) return null
        val prev = smoothed
        val next = if (prev == null) v else prev + alpha * (v - prev)
        smoothed = next
        return if (next < deadbandMps) 0f else next
    }

    fun reset() {
        smoothed = null
    }

    companion object {
        /** Son örnekten beri [timeoutMs] geçtiyse sinyal bayatlamıştır. */
        fun isStale(lastFixMs: Long, nowMs: Long, timeoutMs: Long): Boolean = nowMs - lastFixMs > timeoutMs
    }
}
