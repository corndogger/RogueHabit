package com.slatehabit.app.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.slatehabit.app.data.local.SlateDatabase
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.local.entity.DailyLogEntity
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import android.net.Uri
import com.slatehabit.app.data.local.entity.DayStatusEntity
import com.slatehabit.app.data.local.entity.EffortTag
import com.slatehabit.app.data.local.entity.SoundMode
import com.slatehabit.app.data.repository.BackupManager
import com.slatehabit.app.data.local.entity.VolumeRampPhase
import com.slatehabit.app.data.local.entity.WeightLogEntity
import com.slatehabit.app.data.local.entity.WorkoutLogEntity
import com.slatehabit.app.data.local.entity.WorkoutMode
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.local.entity.WorkoutPlanEntity
import com.slatehabit.app.data.preferences.SlatePalette
import com.slatehabit.app.data.preferences.SurfaceSlot
import com.slatehabit.app.data.preferences.ThemePreferencesRepository
import com.slatehabit.app.data.repository.DisplayTaskItem
import com.slatehabit.app.data.repository.HabitRepository
import com.slatehabit.app.widget.RestTimerCommand
import com.slatehabit.app.widget.WorkoutAudioHelper
import com.slatehabit.app.widget.WorkoutSessionCommandBus
import com.slatehabit.app.widget.WorkoutTimerNotificationManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

enum class MainTab(val title: String) {
    TODAY("Today"),
    WORKOUT("Workout"),
    SETTINGS("Settings")
}

enum class SettingsSubTab(val title: String) {
    SCHEDULE("Schedule"),
    GEAR("Gear"),
    THEMES("Themes")
}

enum class WorkoutSubTab(val title: String) {
    SESSION("Session"),
    PLANS("Plans"),
    HISTORY("History")
}

data class DayCellSummary(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
    val totalCount: Int,
    val completedCount: Int,
    val completedCategoryColors: List<Long>,
    val completedTaskColorSegments: List<Long>,
    val hasCompletedWorkout: Boolean = false,
    val isRecovery: Boolean = false
) {
    val isFullyCompleted: Boolean
        get() = totalCount > 0 && completedCount == totalCount
}

data class CalendarStatsSummary(
    val streakDays: Int = 0,
    val perfectMonthDays: Int = 0
)

data class RestDayTelemetry(
    val isTodayRestDay: Boolean = false,
    val todayWeekdayName: String = "TODAY",
    val upcomingDayShort: String = "MON",
    val upcomingSplitName: String = "UPPER",
    val upcomingMoveCount: Int = 0,
    val upcomingMoves: List<WorkoutMoveEntity> = emptyList(),
    val weeklyCompletedWorkouts: Int = 0,
    val weeklyTargetWorkouts: Int = 4,
    val activeWorkoutStreak: Int = 0,
    val weeklyLoggedSets: Int = 0,
    val previousWeekday: String = "--",
    val previousSplit: String = "NONE",
    val previousSets: Int = 0,
    val previousMinutes: Int = 0,
    val upperReadiness: String = "READY",
    val lowerReadiness: String = "READY",
    val coreReadiness: String = "READY",
    val mobilityDone: Boolean = false,
    val walkDone: Boolean = false,
    val stretchDone: Boolean = false
) {
    val recoveryCompletedCount: Int
        get() = (if (mobilityDone) 1 else 0) + (if (walkDone) 1 else 0) + (if (stretchDone) 1 else 0)
}

data class BodyWeightState(
    val weightTenths: Int = 1800,
    val mtdDeltaTenths: Int = 0,
    val hasMtdComparison: Boolean = false
) {
    val weightDisplay: String
        get() = String.format(Locale.US, "%.1f", weightTenths / 10.0)

    val mtdDeltaLabel: String
        get() {
            val sign = if (mtdDeltaTenths > 0) "+" else if (mtdDeltaTenths < 0) "-" else ""
            val absVal = kotlin.math.abs(mtdDeltaTenths) / 10.0
            return String.format(Locale.US, "%s%.1f LB MTD", sign, absVal)
        }
}

data class TodayCompletedSession(
    val splitName: String,
    val totalSets: Int,
    val totalVolume: Int,
    val activeMinutes: Int,
    val effortTag: EffortTag?
)

data class SelectedDateTasksState(
    val selectedDate: LocalDate = LocalDate.now(),
    val headerDateLabel: String = "Today",
    val weekdayLabel: String = "Today",
    val isFutureDate: Boolean = false,
    val isRecoveryDay: Boolean = false,
    val isScheduledWorkoutDay: Boolean = false,
    val workoutStatusLabel: String = "REST",
    val workoutMoveCountLabel: String = "",
    val dailyTasks: List<DisplayTaskItem> = emptyList(),
    val weekdayTasks: List<DisplayTaskItem> = emptyList()
) {
    private val allItems: List<DisplayTaskItem>
        get() = dailyTasks + weekdayTasks

    // When Recovery mode is ON, Vigor workout tasks (categoryId == 1L) are excused from the required denominator
    val totalTasksCount: Int
        get() = if (isRecoveryDay) {
            allItems.count { it.categoryId != 1L || it.isCompleted }
        } else {
            allItems.size
        }

    val totalCompletedCount: Int
        get() = allItems.count { it.isCompleted }
}

data class WorkoutHistoryEntry(
    val id: Long,
    val dateIso: String,
    val planName: String,
    val moveName: String,
    val setNumber: Int,
    val achievedValue: Int,
    val weightLabel: String,
    val isPr: Boolean
)

data class WorkoutDayHistoryGroup(
    val dateIso: String,
    val planName: String,
    val totalSets: Int,
    val totalVolume: Int,
    val prCount: Int,
    val entries: List<WorkoutHistoryEntry>
)

data class WeeklyConsistencyStats(
    val weeklySessionCounts: List<Int> = List(8) { 0 },
    val weekLabels: List<String> = List(8) { "" },
    val totalSetsLogged: Int = 0,
    val estimatedActiveMinutes: Int = 0,
    val targetSessionsPerWeek: Int = 4
)

data class CategoryRecapRow(
    val name: String,
    val colorHex: Long,
    val completed: Int,
    val total: Int
) {
    val percent: Int
        get() = if (total > 0) (completed * 100) / total else 0
}

data class WeeklyRecapSummary(
    val isSunday: Boolean = LocalDate.now().dayOfWeek == DayOfWeek.SUNDAY,
    val vigorSessionsThisWeek: Int = 0,
    val categoryBreakdown: List<CategoryRecapRow> = emptyList(),
    val weightTenths: Int = 1800
) {
    val weightDisplay: String
        get() = String.format(Locale.US, "%.1f", weightTenths / 10.0)
}

sealed class UndoAction {
    data class HabitToggle(val logId: Long) : UndoAction()
    data object ResumeEarlyFinish : UndoAction()
}

data class UndoSnackbarEvent(
    val message: String,
    val action: UndoAction? = null
)

data class WorkoutSessionState(
    val isSessionActive: Boolean = false,
    val sessionCompleted: Boolean = false,
    val selectedPlanId: Long = 1L,
    val currentMoveIndex: Int = 0,
    val currentSetNumber: Int = 1,
    val currentInputVal: Int = 20,
    val loggedSetsInSession: Int = 0,
    val isResting: Boolean = false,
    val isTimerRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 60,
    val tempoEnabled: Boolean = false,
    val sessionVolumeTotal: Int = 0,
    val sessionStartedAtMs: Long = 0L,
    val lastCompletedDurationMinutes: Int = 1,
    val lastCompletedPlanName: String = "",
    val swappedMovesByIndex: Map<Int, WorkoutMoveEntity> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SlateHabitViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = SlateDatabase.getInstance(application)
    private val themeRepository = ThemePreferencesRepository(application)
    private val habitRepository = HabitRepository(
        appContext = appContext,
        habitDao = database.habitDao(),
        themeRepository = themeRepository,
        workoutDao = database.workoutDao()
    )

    private val backupManager = BackupManager(
        appContext = appContext,
        habitDao = database.habitDao(),
        workoutDao = database.workoutDao(),
        themeRepository = themeRepository
    )

    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val _activeTab = MutableStateFlow(MainTab.TODAY)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _settingsSubTab = MutableStateFlow(SettingsSubTab.SCHEDULE)
    val settingsSubTab: StateFlow<SettingsSubTab> = _settingsSubTab.asStateFlow()

    private val _workoutSubTab = MutableStateFlow(WorkoutSubTab.SESSION)
    val workoutSubTab: StateFlow<WorkoutSubTab> = _workoutSubTab.asStateFlow()

    private val _todayDate = MutableStateFlow(LocalDate.now())

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _displayedMonth = MutableStateFlow(YearMonth.now())
    val displayedMonth: StateFlow<YearMonth> = _displayedMonth.asStateFlow()

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    val palette: StateFlow<SlatePalette> = themeRepository.paletteFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SlatePalette.PRESET_SLATE
    )

    val soundMode: StateFlow<SoundMode> = themeRepository.soundModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SoundMode.SOUND
    )

    val soundEnabled: StateFlow<Boolean> = themeRepository.soundEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    private val _undoEvents = MutableSharedFlow<UndoSnackbarEvent>(extraBufferCapacity = 8)
    val undoEvents: SharedFlow<UndoSnackbarEvent> = _undoEvents.asSharedFlow()

    private var preFinishSessionSnapshot: WorkoutSessionState? = null

    private val _summaryEffortTag = MutableStateFlow<EffortTag?>(null)
    val summaryEffortTag: StateFlow<EffortTag?> = _summaryEffortTag.asStateFlow()

    val ownedGear: StateFlow<Set<String>> = themeRepository.ownedGearFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = setOf("Bodyweight")
    )

    val volumeRampPhase: StateFlow<VolumeRampPhase> = themeRepository.volumeRampPhaseFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VolumeRampPhase.FULL
    )

    val bodyWeightTenths: StateFlow<Int> = themeRepository.bodyWeightTenthsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 1800
    )

    private val _showRoutineSetupModal = MutableStateFlow(false)
    val showRoutineSetupModal: StateFlow<Boolean> = _showRoutineSetupModal.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> = habitRepository.observeCategories().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CategoryEntity.defaultCategories()
    )

    val activeTemplates: StateFlow<List<HabitTemplateEntity>> = habitRepository.observeActiveTemplates().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val workoutPlans: StateFlow<List<WorkoutPlanEntity>> = (habitRepository.observeWorkoutPlans() ?: emptyFlow())
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WorkoutPlanEntity.defaultPlans()
        )

    val workoutMoves: StateFlow<List<WorkoutMoveEntity>> = (habitRepository.observeWorkoutMoves() ?: emptyFlow())
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WorkoutMoveEntity.defaultMoves()
        )

    val workoutLogs: StateFlow<List<WorkoutLogEntity>> = (habitRepository.observeWorkoutLogs() ?: emptyFlow())
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // SavedStateHandle-backed Workout Session & Stopwatch State (survives Galaxy Z Fold 8 fold/unfold without reset or drift)
    private val _sessionState = MutableStateFlow(restoreSessionStateFromHandle())
    val sessionState: StateFlow<WorkoutSessionState> = _sessionState.asStateFlow()

    private var timerTargetElapsedRealtimeMs: Long
        get() = savedStateHandle[KEY_TIMER_TARGET_ELAPSED] ?: 0L
        set(value) {
            savedStateHandle[KEY_TIMER_TARGET_ELAPSED] = value
        }

    private var lastAnnouncedSecond: Int = -1

    private val logsForSelectedDate: StateFlow<List<DailyLogEntity>> = _selectedDate
        .flatMapLatest { date ->
            habitRepository.observeLogsForDate(date.format(isoFormatter))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val allLogs: StateFlow<List<DailyLogEntity>> = habitRepository.observeAllLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val allDayStatuses: StateFlow<List<DayStatusEntity>> = habitRepository.observeAllDayStatuses()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val isSelectedDateRecovery: StateFlow<Boolean> = combine(_selectedDate, allDayStatuses) { date, statuses ->
        val iso = date.format(isoFormatter)
        statuses.firstOrNull { it.dateIso == iso }?.isRecovery == true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val lastWorkoutWasWrecked: StateFlow<Boolean> = workoutLogs.combine(workoutPlans) { logs, _ ->
        val latest = logs.maxByOrNull { it.completedAt }
        latest?.effortTag.equals(EffortTag.WRECKED.key, ignoreCase = true)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val selectedDateTasksState: StateFlow<SelectedDateTasksState> = combine(
        _selectedDate,
        logsForSelectedDate,
        activeTemplates,
        categories,
        combine(palette, workoutPlans, workoutMoves, allDayStatuses) { p, plans, moves, statuses ->
            listOf(p, plans, moves, statuses)
        }
    ) { date, logs, templates, cats, extras ->
        val currentPalette = extras[0] as SlatePalette
        @Suppress("UNCHECKED_CAST")
        val plans = extras[1] as List<WorkoutPlanEntity>
        @Suppress("UNCHECKED_CAST")
        val moves = extras[2] as List<WorkoutMoveEntity>
        @Suppress("UNCHECKED_CAST")
        val statuses = extras[3] as List<DayStatusEntity>

        val today = LocalDate.now()
        val isFuture = date.isAfter(today)
        val dateIso = date.format(isoFormatter)
        val isRecovery = statuses.firstOrNull { it.dateIso == dateIso }?.isRecovery == true
        val catMap = cats.associateBy { it.id }
        val weekdayLabel = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
        val shortMonth = date.month.getDisplayName(TextStyle.SHORT, Locale.US)
        val headerDateLabel = "$shortMonth ${date.dayOfMonth}"

        val scheduledPlan = plans.firstOrNull { it.dayOfWeek == date.dayOfWeek.value && !it.isRestDay }
        val singleWordPlan = scheduledPlan?.let { HabitRepository.toSingleWordSplit(it.name) }
        val planMoveCount = if (scheduledPlan != null) moves.count { it.planId == scheduledPlan.id } else 0
        val workoutStatusChipLabel = when {
            isRecovery -> "SICK"
            singleWordPlan != null -> singleWordPlan.uppercase()
            else -> "REST"
        }
        val moveCountTag = if (scheduledPlan != null && planMoveCount > 0 && !isRecovery) "$planMoveCount" else ""

        val items: List<DisplayTaskItem> = if (isFuture) {
            val dayValue = date.dayOfWeek.value
            val baseFuture = templates
                .filter { it.categoryId != 1L && (it.listType == HabitListType.DAILY || (it.listType == HabitListType.WEEKLY && it.dayOfWeek == dayValue)) }
                .sortedWith(compareBy({ it.listType }, { it.sortOrder }, { it.id }))
                .map { tmpl ->
                    val cat = catMap[tmpl.categoryId]
                    val colorHex = currentPalette.categoryColors[tmpl.categoryId] ?: cat?.colorHex ?: 0xFF3B82F6L
                    DisplayTaskItem(
                        id = -tmpl.id,
                        templateId = tmpl.id,
                        dateIso = date.format(isoFormatter),
                        title = tmpl.title,
                        categoryId = tmpl.categoryId,
                        categoryName = cat?.name ?: "Task",
                        categoryColorHex = colorHex,
                        listType = tmpl.listType,
                        isCompleted = false,
                        isFuturePreview = true,
                        linkedWorkoutBadge = null
                    )
                }
            if (singleWordPlan != null) {
                val vigorCat = catMap[1L]
                val vigorHex = currentPalette.categoryColors[1L] ?: vigorCat?.colorHex ?: 0xFFEF4444L
                baseFuture + DisplayTaskItem(
                    id = -1000L,
                    templateId = HabitRepository.SYNCED_WORKOUT_TEMPLATE_ID,
                    dateIso = date.format(isoFormatter),
                    title = singleWordPlan,
                    categoryId = 1L,
                    categoryName = vigorCat?.name ?: "Vigor",
                    categoryColorHex = vigorHex,
                    listType = HabitListType.WEEKLY,
                    isCompleted = false,
                    isFuturePreview = true,
                    linkedWorkoutBadge = singleWordPlan
                )
            } else {
                baseFuture
            }
        } else {
            logs.map { log ->
                val cat = catMap[log.categoryIdSnapshot]
                val colorHex = currentPalette.categoryColors[log.categoryIdSnapshot] ?: cat?.colorHex ?: 0xFF3B82F6L
                DisplayTaskItem(
                    id = log.id,
                    templateId = log.templateId,
                    dateIso = log.dateIso,
                    title = log.titleSnapshot,
                    categoryId = log.categoryIdSnapshot,
                    categoryName = cat?.name ?: "Task",
                    categoryColorHex = colorHex,
                    listType = log.listTypeSnapshot,
                    isCompleted = log.isCompleted,
                    isFuturePreview = false,
                    linkedWorkoutBadge = if (log.categoryIdSnapshot == 1L) singleWordPlan else null
                )
            }
        }

        SelectedDateTasksState(
            selectedDate = date,
            headerDateLabel = headerDateLabel,
            weekdayLabel = weekdayLabel,
            isFutureDate = isFuture,
            isRecoveryDay = isRecovery,
            isScheduledWorkoutDay = scheduledPlan != null && !isRecovery,
            workoutStatusLabel = workoutStatusChipLabel,
            workoutMoveCountLabel = moveCountTag,
            dailyTasks = items.filter { it.listType == HabitListType.DAILY },
            weekdayTasks = items.filter { it.listType == HabitListType.WEEKLY }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SelectedDateTasksState()
    )

    val calendarGridCells: StateFlow<List<DayCellSummary>> = combine(
        _displayedMonth,
        _selectedDate,
        allLogs,
        activeTemplates,
        combine(palette, workoutLogs, allDayStatuses) { p, wLogs, statuses -> Triple(p, wLogs, statuses) }
    ) { month, selected, logs, templates, (currentPalette, wLogs, statuses) ->
        val today = LocalDate.now()
        val logsByDate = logs.groupBy { it.dateIso }
        val workoutDates = wLogs.map { it.dateIso }.toSet()
        val recoveryDates = statuses.filter { it.isRecovery }.map { it.dateIso }.toSet()
        val defaultCatColors = SlatePalette.defaultCategoryColorMap()

        val firstOfMonth = month.atDay(1)
        val leadingEmptyCount = firstOfMonth.dayOfWeek.value - 1 // Monday=0 .. Sunday=6
        val startGridDate = firstOfMonth.minusDays(leadingEmptyCount.toLong())

        List(42) { idx ->
            val cellDate = startGridDate.plusDays(idx.toLong())
            val dateIso = cellDate.format(isoFormatter)
            buildDayCellSummary(
                cellDate = cellDate,
                displayedMonth = month,
                today = today,
                selectedDate = selected,
                dayLogs = logsByDate[dateIso].orEmpty(),
                templates = templates,
                currentPalette = currentPalette,
                defaultCatColors = defaultCatColors,
                hasCompletedWorkout = workoutDates.contains(dateIso),
                isRecovery = recoveryDates.contains(dateIso)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val weekStripCells: StateFlow<List<DayCellSummary>> = combine(
        _selectedDate,
        allLogs,
        activeTemplates,
        combine(palette, workoutLogs, allDayStatuses) { p, wLogs, statuses -> Triple(p, wLogs, statuses) }
    ) { selected, logs, templates, (currentPalette, wLogs, statuses) ->
        val today = LocalDate.now()
        val logsByDate = logs.groupBy { it.dateIso }
        val workoutDates = wLogs.map { it.dateIso }.toSet()
        val recoveryDates = statuses.filter { it.isRecovery }.map { it.dateIso }.toSet()
        val defaultCatColors = SlatePalette.defaultCategoryColorMap()
        val mondayOfSelectedWeek = selected.minusDays((selected.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())

        List(7) { idx ->
            val cellDate = mondayOfSelectedWeek.plusDays(idx.toLong())
            val dateIso = cellDate.format(isoFormatter)
            buildDayCellSummary(
                cellDate = cellDate,
                displayedMonth = YearMonth.from(selected),
                today = today,
                selectedDate = selected,
                dayLogs = logsByDate[dateIso].orEmpty(),
                templates = templates,
                currentPalette = currentPalette,
                defaultCatColors = defaultCatColors,
                hasCompletedWorkout = workoutDates.contains(dateIso),
                isRecovery = recoveryDates.contains(dateIso)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val calendarStats: StateFlow<CalendarStatsSummary> = combine(
        _displayedMonth,
        allLogs,
        allDayStatuses
    ) { month, logs, statuses ->
        val logsByDate = logs.groupBy { it.dateIso }
        val recoveryDates = statuses.filter { it.isRecovery }.map { it.dateIso }.toSet()
        val monthPrefix = month.toString()
        val perfectInMonth = logsByDate.count { (dateIso, dayLogs) ->
            dateIso.startsWith(monthPrefix) && dayLogs.isNotEmpty() && dayLogs.all { it.isCompleted }
        }

        val today = LocalDate.now()
        var streak = 0
        var cursor = today
        val todayIso = today.format(isoFormatter)
        val todayLogs = logsByDate[todayIso].orEmpty()
        val todayPerfect = todayLogs.isNotEmpty() && todayLogs.all { it.isCompleted }
        if (!todayPerfect && !recoveryDates.contains(todayIso)) {
            cursor = today.minusDays(1)
        }
        var guardDays = 0
        while (guardDays < 730) {
            guardDays += 1
            val cursorIso = cursor.format(isoFormatter)
            val cursorLogs = logsByDate[cursorIso].orEmpty()
            val isPerfect = cursorLogs.isNotEmpty() && cursorLogs.all { it.isCompleted }
            val isRec = recoveryDates.contains(cursorIso)
            if (isPerfect) {
                streak += 1
                cursor = cursor.minusDays(1)
            } else if (isRec) {
                // Recovery day preserves the streak without breaking it
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        CalendarStatsSummary(
            streakDays = streak,
            perfectMonthDays = perfectInMonth
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarStatsSummary()
    )

    val weeklyRecap: StateFlow<WeeklyRecapSummary> = combine(
        allLogs,
        workoutLogs,
        categories,
        bodyWeightTenths,
        palette
    ) { hLogs, wLogs, cats, weightTenths, currentPalette ->
        val today = LocalDate.now()
        val weekStart = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val weekEnd = weekStart.plusDays(6)

        val weekWorkoutDays = wLogs
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso, isoFormatter) }.getOrNull() }
            .filter { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }
            .distinct()
            .size

        val weekHabitLogs = hLogs.filter { log ->
            val d = runCatching { LocalDate.parse(log.dateIso, isoFormatter) }.getOrNull()
            d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }

        val breakdown = cats.map { cat ->
            val catLogs = weekHabitLogs.filter { it.categoryIdSnapshot == cat.id }
            CategoryRecapRow(
                name = cat.name,
                colorHex = currentPalette.categoryColors[cat.id] ?: cat.colorHex,
                completed = catLogs.count { it.isCompleted },
                total = catLogs.size
            )
        }

        WeeklyRecapSummary(
            isSunday = today.dayOfWeek == DayOfWeek.SUNDAY,
            vigorSessionsThisWeek = weekWorkoutDays,
            categoryBreakdown = breakdown,
            weightTenths = weightTenths
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WeeklyRecapSummary()
    )



    val weightLogs: StateFlow<List<WeightLogEntity>> = habitRepository.observeWeightLogs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bodyWeightState: StateFlow<BodyWeightState> = combine(
        bodyWeightTenths,
        weightLogs,
        _todayDate
    ) { prefTenths, weights, today ->
        val sorted = weights.sortedBy { it.dateIso }
        val latest = sorted.lastOrNull()?.weightTenths ?: prefTenths
        val monthStartIso = today.withDayOfMonth(1).format(isoFormatter)
        val priorMonthBaseline = sorted.lastOrNull { it.dateIso < monthStartIso }?.weightTenths
        val monthEntries = sorted.filter { it.dateIso >= monthStartIso }

        val baseline = when {
            priorMonthBaseline != null && sorted.isNotEmpty() -> priorMonthBaseline
            monthEntries.size >= 2 -> monthEntries.first().weightTenths
            else -> null
        }

        BodyWeightState(
            weightTenths = latest,
            mtdDeltaTenths = if (baseline != null) latest - baseline else 0,
            hasMtdComparison = baseline != null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BodyWeightState()
    )

    val todayCompletedSession: StateFlow<TodayCompletedSession?> = combine(
        workoutLogs,
        _todayDate
    ) { logs, today ->
        val todayIso = today.format(isoFormatter)
        val zone = ZoneId.systemDefault()
        val todayLogs = logs.filter { log ->
            val parsed = runCatching { LocalDate.parse(log.dateIso.trim(), isoFormatter) }.getOrNull()
                ?: if (log.completedAt > 0L) {
                    runCatching { Instant.ofEpochMilli(log.completedAt).atZone(zone).toLocalDate() }.getOrNull()
                } else null
            parsed == today || log.dateIso == todayIso
        }
        if (todayLogs.isEmpty()) {
            null
        } else {
            val latest = todayLogs.maxByOrNull { it.completedAt } ?: todayLogs.first()
            val minTs = todayLogs.mapNotNull { it.completedAt.takeIf { ts -> ts > 0L } }.minOrNull()
            val maxTs = todayLogs.mapNotNull { it.completedAt.takeIf { ts -> ts > 0L } }.maxOrNull()
            val spanMins = if (minTs != null && maxTs != null && maxTs > minTs) {
                ((maxTs - minTs) / 60_000L).toInt().coerceAtLeast(1)
            } else {
                (todayLogs.size * 2).coerceAtLeast(1)
            }
            val effort = todayLogs.firstOrNull { it.effortTag.isNotBlank() }?.effortTag?.let { EffortTag.fromKey(it) }
            TodayCompletedSession(
                splitName = HabitRepository.toSingleWordSplit(latest.planNameSnapshot).uppercase(),
                totalSets = todayLogs.size,
                totalVolume = todayLogs.sumOf { it.achievedValue },
                activeMinutes = spanMins,
                effortTag = effort
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val restDayTelemetry: StateFlow<RestDayTelemetry> = combine(
        workoutPlans,
        workoutMoves,
        workoutLogs,
        _todayDate,
        allDayStatuses
    ) { plans, moves, logs, today, statuses ->
        val todayIso = today.format(isoFormatter)
        val todayDow = today.dayOfWeek.value
        val todayPlan = plans.firstOrNull { it.dayOfWeek == todayDow }
        val isTodayRest = todayPlan == null || todayPlan.isRestDay
        val todayStatus = statuses.firstOrNull { it.dateIso == todayIso }
        val sickDates = statuses.filter { it.isRecovery }.map { it.dateIso }.toSet()

        // Find next scheduled workout day within the next 7 days + its full exercise list for preview
        var nextDayShort = "MON"
        var nextSplit = "UPPER"
        var nextMovesList: List<WorkoutMoveEntity> = emptyList()
        for (offset in 1..7) {
            val candidateDate = today.plusDays(offset.toLong())
            val candidatePlan = plans.firstOrNull { it.dayOfWeek == candidateDate.dayOfWeek.value && !it.isRestDay }
            if (candidatePlan != null) {
                nextDayShort = candidateDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).uppercase()
                nextSplit = HabitRepository.toSingleWordSplit(candidatePlan.name).uppercase()
                nextMovesList = moves.filter { it.planId == candidatePlan.id }.sortedBy { it.sortOrder }
                break
            }
        }

        // Resolve each WorkoutLogEntity date reliably from dateIso (with completedAt fallback)
        val zone = ZoneId.systemDefault()
        val logsWithDates = logs.mapNotNull { log ->
            val parsed = runCatching { LocalDate.parse(log.dateIso.trim(), isoFormatter) }.getOrNull()
                ?: if (log.completedAt > 0L) {
                    runCatching { Instant.ofEpochMilli(log.completedAt).atZone(zone).toLocalDate() }.getOrNull()
                } else null
            if (parsed != null) log to parsed else null
        }

        // Active MON-SUN calendar week aggregation (synchronized directly with completed workout logs)
        val weekStart = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val weekEnd = weekStart.plusDays(6)
        val thisWeekLogs = logsWithDates.filter { (_, d) -> !d.isBefore(weekStart) && !d.isAfter(weekEnd) }

        val weeklyDone = thisWeekLogs.map { (_, d) -> d }.distinct().size
        val weeklyTarget = plans.count { !it.isRestDay }.coerceAtLeast(1)
        val weeklySets = thisWeekLogs.size

        // Active workout streak (consecutive scheduled workout days completed; rest & SICK days preserve streak)
        val loggedDates = logsWithDates.map { (_, d) -> d }.toSet()
        var workoutStreak = 0
        var cursor = today
        var guard = 0
        while (guard < 90) {
            guard += 1
            val cursorIso = cursor.format(isoFormatter)
            val planForDay = plans.firstOrNull { it.dayOfWeek == cursor.dayOfWeek.value }
            if (loggedDates.contains(cursor)) {
                workoutStreak += 1
                cursor = cursor.minusDays(1)
            } else if (planForDay == null || planForDay.isRestDay || sickDates.contains(cursorIso) || cursor == today) {
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        // Most recent completed workout
        val latestPair = logsWithDates.maxByOrNull { (log, d) ->
            if (log.completedAt > 0L) log.completedAt else d.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        }
        val prevDate = latestPair?.second
        val prevSessionLogs = if (prevDate != null) {
            logsWithDates.filter { (_, d) -> d == prevDate }.map { it.first }
        } else {
            emptyList()
        }
        val prevWeekday = prevDate?.dayOfWeek?.getDisplayName(TextStyle.SHORT, Locale.US)?.uppercase() ?: "--"
        val prevSplit = latestPair?.first?.planNameSnapshot?.let { HabitRepository.toSingleWordSplit(it).uppercase() } ?: "NONE"
        val prevSets = prevSessionLogs.size
        val prevMins = (prevSets * 2).coerceAtLeast(if (prevSets > 0) 1 else 0)

        // Muscle-group Readiness: dynamic 36h-48h cooldown based on timestamp + working set volume
        val libraryGroupByMove = WorkoutMoveEntity.STARTER_LIBRARY.associate {
            it.name.lowercase(Locale.US) to it.muscleGroup.lowercase(Locale.US)
        }
        val nowMs = System.currentTimeMillis()

        fun logTimestampMs(log: WorkoutLogEntity, date: LocalDate): Long {
            return if (log.completedAt > 0L) log.completedAt else date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        }

        fun groupReadiness(matchFn: (WorkoutLogEntity, String) -> Boolean): String {
            val matching = logsWithDates.filter { (log, _) ->
                val libGroup = libraryGroupByMove[log.moveNameSnapshot.lowercase(Locale.US)] ?: ""
                matchFn(log, libGroup)
            }
            if (matching.isEmpty()) return "READY"
            val mostRecentPair = matching.maxByOrNull { (l, d) -> logTimestampMs(l, d) } ?: return "READY"
            val lastDate = mostRecentPair.second
            val lastMs = logTimestampMs(mostRecentPair.first, lastDate)
            val sessionVolumeSets = matching.count { (_, d) -> d == lastDate }
            // Volume-scaled cooldown: 36h (<=8 sets), 42h (9-12 sets), 48h (>=13 sets)
            val cooldownHours = when {
                sessionVolumeSets >= 13 -> 48L
                sessionVolumeSets >= 9 -> 42L
                else -> 36L
            }
            val cooldownMs = cooldownHours * 60L * 60L * 1000L
            return if ((nowMs - lastMs) < cooldownMs) "RECOVERING" else "READY"
        }

        val upperStatus = groupReadiness { l, lib ->
            val p = l.planNameSnapshot.lowercase(Locale.US)
            val m = l.moveNameSnapshot.lowercase(Locale.US)
            lib == "push" || lib == "pull" ||
                "upper" in p || "push" in p || "pull" in p || "full" in p ||
                "pushup" in m || "pullup" in m || "chin" in m || "row" in m ||
                "press" in m || "curl" in m || "dip" in m || "flye" in m ||
                "tricep" in m || "bicep" in m || "lateral" in m || "face pull" in m
        }
        val lowerStatus = groupReadiness { l, lib ->
            val p = l.planNameSnapshot.lowercase(Locale.US)
            val m = l.moveNameSnapshot.lowercase(Locale.US)
            lib == "legs" ||
                "lower" in p || "legs" in p || "full" in p ||
                "squat" in m || "lunge" in m || "split" in m || "rdl" in m ||
                "deadlift" in m || "bridge" in m || "thrust" in m || "calf" in m ||
                "wall sit" in m || "step up" in m || "swing" in m
        }
        val coreStatus = groupReadiness { l, lib ->
            val p = l.planNameSnapshot.lowercase(Locale.US)
            val m = l.moveNameSnapshot.lowercase(Locale.US)
            lib == "core" ||
                "core" in p ||
                "plank" in m || "hollow" in m || "dead bug" in m || "crunch" in m ||
                "rollout" in m || "raise" in m || "flutter" in m || "twist" in m || "v-up" in m
        }

        RestDayTelemetry(
            isTodayRestDay = isTodayRest,
            todayWeekdayName = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US).uppercase(),
            upcomingDayShort = nextDayShort,
            upcomingSplitName = nextSplit,
            upcomingMoveCount = nextMovesList.size,
            upcomingMoves = nextMovesList,
            weeklyCompletedWorkouts = weeklyDone,
            weeklyTargetWorkouts = weeklyTarget,
            activeWorkoutStreak = workoutStreak,
            weeklyLoggedSets = weeklySets,
            previousWeekday = prevWeekday,
            previousSplit = prevSplit,
            previousSets = prevSets,
            previousMinutes = prevMins,
            upperReadiness = upperStatus,
            lowerReadiness = lowerStatus,
            coreReadiness = coreStatus,
            mobilityDone = todayStatus?.mobilityDone == true,
            walkDone = todayStatus?.walkDone == true,
            stretchDone = todayStatus?.stretchDone == true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RestDayTelemetry()
    )

    // Chronological PR detection & History grouping
    val workoutHistoryGroups: StateFlow<List<WorkoutDayHistoryGroup>> = workoutLogs.combine(workoutPlans) { logs, _ ->
        val chronological = logs.sortedWith(compareBy({ it.completedAt }, { it.id }))
        val bestByMove = mutableMapOf<String, Int>()
        val annotated = chronological.map { log ->
            val key = log.moveNameSnapshot.lowercase(Locale.US)
            val prevBest = bestByMove[key] ?: 0
            val isNewPr = log.achievedValue > prevBest
            if (isNewPr) {
                bestByMove[key] = log.achievedValue
            }
            WorkoutHistoryEntry(
                id = log.id,
                dateIso = log.dateIso,
                planName = log.planNameSnapshot,
                moveName = log.moveNameSnapshot,
                setNumber = log.setNumber,
                achievedValue = log.achievedValue,
                weightLabel = log.weightLabel,
                isPr = isNewPr
            )
        }

        annotated
            .reversed()
            .groupBy { "${it.dateIso}|${it.planName}" }
            .map { (_, entries) ->
                val first = entries.first()
                WorkoutDayHistoryGroup(
                    dateIso = first.dateIso,
                    planName = first.planName,
                    totalSets = entries.size,
                    totalVolume = entries.sumOf { it.achievedValue },
                    prCount = entries.count { it.isPr },
                    entries = entries
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // 8-Week Consistency Sparkline & Summary Stats for History Screen
    val weeklyConsistencyStats: StateFlow<WeeklyConsistencyStats> = workoutLogs.combine(workoutPlans) { logs, _ ->
        val today = LocalDate.now()
        val currentWeekMonday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val counts = MutableList(8) { 0 }
        val labels = MutableList(8) { idx ->
            val weekStart = currentWeekMonday.minusWeeks((7 - idx).toLong())
            if (idx == 7) "NOW" else "${weekStart.monthValue}/${weekStart.dayOfMonth}"
        }

        val distinctWorkoutDates = logs.mapNotNull {
            runCatching { LocalDate.parse(it.dateIso, isoFormatter) }.getOrNull()
        }.distinct()

        for (i in 0 until 8) {
            val start = currentWeekMonday.minusWeeks((7 - i).toLong())
            val end = start.plusDays(6)
            counts[i] = distinctWorkoutDates.count { d -> !d.isBefore(start) && !d.isAfter(end) }
        }

        // Estimate active workout minutes (~2 mins per logged set including work + rest)
        val totalSets = logs.size
        val activeMinutes = (totalSets * 2).coerceAtLeast(if (totalSets > 0) 1 else 0)

        WeeklyConsistencyStats(
            weeklySessionCounts = counts,
            weekLabels = labels,
            totalSetsLogged = totalSets,
            estimatedActiveMinutes = activeMinutes,
            targetSessionsPerWeek = 4
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WeeklyConsistencyStats()
    )

    // One-Tap Level Up Detector:
    // Whenever a WorkoutMoveEntity hits or exceeds its targetValue across ALL prescribed targetSets
    // for 2 consecutive sessions (after any previous Level Up ack timestamp), include its move.id
    val levelUpMoveIds: StateFlow<Set<Long>> = combine(
        workoutMoves,
        workoutLogs,
        themeRepository.levelUpAckMapFlow
    ) { moves, logs, ackMap ->
        val qualifyingIds = mutableSetOf<Long>()
        moves.forEach { move ->
            val ackAfterMs = ackMap[move.id] ?: 0L
            val moveLogs = logs
                .filter {
                    it.moveNameSnapshot.equals(move.name, ignoreCase = true) &&
                        it.completedAt > ackAfterMs
                }
            if (moveLogs.isNotEmpty()) {
                val sessionsNewestFirst = moveLogs
                    .groupBy { it.dateIso }
                    .entries
                    .sortedByDescending { it.key }
                    .take(2)

                if (sessionsNewestFirst.size >= 2) {
                    val bothSessionsHitFullTarget = sessionsNewestFirst.all { (_, sessionSets) ->
                        sessionSets.size >= move.targetSets &&
                            sessionSets.all { setLog -> setLog.achievedValue >= move.targetValue }
                    }
                    if (bothSessionsHitFullTarget) {
                        qualifyingIds.add(move.id)
                    }
                }
            }
        }
        qualifyingIds
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val lastMovePerformance: StateFlow<Map<String, Int>> = workoutLogs.combine(workoutPlans) { logs, _ ->
        val map = mutableMapOf<String, Int>()
        logs.sortedByDescending { it.completedAt }.forEach { log ->
            val key = log.moveNameSnapshot.lowercase(Locale.US)
            if (!map.containsKey(key)) {
                map[key] = log.achievedValue
            }
        }
        map
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    init {
        viewModelScope.launch {
            habitRepository.seedDefaultsIfNeeded()
        }

        // Observe Lock-Screen / Notification Rest Timer Action Buttons (+15s / Skip)
        viewModelScope.launch {
            WorkoutSessionCommandBus.commands.collect { command ->
                when (command) {
                    RestTimerCommand.ADD_15_SECONDS -> adjustSessionRestSeconds(15)
                    RestTimerCommand.SKIP_REST -> skipSessionRest()
                }
            }
        }

        // High-precision SystemClock.elapsedRealtime() Stopwatch Loop (survives Galaxy Z Fold 8 fold/unfold)
        viewModelScope.launch {
            while (true) {
                delay(150L)
                val state = _sessionState.value
                if (state.isSessionActive && state.isTimerRunning) {
                    val nowElapsed = SystemClock.elapsedRealtime()
                    val remainingMs = (timerTargetElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
                    val newSec = ceil(remainingMs / 1000.0).toInt()

                    if (newSec != state.remainingSeconds) {
                        updateSessionState(state.copy(remainingSeconds = newSec))

                        if (state.isResting) {
                            val nextMoveName = resolveCurrentSessionQueue().getOrNull(state.currentMoveIndex)?.name ?: "Set"
                            WorkoutTimerNotificationManager.showOrUpdateRestNotification(
                                context = appContext,
                                remainingSeconds = newSec,
                                nextMoveTitle = nextMoveName
                            )
                        }

                        if (newSec in 1..3 && newSec != lastAnnouncedSecond) {
                            lastAnnouncedSecond = newSec
                            WorkoutAudioHelper.playCountdownTick(appContext, soundMode.value)
                        }
                    }

                    if (remainingMs <= 0L) {
                        lastAnnouncedSecond = -1
                        WorkoutAudioHelper.playCountdownFinishChirp(appContext, soundMode.value)
                        if (state.isResting) {
                            WorkoutTimerNotificationManager.cancelRestNotification(appContext)
                            val queue = resolveCurrentSessionQueue()
                            val nextMove = queue.getOrNull(state.currentMoveIndex)
                            val nextTargetVal = nextMove?.targetValue ?: 20
                            val nextSec = if (nextMove?.mode == WorkoutMode.TIMED) nextTargetVal.coerceAtLeast(1) else 0
                            updateSessionState(
                                state.copy(
                                    isResting = false,
                                    isTimerRunning = false,
                                    currentInputVal = nextTargetVal,
                                    remainingSeconds = nextSec,
                                    totalSeconds = nextSec.coerceAtLeast(1)
                                )
                            )
                        } else {
                            // TIMED work interval finished -> pause at 00:00 ready to log set
                            updateSessionState(
                                state.copy(
                                    isTimerRunning = false,
                                    remainingSeconds = 0
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun restoreSessionStateFromHandle(): WorkoutSessionState {
        val isSessionActive = savedStateHandle[KEY_IS_SESSION_ACTIVE] ?: false
        val isResting = savedStateHandle[KEY_IS_RESTING] ?: false
        val isTimerRunning = savedStateHandle[KEY_IS_TIMER_RUNNING] ?: false
        val targetElapsed = savedStateHandle[KEY_TIMER_TARGET_ELAPSED] ?: 0L
        val pausedRemaining = savedStateHandle[KEY_TIMER_PAUSED_SEC] ?: 0
        val computedRemaining = if (isSessionActive && isTimerRunning && targetElapsed > 0L) {
            ceil(((targetElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)) / 1000.0).toInt()
        } else {
            pausedRemaining
        }

        return WorkoutSessionState(
            isSessionActive = isSessionActive,
            sessionCompleted = savedStateHandle[KEY_SESSION_COMPLETED] ?: false,
            selectedPlanId = savedStateHandle[KEY_SELECTED_PLAN_ID] ?: 1L,
            currentMoveIndex = savedStateHandle[KEY_CURRENT_MOVE_INDEX] ?: 0,
            currentSetNumber = savedStateHandle[KEY_CURRENT_SET_NUMBER] ?: 1,
            currentInputVal = savedStateHandle[KEY_CURRENT_INPUT_VAL] ?: 20,
            loggedSetsInSession = savedStateHandle[KEY_LOGGED_SETS] ?: 0,
            isResting = isResting,
            isTimerRunning = isTimerRunning && computedRemaining > 0,
            remainingSeconds = computedRemaining,
            totalSeconds = savedStateHandle[KEY_TIMER_TOTAL_SEC] ?: 60,
            tempoEnabled = savedStateHandle[KEY_TEMPO_ENABLED] ?: false
        )
    }

    private fun updateSessionState(newState: WorkoutSessionState) {
        _sessionState.value = newState
        savedStateHandle[KEY_IS_SESSION_ACTIVE] = newState.isSessionActive
        savedStateHandle[KEY_SESSION_COMPLETED] = newState.sessionCompleted
        savedStateHandle[KEY_SELECTED_PLAN_ID] = newState.selectedPlanId
        savedStateHandle[KEY_CURRENT_MOVE_INDEX] = newState.currentMoveIndex
        savedStateHandle[KEY_CURRENT_SET_NUMBER] = newState.currentSetNumber
        savedStateHandle[KEY_CURRENT_INPUT_VAL] = newState.currentInputVal
        savedStateHandle[KEY_LOGGED_SETS] = newState.loggedSetsInSession
        savedStateHandle[KEY_IS_RESTING] = newState.isResting
        savedStateHandle[KEY_IS_TIMER_RUNNING] = newState.isTimerRunning
        savedStateHandle[KEY_TIMER_PAUSED_SEC] = newState.remainingSeconds
        savedStateHandle[KEY_TIMER_TOTAL_SEC] = newState.totalSeconds
        savedStateHandle[KEY_TEMPO_ENABLED] = newState.tempoEnabled
    }

    fun resolveCurrentSessionQueue(): List<WorkoutMoveEntity> {
        val state = _sessionState.value
        val plan = workoutPlans.value.firstOrNull { it.id == state.selectedPlanId }
        val ramp = volumeRampPhase.value
        val base = workoutMoves.value
            .filter { it.planId == state.selectedPlanId }
            .sortedBy { it.sortOrder }
        return base.mapIndexed { idx, move ->
            val candidate = state.swappedMovesByIndex[idx] ?: move
            val lastVal = lastMovePerformance.value[candidate.name.lowercase(Locale.US)]
            val eff = WorkoutMoveEntity.computeEffectiveTargets(
                move = candidate,
                plan = plan,
                rampPhase = ramp,
                lastLoggedValue = lastVal
            )
            candidate.copy(
                targetSets = eff.sets,
                targetValue = eff.value,
                restSeconds = eff.restSeconds
            )
        }
    }

    fun selectWorkoutPlanForPreview(planId: Long) {
        val state = _sessionState.value
        if (!state.isSessionActive) {
            updateSessionState(state.copy(selectedPlanId = planId, sessionCompleted = false))
        }
    }

    fun startWorkoutSession(planId: Long) {
        val plan = workoutPlans.value.firstOrNull { it.id == planId }
        val baseMoves = workoutMoves.value.filter { it.planId == planId }.sortedBy { it.sortOrder }
        val rawFirst = baseMoves.firstOrNull() ?: return
        val lastVal = lastMovePerformance.value[rawFirst.name.lowercase(Locale.US)]
        val eff = WorkoutMoveEntity.computeEffectiveTargets(
            move = rawFirst,
            plan = plan,
            rampPhase = volumeRampPhase.value,
            lastLoggedValue = lastVal
        )
        val firstMove = rawFirst.copy(
            targetSets = eff.sets,
            targetValue = eff.value,
            restSeconds = eff.restSeconds
        )
        val firstSec = if (firstMove.mode == WorkoutMode.TIMED) firstMove.targetValue.coerceAtLeast(1) else 0
        timerTargetElapsedRealtimeMs = 0L
        lastAnnouncedSecond = -1
        WorkoutTimerNotificationManager.cancelRestNotification(appContext)

        updateSessionState(
            WorkoutSessionState(
                isSessionActive = true,
                sessionCompleted = false,
                selectedPlanId = planId,
                currentMoveIndex = 0,
                currentSetNumber = 1,
                currentInputVal = firstMove.targetValue,
                loggedSetsInSession = 0,
                isResting = false,
                isTimerRunning = false, // READY state for timed moves
                remainingSeconds = firstSec,
                totalSeconds = firstSec.coerceAtLeast(1),
                tempoEnabled = _sessionState.value.tempoEnabled,
                sessionVolumeTotal = 0,
                sessionStartedAtMs = System.currentTimeMillis(),
                lastCompletedDurationMinutes = 1,
                swappedMovesByIndex = emptyMap()
            )
        )
    }

    fun adjustCurrentInputVal(delta: Int) {
        val state = _sessionState.value
        updateSessionState(state.copy(currentInputVal = (state.currentInputVal + delta).coerceAtLeast(1)))
    }

    fun toggleWorkOrRestTimer() {
        val state = _sessionState.value
        if (!state.isSessionActive) return
        val nextRunning = !state.isTimerRunning
        lastAnnouncedSecond = -1
        if (nextRunning) {
            val secToRun = state.remainingSeconds.coerceAtLeast(1)
            timerTargetElapsedRealtimeMs = SystemClock.elapsedRealtime() + (secToRun * 1000L)
            updateSessionState(state.copy(isTimerRunning = true, remainingSeconds = secToRun))
        } else {
            val remainingMs = (timerTargetElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            val pausedSec = ceil(remainingMs / 1000.0).toInt()
            timerTargetElapsedRealtimeMs = 0L
            updateSessionState(state.copy(isTimerRunning = false, remainingSeconds = pausedSec))
        }
    }

    fun adjustSessionRestSeconds(deltaSec: Int) {
        val state = _sessionState.value
        if (!state.isSessionActive || !state.isResting) return
        val newRemaining = (state.remainingSeconds + deltaSec).coerceAtLeast(0)
        if (newRemaining == 0) {
            skipSessionRest()
            return
        }
        val newTotal = maxOf(state.totalSeconds, newRemaining)
        if (state.isTimerRunning) {
            timerTargetElapsedRealtimeMs = SystemClock.elapsedRealtime() + (newRemaining * 1000L)
        }
        updateSessionState(state.copy(remainingSeconds = newRemaining, totalSeconds = newTotal))
        val nextMoveName = resolveCurrentSessionQueue().getOrNull(state.currentMoveIndex)?.name ?: "Set"
        WorkoutTimerNotificationManager.showOrUpdateRestNotification(
            context = appContext,
            remainingSeconds = newRemaining,
            nextMoveTitle = nextMoveName
        )
    }

    fun skipSessionRest() {
        val state = _sessionState.value
        if (!state.isSessionActive || !state.isResting) return
        timerTargetElapsedRealtimeMs = 0L
        lastAnnouncedSecond = -1
        WorkoutTimerNotificationManager.cancelRestNotification(appContext)
        val queue = resolveCurrentSessionQueue()
        val nextMove = queue.getOrNull(state.currentMoveIndex)
        val nextTargetVal = nextMove?.targetValue ?: 20
        val nextSec = if (nextMove?.mode == WorkoutMode.TIMED) nextTargetVal.coerceAtLeast(1) else 0
        updateSessionState(
            state.copy(
                isResting = false,
                isTimerRunning = false,
                currentInputVal = nextTargetVal,
                remainingSeconds = nextSec,
                totalSeconds = nextSec.coerceAtLeast(1)
            )
        )
    }

    fun logActiveSessionSet() {
        val state = _sessionState.value
        if (!state.isSessionActive) return
        val queue = resolveCurrentSessionQueue()
        val move = queue.getOrNull(state.currentMoveIndex) ?: return
        val planName = workoutPlans.value.firstOrNull { it.id == state.selectedPlanId }?.name ?: "Workout"

        val isLastMove = state.currentMoveIndex >= queue.lastIndex
        val isLastSetOfMove = state.currentSetNumber >= move.targetSets
        val isFinalSetOfWorkout = isLastMove && isLastSetOfMove

        val achieved = if (move.mode == WorkoutMode.TIMED) {
            val elapsed = state.totalSeconds - state.remainingSeconds
            if (elapsed > 0) elapsed else move.targetValue
        } else {
            state.currentInputVal
        }

        logWorkoutSet(
            planName = planName,
            moveName = move.name,
            setNumber = state.currentSetNumber,
            achievedValue = achieved,
            weightLabel = move.weightLabel,
            isFinalSetOfWorkout = isFinalSetOfWorkout
        )

        val updatedVolume = state.sessionVolumeTotal + achieved
        if (isFinalSetOfWorkout) {
            timerTargetElapsedRealtimeMs = 0L
            WorkoutTimerNotificationManager.cancelRestNotification(appContext)
            val totalSetsDone = state.loggedSetsInSession + 1
            val elapsedMins = if (state.sessionStartedAtMs > 0L) {
                ((System.currentTimeMillis() - state.sessionStartedAtMs) / 60_000L).toInt().coerceAtLeast(1)
            } else {
                (totalSetsDone * 2).coerceAtLeast(1)
            }
            _summaryEffortTag.value = null
            updateSessionState(
                state.copy(
                    isSessionActive = false,
                    isResting = false,
                    isTimerRunning = false,
                    sessionCompleted = true,
                    loggedSetsInSession = totalSetsDone,
                    sessionVolumeTotal = updatedVolume,
                    lastCompletedDurationMinutes = elapsedMins,
                    lastCompletedPlanName = planName
                )
            )
        } else {
            val nextMoveIdx = if (isLastSetOfMove) state.currentMoveIndex + 1 else state.currentMoveIndex
            val nextSetNum = if (isLastSetOfMove) 1 else state.currentSetNumber + 1
            val restSec = move.restSeconds.coerceAtLeast(15)
            timerTargetElapsedRealtimeMs = SystemClock.elapsedRealtime() + (restSec * 1000L)
            lastAnnouncedSecond = -1

            updateSessionState(
                state.copy(
                    currentMoveIndex = nextMoveIdx,
                    currentSetNumber = nextSetNum,
                    loggedSetsInSession = state.loggedSetsInSession + 1,
                    sessionVolumeTotal = updatedVolume,
                    isResting = true,
                    isTimerRunning = true,
                    remainingSeconds = restSec,
                    totalSeconds = restSec
                )
            )

            val upcomingMoveName = queue.getOrNull(nextMoveIdx)?.name ?: move.name
            WorkoutTimerNotificationManager.showOrUpdateRestNotification(
                context = appContext,
                remainingSeconds = restSec,
                nextMoveTitle = upcomingMoveName
            )
        }
    }

    fun swapActiveSessionMove(
        newName: String,
        newMode: WorkoutMode,
        newTargetVal: Int,
        permanent: Boolean = false
    ) {
        val state = _sessionState.value
        val baseMoves = workoutMoves.value
            .filter { it.planId == state.selectedPlanId }
            .sortedBy { it.sortOrder }
        val baseMove = baseMoves.getOrNull(state.currentMoveIndex)
        val queue = resolveCurrentSessionQueue()
        val current = queue.getOrNull(state.currentMoveIndex) ?: return
        val cleanName = HabitRepository.sanitizeTwoWordLabel(newName)
        if (permanent && baseMove != null) {
            updateWorkoutMove(
                move = baseMove,
                name = cleanName,
                mode = newMode,
                targetSets = baseMove.targetSets,
                targetValue = newTargetVal,
                restSeconds = baseMove.restSeconds,
                weightLabel = baseMove.weightLabel,
                blockType = baseMove.blockType
            )
        }
        val swapped = current.copy(
            name = cleanName,
            mode = newMode,
            targetValue = newTargetVal
        )
        val updatedSwaps = state.swappedMovesByIndex.toMutableMap().apply {
            put(state.currentMoveIndex, swapped)
        }
        val nextSec = if (newMode == WorkoutMode.TIMED && !state.isResting) newTargetVal.coerceAtLeast(1) else state.remainingSeconds
        if (!state.isResting) {
            timerTargetElapsedRealtimeMs = 0L
        }
        updateSessionState(
            state.copy(
                swappedMovesByIndex = updatedSwaps,
                currentInputVal = newTargetVal,
                isTimerRunning = if (state.isResting) state.isTimerRunning else false,
                remainingSeconds = nextSec,
                totalSeconds = if (!state.isResting) nextSec.coerceAtLeast(1) else state.totalSeconds
            )
        )
    }

    fun exitWorkoutWithoutCompletion() {
        timerTargetElapsedRealtimeMs = 0L
        WorkoutTimerNotificationManager.cancelRestNotification(appContext)
        updateSessionState(
            _sessionState.value.copy(
                isSessionActive = false,
                isResting = false,
                isTimerRunning = false
            )
        )
    }

    fun confirmFinishWorkoutEarly() {
        val currentState = _sessionState.value
        preFinishSessionSnapshot = currentState
        timerTargetElapsedRealtimeMs = 0L
        WorkoutTimerNotificationManager.cancelRestNotification(appContext)
        val planName = workoutPlans.value.firstOrNull { it.id == currentState.selectedPlanId }?.name ?: "Workout"
        _summaryEffortTag.value = null
        val elapsedMins = if (currentState.sessionStartedAtMs > 0L) {
            ((System.currentTimeMillis() - currentState.sessionStartedAtMs) / 60_000L).toInt().coerceAtLeast(1)
        } else {
            (currentState.loggedSetsInSession * 2).coerceAtLeast(1)
        }
        updateSessionState(
            currentState.copy(
                isSessionActive = false,
                isResting = false,
                isTimerRunning = false,
                sessionCompleted = true,
                lastCompletedDurationMinutes = elapsedMins,
                lastCompletedPlanName = planName
            )
        )
        finishWorkoutAndCompleteVigor()
        _undoEvents.tryEmit(UndoSnackbarEvent("Session Finished", UndoAction.ResumeEarlyFinish))
    }

    fun dismissSessionSummary() {
        updateSessionState(_sessionState.value.copy(sessionCompleted = false))
    }

    fun toggleTempoPacer() {
        val state = _sessionState.value
        updateSessionState(state.copy(tempoEnabled = !state.tempoEnabled))
    }

    fun toggleWorkoutSound() {
        viewModelScope.launch {
            themeRepository.setWorkoutSoundMode(soundMode.value.next())
        }
    }

    fun setSoundMode(mode: SoundMode) {
        viewModelScope.launch {
            themeRepository.setWorkoutSoundMode(mode)
        }
    }

    fun saveSummaryEffortTag(tag: EffortTag) {
        _summaryEffortTag.value = tag
        val planName = _sessionState.value.lastCompletedPlanName.ifBlank {
            workoutPlans.value.firstOrNull { it.id == _sessionState.value.selectedPlanId }?.name ?: "Workout"
        }
        val todayIso = LocalDate.now().format(isoFormatter)
        viewModelScope.launch {
            habitRepository.saveSessionEffortTag(todayIso, planName, tag.key)
        }
    }

    fun toggleSelectedDateRecovery() {
        val iso = _selectedDate.value.format(isoFormatter)
        viewModelScope.launch {
            habitRepository.toggleRecoveryDay(iso)
        }
    }

    fun performUndo(action: UndoAction) {
        when (action) {
            is UndoAction.HabitToggle -> {
                viewModelScope.launch {
                    habitRepository.toggleTaskCompletion(action.logId)
                }
            }
            UndoAction.ResumeEarlyFinish -> {
                preFinishSessionSnapshot?.let { snapshot ->
                    updateSessionState(snapshot.copy(isSessionActive = true, sessionCompleted = false, isTimerRunning = false))
                    preFinishSessionSnapshot = null
                }
            }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportToUri(uri)
            val msg = result.getOrElse { "Export Failed" }
            _undoEvents.tryEmit(UndoSnackbarEvent(msg, null))
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.importFromUri(uri)
            val msg = result.getOrElse { "Import Failed" }
            _undoEvents.tryEmit(UndoSnackbarEvent(msg, null))
        }
    }

    fun levelUpMove(move: WorkoutMoveEntity) {
        val increment = if (move.mode == WorkoutMode.TIMED) 5 else 2
        val newTarget = (move.targetValue + increment).coerceAtMost(600)
        viewModelScope.launch {
            habitRepository.updateWorkoutMove(
                move = move,
                name = move.name,
                mode = move.mode,
                targetSets = move.targetSets,
                targetValue = newTarget,
                restSeconds = move.restSeconds,
                weightLabel = move.weightLabel
            )
            themeRepository.recordLevelUpTimestamp(move.id, System.currentTimeMillis())
        }
    }

    private fun buildDayCellSummary(
        cellDate: LocalDate,
        displayedMonth: YearMonth,
        today: LocalDate,
        selectedDate: LocalDate,
        dayLogs: List<DailyLogEntity>,
        templates: List<HabitTemplateEntity>,
        currentPalette: SlatePalette,
        defaultCatColors: Map<Long, Long>,
        hasCompletedWorkout: Boolean = false,
        isRecovery: Boolean = false
    ): DayCellSummary {
        val projectedCount = templates.count {
            it.listType == HabitListType.DAILY ||
                (it.listType == HabitListType.WEEKLY && it.dayOfWeek == cellDate.dayOfWeek.value)
        }
        val totalCount = if (dayLogs.isNotEmpty()) dayLogs.size else projectedCount
        val completedLogs = dayLogs.filter { it.isCompleted }
        val taskSegments = completedLogs.map { log ->
            currentPalette.categoryColors[log.categoryIdSnapshot]
                ?: defaultCatColors[log.categoryIdSnapshot]
                ?: 0xFF10B981L
        }
        val distinctColors = taskSegments.distinct()

        return DayCellSummary(
            date = cellDate,
            isCurrentMonth = YearMonth.from(cellDate) == displayedMonth,
            isToday = cellDate == today,
            isSelected = cellDate == selectedDate,
            totalCount = totalCount,
            completedCount = completedLogs.size,
            completedCategoryColors = distinctColors,
            completedTaskColorSegments = taskSegments,
            hasCompletedWorkout = hasCompletedWorkout,
            isRecovery = isRecovery
        )
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun selectSettingsSubTab(subTab: SettingsSubTab) {
        _settingsSubTab.value = subTab
    }

    fun selectWorkoutSubTab(subTab: WorkoutSubTab) {
        _workoutSubTab.value = subTab
    }

    fun openWorkoutSessionForDate(date: LocalDate) {
        _selectedDate.value = date
        val matchingPlan = workoutPlans.value.firstOrNull { it.dayOfWeek == date.dayOfWeek.value && !it.isRestDay }
        if (matchingPlan != null && !_sessionState.value.isSessionActive) {
            selectWorkoutPlanForPreview(matchingPlan.id)
        }
        _workoutSubTab.value = WorkoutSubTab.SESSION
        _activeTab.value = MainTab.WORKOUT
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        if (YearMonth.from(date) != _displayedMonth.value) {
            _displayedMonth.value = YearMonth.from(date)
        }
        viewModelScope.launch {
            habitRepository.ensureSnapshotForDate(date)
        }
    }

    fun shiftMonth(deltaMonths: Long) {
        _displayedMonth.value = _displayedMonth.value.plusMonths(deltaMonths)
    }

    fun shiftWeek(deltaWeeks: Long) {
        val targetDate = _selectedDate.value.plusWeeks(deltaWeeks)
        selectDate(targetDate)
    }

    private var lastObservedToday: LocalDate = LocalDate.now()

    fun refreshCurrentDateIfNeeded() {
        val now = LocalDate.now()
        if (now != lastObservedToday) {
            lastObservedToday = now
            _todayDate.value = now
            _selectedDate.value = now
            _displayedMonth.value = YearMonth.from(now)
            viewModelScope.launch {
                habitRepository.ensureSnapshotForDate(now)
            }
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        lastObservedToday = today
        _todayDate.value = today
        _displayedMonth.value = YearMonth.from(today)
        selectDate(today)
    }

    fun swapPreviewMove(move: WorkoutMoveEntity, newName: String, newMode: WorkoutMode, newTargetVal: Int) {
        updateWorkoutMove(
            move = move,
            name = newName,
            mode = newMode,
            targetSets = move.targetSets,
            targetValue = newTargetVal,
            restSeconds = move.restSeconds,
            weightLabel = move.weightLabel,
            blockType = move.blockType
        )
    }

    fun toggleTask(task: DisplayTaskItem) {
        if (task.isFuturePreview || task.id <= 0L) return
        viewModelScope.launch {
            val celebrate = habitRepository.toggleTaskCompletion(task.id)
            if (celebrate) {
                _confettiTrigger.value += 1
            }
            _undoEvents.tryEmit(
                UndoSnackbarEvent(
                    message = if (!task.isCompleted) "Done: ${task.title}" else "Unchecked: ${task.title}",
                    action = UndoAction.HabitToggle(task.id)
                )
            )
        }
    }

    fun clearConfettiTrigger() {
        _confettiTrigger.value = 0
    }

    fun addTemplate(title: String, categoryId: Long, listType: HabitListType, dayOfWeek: Int) {
        viewModelScope.launch {
            habitRepository.addTemplate(title, categoryId, listType, dayOfWeek)
        }
    }

    fun updateTemplate(template: HabitTemplateEntity, newTitle: String, newCategoryId: Long) {
        viewModelScope.launch {
            habitRepository.updateTemplate(template, newTitle, newCategoryId)
        }
    }

    fun moveTemplate(template: HabitTemplateEntity, moveUp: Boolean) {
        viewModelScope.launch {
            habitRepository.moveTemplateOrder(template, moveUp)
        }
    }

    fun deleteTemplate(template: HabitTemplateEntity) {
        viewModelScope.launch {
            habitRepository.deleteTemplate(template)
        }
    }

    fun applyThemePreset(preset: SlatePalette) {
        viewModelScope.launch {
            themeRepository.applyPreset(preset)
            habitRepository.refreshWidgets()
        }
    }

    fun updateSurfaceColor(slot: SurfaceSlot, colorHex: Long) {
        viewModelScope.launch {
            themeRepository.updateSurfaceColor(slot, colorHex)
            habitRepository.refreshWidgets()
        }
    }

    fun saveCategory(id: Long?, name: String, colorHex: Long) {
        viewModelScope.launch {
            habitRepository.saveCategory(id, name, colorHex)
        }
    }

    fun toggleOwnedGear(gearName: String) {
        viewModelScope.launch {
            themeRepository.toggleOwnedGear(gearName)
        }
    }

    fun setVolumeRampPhase(phase: VolumeRampPhase) {
        viewModelScope.launch {
            themeRepository.setVolumeRampPhase(phase)
        }
    }

    fun stepVolumeRampPhase(delta: Int) {
        val all = VolumeRampPhase.entries
        val idx = all.indexOf(volumeRampPhase.value)
        val next = all[(idx + delta).coerceIn(0, all.lastIndex)]
        setVolumeRampPhase(next)
    }

    fun logWeightCheckIn(weightTenths: Int) {
        val todayIso = LocalDate.now().format(isoFormatter)
        viewModelScope.launch {
            habitRepository.logWeightCheckIn(todayIso, weightTenths)
            val formatted = String.format(Locale.US, "%.1f LB", weightTenths / 10.0)
            _undoEvents.tryEmit(UndoSnackbarEvent("LOGGED $formatted", null))
        }
    }

    fun toggleRecoveryChecklistItem(itemKey: String) {
        val todayIso = LocalDate.now().format(isoFormatter)
        viewModelScope.launch {
            habitRepository.toggleRecoveryChecklistItem(todayIso, itemKey)
        }
    }

    fun openRoutineSetupModal() {
        _showRoutineSetupModal.value = true
    }

    fun dismissRoutineSetupModal() {
        _showRoutineSetupModal.value = false
    }

    fun resetRoutinesNonDestructive() {
        viewModelScope.launch {
            exitWorkoutWithoutCompletion()
            habitRepository.resetRoutinesNonDestructive()
            _showRoutineSetupModal.value = true
            _workoutSubTab.value = WorkoutSubTab.SESSION
            _activeTab.value = MainTab.WORKOUT
        }
    }

    fun applyGearTailoredPreset(tierKey: String) {
        viewModelScope.launch {
            habitRepository.applyGearTailoredPreset(tierKey, ownedGear.value)
            _showRoutineSetupModal.value = false
        }
    }

    fun updateWorkoutPlan(plan: WorkoutPlanEntity, newName: String, isRestDay: Boolean) {
        viewModelScope.launch {
            habitRepository.updateWorkoutPlan(plan, newName, isRestDay)
        }
    }

    fun updateWorkoutPlanScale(plan: WorkoutPlanEntity, repStepOffset: Int, setStepOffset: Int) {
        viewModelScope.launch {
            habitRepository.updateWorkoutPlanScale(plan, repStepOffset, setStepOffset)
        }
    }

    fun applyWorkoutSplitPreset(presetKey: String) {
        viewModelScope.launch {
            habitRepository.applyWorkoutSplitPreset(presetKey)
        }
    }

    fun addWorkoutMove(
        planId: Long,
        name: String,
        mode: WorkoutMode,
        targetSets: Int,
        targetValue: Int,
        restSeconds: Int,
        weightLabel: String,
        blockType: String = "MAIN"
    ) {
        viewModelScope.launch {
            habitRepository.addWorkoutMove(planId, name, mode, targetSets, targetValue, restSeconds, weightLabel, blockType)
        }
    }

    fun updateWorkoutMove(
        move: WorkoutMoveEntity,
        name: String,
        mode: WorkoutMode,
        targetSets: Int,
        targetValue: Int,
        restSeconds: Int,
        weightLabel: String,
        blockType: String = move.blockType
    ) {
        viewModelScope.launch {
            habitRepository.updateWorkoutMove(move, name, mode, targetSets, targetValue, restSeconds, weightLabel, blockType)
        }
    }

    fun reorderWorkoutMove(move: WorkoutMoveEntity, moveUp: Boolean) {
        viewModelScope.launch {
            habitRepository.reorderWorkoutMove(move, moveUp)
        }
    }

    fun deleteWorkoutMove(moveId: Long) {
        viewModelScope.launch {
            habitRepository.deleteWorkoutMove(moveId)
        }
    }

    fun logWorkoutSet(
        planName: String,
        moveName: String,
        setNumber: Int,
        achievedValue: Int,
        weightLabel: String,
        isFinalSetOfWorkout: Boolean
    ) {
        viewModelScope.launch {
            habitRepository.logWorkoutSet(
                planName = planName,
                moveName = moveName,
                setNumber = setNumber,
                achievedValue = achievedValue,
                weightLabel = weightLabel
            )
            if (isFinalSetOfWorkout) {
                val celebrate = habitRepository.completeTodayVigorTasksFromWorkout()
                if (celebrate) {
                    _confettiTrigger.value += 1
                }
            }
        }
    }

    fun finishWorkoutAndCompleteVigor() {
        viewModelScope.launch {
            val celebrate = habitRepository.completeTodayVigorTasksFromWorkout()
            if (celebrate) {
                _confettiTrigger.value += 1
            }
        }
    }

    companion object {
        private const val KEY_IS_SESSION_ACTIVE = "ws_is_active"
        private const val KEY_SESSION_COMPLETED = "ws_completed"
        private const val KEY_SELECTED_PLAN_ID = "ws_plan_id"
        private const val KEY_CURRENT_MOVE_INDEX = "ws_move_idx"
        private const val KEY_CURRENT_SET_NUMBER = "ws_set_num"
        private const val KEY_CURRENT_INPUT_VAL = "ws_input_val"
        private const val KEY_LOGGED_SETS = "ws_logged_sets"
        private const val KEY_IS_RESTING = "ws_is_resting"
        private const val KEY_IS_TIMER_RUNNING = "ws_timer_running"
        private const val KEY_TIMER_TARGET_ELAPSED = "ws_target_elapsed"
        private const val KEY_TIMER_PAUSED_SEC = "ws_paused_sec"
        private const val KEY_TIMER_TOTAL_SEC = "ws_total_sec"
        private const val KEY_TEMPO_ENABLED = "ws_tempo_enabled"
    }
}
