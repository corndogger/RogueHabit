package com.slatehabit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.local.entity.DailyLogEntity
import com.slatehabit.app.data.local.entity.DayStatusEntity
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import com.slatehabit.app.data.local.entity.WeightLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    // Categories
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    // Habit Templates
    @Query("SELECT * FROM habit_templates WHERE isActive = 1 ORDER BY listType ASC, dayOfWeek ASC, sortOrder ASC, id ASC")
    fun observeActiveTemplates(): Flow<List<HabitTemplateEntity>>

    @Query("SELECT * FROM habit_templates WHERE isActive = 1 AND (listType = 'DAILY' OR (listType = 'WEEKLY' AND dayOfWeek = :dayOfWeek)) ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveTemplatesForDay(dayOfWeek: Int): List<HabitTemplateEntity>

    @Query("SELECT * FROM habit_templates WHERE isActive = 1 AND listType = :listType AND dayOfWeek = :dayOfWeek ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveTemplatesByListAndDay(listType: HabitListType, dayOfWeek: Int): List<HabitTemplateEntity>

    @Query("SELECT COUNT(*) FROM habit_templates")
    suspend fun getTemplateCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<HabitTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: HabitTemplateEntity): Long

    @Update
    suspend fun updateTemplate(template: HabitTemplateEntity)

    @Update
    suspend fun updateTemplates(templates: List<HabitTemplateEntity>)

    @Query("UPDATE habit_templates SET isActive = 0 WHERE id = :templateId")
    suspend fun deactivateTemplate(templateId: Long)

    @Query("UPDATE habit_templates SET isActive = 0 WHERE categoryId = 1")
    suspend fun deactivateLegacyVigorTemplates()

    // Daily Logs
    @Query("SELECT * FROM daily_logs WHERE dateIso = :dateIso ORDER BY listTypeSnapshot ASC, id ASC")
    fun observeLogsForDate(dateIso: String): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE dateIso = :dateIso ORDER BY listTypeSnapshot ASC, id ASC")
    suspend fun getLogsForDateOnce(dateIso: String): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE dateIso BETWEEN :startDateIso AND :endDateIso ORDER BY dateIso ASC, id ASC")
    fun observeLogsBetweenDates(startDateIso: String, endDateIso: String): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY dateIso DESC, id ASC")
    fun observeAllLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE id = :logId LIMIT 1")
    suspend fun getLogById(logId: Long): DailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDailyLogsIgnore(logs: List<DailyLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity): Long

    @Query("UPDATE daily_logs SET isCompleted = :completed, completedAt = :completedAt WHERE id = :logId")
    suspend fun updateLogCompletion(logId: Long, completed: Boolean, completedAt: Long?)

    @Query("UPDATE daily_logs SET isCompleted = 1, completedAt = :completedAt WHERE dateIso = :dateIso AND categoryIdSnapshot = :vigorCategoryId AND isCompleted = 0")
    suspend fun completeVigorLogsForDate(dateIso: String, vigorCategoryId: Long = 1L, completedAt: Long)

    @Query("UPDATE daily_logs SET titleSnapshot = :title, categoryIdSnapshot = :categoryId WHERE dateIso = :todayIso AND templateId = :templateId")
    suspend fun syncTodayLogMetadata(todayIso: String, templateId: Long, title: String, categoryId: Long)

    @Query("DELETE FROM daily_logs WHERE dateIso = :todayIso AND templateId = :templateId AND isCompleted = 0")
    suspend fun removeUncompletedTodayLogForTemplate(todayIso: String, templateId: Long)

    @Query("DELETE FROM daily_logs WHERE dateIso = :dateIso AND categoryIdSnapshot = 1 AND isCompleted = 0")
    suspend fun deleteUncompletedVigorLogsForDate(dateIso: String)

    @Query("SELECT * FROM daily_logs WHERE dateIso = :dateIso AND categoryIdSnapshot = 1 LIMIT 1")
    suspend fun getVigorLogForDate(dateIso: String): DailyLogEntity?

    // Day Status (Confetti Celebration Guard)
    @Query("SELECT * FROM day_status WHERE dateIso = :dateIso LIMIT 1")
    fun observeDayStatus(dateIso: String): Flow<DayStatusEntity?>

    @Query("SELECT * FROM day_status")
    fun observeAllDayStatuses(): Flow<List<DayStatusEntity>>

    @Query("SELECT * FROM day_status")
    suspend fun getAllDayStatusesOnce(): List<DayStatusEntity>

    @Query("SELECT * FROM habit_templates ORDER BY id ASC")
    suspend fun getAllTemplatesOnce(): List<HabitTemplateEntity>

    @Query("SELECT * FROM daily_logs ORDER BY dateIso ASC, id ASC")
    suspend fun getAllLogsOnce(): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLogsReplace(logs: List<DailyLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDayStatuses(statuses: List<DayStatusEntity>)

    @Query("SELECT * FROM day_status WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getDayStatusOnce(dateIso: String): DayStatusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayStatus(status: DayStatusEntity)

    @Query("DELETE FROM daily_logs WHERE templateId = :templateId")
    suspend fun deleteLogsByTemplateId(templateId: Long)

    @Query("UPDATE habit_templates SET isActive = 0 WHERE LOWER(title) = 'fuel'")
    suspend fun deactivateLegacyFuelTemplates()

    // Weight Logs (30-day trend)
    @Query("SELECT * FROM weight_logs ORDER BY dateIso ASC")
    fun observeAllWeightLogs(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY dateIso ASC")
    suspend fun getAllWeightLogsOnce(): List<WeightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeightLog(log: WeightLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLogs(logs: List<WeightLogEntity>)
}
