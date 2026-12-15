package com.hizliokumak.volkandrive.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Bir yolculuk. Harita rotası (nokta listesi) SAKLANMAZ: yalnızca toplam mesafe, süre ve en yüksek hız.
 * [endedAtMs] null ise yolculuk sürüyor (veya uygulama kapanırken bitirilememiş; açılışta kapatılır).
 */
@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val distanceMeters: Double = 0.0,
    val maxSpeedMps: Float = 0f,
    @ColumnInfo(defaultValue = "0") val lastUpdateMs: Long = 0,
)
