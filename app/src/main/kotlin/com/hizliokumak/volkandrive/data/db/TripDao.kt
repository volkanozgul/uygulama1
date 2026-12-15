package com.hizliokumak.volkandrive.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Insert
    suspend fun insert(trip: TripEntity): Long

    @Update
    suspend fun update(trip: TripEntity)

    @Query("SELECT * FROM trips ORDER BY startedAtMs DESC")
    fun observeAll(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips ORDER BY startedAtMs DESC")
    suspend fun getAll(): List<TripEntity>

    @Query("SELECT COUNT(*) FROM trips")
    fun observeCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(distanceMeters), 0.0) FROM trips WHERE startedAtMs >= :fromMs AND startedAtMs < :toMs")
    fun observeDistanceBetween(fromMs: Long, toMs: Long): Flow<Double>

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Uygulama çökmesi/zorla kapanma yüzünden açık kalmış yolculukları son bilinen anda kapatır (yalnızca bu işlem başlamadan ÖNCE başlayanlar). */
    @Query(
        "UPDATE trips SET endedAtMs = CASE WHEN lastUpdateMs > 0 THEN lastUpdateMs ELSE startedAtMs END " +
            "WHERE endedAtMs IS NULL AND startedAtMs < :beforeMs",
    )
    suspend fun closeOrphans(beforeMs: Long)
}
