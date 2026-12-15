package com.hizliokumak.volkandrive.core.style

/** Gösterge çizimlerinin saf geometrisi (Compose'dan bağımsız, test edilebilir). Açılar: 0° = saat 3, saat yönünde artar. */
object HeroGeometry {
    const val DIAL_START = 150f
    const val DIAL_SWEEP = 240f
    const val RING_START = 135f
    const val RING_SWEEP = 270f

    data class Tick(val angleDeg: Float, val major: Boolean, val lit: Boolean, val label: String?)

    data class Segment(val heightFraction: Float, val lit: Boolean, val warm: Boolean)

    private fun frac(value: Double, max: Double): Float =
        if (max <= 0.0 || value.isNaN()) 0f else (value / max).toFloat().coerceIn(0f, 1f)

    /** Kadran çentikleri: her 10 birimde bir; her 4. çentik (40'ın katları) uzun ve etiketli. */
    fun dialTicks(value: Double, max: Int = 240, step: Int = 10, majorEvery: Int = 4): List<Tick> {
        val count = max / step
        return (0..count).map { i ->
            val v = i * step
            val major = i % majorEvery == 0
            Tick(
                angleDeg = DIAL_START + DIAL_SWEEP * v / max,
                major = major,
                lit = v <= value,
                label = if (major) v.toString() else null,
            )
        }
    }

    fun dialSweep(value: Double, max: Int = 240): Float = DIAL_SWEEP * frac(value, max.toDouble())

    fun ringSpeedSweep(value: Double, max: Int = 240): Float = RING_SWEEP * frac(value, max.toDouble())

    /** Devir yoksa (OBD bağlı değil) null: iç halka çizilmez, değer uydurulmaz. */
    fun ringRpmSweep(rpm: Double?, max: Int = 8000): Float? = rpm?.let { RING_SWEEP * frac(it, max.toDouble()) }

    /** LED çubuk: [count] parça, yükseklik soldan sağa artar, son %28'i "sıcak" renkte. */
    fun segments(value: Double, max: Int = 240, count: Int = 30): List<Segment> =
        (0 until count).map { i ->
            Segment(
                heightFraction = (12 + i * 0.75f) / 34f,
                lit = (i + 1).toDouble() / count * max <= value + max / 60.0,
                warm = i > count * 0.72,
            )
        }
}
