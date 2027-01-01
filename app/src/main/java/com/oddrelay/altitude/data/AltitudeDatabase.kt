package com.oddrelay.altitude.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.oddrelay.altitude.data.model.HabitEntity
import com.oddrelay.altitude.data.model.ProjectEntity
import com.oddrelay.altitude.data.model.SeasonEntity
import com.oddrelay.altitude.data.model.StepEntity

@Database(
    entities = [ProjectEntity::class, StepEntity::class, HabitEntity::class, SeasonEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AltitudeDatabase : RoomDatabase() {
    abstract fun altitudeDao(): AltitudeDao

    companion object {
        @Volatile
        private var INSTANCE: AltitudeDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `seasons` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `archivedAt` TEXT,
                        `finalAltitudeMeters` INTEGER,
                        `completedCampsCount` INTEGER NOT NULL,
                        `totalProjectsCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO `seasons` (`id`, `name`, `isActive`, `archivedAt`, `finalAltitudeMeters`, `completedCampsCount`, `totalProjectsCount`, `createdAt`) " +
                        "VALUES (1, 'Expédition 2027', 1, NULL, NULL, 0, 0, ${System.currentTimeMillis()})"
                )
                db.execSQL("ALTER TABLE `projects` ADD COLUMN `seasonId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `steps` ADD COLUMN `weight` INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `projects` ADD COLUMN `flagType` TEXT NOT NULL DEFAULT 'GOLD'")
            }
        }

        fun getInstance(context: Context): AltitudeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AltitudeDatabase::class.java,
                    "altitude_2027.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .build().also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: AltitudeDao) {
            if (dao.countSeasons() == 0) {
                dao.insertSeason(
                    SeasonEntity(
                        id = 1L,
                        name = "Expédition 2027",
                        isActive = true
                    )
                )
            }
        }
    }
}

