package com.example.altitude.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.altitude.data.model.HabitEntity
import com.example.altitude.data.model.ProjectEntity
import com.example.altitude.data.model.SeasonEntity
import com.example.altitude.data.model.StepEntity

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
                    .fallbackToDestructiveMigration(dropAllTables = true)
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

            if (dao.countHabits() == 0) {
                val today = PhotoStorage.todayIsoDate()
                dao.insertHabit(
                    HabitEntity(
                        title = "Feu de camp",
                        completedDatesJson = "[\"$today\"]",
                        recordStreak = 1,
                        sortOrder = 0
                    )
                )
            }

            if (dao.countProjects() > 0) return

            val p1 = dao.insertProject(
                ProjectEntity(
                    title = "Camp de base 2027",
                    description = "Poser les fondations de mon année avec clarté et sérénité.",
                    category = "Organisation",
                    colorHex = 0xFFFFC15E,
                    completedDate = "2027-01-12",
                    sortOrder = 0
                )
            )
            dao.insertSteps(
                listOf(
                    StepEntity(projectId = p1, title = "Définir 3 priorités majeures pour 2027", isCompleted = true, sortOrder = 0),
                    StepEntity(projectId = p1, title = "Désencombrer mon espace de travail", isCompleted = true, sortOrder = 1),
                    StepEntity(projectId = p1, title = "Planifier mes bilans trimestriels", isCompleted = true, sortOrder = 2)
                )
            )

            val p2 = dao.insertProject(
                ProjectEntity(
                    title = "Courir mon premier semi-marathon",
                    description = "Construire une endurance solide étape par étape.",
                    category = "Santé",
                    colorHex = 0xFF5CF2B8,
                    sortOrder = 1
                )
            )
            dao.insertSteps(
                listOf(
                    StepEntity(projectId = p2, title = "Valider un programme d'entraînement sur 12 semaines", isCompleted = true, sortOrder = 0),
                    StepEntity(projectId = p2, title = "Courir 10 km en moins d'une heure", isCompleted = true, sortOrder = 1),
                    StepEntity(projectId = p2, title = "Effectuer une sortie longue de 16 km", isCompleted = false, sortOrder = 2),
                    StepEntity(projectId = p2, title = "Franchir la ligne d'arrivée des 21,1 km", isCompleted = false, sortOrder = 3)
                )
            )

            val p3 = dao.insertProject(
                ProjectEntity(
                    title = "Lancer mon projet créatif",
                    description = "Passer de l'idée à un prototype partagé publiquement.",
                    category = "Créativité",
                    colorHex = 0xFF64D8FF,
                    sortOrder = 2
                )
            )
            dao.insertSteps(
                listOf(
                    StepEntity(projectId = p3, title = "Rédiger le concept et les maquettes", isCompleted = true, sortOrder = 0),
                    StepEntity(projectId = p3, title = "Construire une première version fonctionnelle", isCompleted = false, sortOrder = 1),
                    StepEntity(projectId = p3, title = "Recueillir les retours de 5 bêta-testeurs", isCompleted = false, sortOrder = 2),
                    StepEntity(projectId = p3, title = "Publier la version 1.0", isCompleted = false, sortOrder = 3)
                )
            )

            val p4 = dao.insertProject(
                ProjectEntity(
                    title = "Parler espagnol avec aisance",
                    description = "Apprendre chaque jour pour voyager librement.",
                    category = "Apprentissage",
                    colorHex = 0xFFC29BFF,
                    sortOrder = 3
                )
            )
            dao.insertSteps(
                listOf(
                    StepEntity(projectId = p4, title = "Atteindre 30 jours consécutifs de pratique", isCompleted = false, sortOrder = 0),
                    StepEntity(projectId = p4, title = "Lire un premier roman court en VO", isCompleted = false, sortOrder = 1),
                    StepEntity(projectId = p4, title = "Tenir une conversation de 20 minutes", isCompleted = false, sortOrder = 2)
                )
            )
        }
    }
}
