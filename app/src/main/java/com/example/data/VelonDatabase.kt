package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RoutineEntity::class,
        WorkoutEntity::class,
        RoundEntity::class,
        ExerciseEntity::class,
        SoloActivityEntity::class,
        RoutineNoteEntity::class,
        MotivationQuoteEntity::class,
        ProgressEntryEntity::class,
        SessionLogEntity::class,
        WorkoutFlowEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class VelonDatabase : RoomDatabase() {
    abstract fun velonDao(): VelonDao

    companion object {
        @Volatile
        private var instance: VelonDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE solo_activities ADD COLUMN musicTracksJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE solo_activities ADD COLUMN loopMusic INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE solo_activities ADD COLUMN reminderTime TEXT NOT NULL DEFAULT '07:30'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routines ADD COLUMN startDateIso TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workouts ADD COLUMN routineSortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE workouts SET routineSortOrder = sortOrder")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN tag TEXT NOT NULL DEFAULT 'Main'")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN workoutId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN isManualEntry INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN countedForGoal INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_flows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `routineId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `workoutIdsCsv` TEXT NOT NULL,
                        `assignedDaysCsv` TEXT NOT NULL,
                        `reminderTime` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): VelonDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VelonDatabase::class.java,
                    "velon.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
