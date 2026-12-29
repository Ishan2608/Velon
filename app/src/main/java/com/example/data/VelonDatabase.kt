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
        RoutineNoteDailyLogEntity::class,
        MotivationQuoteEntity::class,
        ProgressEntryEntity::class,
        SessionLogEntity::class,
        WorkoutFlowEntity::class,
        TrackedValueEntity::class,
        TrackedValueEntryEntity::class,
    ],
    version = 9,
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

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `routine_note_daily_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `noteId` INTEGER NOT NULL,
                        `routineId` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `counterValue` INTEGER NOT NULL DEFAULT 0,
                        `yesNoState` INTEGER NOT NULL DEFAULT 0,
                        `noteText` TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_routine_note_daily_logs_noteId_dateIso` ON `routine_note_daily_logs` (`noteId`, `dateIso`)"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tracked_values` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `unit` TEXT NOT NULL DEFAULT '',
                        `sortOrder` INTEGER NOT NULL DEFAULT 0,
                        `createdAtMillis` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tracked_value_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `valueId` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `numericValue` REAL NOT NULL,
                        `note` TEXT NOT NULL DEFAULT '',
                        `recordedAtMillis` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tracked_value_entries_valueId` ON `tracked_value_entries` (`valueId`)"
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE workout_flows ADD COLUMN breakBetweenWorkoutsSec INTEGER NOT NULL DEFAULT 30"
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
