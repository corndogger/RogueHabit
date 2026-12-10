package com.slatehabit.app.data.repository

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.slatehabit.app.data.local.dao.HabitDao
import com.slatehabit.app.data.local.dao.WorkoutDao
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.local.entity.DailyLogEntity
import com.slatehabit.app.data.local.entity.DayStatusEntity
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import com.slatehabit.app.data.local.entity.WeightLogEntity
import com.slatehabit.app.data.local.entity.WorkoutLogEntity
import com.slatehabit.app.data.local.entity.WorkoutMode
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.local.entity.WorkoutPlanEntity
import com.slatehabit.app.data.preferences.ThemePreferencesRepository
import com.slatehabit.app.widget.PulseWidget
import com.slatehabit.app.widget.TasksWidget
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DisplayTaskItem(
    val id: Long,
    val templateId: Long,
    val dateIso: String,
    val title: String,
    val categoryId: Long,
    val categoryName: String,
    val categoryColorHex: Long,
    val listType: HabitListType,
    val isCompleted: Boolean,
    val isFuturePreview: Boolean,
    val linkedWorkoutBadge: String? = null
)

class HabitRepository(
    private val appContext: Context,
    private val habitDao: HabitDao,
    private val themeRepository: ThemePreferencesRepository,
    private val workoutDao: WorkoutDao? = null
) {
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun observeCategories(): Flow<List<CategoryEntity>> = habitDao.observeCategories()

    fun observeActiveTemplates(): Flow<List<HabitTemplateEntity>> = habitDao.observeActiveTemplates()

    fun observeLogsForDate(dateIso: String): Flow<List<DailyLogEntity>> = habitDao.observeLogsForDate(dateIso)

    fun observeLogsBetweenDates(startDateIso: String, endDateIso: String): Flow<List<DailyLogEntity>> =
        habitDao.observeLogsBetweenDates(startDateIso, endDateIso)

    fun observeAllLogs(): Flow<List<DailyLogEntity>> = habitDao.observeAllLogs()

    fun observeDayStatus(dateIso: String): Flow<DayStatusEntity?> = habitDao.observeDayStatus(dateIso)

    fun observeAllDayStatuses(): Flow<List<DayStatusEntity>> = habitDao.observeAllDayStatuses()

    fun observeWeightLogs(): Flow<List<WeightLogEntity>> = habitDao.observeAllWeightLogs()

    suspend fun logWeightCheckIn(dateIso: String, weightTenths: Int) {
        val safeTenths = weightTenths.coerceIn(700, 5000)
        habitDao.upsertWeightLog(
            WeightLogEntity(
                dateIso = dateIso,
                weightTenths = safeTenths,
                loggedAt = System.currentTimeMillis()
            )
        )
        themeRepository.updateBodyWeightTenths(safeTenths)
    }

    suspend fun toggleRecoveryChecklistItem(dateIso: String, itemKey: String) {
        val current = habitDao.getDayStatusOnce(dateIso) ?: DayStatusEntity(dateIso = dateIso)
        val updated = when (itemKey.uppercase()) {
            "MOBILITY" -> current.copy(mobilityDone = !current.mobilityDone)
            "WALK" -> current.copy(walkDone = !current.walkDone)
            "STRETCH" -> current.copy(stretchDone = !current.stretchDone)
            else -> current
        }
        habitDao.upsertDayStatus(updated)
    }

    suspend fun toggleRecoveryDay(dateIso: String) {
        val current = habitDao.getDayStatusOnce(dateIso)
        val updated = if (current != null) {
            current.copy(isRecovery = !current.isRecovery)
        } else {
            DayStatusEntity(dateIso = dateIso, celebrated = false, isRecovery = true)
        }
        habitDao.upsertDayStatus(updated)
    }

    suspend fun saveSessionEffortTag(dateIso: String, planName: String, effortTag: String) {
        workoutDao?.updateEffortTagForSession(dateIso, planName, effortTag)
    }

    fun observeWorkoutPlans(): Flow<List<WorkoutPlanEntity>>? = workoutDao?.observeAllPlans()

    fun observeWorkoutMoves(): Flow<List<WorkoutMoveEntity>>? = workoutDao?.observeAllMoves()

    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>? = workoutDao?.observeAllWorkoutLogs()

    suspend fun seedDefaultsIfNeeded() {
        val existingCategories = habitDao.getCategoriesOnce()
        if (existingCategories.isEmpty()) {
            val defaults = CategoryEntity.defaultCategories()
            habitDao.insertCategories(defaults)
            defaults.forEach { cat ->
                themeRepository.updateCategoryColor(cat.id, cat.colorHex)
            }
        }
        val templateCount = habitDao.getTemplateCount()
        if (templateCount == 0) {
            habitDao.insertTemplates(
                HabitTemplateEntity.defaultTemplates().filter { it.categoryId != 1L }
            )
        } else {
            // Non-destructive cleanup of legacy VIGOR templates and any auto-generated Fuel habit entries
            habitDao.deactivateLegacyVigorTemplates()
        }
        habitDao.deactivateLegacyFuelTemplates()
        habitDao.deleteLogsByTemplateId(LEGACY_FUEL_TEMPLATE_ID)
        if (workoutDao != null && workoutDao.getPlanCount() == 0) {
            workoutDao.insertPlans(WorkoutPlanEntity.defaultPlans())
            workoutDao.insertMoves(WorkoutMoveEntity.defaultMoves())
        }
        ensureSnapshotForDate(LocalDate.now())
    }

    suspend fun ensureSnapshotForDate(date: LocalDate) {
        val today = LocalDate.now()
        if (date.isAfter(today)) return

        val dateIso = date.format(isoFormatter)
        val dayOfWeek = date.dayOfWeek.value // 1 (Mon) .. 7 (Sun)
        val activeTemplates = habitDao.getActiveTemplatesForDay(dayOfWeek)
            .filter { it.categoryId != 1L }

        if (activeTemplates.isNotEmpty()) {
            val newLogs = activeTemplates.map { template ->
                DailyLogEntity(
                    dateIso = dateIso,
                    templateId = template.id,
                    titleSnapshot = template.title,
                    categoryIdSnapshot = template.categoryId,
                    listTypeSnapshot = template.listType,
                    isCompleted = false,
                    completedAt = null
                )
            }
            habitDao.insertDailyLogsIgnore(newLogs)
        }

        // Dynamically sync the single VIGOR workout row for TODAY (no Fuel habit injection)
        if (date == today && workoutDao != null) {
            syncVigorHabitForDate(date)
        }
    }

    suspend fun syncVigorHabitForDate(date: LocalDate) {
        val wDao = workoutDao ?: return
        val dateIso = date.format(isoFormatter)
        val plan = wDao.getAllPlansOnce().firstOrNull { it.dayOfWeek == date.dayOfWeek.value }
        val existingVigor = habitDao.getVigorLogForDate(dateIso)

        if (plan == null || plan.isRestDay) {
            // Scheduled Rest Day: suppress uncompleted VIGOR workout rows so denominator decrements cleanly
            habitDao.deleteUncompletedVigorLogsForDate(dateIso)
        } else {
            val singleWordSplit = toSingleWordSplit(plan.name)
            if (existingVigor == null) {
                habitDao.insertDailyLogsIgnore(
                    listOf(
                        DailyLogEntity(
                            dateIso = dateIso,
                            templateId = SYNCED_WORKOUT_TEMPLATE_ID,
                            titleSnapshot = singleWordSplit,
                            categoryIdSnapshot = 1L,
                            listTypeSnapshot = HabitListType.WEEKLY,
                            isCompleted = false,
                            completedAt = null
                        )
                    )
                )
            } else if (!existingVigor.isCompleted && existingVigor.titleSnapshot != singleWordSplit) {
                habitDao.upsertDailyLog(existingVigor.copy(titleSnapshot = singleWordSplit))
            }
        }
    }

    suspend fun toggleTaskCompletion(logId: Long): Boolean {
        val log = habitDao.getLogById(logId) ?: return false
        val todayIso = LocalDate.now().format(isoFormatter)
        val logDate = LocalDate.parse(log.dateIso, isoFormatter)
        if (logDate.isAfter(LocalDate.now())) return false

        val newCompleted = !log.isCompleted
        val timestamp = if (newCompleted) System.currentTimeMillis() else null
        habitDao.updateLogCompletion(logId = logId, completed = newCompleted, completedAt = timestamp)

        val shouldCelebrate = if (log.dateIso == todayIso && newCompleted) {
            checkAndMarkTodayCelebration(todayIso)
        } else {
            false
        }

        refreshWidgets()
        return shouldCelebrate
    }

    /**
     * Completes today's Vigor task(s) automatically when the final set of today's workout finishes.
     * Returns true if completing Vigor finished the final remaining task for today (triggering confetti).
     */
    suspend fun completeTodayVigorTasksFromWorkout(): Boolean {
        val today = LocalDate.now()
        val todayIso = today.format(isoFormatter)
        ensureSnapshotForDate(today)
        val existingVigor = habitDao.getVigorLogForDate(todayIso)
        val nowMs = System.currentTimeMillis()
        if (existingVigor != null) {
            habitDao.completeVigorLogsForDate(
                dateIso = todayIso,
                vigorCategoryId = 1L,
                completedAt = nowMs
            )
        } else {
            // Rest Day bonus workout completed via TRAIN: append a completed "Bonus" row
            habitDao.upsertDailyLog(
                DailyLogEntity(
                    dateIso = todayIso,
                    templateId = SYNCED_WORKOUT_TEMPLATE_ID,
                    titleSnapshot = "Bonus",
                    categoryIdSnapshot = 1L,
                    listTypeSnapshot = HabitListType.WEEKLY,
                    isCompleted = true,
                    completedAt = nowMs
                )
            )
        }
        val shouldCelebrate = checkAndMarkTodayCelebration(todayIso)
        refreshWidgets()
        return shouldCelebrate
    }

    private suspend fun checkAndMarkTodayCelebration(todayIso: String): Boolean {
        val todayLogs = habitDao.getLogsForDateOnce(todayIso)
        val allCompleted = todayLogs.isNotEmpty() && todayLogs.all { it.isCompleted }
        if (allCompleted) {
            val status = habitDao.getDayStatusOnce(todayIso)
            if (status?.celebrated != true) {
                val updated = (status ?: DayStatusEntity(dateIso = todayIso)).copy(celebrated = true)
                habitDao.upsertDayStatus(updated)
                return true
            }
        }
        return false
    }

    suspend fun addTemplate(
        title: String,
        categoryId: Long,
        listType: HabitListType,
        dayOfWeek: Int
    ) {
        val targetDay = if (listType == HabitListType.DAILY) 0 else dayOfWeek
        val existing = habitDao.getActiveTemplatesByListAndDay(listType, targetDay)
        val nextSort = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val sanitizedTitle = sanitizeTwoWordLabel(title)
        val template = HabitTemplateEntity(
            title = sanitizedTitle,
            categoryId = categoryId,
            listType = listType,
            dayOfWeek = targetDay,
            sortOrder = nextSort,
            isActive = true
        )
        habitDao.insertTemplate(template)

        val today = LocalDate.now()
        if (listType == HabitListType.DAILY || today.dayOfWeek.value == targetDay) {
            ensureSnapshotForDate(today)
            refreshWidgets()
        }
    }

    suspend fun updateTemplate(template: HabitTemplateEntity, newTitle: String, newCategoryId: Long) {
        val sanitizedTitle = sanitizeTwoWordLabel(newTitle)
        val updated = template.copy(title = sanitizedTitle, categoryId = newCategoryId)
        habitDao.updateTemplate(updated)

        val todayIso = LocalDate.now().format(isoFormatter)
        habitDao.syncTodayLogMetadata(
            todayIso = todayIso,
            templateId = template.id,
            title = sanitizedTitle,
            categoryId = newCategoryId
        )
        refreshWidgets()
    }

    suspend fun moveTemplateOrder(template: HabitTemplateEntity, moveUp: Boolean) {
        val list = habitDao.getActiveTemplatesByListAndDay(template.listType, template.dayOfWeek)
            .toMutableList()
        val index = list.indexOfFirst { it.id == template.id }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in list.indices) return

        val item = list.removeAt(index)
        list.add(targetIndex, item)
        val reindexed = list.mapIndexed { idx, t -> t.copy(sortOrder = idx) }
        habitDao.updateTemplates(reindexed)
        refreshWidgets()
    }

    suspend fun deleteTemplate(template: HabitTemplateEntity) {
        habitDao.deactivateTemplate(template.id)
        val todayIso = LocalDate.now().format(isoFormatter)
        habitDao.removeUncompletedTodayLogForTemplate(todayIso = todayIso, templateId = template.id)
        refreshWidgets()
    }

    suspend fun saveCategory(id: Long?, name: String, colorHex: Long) {
        val cleanName = sanitizeTwoWordLabel(name)
        val category = CategoryEntity(
            id = id ?: 0L,
            name = cleanName,
            colorHex = colorHex
        )
        val savedId = habitDao.upsertCategory(category)
        val actualId = if (id != null && id > 0L) id else savedId
        themeRepository.updateCategoryColor(actualId, colorHex)
        refreshWidgets()
    }

    // Workout Module Operations
    suspend fun updateWorkoutPlan(plan: WorkoutPlanEntity, newName: String, isRestDay: Boolean) {
        val wDao = workoutDao ?: return
        val cleanName = if (isRestDay) "Rest" else toSingleWordSplit(newName)
        wDao.updatePlan(plan.copy(name = cleanName, isRestDay = isRestDay))
        habitDao.deactivateLegacyVigorTemplates()
        syncVigorHabitForDate(LocalDate.now())
        refreshWidgets()
    }

    suspend fun updateWorkoutPlanScale(plan: WorkoutPlanEntity, repStepOffset: Int, setStepOffset: Int) {
        val wDao = workoutDao ?: return
        wDao.updatePlan(
            plan.copy(
                repStepOffset = repStepOffset.coerceIn(-10, 20),
                setStepOffset = setStepOffset.coerceIn(-4, 6)
            )
        )
    }

    suspend fun addWorkoutMove(
        planId: Long,
        name: String,
        mode: WorkoutMode,
        targetSets: Int,
        targetValue: Int,
        restSeconds: Int,
        weightLabel: String,
        blockType: String = "MAIN"
    ) {
        val wDao = workoutDao ?: return
        val existing = wDao.getMovesForPlanOnce(planId)
        val nextSort = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val move = WorkoutMoveEntity(
            planId = planId,
            name = sanitizeTwoWordLabel(name),
            mode = mode,
            targetSets = targetSets.coerceIn(1, 20),
            targetValue = targetValue.coerceIn(1, 600),
            restSeconds = restSeconds.coerceIn(10, 600),
            weightLabel = sanitizeTwoWordLabel(weightLabel).ifBlank { "BW" },
            sortOrder = nextSort,
            blockType = if (blockType.equals("FINISHER", ignoreCase = true)) "FINISHER" else "MAIN"
        )
        wDao.insertMove(move)
    }

    suspend fun updateWorkoutMove(
        move: WorkoutMoveEntity,
        name: String,
        mode: WorkoutMode,
        targetSets: Int,
        targetValue: Int,
        restSeconds: Int,
        weightLabel: String,
        blockType: String = move.blockType
    ) {
        val wDao = workoutDao ?: return
        wDao.updateMove(
            move.copy(
                name = sanitizeTwoWordLabel(name),
                mode = mode,
                targetSets = targetSets.coerceIn(1, 20),
                targetValue = targetValue.coerceIn(1, 600),
                restSeconds = restSeconds.coerceIn(10, 600),
                weightLabel = sanitizeTwoWordLabel(weightLabel).ifBlank { "BW" },
                blockType = if (blockType.equals("FINISHER", ignoreCase = true)) "FINISHER" else "MAIN"
            )
        )
    }

    /**
     * Applies a clean, cohesive weekly split preset (UPPER_LOWER, PPL, or FULL_BODY)
     * with structured MAIN + FINISHER blocks (weaving Core/Cardio into finishers instead of filler days).
     */
    suspend fun applyWorkoutSplitPreset(presetKey: String) {
        val wDao = workoutDao ?: return
        val plans = wDao.getAllPlansOnce().associateBy { it.dayOfWeek }

        data class DayPreset(
            val name: String,
            val isRest: Boolean,
            val moves: List<WorkoutMoveEntity>
        )

        fun m(planId: Long, idx: Int, name: String, mode: WorkoutMode, sets: Int, value: Int, rest: Int, block: String): WorkoutMoveEntity =
            WorkoutMoveEntity(
                planId = planId,
                name = name,
                mode = mode,
                targetSets = sets,
                targetValue = value,
                restSeconds = rest,
                weightLabel = "BW",
                sortOrder = idx,
                blockType = block
            )

        val schedule: Map<Int, DayPreset> = when (presetKey) {
            "UPPER_LOWER" -> mapOf(
                1 to DayPreset("Upper", false, listOf(
                    m(plans[1]?.id ?: 1L, 0, "Pushups", WorkoutMode.REPS, 4, 20, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 1, "Pullups", WorkoutMode.REPS, 4, 10, 75, "MAIN"),
                    m(plans[1]?.id ?: 1L, 2, "Pike Pushups", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 3, "Plank", WorkoutMode.TIMED, 3, 60, 45, "FINISHER")
                )),
                2 to DayPreset("Lower", false, listOf(
                    m(plans[2]?.id ?: 2L, 0, "Air Squats", WorkoutMode.REPS, 4, 25, 60, "MAIN"),
                    m(plans[2]?.id ?: 2L, 1, "Reverse Lunges", WorkoutMode.REPS, 3, 20, 60, "MAIN"),
                    m(plans[2]?.id ?: 2L, 2, "Glute Bridges", WorkoutMode.REPS, 3, 20, 45, "MAIN"),
                    m(plans[2]?.id ?: 2L, 3, "Hollow Hold", WorkoutMode.TIMED, 3, 45, 45, "FINISHER")
                )),
                3 to DayPreset("Rest", true, emptyList()),
                4 to DayPreset("Upper", false, listOf(
                    m(plans[4]?.id ?: 4L, 0, "Diamond Pushups", WorkoutMode.REPS, 4, 15, 60, "MAIN"),
                    m(plans[4]?.id ?: 4L, 1, "Chin Ups", WorkoutMode.REPS, 4, 10, 75, "MAIN"),
                    m(plans[4]?.id ?: 4L, 2, "Doorway Rows", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
                    m(plans[4]?.id ?: 4L, 3, "Dead Bug", WorkoutMode.REPS, 3, 16, 45, "FINISHER")
                )),
                5 to DayPreset("Lower", false, listOf(
                    m(plans[5]?.id ?: 5L, 0, "Bulgarian Split", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
                    m(plans[5]?.id ?: 5L, 1, "Jump Squats", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
                    m(plans[5]?.id ?: 5L, 2, "Calf Raises", WorkoutMode.REPS, 4, 25, 45, "MAIN"),
                    m(plans[5]?.id ?: 5L, 3, "Leg Raises", WorkoutMode.REPS, 3, 15, 45, "FINISHER")
                )),
                6 to DayPreset("Cardio", false, listOf(
                    m(plans[6]?.id ?: 6L, 0, "Burpees", WorkoutMode.MAX, 4, 15, 60, "MAIN"),
                    m(plans[6]?.id ?: 6L, 1, "Mountain Climbers", WorkoutMode.TIMED, 4, 45, 45, "MAIN"),
                    m(plans[6]?.id ?: 6L, 2, "High Knees", WorkoutMode.TIMED, 4, 45, 45, "FINISHER")
                )),
                7 to DayPreset("Rest", true, emptyList())
            )

            "FULL_BODY" -> mapOf(
                1 to DayPreset("Full A", false, listOf(
                    m(plans[1]?.id ?: 1L, 0, "Pushups", WorkoutMode.REPS, 4, 20, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 1, "Air Squats", WorkoutMode.REPS, 4, 25, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 2, "Pullups", WorkoutMode.REPS, 3, 10, 75, "MAIN"),
                    m(plans[1]?.id ?: 1L, 3, "Plank", WorkoutMode.TIMED, 3, 60, 45, "FINISHER")
                )),
                2 to DayPreset("Cardio", false, listOf(
                    m(plans[2]?.id ?: 2L, 0, "Shadow Boxing", WorkoutMode.TIMED, 4, 60, 45, "MAIN"),
                    m(plans[2]?.id ?: 2L, 1, "Mountain Climbers", WorkoutMode.TIMED, 4, 45, 45, "FINISHER")
                )),
                3 to DayPreset("Full B", false, listOf(
                    m(plans[3]?.id ?: 3L, 0, "Pike Pushups", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
                    m(plans[3]?.id ?: 3L, 1, "Reverse Lunges", WorkoutMode.REPS, 3, 20, 60, "MAIN"),
                    m(plans[3]?.id ?: 3L, 2, "Doorway Rows", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
                    m(plans[3]?.id ?: 3L, 3, "Hollow Hold", WorkoutMode.TIMED, 3, 45, 45, "FINISHER")
                )),
                4 to DayPreset("Rest", true, emptyList()),
                5 to DayPreset("Full A", false, listOf(
                    m(plans[5]?.id ?: 5L, 0, "Diamond Pushups", WorkoutMode.REPS, 4, 15, 60, "MAIN"),
                    m(plans[5]?.id ?: 5L, 1, "Glute Bridges", WorkoutMode.REPS, 3, 20, 45, "MAIN"),
                    m(plans[5]?.id ?: 5L, 2, "Chin Ups", WorkoutMode.REPS, 3, 10, 75, "MAIN"),
                    m(plans[5]?.id ?: 5L, 3, "Burpees", WorkoutMode.MAX, 3, 15, 60, "FINISHER")
                )),
                6 to DayPreset("Cardio", false, listOf(
                    m(plans[6]?.id ?: 6L, 0, "Skater Jumps", WorkoutMode.TIMED, 4, 45, 45, "MAIN"),
                    m(plans[6]?.id ?: 6L, 1, "Plank Jacks", WorkoutMode.TIMED, 3, 45, 45, "FINISHER")
                )),
                7 to DayPreset("Rest", true, emptyList())
            )

            else -> mapOf( // PPL
                1 to DayPreset("Push", false, listOf(
                    m(plans[1]?.id ?: 1L, 0, "Pushups", WorkoutMode.REPS, 4, 20, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 1, "Diamond Pushups", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 2, "Pike Pushups", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
                    m(plans[1]?.id ?: 1L, 3, "Plank", WorkoutMode.TIMED, 3, 60, 45, "FINISHER")
                )),
                2 to DayPreset("Pull", false, listOf(
                    m(plans[2]?.id ?: 2L, 0, "Pullups", WorkoutMode.REPS, 4, 10, 75, "MAIN"),
                    m(plans[2]?.id ?: 2L, 1, "Chin Ups", WorkoutMode.REPS, 3, 10, 75, "MAIN"),
                    m(plans[2]?.id ?: 2L, 2, "Doorway Rows", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
                    m(plans[2]?.id ?: 2L, 3, "Hollow Hold", WorkoutMode.TIMED, 3, 45, 45, "FINISHER")
                )),
                3 to DayPreset("Legs", false, listOf(
                    m(plans[3]?.id ?: 3L, 0, "Air Squats", WorkoutMode.REPS, 4, 25, 60, "MAIN"),
                    m(plans[3]?.id ?: 3L, 1, "Reverse Lunges", WorkoutMode.REPS, 3, 20, 60, "MAIN"),
                    m(plans[3]?.id ?: 3L, 2, "Glute Bridges", WorkoutMode.REPS, 3, 20, 45, "MAIN"),
                    m(plans[3]?.id ?: 3L, 3, "Wall Sit", WorkoutMode.TIMED, 3, 60, 45, "FINISHER")
                )),
                4 to DayPreset("Rest", true, emptyList()),
                5 to DayPreset("Push", false, listOf(
                    m(plans[5]?.id ?: 5L, 0, "Wide Pushups", WorkoutMode.REPS, 4, 18, 60, "MAIN"),
                    m(plans[5]?.id ?: 5L, 1, "Archer Pushups", WorkoutMode.REPS, 3, 10, 60, "MAIN"),
                    m(plans[5]?.id ?: 5L, 2, "Plank Taps", WorkoutMode.REPS, 3, 20, 45, "FINISHER")
                )),
                6 to DayPreset("Pull", false, listOf(
                    m(plans[6]?.id ?: 6L, 0, "Pullups", WorkoutMode.REPS, 4, 10, 75, "MAIN"),
                    m(plans[6]?.id ?: 6L, 1, "Superman Holds", WorkoutMode.TIMED, 3, 45, 45, "MAIN"),
                    m(plans[6]?.id ?: 6L, 2, "Burpees", WorkoutMode.MAX, 3, 15, 60, "FINISHER")
                )),
                7 to DayPreset("Rest", true, emptyList())
            )
        }

        schedule.forEach { (dayInt, dayPreset) ->
            val existingPlan = plans[dayInt]
            if (existingPlan != null) {
                wDao.updatePlan(
                    existingPlan.copy(
                        name = toSingleWordSplit(dayPreset.name),
                        isRestDay = dayPreset.isRest,
                        repStepOffset = 0,
                        setStepOffset = 0
                    )
                )
                wDao.deleteMovesForPlan(existingPlan.id)
                if (dayPreset.moves.isNotEmpty()) {
                    wDao.insertMoves(dayPreset.moves.map { it.copy(planId = existingPlan.id) })
                }
            }
        }
        habitDao.deactivateLegacyVigorTemplates()
        habitDao.deleteUncompletedVigorLogsForDate(LocalDate.now().format(isoFormatter))
        syncVigorHabitForDate(LocalDate.now())
        refreshWidgets()
    }

    suspend fun reorderWorkoutMove(move: WorkoutMoveEntity, moveUp: Boolean) {
        val wDao = workoutDao ?: return
        val list = wDao.getMovesForPlanOnce(move.planId).toMutableList()
        val index = list.indexOfFirst { it.id == move.id }
        if (index == -1) return
        val targetIdx = if (moveUp) index - 1 else index + 1
        if (targetIdx !in list.indices) return
        val item = list.removeAt(index)
        list.add(targetIdx, item)
        wDao.updateMoves(list.mapIndexed { idx, m -> m.copy(sortOrder = idx) })
    }

    suspend fun deleteWorkoutMove(moveId: Long) {
        workoutDao?.deleteMoveById(moveId)
    }

    /**
     * Non-Destructive Routine Reset:
     * Wipes ONLY active weekly routine templates (workout_moves + plan names/flags).
     * Strictly preserves workout_logs, 8-week History chart, habit streaks, and Vigor calendar icons.
     */
    suspend fun resetRoutinesNonDestructive() {
        val wDao = workoutDao ?: return
        wDao.deleteAllMoves()
        wDao.resetAllPlansToBlank()
        habitDao.deactivateLegacyVigorTemplates()
        habitDao.deleteUncompletedVigorLogsForDate(LocalDate.now().format(isoFormatter))
        refreshWidgets()
    }

    /**
     * Two-Step Setup Modal Preset Generator (BASE, STANDARD, HIGH_OUTPUT):
     * Dynamically pulls valid exercises from the 67-move vault tailored to the user's selected Gear.
     */
    suspend fun applyGearTailoredPreset(tierKey: String, ownedGear: Set<String>) {
        val wDao = workoutDao ?: return
        if (wDao.getPlanCount() == 0) {
            wDao.insertPlans(WorkoutPlanEntity.defaultPlans())
        }
        val plans = wDao.getAllPlansOnce().associateBy { it.dayOfWeek }
        val allowedGear = ownedGear + "Bodyweight"
        val validVault = WorkoutMoveEntity.STARTER_LIBRARY.filter { allowedGear.contains(it.requiredGear) }

        fun pickMoves(
            group: String,
            count: Int,
            preferHarder: Boolean,
            skipOffset: Int = 0
        ): List<com.slatehabit.app.data.local.entity.LibraryMoveTemplate> {
            val pool = validVault.filter { it.muscleGroup.equals(group, ignoreCase = true) }
            if (pool.isEmpty()) return emptyList()
            val gearMoves = pool.filter { it.requiredGear != "Bodyweight" }
            val bwMoves = pool.filter { it.requiredGear == "Bodyweight" }
            val orderedGear = if (preferHarder) gearMoves.reversed() else gearMoves
            val orderedBw = if (preferHarder) bwMoves.reversed() else bwMoves
            // Actively prioritize owned equipment (Dumbbells, Pullup Bar, Bands, Bench) before Bodyweight fallback
            val combined = orderedGear + orderedBw
            val shifted = combined.drop(skipOffset % combined.size) + combined.take(skipOffset % combined.size)
            return shifted.take(count)
        }

        val defaultSets = when (tierKey) {
            "BASE" -> 2
            "HIGH_OUTPUT" -> 4
            else -> 3
        }
        val restOffset = when (tierKey) {
            "BASE" -> 30
            "HIGH_OUTPUT" -> -15
            else -> 0
        }
        val preferHarder = tierKey == "HIGH_OUTPUT"

        fun toEntity(
            planId: Long,
            idx: Int,
            tmpl: com.slatehabit.app.data.local.entity.LibraryMoveTemplate,
            block: String,
            setsOverride: Int? = null
        ): WorkoutMoveEntity {
            val weightLbl = if (tmpl.requiredGear == "Bodyweight") "BW" else tmpl.requiredGear.take(8).uppercase()
            return WorkoutMoveEntity(
                planId = planId,
                name = tmpl.name,
                mode = tmpl.mode,
                targetSets = (setsOverride ?: defaultSets).coerceIn(1, 5),
                targetValue = tmpl.defaultValue,
                restSeconds = (tmpl.defaultRestSeconds + restOffset).coerceIn(30, 120),
                weightLabel = weightLbl,
                sortOrder = idx,
                blockType = block
            )
        }

        data class DaySpec(val name: String, val isRest: Boolean, val moves: List<WorkoutMoveEntity>)

        fun buildDay(day: Int, name: String, mainTemplates: List<com.slatehabit.app.data.local.entity.LibraryMoveTemplate>, finisherTemplates: List<com.slatehabit.app.data.local.entity.LibraryMoveTemplate>): DaySpec {
            val pid = plans[day]?.id ?: day.toLong()
            val list = mutableListOf<WorkoutMoveEntity>()
            mainTemplates.forEachIndexed { idx, t -> list.add(toEntity(pid, idx, t, "MAIN")) }
            finisherTemplates.forEachIndexed { idx, t ->
                val finSets = if (tierKey == "HIGH_OUTPUT") 3 else 2
                list.add(toEntity(pid, mainTemplates.size + idx, t, "FINISHER", setsOverride = finSets))
            }
            return DaySpec(name = name, isRest = false, moves = list)
        }

        val schedule: Map<Int, DaySpec> = when (tierKey) {
            "BASE" -> mapOf(
                1 to buildDay(1, "Upper", pickMoves("Push", 2, false, 0) + pickMoves("Pull", 1, false, 0), pickMoves("Core", 1, false, 0)),
                2 to DaySpec("Rest", true, emptyList()),
                3 to buildDay(3, "Lower", pickMoves("Legs", 3, false, 0), pickMoves("Core", 1, false, 1)),
                4 to DaySpec("Rest", true, emptyList()),
                5 to buildDay(5, "Full", pickMoves("Push", 1, false, 1) + pickMoves("Pull", 1, false, 1) + pickMoves("Legs", 1, false, 1), pickMoves("Cardio", 1, false, 0)),
                6 to DaySpec("Rest", true, emptyList()),
                7 to DaySpec("Rest", true, emptyList())
            )

            "HIGH_OUTPUT" -> mapOf(
                1 to buildDay(1, "Upper", pickMoves("Push", 2, true, 0) + pickMoves("Pull", 2, true, 0), pickMoves("Core", 1, true, 0)),
                2 to buildDay(2, "Lower", pickMoves("Legs", 4, true, 0), pickMoves("Core", 2, true, 1)),
                3 to DaySpec("Rest", true, emptyList()),
                4 to buildDay(4, "Upper", pickMoves("Push", 2, true, 2) + pickMoves("Pull", 2, true, 2), pickMoves("Core", 1, true, 2)),
                5 to buildDay(5, "Lower", pickMoves("Legs", 3, true, 2), pickMoves("Core", 2, true, 3)),
                6 to buildDay(6, "Cardio", pickMoves("Cardio", 3, true, 0), pickMoves("Core", 1, true, 0)),
                7 to DaySpec("Rest", true, emptyList())
            )

            else -> mapOf( // STANDARD: Balanced 5-day rotation
                1 to buildDay(1, "Upper", pickMoves("Push", 2, false, 0) + pickMoves("Pull", 2, false, 0), pickMoves("Core", 1, false, 0)),
                2 to buildDay(2, "Lower", pickMoves("Legs", 3, false, 0), pickMoves("Core", 2, false, 1)),
                3 to DaySpec("Rest", true, emptyList()),
                4 to buildDay(4, "Upper", pickMoves("Push", 2, false, 2) + pickMoves("Pull", 2, false, 1), pickMoves("Core", 1, false, 2)),
                5 to buildDay(5, "Lower", pickMoves("Legs", 3, false, 2), pickMoves("Core", 2, false, 3)),
                6 to buildDay(6, "Cardio", pickMoves("Cardio", 3, false, 0), pickMoves("Core", 1, false, 0)),
                7 to DaySpec("Rest", true, emptyList())
            )
        }

        schedule.forEach { (dayInt, spec) ->
            val existingPlan = plans[dayInt]
            if (existingPlan != null) {
                wDao.updatePlan(
                    existingPlan.copy(
                        name = toSingleWordSplit(spec.name),
                        isRestDay = spec.isRest,
                        repStepOffset = 0,
                        setStepOffset = 0
                    )
                )
                wDao.deleteMovesForPlan(existingPlan.id)
                if (spec.moves.isNotEmpty()) {
                    wDao.insertMoves(spec.moves.map { it.copy(planId = existingPlan.id) })
                }
            }
        }
        habitDao.deactivateLegacyVigorTemplates()
        habitDao.deleteUncompletedVigorLogsForDate(LocalDate.now().format(isoFormatter))
        syncVigorHabitForDate(LocalDate.now())
        refreshWidgets()
    }

    suspend fun logWorkoutSet(
        planName: String,
        moveName: String,
        setNumber: Int,
        achievedValue: Int,
        weightLabel: String
    ) {
        val wDao = workoutDao ?: return
        val todayIso = LocalDate.now().format(isoFormatter)
        wDao.insertWorkoutLog(
            WorkoutLogEntity(
                dateIso = todayIso,
                planNameSnapshot = sanitizeTwoWordLabel(planName),
                moveNameSnapshot = sanitizeTwoWordLabel(moveName),
                setNumber = setNumber,
                achievedValue = achievedValue.coerceAtLeast(1),
                weightLabel = weightLabel.ifBlank { "BW" },
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun refreshWidgets() {
        runCatching {
            PulseWidget().updateAll(appContext)
            TasksWidget().updateAll(appContext)
        }
    }

    companion object {
        const val SYNCED_WORKOUT_TEMPLATE_ID = -1000L
        const val LEGACY_FUEL_TEMPLATE_ID = -1001L

        fun toSingleWordSplit(raw: String): String {
            val cleaned = raw.trim()
            if (cleaned.equals("Full Body", ignoreCase = true) || cleaned.startsWith("Full", ignoreCase = true)) {
                return "Full"
            }
            val first = cleaned.split(" ").firstOrNull { it.isNotBlank() } ?: "Train"
            return first.replaceFirstChar { it.uppercaseChar() }
        }
        fun sanitizeTwoWordLabel(raw: String): String {
            val cleaned = raw
                .filter { it.isLetterOrDigit() || it.isWhitespace() || it == '+' || it == '-' }
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" ")
            return cleaned.ifBlank { "Task" }
        }
    }
}
