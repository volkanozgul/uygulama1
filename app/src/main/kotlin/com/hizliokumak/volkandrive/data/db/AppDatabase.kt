package com.hizliokumak.volkandrive.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * DİKKAT: Şema değişince sürüm artırılır ve Migration YAZILIR.
 * fallbackToDestructiveMigration bilerek kullanılmıyor: kullanıcının km kayıtları sessizce silinmemeli.
 */
@Database(entities = [TripEntity::class, FuelEntity::class, MaintenanceEntity::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun vehicleDao(): VehicleDao

    companion object {
        /** Aşama 4: açık kalan yolculukları kapatabilmek için son güncelleme zamanı. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN lastUpdateMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Aşama 10: yakıt ve bakım tabloları (mevcut yolculuk verisine dokunulmaz). */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `fuel_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`dateMs` INTEGER NOT NULL, `odometerKm` REAL NOT NULL, `liters` REAL NOT NULL, " +
                        "`totalCost` REAL NOT NULL, `fullTank` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `maintenance_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `intervalKm` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, " +
                        "`lastDoneKm` REAL NOT NULL, `lastDoneMs` INTEGER NOT NULL)",
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "volkan.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
