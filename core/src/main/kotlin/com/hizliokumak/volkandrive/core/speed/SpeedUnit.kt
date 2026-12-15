package com.hizliokumak.volkandrive.core.speed

import kotlin.math.roundToInt

/** Hız birimi. [gaugeMax] kadran ölçeğinin sonu, [tickStep] etiketli çentik aralığıdır. */
enum class SpeedUnit(val perMps: Double, val gaugeMax: Int, val tickStep: Int) {
    KMH(3.6, 240, 20),
    MPH(2.2369362920544, 150, 10),
    ;

    fun fromMps(mps: Float): Double = mps * perMps

    /** Ekranda gösterilen tam sayı. Negatif veya geçersiz değer 0 sayılır. */
    fun displayValue(mps: Float): Int {
        if (mps.isNaN() || mps < 0f) return 0
        return fromMps(mps).roundToInt()
    }
}
