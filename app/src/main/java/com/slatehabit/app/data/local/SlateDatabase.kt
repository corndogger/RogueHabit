package com.slatehabit.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.slatehabit.app.data.local.dao.HabitDao
import com.slatehabit.app.data.local.dao.WorkoutDao
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.local.entity.DailyLogEntity
import com.slatehabit.app.data.local.entity.DayStatusEntity
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import com.slatehabit.app.data.local.entity.WorkoutLogEntity
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.local.entity.WeightLogEntity
import com.slatehabit.app.data.local.entity.WorkoutPlanEntity

@Database(
    entities = [
        CategoryEntity::class,
        HabitTemplateEntity::class,
        DailyLogEntity::class,
        DayStatusEntity::class,
        WorkoutPlanEntity::class,
        WorkoutMoveEntity::class,
        WorkoutLogEntity::class,
        WeightLogEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SlateDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: SlateDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_plans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `dayOfWeek` INTEGER NOT NULL,
                        `isRestDay` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_plans_dayOfWeek` ON `workout_plans` (`dayOfWeek`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_moves` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `planId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `targetSets` INTEGER NOT NULL,
                        `targetValue` INTEGER NOT NULL,
                        `restSeconds` INTEGER NOT NULL,
                        `weightLabel` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_moves_planId_sortOrder` ON `workout_moves` (`planId`, `sortOrder`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `planNameSnapshot` TEXT NOT NULL,
                        `moveNameSnapshot` TEXT NOT NULL,
                        `setNumber` INTEGER NOT NULL,
                        `achievedValue` INTEGER NOT NULL,
                        `weightLabel` TEXT NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_logs_dateIso` ON `workout_logs` (`dateIso`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_logs_moveNameSnapshot` ON `workout_logs` (`moveNameSnapshot`)"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `workout_plans` ADD COLUMN `repStepOffset` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `workout_plans` ADD COLUMN `setStepOffset` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `workout_moves` ADD COLUMN `blockType` TEXT NOT NULL DEFAULT 'MAIN'"
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `day_status` ADD COLUMN `isRecovery` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `workout_logs` ADD COLUMN `effortTag` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `day_status` ADD COLUMN `mobilityDone` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `day_status` ADD COLUMN `walkDone` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `day_status` ADD COLUMN `stretchDone` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `day_status` ADD COLUMN `mealsLogged` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `day_status` ADD COLUMN `proteinGramsLogged` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `weight_logs` (
                        `dateIso` TEXT NOT NULL,
                        `weightTenths` INTEGER NOT NULL,
                        `loggedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SlateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SlateDatabase::class.java,
                    "slate_habit.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
