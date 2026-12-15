package com.hizliokumak.volkandrive.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Insert suspend fun insertFuel(e: FuelEntity): Long
    @Query("SELECT * FROM fuel_entries ORDER BY odometerKm DESC, dateMs DESC") fun observeFuel(): Flow<List<FuelEntity>>
    @Query("SELECT * FROM fuel_entries ORDER BY odometerKm DESC, dateMs DESC") suspend fun getFuel(): List<FuelEntity>
    @Query("DELETE FROM fuel_entries WHERE id = :id") suspend fun deleteFuel(id: Long)

    @Insert suspend fun insertMaintenance(m: MaintenanceEntity): Long
    @Update suspend fun updateMaintenance(m: MaintenanceEntity)
    @Query("SELECT * FROM maintenance_items ORDER BY title") fun observeMaintenance(): Flow<List<MaintenanceEntity>>
    @Query("SELECT * FROM maintenance_items ORDER BY title") suspend fun getMaintenance(): List<MaintenanceEntity>
    @Query("DELETE FROM maintenance_items WHERE id = :id") suspend fun deleteMaintenance(id: Long)
}
