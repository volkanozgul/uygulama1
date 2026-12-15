package com.hizliokumak.volkandrive.core.speed

/** Kadran geometrisi. Açılar Compose konumundadır: 0° = saat 3, saat yönünde artar. */
object GaugeMath {
    const val START_ANGLE = 150f
    const val SWEEP_ANGLE = 240f

    fun fraction(value: Double, max: Int): Float {
        if (max <= 0 || value.isNaN()) return 0f
        return (value / max).toFloat().coerceIn(0f, 1f)
    }

    fun angleDeg(fraction: Float): Float = START_ANGLE + SWEEP_ANGLE * fraction.coerceIn(0f, 1f)
}
