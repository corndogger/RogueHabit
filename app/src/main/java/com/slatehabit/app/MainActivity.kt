package com.slatehabit.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slatehabit.app.ui.components.ConfettiOverlay
import com.slatehabit.app.ui.screens.SettingsScreen
import com.slatehabit.app.ui.screens.TodayScreen
import com.slatehabit.app.ui.screens.WorkoutScreen
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.SlateHabitTheme
import com.slatehabit.app.ui.viewmodel.MainTab
import com.slatehabit.app.ui.viewmodel.SlateHabitViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: SlateHabitViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.refreshCurrentDateIfNeeded()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val userPalette by viewModel.palette.collectAsStateWithLifecycle()
            val soundMode by viewModel.soundMode.collectAsStateWithLifecycle()
            val ownedGear by viewModel.ownedGear.collectAsStateWithLifecycle()
            val volumeRampPhase by viewModel.volumeRampPhase.collectAsStateWithLifecycle()
            val bodyWeightState by viewModel.bodyWeightState.collectAsStateWithLifecycle()
            val todayCompletedSession by viewModel.todayCompletedSession.collectAsStateWithLifecycle()
            val showRoutineSetupModal by viewModel.showRoutineSetupModal.collectAsStateWithLifecycle()
            val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
            val settingsSubTab by viewModel.settingsSubTab.collectAsStateWithLifecycle()
            val workoutSubTab by viewModel.workoutSubTab.collectAsStateWithLifecycle()
            val displayedMonth by viewModel.displayedMonth.collectAsStateWithLifecycle()
            val calendarCells by viewModel.calendarGridCells.collectAsStateWithLifecycle()
            val weekStripCells by viewModel.weekStripCells.collectAsStateWithLifecycle()
            val calendarStats by viewModel.calendarStats.collectAsStateWithLifecycle()
            val dateTasksState by viewModel.selectedDateTasksState.collectAsStateWithLifecycle()
            val isSelectedDateRecovery by viewModel.isSelectedDateRecovery.collectAsStateWithLifecycle()
            val weeklyRecap by viewModel.weeklyRecap.collectAsStateWithLifecycle()
            val restDayTelemetry by viewModel.restDayTelemetry.collectAsStateWithLifecycle()
            val categories by viewModel.categories.collectAsStateWithLifecycle()
            val templates by viewModel.activeTemplates.collectAsStateWithLifecycle()
            val workoutPlans by viewModel.workoutPlans.collectAsStateWithLifecycle()
            val workoutMoves by viewModel.workoutMoves.collectAsStateWithLifecycle()
            val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
            val lastWorkoutWasWrecked by viewModel.lastWorkoutWasWrecked.collectAsStateWithLifecycle()
            val summaryEffortTag by viewModel.summaryEffortTag.collectAsStateWithLifecycle()
            val levelUpMoveIds by viewModel.levelUpMoveIds.collectAsStateWithLifecycle()
            val consistencyStats by viewModel.weeklyConsistencyStats.collectAsStateWithLifecycle()
            val workoutHistoryGroups by viewModel.workoutHistoryGroups.collectAsStateWithLifecycle()
            val lastMovePerformance by viewModel.lastMovePerformance.collectAsStateWithLifecycle()
            val confettiTrigger by viewModel.confettiTrigger.collectAsStateWithLifecycle()

            var workoutActiveSetsBadge by remember { mutableStateOf<String?>(null) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.undoEvents.collect { event ->
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val dismissJob = launch {
                        delay(3000L)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.action != null) "UNDO" else null,
                        duration = SnackbarDuration.Indefinite
                    )
                    dismissJob.cancel()
                    if (result == SnackbarResult.ActionPerformed && event.action != null) {
                        viewModel.performUndo(event.action)
                    }
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = {}
            )

            LaunchedEffect(activeTab) {
                if (activeTab == MainTab.WORKOUT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            // Unified Theme Lock across ALL tabs (TODAY, WORKOUT, SETTINGS) — zero light/dark flash on tab switch
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    val useLightBars = userPalette.isLightTheme
                    window.statusBarColor = Color(userPalette.cardHex).toArgb()
                    window.navigationBarColor = Color(userPalette.cardHex).toArgb()
                    val insetsController = WindowCompat.getInsetsController(window, view)
                    insetsController.isAppearanceLightStatusBars = useLightBars
                    insetsController.isAppearanceLightNavigationBars = useLightBars
                }
            }

            val currentSessionQueue = remember(sessionState, workoutMoves, workoutPlans, volumeRampPhase, lastMovePerformance) {
                viewModel.resolveCurrentSessionQueue()
            }

            SlateHabitTheme(palette = userPalette) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(userPalette.backdropHex))
                ) {
                    val isWideScreen = maxWidth >= 600.dp

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color(userPalette.backdropHex),
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    shape = RoundedCornerShape(0.dp),
                                    containerColor = Color(userPalette.cardHex),
                                    contentColor = Color(userPalette.textPrimaryHex),
                                    actionColor = Color(userPalette.categoryColors[1L] ?: 0xFFEF4444L)
                                )
                            }
                        },
                        topBar = {
                            SharpTopHeader(
                                activeTab = activeTab,
                                headerDateLabel = dateTasksState.headerDateLabel,
                                totalCompleted = dateTasksState.totalCompletedCount,
                                totalTasks = dateTasksState.totalTasksCount,
                                isRecoveryDay = dateTasksState.isRecoveryDay,
                                workoutActiveSetsBadge = workoutActiveSetsBadge,
                                isWideScreen = isWideScreen,
                                onSelectTab = viewModel::selectTab
                            )
                        },
                        bottomBar = {
                            if (!isWideScreen) {
                                SharpBottomTabBar(
                                    activeTab = activeTab,
                                    onSelectTab = viewModel::selectTab
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .then(if (isWideScreen) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            when (activeTab) {
                                MainTab.TODAY -> TodayScreen(
                                    displayedMonth = displayedMonth,
                                    calendarCells = calendarCells,
                                    weekStripCells = weekStripCells,
                                    calendarStats = calendarStats,
                                    dateTasksState = dateTasksState,
                                    isSelectedDateRecovery = isSelectedDateRecovery,
                                    weeklyRecap = weeklyRecap,
                                    onToggleRecovery = viewModel::toggleSelectedDateRecovery,
                                    onSelectDate = viewModel::selectDate,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onShiftWeek = viewModel::shiftWeek,
                                    onJumpToday = viewModel::jumpToToday,
                                    onToggleTask = viewModel::toggleTask,
                                    onOpenWorkoutForDate = viewModel::openWorkoutSessionForDate
                                )

                                MainTab.WORKOUT -> WorkoutScreen(
                                    subTab = workoutSubTab,
                                    onSelectSubTab = viewModel::selectWorkoutSubTab,
                                    selectedDate = dateTasksState.selectedDate,
                                    plans = workoutPlans,
                                    allMoves = workoutMoves,
                                    sessionState = sessionState,
                                    sessionQueue = currentSessionQueue,
                                    soundMode = soundMode,
                                    ownedGear = ownedGear,
                                    volumeRampPhase = volumeRampPhase,
                                    bodyWeightState = bodyWeightState,
                                    todayCompletedSession = todayCompletedSession,
                                    showRoutineSetupModal = showRoutineSetupModal,
                                    lastWorkoutWasWrecked = lastWorkoutWasWrecked,
                                    summaryEffortTag = summaryEffortTag,
                                    weeklyRecap = weeklyRecap,
                                    restDayTelemetry = restDayTelemetry,
                                    levelUpMoveIds = levelUpMoveIds,
                                    consistencyStats = consistencyStats,
                                    historyGroups = workoutHistoryGroups,
                                    lastMovePerformance = lastMovePerformance,
                                    onCycleSoundMode = viewModel::toggleWorkoutSound,
                                    onToggleGear = viewModel::toggleOwnedGear,
                                    onSetVolumeRampPhase = viewModel::setVolumeRampPhase,
                                    onStepVolumeRampPhase = viewModel::stepVolumeRampPhase,
                                    onLogWeightCheckIn = viewModel::logWeightCheckIn,
                                    onToggleRecoveryItem = viewModel::toggleRecoveryChecklistItem,
                                    onOpenRoutineSetup = viewModel::openRoutineSetupModal,
                                    onDismissRoutineSetup = viewModel::dismissRoutineSetupModal,
                                    onApplyGearPreset = viewModel::applyGearTailoredPreset,
                                    onSelectPlanForPreview = viewModel::selectWorkoutPlanForPreview,
                                    onStartSession = viewModel::startWorkoutSession,
                                    onAdjustSessionInput = viewModel::adjustCurrentInputVal,
                                    onToggleSessionTimer = viewModel::toggleWorkOrRestTimer,
                                    onAdjustSessionRest = viewModel::adjustSessionRestSeconds,
                                    onSkipSessionRest = viewModel::skipSessionRest,
                                    onLogSessionSet = viewModel::logActiveSessionSet,
                                    onSwapSessionMove = viewModel::swapActiveSessionMove,
                                    onSwapPreviewMove = viewModel::swapPreviewMove,
                                    onExitSession = viewModel::exitWorkoutWithoutCompletion,
                                    onConfirmFinishEarly = viewModel::confirmFinishWorkoutEarly,
                                    onDismissSummary = viewModel::dismissSessionSummary,
                                    onSaveEffortTag = viewModel::saveSummaryEffortTag,
                                    onToggleTempo = viewModel::toggleTempoPacer,
                                    onLevelUpMove = viewModel::levelUpMove,
                                    onApplySplitPreset = viewModel::applyWorkoutSplitPreset,
                                    onUpdatePlan = viewModel::updateWorkoutPlan,
                                    onUpdatePlanScale = viewModel::updateWorkoutPlanScale,
                                    onAddMove = viewModel::addWorkoutMove,
                                    onUpdateMove = viewModel::updateWorkoutMove,
                                    onReorderMove = viewModel::reorderWorkoutMove,
                                    onDeleteMove = viewModel::deleteWorkoutMove,
                                    onUpdateActiveSetsBadge = { workoutActiveSetsBadge = it }
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    subTab = settingsSubTab,
                                    onSelectSubTab = viewModel::selectSettingsSubTab,
                                    templates = templates,
                                    categories = categories,
                                    palette = userPalette,
                                    ownedGear = ownedGear,
                                    soundMode = soundMode,
                                    onToggleGear = viewModel::toggleOwnedGear,
                                    onSetSoundMode = viewModel::setSoundMode,
                                    onResetRoutines = viewModel::resetRoutinesNonDestructive,
                                    onExportBackup = viewModel::exportBackup,
                                    onImportBackup = viewModel::importBackup,
                                    onAddTemplate = viewModel::addTemplate,
                                    onUpdateTemplate = viewModel::updateTemplate,
                                    onMoveTemplate = viewModel::moveTemplate,
                                    onDeleteTemplate = viewModel::deleteTemplate,
                                    onApplyPreset = viewModel::applyThemePreset,
                                    onUpdateSurfaceColor = viewModel::updateSurfaceColor,
                                    onSaveCategory = viewModel::saveCategory
                                )
                            }
                        }
                    }

                    ConfettiOverlay(
                        triggerKey = confettiTrigger,
                        categoryColorHexes = categories.map { userPalette.categoryColors[it.id] ?: it.colorHex },
                        onFinished = viewModel::clearConfettiTrigger
                    )
                }
            }
        }
    }
}

@Composable
private fun SharpTopHeader(
    activeTab: MainTab,
    headerDateLabel: String,
    totalCompleted: Int,
    totalTasks: Int,
    isRecoveryDay: Boolean,
    workoutActiveSetsBadge: String?,
    isWideScreen: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalSlatePalette.current
    val headerTitle = if (activeTab == MainTab.TODAY) {
        headerDateLabel.uppercase()
    } else {
        activeTab.title.uppercase()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(palette.cardHex))
            .border(width = 1.dp, color = Color(palette.borderHex))
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = Color(palette.textPrimaryHex)
            )

            if (activeTab == MainTab.WORKOUT) {
                if (workoutActiveSetsBadge != null) {
                    Box(
                        modifier = Modifier
                            .background(Color(palette.backdropHex))
                            .border(width = 1.dp, color = Color(palette.borderHex))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = workoutActiveSetsBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(palette.textPrimaryHex)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .background(Color(palette.backdropHex))
                        .border(width = 1.dp, color = Color(palette.borderHex))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$totalCompleted / $totalTasks",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (totalTasks > 0 && totalCompleted >= totalTasks) {
                            Color(0xFF10B981)
                        } else {
                            Color(palette.textSecondaryHex)
                        }
                    )
                }

                // Explicit SICK badge on TODAY header when SICK streak shield is ON
                if (activeTab == MainTab.TODAY && isRecoveryDay) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFF59E0B).copy(alpha = 0.22f))
                            .border(width = 1.dp, color = Color(0xFFF59E0B))
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SICK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF59E0B)
                        )
                    }
                }
            }
        }

        // Locked Primary Navigation Tabs: TODAY, WORKOUT + Square Settings Cog Icon Button
        if (isWideScreen) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    if (tab == MainTab.SETTINGS) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(if (selected) Color(palette.backdropHex) else Color(palette.cardHex))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(palette.textPrimaryHex) else Color(palette.borderHex)
                                )
                                .clickable { onSelectTab(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Sharp.Settings,
                                contentDescription = "Settings",
                                tint = if (selected) Color(palette.textPrimaryHex) else Color(palette.textSecondaryHex),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .background(if (selected) Color(palette.backdropHex) else Color(palette.cardHex))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(palette.textPrimaryHex) else Color(palette.borderHex)
                                )
                                .clickable { onSelectTab(tab) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tab.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color(palette.textPrimaryHex) else Color(palette.textSecondaryHex)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharpBottomTabBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalSlatePalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(palette.cardHex))
            .border(width = 1.dp, color = Color(palette.borderHex))
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == activeTab
            if (tab == MainTab.SETTINGS) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(if (selected) Color(palette.backdropHex) else Color(palette.cardHex))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color(palette.textPrimaryHex) else Color(palette.borderHex)
                        )
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Sharp.Settings,
                        contentDescription = "Settings",
                        tint = if (selected) Color(palette.textPrimaryHex) else Color(palette.textSecondaryHex),
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) Color(palette.backdropHex) else Color(palette.cardHex))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color(palette.textPrimaryHex) else Color(palette.borderHex)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color(palette.textPrimaryHex) else Color(palette.textSecondaryHex)
                    )
                }
            }
        }
    }
}
