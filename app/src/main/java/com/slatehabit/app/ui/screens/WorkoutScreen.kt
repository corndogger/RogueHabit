package com.slatehabit.app.ui.screens

import android.app.Activity
import android.os.SystemClock
import android.view.WindowManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.Add
import androidx.compose.material.icons.sharp.ArrowDownward
import androidx.compose.material.icons.sharp.ArrowUpward
import androidx.compose.material.icons.sharp.Check
import androidx.compose.material.icons.sharp.Close
import androidx.compose.material.icons.sharp.Edit
import androidx.compose.material.icons.sharp.Lock
import androidx.compose.material.icons.sharp.AccessibilityNew
import androidx.compose.material.icons.sharp.FitnessCenter
import androidx.compose.material.icons.sharp.GraphicEq
import androidx.compose.material.icons.sharp.History
import androidx.compose.material.icons.sharp.HorizontalRule
import androidx.compose.material.icons.sharp.LinearScale
import androidx.compose.material.icons.sharp.MonitorWeight
import androidx.compose.material.icons.sharp.Remove
import androidx.compose.material.icons.sharp.SwapHoriz
import androidx.compose.material.icons.sharp.Timer
import androidx.compose.material.icons.sharp.TrendingUp
import androidx.compose.material.icons.sharp.Tune
import androidx.compose.material.icons.sharp.Vibration
import androidx.compose.material.icons.sharp.VolumeOff
import androidx.compose.material.icons.sharp.VolumeUp
import androidx.compose.material.icons.sharp.ChevronRight
import androidx.compose.material.icons.sharp.Shield
import androidx.compose.material.icons.sharp.Weekend
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.slatehabit.app.data.local.entity.EffortTag
import com.slatehabit.app.data.local.entity.SoundMode
import com.slatehabit.app.data.local.entity.VolumeRampPhase
import com.slatehabit.app.data.local.entity.WorkoutBlockType
import com.slatehabit.app.data.local.entity.WorkoutMode
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.local.entity.WorkoutPlanEntity
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.sharpSlateCard
import com.slatehabit.app.ui.viewmodel.WeeklyConsistencyStats
import com.slatehabit.app.ui.viewmodel.BodyWeightState
import com.slatehabit.app.ui.viewmodel.TodayCompletedSession
import com.slatehabit.app.ui.viewmodel.RestDayTelemetry
import com.slatehabit.app.ui.viewmodel.WeeklyRecapSummary
import com.slatehabit.app.ui.viewmodel.WorkoutDayHistoryGroup
import com.slatehabit.app.ui.viewmodel.WorkoutSessionState
import com.slatehabit.app.ui.viewmodel.WorkoutSubTab
import com.slatehabit.app.widget.WorkoutAudioHelper
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val WEEKDAY_SHORT = listOf(
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat",
    7 to "Sun"
)

private data class WorkoutThemeTokens(
    val backdrop: Color,
    val track: Color,
    val card: Color,
    val pill: Color,
    val border: Color,
    val divider: Color,
    val shadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val vigorRed: Color,
    val healthGreen: Color,
    val onVigorRed: Color,
    val onPrimaryFill: Color
)

@Composable
private fun rememberWorkoutTokens(): WorkoutThemeTokens {
    val palette = LocalSlatePalette.current
    val backdrop = Color(palette.backdropHex)
    val card = Color(palette.cardHex)
    val border = Color(palette.borderHex)
    val shadow = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)
    val vigorRed = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
    val healthGreen = Color(palette.categoryColors[2L] ?: 0xFF10B981L)
    val isLight = palette.isLightTheme

    val track = if (isLight) Color(0xFFDCE1E8) else Color(0xFF14171D)
    val pill = if (isLight) Color(0xFFE2E8F0) else Color(0xFF222730)
    val textMuted = if (isLight) Color(0xFF64748B) else Color(0xFF64748B)
    val divider = border.copy(alpha = if (isLight) 0.45f else 0.55f)
    val onPrimaryFill = if (isLight) Color(0xFFF8FAFC) else Color(0xFF0B0D10)

    return WorkoutThemeTokens(
        backdrop = backdrop,
        track = track,
        card = card,
        pill = pill,
        border = border,
        divider = divider,
        shadow = shadow,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        vigorRed = vigorRed,
        healthGreen = healthGreen,
        onVigorRed = Color(0xFFF8FAFC),
        onPrimaryFill = onPrimaryFill
    )
}

@Composable
fun WorkoutScreen(
    subTab: WorkoutSubTab,
    onSelectSubTab: (WorkoutSubTab) -> Unit,
    selectedDate: LocalDate,
    plans: List<WorkoutPlanEntity>,
    allMoves: List<WorkoutMoveEntity>,
    sessionState: WorkoutSessionState,
    sessionQueue: List<WorkoutMoveEntity>,
    soundMode: SoundMode,
    ownedGear: Set<String>,
    volumeRampPhase: VolumeRampPhase,
    bodyWeightState: BodyWeightState,
    todayCompletedSession: TodayCompletedSession?,
    showRoutineSetupModal: Boolean,
    lastWorkoutWasWrecked: Boolean,
    summaryEffortTag: EffortTag?,
    weeklyRecap: WeeklyRecapSummary,
    restDayTelemetry: RestDayTelemetry,
    levelUpMoveIds: Set<Long>,
    consistencyStats: WeeklyConsistencyStats,
    historyGroups: List<WorkoutDayHistoryGroup>,
    lastMovePerformance: Map<String, Int>,
    onCycleSoundMode: () -> Unit,
    onToggleGear: (String) -> Unit,
    onSetVolumeRampPhase: (VolumeRampPhase) -> Unit,
    onStepVolumeRampPhase: (Int) -> Unit,
    onLogWeightCheckIn: (Int) -> Unit,
    onToggleRecoveryItem: (String) -> Unit,
    onOpenRoutineSetup: () -> Unit,
    onDismissRoutineSetup: () -> Unit,
    onApplyGearPreset: (String) -> Unit,
    onSelectPlanForPreview: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    onAdjustSessionInput: (Int) -> Unit,
    onToggleSessionTimer: () -> Unit,
    onAdjustSessionRest: (Int) -> Unit,
    onSkipSessionRest: () -> Unit,
    onLogSessionSet: () -> Unit,
    onSwapSessionMove: (String, WorkoutMode, Int, Boolean) -> Unit,
    onSwapPreviewMove: (WorkoutMoveEntity, String, WorkoutMode, Int) -> Unit,
    onExitSession: () -> Unit,
    onConfirmFinishEarly: () -> Unit,
    onDismissSummary: () -> Unit,
    onSaveEffortTag: (EffortTag) -> Unit,
    onToggleTempo: () -> Unit,
    onLevelUpMove: (WorkoutMoveEntity) -> Unit,
    onApplySplitPreset: (String) -> Unit,
    onUpdatePlan: (WorkoutPlanEntity, String, Boolean) -> Unit,
    onUpdatePlanScale: (WorkoutPlanEntity, Int, Int) -> Unit,
    onAddMove: (Long, String, WorkoutMode, Int, Int, Int, String, String) -> Unit,
    onUpdateMove: (WorkoutMoveEntity, String, WorkoutMode, Int, Int, Int, String, String) -> Unit,
    onReorderMove: (WorkoutMoveEntity, Boolean) -> Unit,
    onDeleteMove: (Long) -> Unit,
    onUpdateActiveSetsBadge: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = rememberWorkoutTokens()
    var showRampDrawer by remember { mutableStateOf(false) }
    var showWeightModal by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.backdrop)
    ) {
        val isWideRoot = maxWidth >= 600.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Sub-Tab Bar: SESSION | PLANS | HISTORY (unified sharp rectangular active border)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkoutSubTab.entries.forEach { tab ->
                val selected = tab == subTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) tokens.card else tokens.backdrop)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) tokens.textPrimary else tokens.border
                        )
                        .clickable { onSelectSubTab(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) tokens.textPrimary else tokens.textSecondary
                    )
                }
            }
        }

        // 2. Secondary Status Bar with Sharp Monochrome Icons: TrendingUp + %, MonitorWeight + Fuel, Tune, 3-State Audio
        if (!sessionState.isSessionActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(34.dp)
                        .background(tokens.pill)
                        .border(1.dp, if (showRampDrawer || volumeRampPhase != VolumeRampPhase.FULL) tokens.vigorRed else tokens.border)
                        .clickable { showRampDrawer = !showRampDrawer }
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Sharp.TrendingUp,
                        contentDescription = "Ramp",
                        tint = if (volumeRampPhase != VolumeRampPhase.FULL) tokens.vigorRed else tokens.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = volumeRampPhase.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (volumeRampPhase != VolumeRampPhase.FULL) tokens.vigorRed else tokens.textPrimary,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1.65f)
                        .height(34.dp)
                        .background(tokens.pill)
                        .border(1.dp, tokens.border)
                        .clickable { showWeightModal = true }
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Sharp.MonitorWeight,
                        contentDescription = "Weight",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${bodyWeightState.weightDisplay} LB",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                    if (bodyWeightState.hasMtdComparison) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = bodyWeightState.mtdDeltaLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                bodyWeightState.mtdDeltaTenths > 0 -> tokens.healthGreen
                                bodyWeightState.mtdDeltaTenths < 0 -> tokens.vigorRed
                                else -> tokens.textMuted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact Square Setup Sliders Button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(tokens.pill)
                        .border(1.dp, tokens.border)
                        .clickable(onClick = onOpenRoutineSetup),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Sharp.Tune,
                        contentDescription = "Setup",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Compact Square 3-State Audio Cue Button (VolumeUp / Vibration / VolumeOff)
                val audioIcon = when (soundMode) {
                    SoundMode.SOUND -> Icons.Sharp.VolumeUp
                    SoundMode.HAPTICS -> Icons.Sharp.Vibration
                    SoundMode.MUTED -> Icons.Sharp.VolumeOff
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(tokens.pill)
                        .border(1.dp, if (soundMode == SoundMode.HAPTICS) tokens.vigorRed else tokens.border)
                        .clickable(onClick = onCycleSoundMode),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = audioIcon,
                        contentDescription = soundMode.label,
                        tint = if (soundMode == SoundMode.MUTED) tokens.textMuted else tokens.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (showRampDrawer) {
                InlineRampDrawer(
                    tokens = tokens,
                    activePhase = volumeRampPhase,
                    onSelectPhase = onSetVolumeRampPhase,
                    onStepPhase = onStepVolumeRampPhase
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (subTab) {
                WorkoutSubTab.SESSION -> WorkoutSessionView(
                    tokens = tokens,
                    selectedDate = selectedDate,
                    plans = plans,
                    allMoves = allMoves,
                    sessionState = sessionState,
                    sessionQueue = sessionQueue,
                    soundMode = soundMode,
                    ownedGear = ownedGear,
                    volumeRampPhase = volumeRampPhase,
                    todayCompletedSession = todayCompletedSession,
                    lastWorkoutWasWrecked = lastWorkoutWasWrecked,
                    summaryEffortTag = summaryEffortTag,
                    restDayTelemetry = restDayTelemetry,
                    onToggleRecoveryItem = onToggleRecoveryItem,
                    onOpenHistoryTab = { onSelectSubTab(WorkoutSubTab.HISTORY) },
                    onOpenRoutineSetup = onOpenRoutineSetup,
                    levelUpMoveIds = levelUpMoveIds,
                    lastMovePerformance = lastMovePerformance,
                    onSelectPlanForPreview = onSelectPlanForPreview,
                    onStartSession = onStartSession,
                    onAdjustSessionInput = onAdjustSessionInput,
                    onToggleSessionTimer = onToggleSessionTimer,
                    onAdjustSessionRest = onAdjustSessionRest,
                    onSkipSessionRest = onSkipSessionRest,
                    onLogSessionSet = onLogSessionSet,
                    onSwapSessionMove = onSwapSessionMove,
                    onSwapPreviewMove = onSwapPreviewMove,
                    onUpdateMove = onUpdateMove,
                    onUpdatePlanScale = onUpdatePlanScale,
                    onExitSession = onExitSession,
                    onConfirmFinishEarly = onConfirmFinishEarly,
                    onDismissSummary = onDismissSummary,
                    onSaveEffortTag = onSaveEffortTag,
                    onToggleTempo = onToggleTempo,
                    onLevelUpMove = onLevelUpMove,
                    onUpdateActiveSetsBadge = onUpdateActiveSetsBadge
                )

                WorkoutSubTab.PLANS -> {
                    LaunchedEffect(Unit) { onUpdateActiveSetsBadge(null) }
                    WorkoutPlansView(
                        tokens = tokens,
                        plans = plans,
                        allMoves = allMoves,
                        ownedGear = ownedGear,
                        levelUpMoveIds = levelUpMoveIds,
                        onLevelUpMove = onLevelUpMove,
                        onApplySplitPreset = onApplySplitPreset,
                        onUpdatePlan = onUpdatePlan,
                        onUpdatePlanScale = onUpdatePlanScale,
                        onAddMove = onAddMove,
                        onUpdateMove = onUpdateMove,
                        onReorderMove = onReorderMove,
                        onDeleteMove = onDeleteMove
                    )
                }

                WorkoutSubTab.HISTORY -> {
                    LaunchedEffect(Unit) { onUpdateActiveSetsBadge(null) }
                    WorkoutHistoryView(
                        tokens = tokens,
                        weeklyRecap = weeklyRecap,
                        consistencyStats = consistencyStats,
                        historyGroups = historyGroups
                    )
                }
            }
        }
    }

    }

    if (showWeightModal) {
        WeightCheckInModal(
            tokens = tokens,
            bodyWeightState = bodyWeightState,
            onSave = { tenths ->
                onLogWeightCheckIn(tenths)
                showWeightModal = false
            },
            onDismiss = { showWeightModal = false }
        )
    }

    val shouldShowSetup = showRoutineSetupModal || (allMoves.isEmpty() && !sessionState.isSessionActive)
    if (shouldShowSetup) {
        RoutineSetupModal(
            tokens = tokens,
            ownedGear = ownedGear,
            canDismiss = allMoves.isNotEmpty(),
            onToggleGear = onToggleGear,
            onSelectTier = onApplyGearPreset,
            onDismiss = onDismissRoutineSetup
        )
    }
}

@Composable
private fun InlineRampDrawer(
    tokens: WorkoutThemeTokens,
    activePhase: VolumeRampPhase,
    onSelectPhase: (VolumeRampPhase) -> Unit,
    onStepPhase: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.card)
            .border(1.dp, tokens.border)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activePhase.displayLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PillActionButton(tokens = tokens, label = "-", onClick = { onStepPhase(-1) })
                PillActionButton(tokens = tokens, label = "+", onClick = { onStepPhase(1) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VolumeRampPhase.entries.forEach { phase ->
                val selected = phase == activePhase
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) tokens.textPrimary else tokens.pill)
                        .clickable { onSelectPhase(phase) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = phase.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) tokens.onPrimaryFill else tokens.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightCheckInModal(
    tokens: WorkoutThemeTokens,
    bodyWeightState: BodyWeightState,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var draftTenths by remember(bodyWeightState.weightTenths) { mutableIntStateOf(bodyWeightState.weightTenths) }
    var textInput by remember(bodyWeightState.weightTenths) {
        mutableStateOf(String.format(Locale.US, "%.1f", bodyWeightState.weightTenths / 10.0))
    }

    fun applyTenths(newVal: Int) {
        val clamped = newVal.coerceIn(700, 5000)
        draftTenths = clamped
        textInput = String.format(Locale.US, "%.1f", clamped / 10.0)
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WEIGHT", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                PillActionButton(tokens = tokens, label = "CLOSE", onClick = onDismiss)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.backdrop)
                    .border(1.dp, tokens.border)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    BasicTextField(
                        value = textInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }.take(5)
                            textInput = filtered
                            val parsed = filtered.toDoubleOrNull()
                            if (parsed != null) {
                                draftTenths = kotlin.math.round(parsed * 10.0).toInt().coerceIn(700, 5000)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(tokens.vigorRed),
                        modifier = Modifier
                            .width(120.dp)
                            .background(tokens.card)
                            .border(1.dp, tokens.border)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("LB", style = MaterialTheme.typography.titleMedium, color = tokens.textSecondary)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillActionButton(tokens, "-1.0", { applyTenths(draftTenths - 10) }, Modifier.weight(1f))
                    PillActionButton(tokens, "-0.2", { applyTenths(draftTenths - 2) }, Modifier.weight(1f))
                    PillActionButton(tokens, "+0.2", { applyTenths(draftTenths + 2) }, Modifier.weight(1f))
                    PillActionButton(tokens, "+1.0", { applyTenths(draftTenths + 10) }, Modifier.weight(1f))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(tokens.vigorRed)
                    .border(1.dp, tokens.border)
                    .clickable { onSave(draftTenths) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SAVE",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.onVigorRed
                )
            }
        }
    }
}

@Composable
private fun WorkoutSessionView(
    tokens: WorkoutThemeTokens,
    selectedDate: LocalDate,
    plans: List<WorkoutPlanEntity>,
    allMoves: List<WorkoutMoveEntity>,
    sessionState: WorkoutSessionState,
    sessionQueue: List<WorkoutMoveEntity>,
    soundMode: SoundMode,
    ownedGear: Set<String>,
    volumeRampPhase: VolumeRampPhase,
    todayCompletedSession: TodayCompletedSession?,
    lastWorkoutWasWrecked: Boolean,
    summaryEffortTag: EffortTag?,
    restDayTelemetry: RestDayTelemetry,
    onToggleRecoveryItem: (String) -> Unit,
    onOpenHistoryTab: () -> Unit,
    onOpenRoutineSetup: () -> Unit,
    levelUpMoveIds: Set<Long>,
    lastMovePerformance: Map<String, Int>,
    onSelectPlanForPreview: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    onAdjustSessionInput: (Int) -> Unit,
    onToggleSessionTimer: () -> Unit,
    onAdjustSessionRest: (Int) -> Unit,
    onSkipSessionRest: () -> Unit,
    onLogSessionSet: () -> Unit,
    onSwapSessionMove: (String, WorkoutMode, Int, Boolean) -> Unit,
    onSwapPreviewMove: (WorkoutMoveEntity, String, WorkoutMode, Int) -> Unit,
    onUpdateMove: (WorkoutMoveEntity, String, WorkoutMode, Int, Int, Int, String, String) -> Unit,
    onUpdatePlanScale: (WorkoutPlanEntity, Int, Int) -> Unit,
    onExitSession: () -> Unit,
    onConfirmFinishEarly: () -> Unit,
    onDismissSummary: () -> Unit,
    onSaveEffortTag: (EffortTag) -> Unit,
    onToggleTempo: () -> Unit,
    onLevelUpMove: (WorkoutMoveEntity) -> Unit,
    onUpdateActiveSetsBadge: (String?) -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(selectedDate, plans.size) {
        if (!sessionState.isSessionActive) {
            val matching = plans.firstOrNull { it.dayOfWeek == selectedDate.dayOfWeek.value && !it.isRestDay }
            if (matching != null) {
                onSelectPlanForPreview(matching.id)
            }
        }
    }

    val activePlan = plans.firstOrNull { it.id == sessionState.selectedPlanId } ?: plans.firstOrNull()
    val planMoves = remember(sessionState.selectedPlanId, allMoves) {
        allMoves.filter { it.planId == sessionState.selectedPlanId }.sortedBy { it.sortOrder }
    }

    var selectedPreviewMoveId by remember(sessionState.selectedPlanId, planMoves) {
        mutableStateOf(planMoves.firstOrNull()?.id)
    }
    val inspectedPreviewMove = planMoves.firstOrNull { it.id == selectedPreviewMoveId } ?: planMoves.firstOrNull()

    var showFoldedInspectorModal by remember { mutableStateOf(false) }
    var swapTargetPreviewMove by remember { mutableStateOf<WorkoutMoveEntity?>(null) }
    var showActiveSwapModal by remember { mutableStateOf(false) }
    var showFinishEarlyDialog by remember { mutableStateOf(false) }

    val totalPlannedSets = remember(sessionQueue, planMoves, sessionState.isSessionActive) {
        val source = if (sessionState.isSessionActive) sessionQueue else planMoves
        source.sumOf { it.targetSets }
    }

    LaunchedEffect(sessionState.isSessionActive, sessionState.loggedSetsInSession, totalPlannedSets) {
        if (sessionState.isSessionActive) {
            onUpdateActiveSetsBadge("${sessionState.loggedSetsInSession} / $totalPlannedSets SETS")
        } else {
            onUpdateActiveSetsBadge(null)
        }
    }

    DisposableEffect(sessionState.isSessionActive) {
        val window = (context as? Activity)?.window
        if (sessionState.isSessionActive) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val activeMove = sessionQueue.getOrNull(sessionState.currentMoveIndex)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        var trainAgainOverride by remember(todayCompletedSession != null) { mutableStateOf(false) }
        var lastSetStampText by remember { mutableStateOf<String?>(null) }
        var lastSetStampNonce by remember { mutableIntStateOf(0) }
        var finaleFinished by remember(sessionState.sessionCompleted) { mutableStateOf(false) }

        val handleLogSetWithFeedback = {
            val moveForStamp = activeMove
            if (moveForStamp != null) {
                val unit = if (moveForStamp.mode == WorkoutMode.TIMED) "S" else "REPS"
                val qty = if (moveForStamp.mode == WorkoutMode.TIMED) moveForStamp.targetValue else sessionState.currentInputVal
                lastSetStampText = "+$qty $unit · SET ${sessionState.currentSetNumber} LOCKED"
                lastSetStampNonce += 1
            }
            onLogSessionSet()
        }

        if (!sessionState.isSessionActive) {
            var restDayTrainOverride by remember(restDayTelemetry.isTodayRestDay) { mutableStateOf(false) }

            // Map canonical 3-tab selector (UPPER | LOWER | FULL) to actual user plans
            val nonRestPlans = remember(plans) { plans.filter { !it.isRestDay } }
            val upperPlan = remember(nonRestPlans) {
                nonRestPlans.firstOrNull { it.name.contains("Upper", true) || it.name.contains("Push", true) || it.name.contains("Pull", true) }
                    ?: nonRestPlans.getOrNull(0)
            }
            val lowerPlan = remember(nonRestPlans, upperPlan) {
                nonRestPlans.firstOrNull { it.name.contains("Lower", true) || it.name.contains("Legs", true) }
                    ?: nonRestPlans.firstOrNull { it.id != upperPlan?.id }
                    ?: upperPlan
            }
            val fullPlan = remember(nonRestPlans, upperPlan, lowerPlan) {
                nonRestPlans.firstOrNull { it.name.contains("Full", true) || it.name.contains("Cardio", true) }
                    ?: nonRestPlans.firstOrNull { it.id != upperPlan?.id && it.id != lowerPlan?.id }
                    ?: lowerPlan
            }

            val todayScheduledPlan = remember(plans) {
                val dow = LocalDate.now().dayOfWeek.value
                plans.firstOrNull { it.dayOfWeek == dow && !it.isRestDay }
            }
            val todaySplitCategory = remember(todayScheduledPlan) {
                val n = todayScheduledPlan?.name?.lowercase(Locale.US) ?: ""
                when {
                    "upper" in n || "push" in n || "pull" in n -> "UPPER"
                    "lower" in n || "legs" in n -> "LOWER"
                    n.isNotBlank() -> "FULL"
                    else -> ""
                }
            }

            val threeSplitTabs = listOf(
                "UPPER" to upperPlan,
                "LOWER" to lowerPlan,
                "FULL" to fullPlan
            )

            val isViewingTodayScheduled = todayScheduledPlan != null && activePlan?.id == todayScheduledPlan.id
            val showDedicatedRestView = restDayTelemetry.isTodayRestDay && !restDayTrainOverride

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (lastWorkoutWasWrecked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.card)
                            .border(1.dp, tokens.vigorRed)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("HOLD", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                        Text("WRECKED", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    }
                }

                val showCompletedTodayRecap = todayCompletedSession != null && !trainAgainOverride && !sessionState.sessionCompleted

                if (showCompletedTodayRecap && todayCompletedSession != null) {
                    TodayCompletedRecapView(
                        tokens = tokens,
                        isWideScreen = isWideScreen,
                        completed = todayCompletedSession,
                        telemetry = restDayTelemetry,
                        onSelectEffortTag = onSaveEffortTag,
                        onTrainAgain = {
                            trainAgainOverride = true
                            restDayTrainOverride = true
                        }
                    )
                } else if (showDedicatedRestView) {
                    // DEDICATED REST DAY VIEW + RECOVERY TELEMETRY DASHBOARD
                    RestDayDashboardView(
                        tokens = tokens,
                        isWideScreen = isWideScreen,
                        telemetry = restDayTelemetry,
                        onToggleRecoveryItem = onToggleRecoveryItem,
                        onTrainSplit = { splitKey ->
                            val chosen = when (splitKey) {
                                "UPPER" -> upperPlan
                                "LOWER" -> lowerPlan
                                else -> fullPlan
                            }
                            if (chosen != null) {
                                onSelectPlanForPreview(chosen.id)
                                restDayTrainOverride = true
                            }
                        }
                    )
                } else {
                    // 3-Tab Split Selector (UPPER | LOWER | FULL) with Pinned TODAY Marker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.track)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        threeSplitTabs.forEach { (tabLabel, mappedPlan) ->
                            val isSelected = mappedPlan != null && mappedPlan.id == sessionState.selectedPlanId
                            val isTodayTab = todaySplitCategory == tabLabel
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (isSelected) tokens.textPrimary else Color.Transparent)
                                    .clickable(enabled = mappedPlan != null) {
                                        if (mappedPlan != null) onSelectPlanForPreview(mappedPlan.id)
                                    }
                            ) {
                                // 2.dp top Vigor-red accent bar pinned to TODAY's scheduled split
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(if (isTodayTab) tokens.vigorRed else Color.Transparent)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) tokens.onPrimaryFill else tokens.textSecondary
                                    )
                                    if (isTodayTab) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .border(1.dp, tokens.vigorRed)
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "TODAY",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = tokens.vigorRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (restDayTelemetry.isTodayRestDay && restDayTrainOverride) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            PillActionButton(tokens, "REST", { restDayTrainOverride = false })
                        }
                    }

                    if (isWideScreen && planMoves.isNotEmpty()) {
                        // UNFOLDED DUAL-PANE SESSION PREVIEW
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Left Pane: 4.dp Vigor-red vertical stripe on TODAY's scheduled split
                            Row(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .fillMaxHeight()
                                    .sharpSlateCard(
                                        backgroundColor = tokens.card,
                                        borderColor = tokens.border,
                                        shadowColor = tokens.shadow
                                    )
                            ) {
                                if (isViewingTodayScheduled) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(tokens.vigorRed)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SessionPreviewHeaderRow(
                                            tokens = tokens,
                                            activePlan = activePlan,
                                            moveCount = planMoves.size,
                                            isTodayScheduled = isViewingTodayScheduled,
                                            todayWeekday = restDayTelemetry.todayWeekdayName
                                        )
                                        SessionPreviewMoveList(
                                            tokens = tokens,
                                            planMoves = planMoves,
                                            activePlan = activePlan,
                                            selectedMoveId = inspectedPreviewMove?.id,
                                            volumeRampPhase = volumeRampPhase,
                                                                                        lastMovePerformance = lastMovePerformance,
                                            levelUpMoveIds = levelUpMoveIds,
                                            onSelectMove = { move -> selectedPreviewMoveId = move.id },
                                            onLevelUpMove = onLevelUpMove
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    StartWorkoutCtaButton(
                                        tokens = tokens,
                                        enabled = planMoves.isNotEmpty(),
                                        isPrimaryToday = isViewingTodayScheduled,
                                        onClick = { onStartSession(sessionState.selectedPlanId) }
                                    )
                                }
                            }

                            // Right Pane: Pre-Start Exercise Inspector
                            Box(
                                modifier = Modifier
                                    .weight(0.52f)
                                    .fillMaxHeight()
                                    .sharpSlateCard(
                                        backgroundColor = tokens.card,
                                        borderColor = tokens.border,
                                        shadowColor = tokens.shadow
                                    )
                                    .padding(14.dp)
                            ) {
                                if (inspectedPreviewMove != null) {
                                    PreStartExerciseInspector(
                                        tokens = tokens,
                                        move = inspectedPreviewMove,
                                        activePlan = activePlan,
                                        volumeRampPhase = volumeRampPhase,
                                                                                lastVal = lastMovePerformance[inspectedPreviewMove.name.lowercase(Locale.US)],
                                        tempoEnabled = sessionState.tempoEnabled,
                                        onToggleTempo = onToggleTempo,
                                        onOpenHistory = onOpenHistoryTab,
                                        onUpdateMove = onUpdateMove,
                                        onUpdatePlanScale = onUpdatePlanScale,
                                        onRequestSwap = { swapTargetPreviewMove = inspectedPreviewMove }
                                    )
                                }
                            }
                        }
                    } else {
                        // FOLDED SINGLE-COLUMN SESSION PREVIEW
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharpSlateCard(
                                        backgroundColor = tokens.card,
                                        borderColor = tokens.border,
                                        shadowColor = tokens.shadow
                                    )
                            ) {
                                if (isViewingTodayScheduled) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(180.dp)
                                            .background(tokens.vigorRed)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SessionPreviewHeaderRow(
                                        tokens = tokens,
                                        activePlan = activePlan,
                                        moveCount = planMoves.size,
                                        isTodayScheduled = isViewingTodayScheduled,
                                        todayWeekday = restDayTelemetry.todayWeekdayName
                                    )

                                    if (planMoves.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(tokens.pill)
                                                .clickable(onClick = onOpenRoutineSetup)
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("SETUP", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                                        }
                                    } else {
                                        SessionPreviewMoveList(
                                            tokens = tokens,
                                            planMoves = planMoves,
                                            activePlan = activePlan,
                                            selectedMoveId = null,
                                            volumeRampPhase = volumeRampPhase,
                                                                                        lastMovePerformance = lastMovePerformance,
                                            levelUpMoveIds = levelUpMoveIds,
                                            onSelectMove = { move ->
                                                selectedPreviewMoveId = move.id
                                                showFoldedInspectorModal = true
                                            },
                                            onLevelUpMove = onLevelUpMove
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    StartWorkoutCtaButton(
                                        tokens = tokens,
                                        enabled = planMoves.isNotEmpty(),
                                        isPrimaryToday = isViewingTodayScheduled,
                                        onClick = { onStartSession(sessionState.selectedPlanId) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        } else {
            // ACTIVE WORKOUT: Unfolded Dual-Pane vs Folded One-Handed Bottom-Third Mode
            val handleExitOrFinishRequest = {
                if (sessionState.loggedSetsInSession == 0) {
                    onExitSession()
                } else {
                    showFinishEarlyDialog = true
                }
            }

            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                            .sharpSlateCard(
                                backgroundColor = tokens.card,
                                borderColor = tokens.border,
                                shadowColor = tokens.shadow
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (activeMove != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ActiveMoveFocusCard(
                                    tokens = tokens,
                                    move = activeMove,
                                    currentSetNumber = sessionState.currentSetNumber,
                                    isResting = sessionState.isResting,
                                    lastVal = lastMovePerformance[activeMove.name.lowercase(Locale.US)],
                                    floatingStampText = lastSetStampText,
                                    floatingStampNonce = lastSetStampNonce
                                )

                                if (!sessionState.isResting && activeMove.mode != WorkoutMode.TIMED) {
                                    RepStepperControl(
                                        tokens = tokens,
                                        modeLabel = activeMove.mode.label.uppercase(),
                                        value = sessionState.currentInputVal,
                                        onAdjust = onAdjustSessionInput
                                    )
                                }
                            }

                            ActivePrimaryActionTray(
                                tokens = tokens,
                                activeMove = activeMove,
                                sessionState = sessionState,
                                onToggleTimer = onToggleSessionTimer,
                                onAdjustRest = onAdjustSessionRest,
                                onSkipRest = onSkipSessionRest,
                                onLogSet = handleLogSetWithFeedback
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharpSlateCard(
                                    backgroundColor = tokens.card,
                                    borderColor = tokens.border,
                                    shadowColor = tokens.shadow
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (sessionState.isResting) "REST TIMER" else "CONTROLS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillActionButton(tokens, "TEMPO", onToggleTempo, active = sessionState.tempoEnabled)
                                    PillActionButton(tokens, "SWAP", { showActiveSwapModal = true })
                                    PillActionButton(
                                        tokens,
                                        if (sessionState.loggedSetsInSession == 0) "EXIT" else "FINISH",
                                        handleExitOrFinishRequest
                                    )
                                }
                            }

                            if (sessionState.tempoEnabled && !sessionState.isResting) {
                                TempoPacerBar(tokens = tokens, soundMode = soundMode)
                            }

                            if (sessionState.isResting || activeMove?.mode == WorkoutMode.TIMED) {
                                val isFinalRest = sessionState.isResting && sessionState.remainingSeconds in 1..3
                                val ringCol = if (sessionState.isResting) {
                                    if (isFinalRest) tokens.vigorRed else tokens.textSecondary
                                } else {
                                    tokens.vigorRed
                                }
                                val label = when {
                                    sessionState.isResting -> if (sessionState.isTimerRunning) "REST" else "PAUSED"
                                    !sessionState.isTimerRunning && sessionState.remainingSeconds == sessionState.totalSeconds -> "READY"
                                    sessionState.isTimerRunning -> "TIMED"
                                    sessionState.remainingSeconds == 0 -> "DONE"
                                    else -> "PAUSED"
                                }
                                CircularStopwatchDial(
                                    tokens = tokens,
                                    remainingSeconds = sessionState.remainingSeconds,
                                    totalSeconds = sessionState.totalSeconds,
                                    stateLabel = label,
                                    ringColor = ringCol,
                                    digitColor = if (isFinalRest) tokens.vigorRed else tokens.textPrimary,
                                    dialSizeDp = 160
                                )
                            }
                        }

                        MonochromeQueueCard(
                            tokens = tokens,
                            queue = sessionQueue,
                            currentMoveIndex = sessionState.currentMoveIndex,
                            currentSetNumber = sessionState.currentSetNumber,
                            scrollable = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SET ${sessionState.currentSetNumber} / ${activeMove?.targetSets ?: 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillActionButton(tokens, "TEMPO", onToggleTempo, active = sessionState.tempoEnabled)
                                PillActionButton(tokens, "SWAP", { showActiveSwapModal = true })
                                PillActionButton(
                                    tokens,
                                    if (sessionState.loggedSetsInSession == 0) "EXIT" else "FINISH",
                                    handleExitOrFinishRequest
                                )
                            }
                        }

                        if (activeMove != null) {
                            ActiveMoveFocusCard(
                                tokens = tokens,
                                move = activeMove,
                                currentSetNumber = sessionState.currentSetNumber,
                                isResting = sessionState.isResting,
                                lastVal = lastMovePerformance[activeMove.name.lowercase(Locale.US)],
                                floatingStampText = lastSetStampText,
                                floatingStampNonce = lastSetStampNonce
                            )
                        }

                        if (sessionState.tempoEnabled && !sessionState.isResting) {
                            TempoPacerBar(tokens = tokens, soundMode = soundMode)
                        }

                        if (sessionState.isResting || activeMove?.mode == WorkoutMode.TIMED) {
                            val isFinalRest = sessionState.isResting && sessionState.remainingSeconds in 1..3
                            val ringCol = if (sessionState.isResting) {
                                if (isFinalRest) tokens.vigorRed else tokens.textSecondary
                            } else {
                                tokens.vigorRed
                            }
                            val label = when {
                                sessionState.isResting -> if (sessionState.isTimerRunning) "REST" else "PAUSED"
                                !sessionState.isTimerRunning && sessionState.remainingSeconds == sessionState.totalSeconds -> "READY"
                                sessionState.isTimerRunning -> "TIMED"
                                sessionState.remainingSeconds == 0 -> "DONE"
                                else -> "PAUSED"
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(tokens.card)
                                    .border(1.dp, tokens.border)
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularStopwatchDial(
                                    tokens = tokens,
                                    remainingSeconds = sessionState.remainingSeconds,
                                    totalSeconds = sessionState.totalSeconds,
                                    stateLabel = label,
                                    ringColor = ringCol,
                                    digitColor = if (isFinalRest) tokens.vigorRed else tokens.textPrimary,
                                    dialSizeDp = 176
                                )
                            }
                        }

                        MonochromeQueueCard(
                            tokens = tokens,
                            queue = sessionQueue,
                            currentMoveIndex = sessionState.currentMoveIndex,
                            currentSetNumber = sessionState.currentSetNumber,
                            scrollable = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (activeMove != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.card)
                                .border(1.dp, tokens.border)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!sessionState.isResting && activeMove.mode != WorkoutMode.TIMED) {
                                RepStepperControl(
                                    tokens = tokens,
                                    modeLabel = activeMove.mode.label.uppercase(),
                                    value = sessionState.currentInputVal,
                                    onAdjust = onAdjustSessionInput
                                )
                            }
                            ActivePrimaryActionTray(
                                tokens = tokens,
                                activeMove = activeMove,
                                sessionState = sessionState,
                                onToggleTimer = onToggleSessionTimer,
                                onAdjustRest = onAdjustSessionRest,
                                onSkipRest = onSkipSessionRest,
                                onLogSet = handleLogSetWithFeedback
                            )
                        }
                    }
                }
            }
        }

        if (sessionState.sessionCompleted) {
            if (!finaleFinished) {
                WorkoutFinaleOverlay(
                    tokens = tokens,
                    totalSets = sessionState.loggedSetsInSession,
                    totalVolume = sessionState.sessionVolumeTotal,
                    activeMinutes = sessionState.lastCompletedDurationMinutes,
                    onFinaleFinished = { finaleFinished = true }
                )
            } else {
                PostWorkoutEffortModal(
                    tokens = tokens,
                    splitName = sessionState.lastCompletedPlanName.ifBlank { "WORKOUT" }.uppercase(),
                    totalSets = sessionState.loggedSetsInSession,
                    totalVolume = sessionState.sessionVolumeTotal,
                    activeMinutes = sessionState.lastCompletedDurationMinutes,
                    onSelectEffort = { tag ->
                        onSaveEffortTag(tag)
                        trainAgainOverride = false
                        onDismissSummary()
                    },
                    onDismiss = {
                        trainAgainOverride = false
                        onDismissSummary()
                    }
                )
            }
        }
    }

    // Folded Pre-Start Inspector Modal (sharp 0.dp boxy dialog)
    if (showFoldedInspectorModal && inspectedPreviewMove != null) {
        Dialog(onDismissRequest = { showFoldedInspectorModal = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(
                        backgroundColor = tokens.card,
                        borderColor = tokens.border,
                        shadowColor = tokens.shadow
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PillActionButton(tokens, "CLOSE", { showFoldedInspectorModal = false })
                }
                PreStartExerciseInspector(
                    tokens = tokens,
                    move = inspectedPreviewMove,
                    activePlan = activePlan,
                    volumeRampPhase = volumeRampPhase,
                                        lastVal = lastMovePerformance[inspectedPreviewMove.name.lowercase(Locale.US)],
                    tempoEnabled = sessionState.tempoEnabled,
                    onToggleTempo = onToggleTempo,
                    onOpenHistory = {
                        showFoldedInspectorModal = false
                        onOpenHistoryTab()
                    },
                    onUpdateMove = onUpdateMove,
                    onUpdatePlanScale = onUpdatePlanScale,
                    onRequestSwap = {
                        showFoldedInspectorModal = false
                        swapTargetPreviewMove = inspectedPreviewMove
                    }
                )
            }
        }
    }

    // Pre-Start Preview Swap Picker
    swapTargetPreviewMove?.let { targetMove ->
        SwapMoveModal(
            tokens = tokens,
            currentMove = targetMove,
            ownedGear = ownedGear,
            askScope = false,
            onDismiss = { swapTargetPreviewMove = null },
            onSelectSwap = { newName, newMode, newTargetVal, _ ->
                onSwapPreviewMove(targetMove, newName, newMode, newTargetVal)
                swapTargetPreviewMove = null
            }
        )
    }

    if (showFinishEarlyDialog) {
        FinishEarlyConfirmDialog(
            tokens = tokens,
            onResume = { showFinishEarlyDialog = false },
            onConfirmFinish = {
                showFinishEarlyDialog = false
                onConfirmFinishEarly()
            }
        )
    }

    if (showActiveSwapModal && activeMove != null) {
        SwapMoveModal(
            tokens = tokens,
            currentMove = activeMove,
            ownedGear = ownedGear,
            askScope = true,
            onDismiss = { showActiveSwapModal = false },
            onSelectSwap = { newName, newMode, newTargetVal, permanent ->
                onSwapSessionMove(newName, newMode, newTargetVal, permanent)
                showActiveSwapModal = false
            }
        )
    }
}

@Composable
private fun SessionPreviewHeaderRow(
    tokens: WorkoutThemeTokens,
    activePlan: WorkoutPlanEntity?,
    moveCount: Int,
    isTodayScheduled: Boolean,
    todayWeekday: String
) {
    val splitTitle = (activePlan?.name ?: "SESSION").split(" ").firstOrNull()?.uppercase() ?: "SESSION"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = splitTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary
            )
            if (isTodayScheduled) {
                Box(
                    modifier = Modifier
                        .background(tokens.backdrop)
                        .border(1.dp, tokens.border)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(todayWeekday, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
                Box(
                    modifier = Modifier
                        .border(1.dp, tokens.vigorRed)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("TODAY", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                }
            }
        }

        Text(
            text = "$moveCount MOVES",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
    }
}

@Composable
private fun SessionPreviewMoveList(
    tokens: WorkoutThemeTokens,
    planMoves: List<WorkoutMoveEntity>,
    activePlan: WorkoutPlanEntity?,
    selectedMoveId: Long?,
    volumeRampPhase: VolumeRampPhase,
    lastMovePerformance: Map<String, Int>,
    levelUpMoveIds: Set<Long>,
    onSelectMove: (WorkoutMoveEntity) -> Unit,
    onLevelUpMove: (WorkoutMoveEntity) -> Unit
) {
    val mainMoves = planMoves.filter { !it.isFinisher }
    val finisherMoves = planMoves.filter { it.isFinisher }

    Column {
        listOf("MAIN" to mainMoves, "FINISHER" to finisherMoves).forEach { (blockLabel, blockList) ->
            if (blockList.isNotEmpty()) {
                Text(
                    text = blockLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (blockLabel == "FINISHER") tokens.vigorRed else tokens.textMuted,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )

                blockList.forEachIndexed { idx, move ->
                    val lastVal = lastMovePerformance[move.name.lowercase(Locale.US)]
                    val unitLabel = if (move.mode == WorkoutMode.TIMED) "SEC" else "REPS"
                    val canLevelUp = levelUpMoveIds.contains(move.id)
                    val isSelected = selectedMoveId != null && selectedMoveId == move.id
                    val eff = WorkoutMoveEntity.computeEffectiveTargets(
                        move = move,
                        plan = activePlan,
                        rampPhase = volumeRampPhase,
                        lastLoggedValue = lastVal
                    )
                    val isModified = eff.sets != move.targetSets || eff.value != move.targetValue
                    val lastSubtitle = if (lastVal != null) "LAST: $lastVal $unitLabel" else "LAST: —"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) tokens.pill else Color.Transparent)
                            .clickable { onSelectMove(move) }
                            .padding(vertical = 11.dp, horizontal = if (isSelected) 6.dp else 0.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(28.dp)
                                        .background(tokens.vigorRed)
                                )
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = move.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = lastSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canLevelUp) {
                                LevelUpBadge(tokens = tokens, mode = move.mode, onClick = { onLevelUpMove(move) })
                            }
                            // Non-shrinking right-aligned prescription so timed/isometric finishers (e.g. Plank: 2 X 45 SEC) always display cleanly
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${eff.sets} X ${eff.value} $unitLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isModified) tokens.textPrimary else tokens.textSecondary,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Sharp.Timer,
                                        contentDescription = "Rest",
                                        tint = tokens.textMuted,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "${eff.restSeconds}S",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (idx < blockList.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = tokens.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreStartExerciseInspector(
    tokens: WorkoutThemeTokens,
    move: WorkoutMoveEntity,
    activePlan: WorkoutPlanEntity?,
    volumeRampPhase: VolumeRampPhase,
    lastVal: Int?,
    tempoEnabled: Boolean,
    onToggleTempo: () -> Unit,
    onOpenHistory: () -> Unit,
    onUpdateMove: (WorkoutMoveEntity, String, WorkoutMode, Int, Int, Int, String, String) -> Unit,
    onUpdatePlanScale: (WorkoutPlanEntity, Int, Int) -> Unit,
    onRequestSwap: () -> Unit
) {
    val form = remember(move.name) { WorkoutMoveEntity.resolveFormGuide(move.name) }
    val unitLabel = if (move.mode == WorkoutMode.TIMED) "SEC" else "REPS"
    val eff = WorkoutMoveEntity.computeEffectiveTargets(
        move = move,
        plan = activePlan,
        rampPhase = volumeRampPhase,
        lastLoggedValue = lastVal
    )
    val lastText = if (lastVal != null) "LAST: $lastVal $unitLabel" else "LAST: —"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = move.name.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = tokens.textPrimary
                )
                Text(
                    text = "${if (move.isFinisher) "FINISHER" else "MAIN"} · $lastText",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .border(1.dp, tokens.vigorRed)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(form.targetMuscle.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
            }
        }

        // Form Cues
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.backdrop)
                .border(1.dp, tokens.border)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("SETUP", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                Text(form.setupCue.uppercase(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("DRIVE", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                Text(form.driveCue.uppercase(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
            }
        }

        // Inline Sets & Reps/Sec Steppers
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(tokens.backdrop)
                    .border(1.dp, tokens.border)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillActionButton(tokens, "-", {
                        onUpdateMove(move, move.name, move.mode, (move.targetSets - 1).coerceAtLeast(1), move.targetValue, move.restSeconds, move.weightLabel, move.blockType)
                    })
                    Text("${eff.sets}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    PillActionButton(tokens, "+", {
                        onUpdateMove(move, move.name, move.mode, (move.targetSets + 1).coerceAtMost(8), move.targetValue, move.restSeconds, move.weightLabel, move.blockType)
                    })
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(tokens.backdrop)
                    .border(1.dp, tokens.border)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(unitLabel, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                val step = if (move.mode == WorkoutMode.TIMED) 5 else 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillActionButton(tokens, "-", {
                        onUpdateMove(move, move.name, move.mode, move.targetSets, (move.targetValue - step).coerceAtLeast(1), move.restSeconds, move.weightLabel, move.blockType)
                    })
                    Text("${eff.value}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    PillActionButton(tokens, "+", {
                        onUpdateMove(move, move.name, move.mode, move.targetSets, (move.targetValue + step).coerceAtMost(600), move.restSeconds, move.weightLabel, move.blockType)
                    })
                }
            }
        }

        // Routine Scale Offset & Tempo Controls
        if (activePlan != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.backdrop)
                    .border(1.dp, tokens.border)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("SCALE", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    ScaleStatusPill(tokens = tokens, label = activePlan.scaleBadgeLabel(), isScaled = activePlan.isScaled)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillActionButton(tokens, "-", { onUpdatePlanScale(activePlan, activePlan.repStepOffset - 1, activePlan.setStepOffset) })
                    PillActionButton(tokens, "+", { onUpdatePlanScale(activePlan, activePlan.repStepOffset + 1, activePlan.setStepOffset) })
                }
            }
        }

        // Tempo (GraphicEq) + History (History) + Swap (SwapHoriz) Sharp Icon Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .background(if (tempoEnabled) tokens.textPrimary else tokens.pill)
                    .border(1.dp, tokens.border)
                    .clickable(onClick = onToggleTempo)
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Sharp.GraphicEq,
                    contentDescription = "Tempo",
                    tint = if (tempoEnabled) tokens.onPrimaryFill else tokens.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (tempoEnabled) "3-1-1" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tempoEnabled) tokens.onPrimaryFill else tokens.textPrimary
                )
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(tokens.pill)
                    .border(1.dp, tokens.border)
                    .clickable(onClick = onOpenHistory),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Sharp.History,
                    contentDescription = "History",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(tokens.pill)
                    .border(1.dp, tokens.vigorRed)
                    .clickable(onClick = onRequestSwap),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Sharp.SwapHoriz,
                    contentDescription = "Swap",
                    tint = tokens.vigorRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StartWorkoutCtaButton(
    tokens: WorkoutThemeTokens,
    enabled: Boolean,
    isPrimaryToday: Boolean = true,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> tokens.pill
        isPrimaryToday -> tokens.vigorRed
        else -> tokens.pill
    }
    val border = if (isPrimaryToday && enabled) tokens.vigorRed else tokens.border
    val txtColor = if (isPrimaryToday && enabled) tokens.onVigorRed else tokens.textPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .sharpSlateCard(
                backgroundColor = bg,
                borderColor = border,
                shadowColor = tokens.shadow,
                shadowOffsetX = 4.dp,
                shadowOffsetY = 4.dp
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "START",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            ),
            color = txtColor
        )
    }
}

private fun performHeavyClickHaptic(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}

private fun performDoubleThudHaptic(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        vibrator.vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(0L, 48L, 85L, 70L),
                intArrayOf(0, 255, 0, 255),
                -1
            )
        )
    }
}

@Composable
private fun TodayCompletedRecapView(
    tokens: WorkoutThemeTokens,
    isWideScreen: Boolean,
    completed: TodayCompletedSession,
    telemetry: RestDayTelemetry,
    onSelectEffortTag: (EffortTag) -> Unit,
    onTrainAgain: () -> Unit
) {
    val recapCard: @Composable (Modifier) -> Unit = { mod ->
        Row(
            modifier = mod
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.healthGreen,
                    shadowColor = tokens.shadow
                )
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(tokens.healthGreen)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Header with COMPLETED badge replacing TODAY
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = completed.splitName,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = telemetry.todayWeekdayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(tokens.healthGreen.copy(alpha = 0.16f).compositeOver(tokens.backdrop))
                                .border(1.dp, tokens.healthGreen)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "COMPLETED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.healthGreen
                            )
                        }
                    }

                    // 3-Column Metrics: SETS | VOLUME | TIME
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(tokens.backdrop)
                                .border(1.dp, tokens.border)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            Text(
                                text = "${completed.totalSets}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = tokens.textPrimary
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(tokens.backdrop)
                                .border(1.dp, tokens.border)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("VOLUME", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            Text(
                                text = "${completed.totalVolume}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = tokens.textPrimary
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(tokens.backdrop)
                                .border(1.dp, tokens.border)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("TIME", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            Text(
                                text = "${completed.activeMinutes}M",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = tokens.textPrimary
                            )
                        }
                    }

                    // Selected Effort Tag Row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("EFFORT", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EffortTag.entries.forEach { tag ->
                                val selected = completed.effortTag == tag
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (selected) tokens.vigorRed else tokens.backdrop)
                                        .border(1.dp, if (selected) tokens.vigorRed else tokens.border)
                                        .clickable { onSelectEffortTag(tag) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tag.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) tokens.onVigorRed else tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Muted secondary TRAIN AGAIN button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(tokens.pill)
                        .border(1.dp, tokens.border)
                        .clickable(onClick = onTrainAgain),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "TRAIN AGAIN",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }

    val telemetryColumn: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(backgroundColor = tokens.card, borderColor = tokens.border, shadowColor = tokens.shadow)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("WEEKLY", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f).background(tokens.backdrop).padding(8.dp)) {
                        Text("DONE", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        Text("${telemetry.weeklyCompletedWorkouts} / ${telemetry.weeklyTargetWorkouts}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f).background(tokens.backdrop).padding(8.dp)) {
                        Text("STREAK", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        Text("${telemetry.activeWorkoutStreak}D", style = MaterialTheme.typography.titleMedium, color = tokens.vigorRed)
                    }
                    Column(modifier = Modifier.weight(1f).background(tokens.backdrop).padding(8.dp)) {
                        Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        Text("${telemetry.weeklyLoggedSets}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(backgroundColor = tokens.card, borderColor = tokens.border, shadowColor = tokens.shadow)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("READINESS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "UPPER" to telemetry.upperReadiness,
                        "LOWER" to telemetry.lowerReadiness,
                        "CORE" to telemetry.coreReadiness
                    ).forEach { (group, status) ->
                        val isReady = status == "READY"
                        val statusColor = if (isReady) tokens.healthGreen else Color(0xFFF59E0B)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(tokens.backdrop)
                                .border(1.dp, statusColor)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(group, style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                            Text(status, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = statusColor)
                        }
                    }
                }
            }
        }
    }

    if (isWideScreen) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            recapCard(Modifier.weight(0.50f).fillMaxHeight())
            telemetryColumn(
                Modifier
                    .weight(0.50f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            recapCard(Modifier.fillMaxWidth().height(IntrinsicSize.Min))
            telemetryColumn(Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private data class ShardSpec(
    val angleRad: Float,
    val speed: Float,
    val widthDp: Float,
    val heightDp: Float,
    val colorIndex: Int
)

@Composable
private fun WorkoutFinaleOverlay(
    tokens: WorkoutThemeTokens,
    totalSets: Int,
    totalVolume: Int,
    activeMinutes: Int,
    onFinaleFinished: () -> Unit
) {
    val context = LocalContext.current
    val stampScale = remember { Animatable(1.18f) }
    val edgeFlashAlpha = remember { Animatable(0.95f) }
    val burstProgress = remember { Animatable(0f) }
    val counterProgress = remember { Animatable(0f) }

    val shards = remember {
        List(36) { idx ->
            val angle = (idx.toFloat() / 36f) * (2f * Math.PI.toFloat()) + ((idx % 3) * 0.09f)
            val speed = 130f + ((idx * 37) % 190).toFloat()
            val w = 5f + ((idx * 13) % 7).toFloat()
            val h = 3f + ((idx * 7) % 5).toFloat()
            ShardSpec(angle, speed, w, h, idx % 3)
        }
    }

    LaunchedEffect(Unit) {
        performDoubleThudHaptic(context)
        launch {
            edgeFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
        }
        launch {
            stampScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessHigh
                )
            )
        }
        launch {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(140L)
            counterProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        delay(1150L)
        onFinaleFinished()
    }

    val shownSets = (totalSets * counterProgress.value).toInt()
    val shownVolume = (totalVolume * counterProgress.value).toInt()
    val shownMins = (activeMinutes * counterProgress.value).toInt().coerceAtLeast(if (counterProgress.value > 0.1f) 1 else 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .border(width = 6.dp, color = tokens.vigorRed.copy(alpha = edgeFlashAlpha.value)),
        contentAlignment = Alignment.Center
    ) {
        // Geometric rectangular shard burst (Vigor red, stark white, dark slate — zero emojis)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val p = burstProgress.value
            val alpha = (1f - p).coerceIn(0f, 1f)
            val shardColors = listOf(tokens.vigorRed, Color(0xFFF8FAFC), Color(0xFF334155))
            shards.forEach { s ->
                val dist = s.speed * p * density
                val gravity = 90f * p * p * density
                val x = cx + cos(s.angleRad) * dist
                val y = cy + sin(s.angleRad) * dist + gravity
                drawRect(
                    color = shardColors[s.colorIndex].copy(alpha = alpha),
                    topLeft = Offset(x, y),
                    size = Size(s.widthDp * density, s.heightDp * density)
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .graphicsLayer(scaleX = stampScale.value, scaleY = stampScale.value)
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.vigorRed,
                    shadowColor = tokens.shadow,
                    borderWidth = 2.dp
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(tokens.vigorRed)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "SESSION COMPLETE",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    ),
                    color = tokens.onVigorRed
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(tokens.backdrop)
                        .border(1.dp, tokens.border)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text(
                        text = "$shownSets",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.textPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(tokens.backdrop)
                        .border(1.dp, tokens.border)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("VOLUME", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text(
                        text = "$shownVolume",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.textPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(tokens.backdrop)
                        .border(1.dp, tokens.border)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("TIME", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text(
                        text = "${shownMins}M",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun PostWorkoutEffortModal(
    tokens: WorkoutThemeTokens,
    splitName: String,
    totalSets: Int,
    totalVolume: Int,
    activeMinutes: Int,
    onSelectEffort: (EffortTag) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.vigorRed,
                    shadowColor = tokens.shadow,
                    borderWidth = 2.dp,
                    shadowOffsetX = 6.dp,
                    shadowOffsetY = 6.dp
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = splitName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.vigorRed
                )
                Text(
                    text = "$totalSets SETS · $totalVolume VOL · ${activeMinutes}M",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }

            HorizontalDivider(thickness = 1.dp, color = tokens.divider)

            Text(
                text = "How'd it go, feelin' ok?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = tokens.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EffortTag.entries.forEach { tag ->
                    val accent = when (tag) {
                        EffortTag.EASY -> tokens.healthGreen
                        EffortTag.SOLID -> tokens.textPrimary
                        EffortTag.WRECKED -> tokens.vigorRed
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .background(tokens.backdrop)
                            .border(2.dp, accent)
                            .clickable {
                                performHeavyClickHaptic(context)
                                onSelectEffort(tag)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tag.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RepStepperControl(
    tokens: WorkoutThemeTokens,
    modeLabel: String,
    value: Int,
    onAdjust: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.backdrop)
            .border(1.dp, tokens.border)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = modeLabel, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier.size(42.dp).background(tokens.pill).clickable { onAdjust(-1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Sharp.Remove, contentDescription = "Decrease", tint = tokens.textPrimary)
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.textPrimary
            )
            Box(
                modifier = Modifier.size(42.dp).background(tokens.pill).clickable { onAdjust(1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Sharp.Add, contentDescription = "Increase", tint = tokens.textPrimary)
            }
        }
    }
}

@Composable
private fun ActivePrimaryActionTray(
    tokens: WorkoutThemeTokens,
    activeMove: WorkoutMoveEntity,
    sessionState: WorkoutSessionState,
    onToggleTimer: () -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onLogSet: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val slamScale = remember { Animatable(1f) }
    val flashAlpha = remember { Animatable(0f) }

    fun triggerMechanicalSlamAndLog() {
        performHeavyClickHaptic(context)
        scope.launch {
            launch {
                slamScale.snapTo(0.95f)
                slamScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh
                    )
                )
            }
            launch {
                flashAlpha.snapTo(0.85f)
                flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 150))
            }
        }
        onLogSet()
    }

    if (sessionState.isResting) {
        // Rest Timer Ignition with smooth horizontal drain bar sweeping across button background
        val drainFraction by animateFloatAsState(
            targetValue = if (sessionState.totalSeconds > 0) {
                (sessionState.remainingSeconds.toFloat() / sessionState.totalSeconds.toFloat()).coerceIn(0f, 1f)
            } else 0f,
            animationSpec = tween(durationMillis = 320),
            label = "restDrainFraction"
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(tokens.backdrop)
                    .border(1.dp, tokens.vigorRed)
                    .clickable(onClick = onSkipRest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(drainFraction)
                        .fillMaxHeight()
                        .background(tokens.vigorRed.copy(alpha = 0.35f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (sessionState.isTimerRunning) "REST ${formatSeconds(sessionState.remainingSeconds)}" else "PAUSED ${formatSeconds(sessionState.remainingSeconds)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "SKIP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.vigorRed
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillActionButton(tokens, "-15S", { onAdjustRest(-15) }, Modifier.weight(1f).height(42.dp))
                PillActionButton(tokens, if (sessionState.isTimerRunning) "PAUSE" else "RESUME", onToggleTimer, Modifier.weight(1.2f).height(42.dp))
                PillActionButton(tokens, "+15S", { onAdjustRest(15) }, Modifier.weight(1f).height(42.dp))
            }
        }
    } else if (activeMove.mode == WorkoutMode.TIMED) {
        val isReady = !sessionState.isTimerRunning && sessionState.remainingSeconds == sessionState.totalSeconds
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (sessionState.remainingSeconds > 0) {
                val timerLabel = when {
                    isReady -> "START"
                    sessionState.isTimerRunning -> "PAUSE"
                    else -> "RESUME"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .background(if (isReady || !sessionState.isTimerRunning) tokens.vigorRed else tokens.pill)
                        .clickable(onClick = onToggleTimer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(timerLabel, style = MaterialTheme.typography.titleMedium, color = if (isReady || !sessionState.isTimerRunning) tokens.onVigorRed else tokens.textPrimary)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .graphicsLayer(scaleX = slamScale.value, scaleY = slamScale.value)
                    .background(if (sessionState.remainingSeconds == 0) tokens.vigorRed else tokens.pill)
                    .border(1.dp, tokens.border)
                    .clickable(onClick = ::triggerMechanicalSlamAndLog),
                contentAlignment = Alignment.Center
            ) {
                if (flashAlpha.value > 0.01f) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = flashAlpha.value)))
                }
                Text("COMPLETE SET", style = MaterialTheme.typography.titleMedium, color = if (sessionState.remainingSeconds == 0) tokens.onVigorRed else tokens.textPrimary)
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .graphicsLayer(scaleX = slamScale.value, scaleY = slamScale.value)
                .sharpSlateCard(
                    backgroundColor = tokens.vigorRed,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow,
                    shadowOffsetX = 3.dp,
                    shadowOffsetY = 3.dp
                )
                .clickable(onClick = ::triggerMechanicalSlamAndLog),
            contentAlignment = Alignment.Center
        ) {
            if (flashAlpha.value > 0.01f) {
                Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = flashAlpha.value)))
            }
            Text(
                text = "COMPLETE SET",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                ),
                color = tokens.onVigorRed
            )
        }
    }
}

@Composable
private fun ActiveMoveFocusCard(
    tokens: WorkoutThemeTokens,
    move: WorkoutMoveEntity,
    currentSetNumber: Int,
    isResting: Boolean = false,
    lastVal: Int? = null,
    floatingStampText: String? = null,
    floatingStampNonce: Int = 0
) {
    val form = remember(move.name) { WorkoutMoveEntity.resolveFormGuide(move.name) }
    val unit = if (move.mode == WorkoutMode.TIMED) "SEC" else "REPS"
    val lastText = if (lastVal != null) "LAST $lastVal $unit" else "LAST --"

    val completedSetsCount = (currentSetNumber - 1).coerceIn(0, move.targetSets)
    val bounceScale = remember { Animatable(1f) }
    val stampAlpha = remember { Animatable(0f) }
    val stampOffsetY = remember { Animatable(0f) }

    LaunchedEffect(floatingStampNonce) {
        if (floatingStampNonce > 0) {
            launch {
                bounceScale.snapTo(1.22f)
                bounceScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh
                    )
                )
            }
            launch {
                stampAlpha.snapTo(1f)
                stampOffsetY.snapTo(0f)
                launch { stampOffsetY.animateTo(-22f, animationSpec = tween(durationMillis = 650)) }
                stampAlpha.animateTo(0f, animationSpec = tween(durationMillis = 650))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.backdrop)
            .border(1.dp, tokens.border)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.width(3.dp).height(38.dp).background(tokens.vigorRed))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = move.name.uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isResting) {
                            "NEXT SET $currentSetNumber/${move.targetSets} · ${move.targetValue} $unit"
                        } else {
                            "SET $currentSetNumber/${move.targetSets} · ${move.targetValue} $unit · $lastText"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            Box(modifier = Modifier.border(1.dp, tokens.vigorRed).padding(horizontal = 7.dp, vertical = 3.dp)) {
                Text(form.targetMuscle.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
            }
        }

        // Chunky Segmented Rectangular Set Progress Blocks + Floating Micro-Stamp
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val totalBlocks = move.targetSets.coerceIn(1, 8)
                for (blockIdx in 1..totalBlocks) {
                    val isDone = blockIdx <= completedSetsCount
                    val isLatestCompleted = blockIdx == completedSetsCount && floatingStampNonce > 0
                    val isCurrent = blockIdx == currentSetNumber && !isResting
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .graphicsLayer(
                                scaleX = if (isLatestCompleted) bounceScale.value else 1f,
                                scaleY = if (isLatestCompleted) bounceScale.value else 1f
                            )
                            .background(
                                when {
                                    isDone -> tokens.vigorRed
                                    isCurrent -> tokens.pill
                                    else -> tokens.card
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDone || isCurrent) tokens.vigorRed else tokens.border
                            )
                    )
                }
            }

            if (floatingStampText != null && stampAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer(
                            translationY = stampOffsetY.value,
                            alpha = stampAlpha.value
                        )
                        .background(tokens.vigorRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = floatingStampText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.onVigorRed
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = tokens.divider)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("SETUP", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                Text(form.setupCue.uppercase(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("DRIVE", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                Text(form.driveCue.uppercase(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
            }
        }
    }
}

@Composable
private fun TempoPacerBar(
    tokens: WorkoutThemeTokens,
    soundMode: SoundMode
) {
    val context = LocalContext.current
    var phaseLabel by remember { mutableStateOf("DOWN") }
    var barFraction by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(soundMode) {
        val startElapsed = SystemClock.elapsedRealtime()
        var lastPhase = ""
        while (true) {
            val cycleMs = (SystemClock.elapsedRealtime() - startElapsed) % 5000L
            val currentPhase: String
            val fraction: Float
            when {
                cycleMs < 3000L -> {
                    currentPhase = "DOWN"
                    fraction = 1f - (cycleMs.toFloat() / 3000f)
                }
                cycleMs < 4000L -> {
                    currentPhase = "HOLD"
                    fraction = 0.08f
                }
                else -> {
                    currentPhase = "PUSH"
                    fraction = ((cycleMs - 4000L).toFloat() / 1000f).coerceIn(0f, 1f)
                }
            }
            if (currentPhase != lastPhase) {
                lastPhase = currentPhase
                WorkoutAudioHelper.playTempoPhaseTick(context, soundMode)
            }
            phaseLabel = currentPhase
            barFraction = fraction.coerceIn(0.05f, 1f)
            delay(40L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.backdrop)
            .border(1.dp, tokens.border)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TEMPO 3-1-1", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            Text(phaseLabel, style = MaterialTheme.typography.labelSmall, color = if (phaseLabel == "PUSH") tokens.vigorRed else tokens.textPrimary)
        }
        Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(tokens.card)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .fillMaxHeight()
                    .background(if (phaseLabel == "PUSH") tokens.vigorRed else tokens.textSecondary)
            )
        }
    }
}

@Composable
private fun CircularStopwatchDial(
    tokens: WorkoutThemeTokens,
    remainingSeconds: Int,
    totalSeconds: Int,
    stateLabel: String,
    ringColor: Color,
    digitColor: Color,
    dialSizeDp: Int = 180
) {
    val fraction = (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.size(dialSizeDp.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 8.dp.toPx()
            val radius = (size.minDimension / 2f) - strokePx
            val center = Offset(size.width / 2f, size.height / 2f)

            val tickOuterRadius = radius + 6.dp.toPx()
            for (i in 0 until 60) {
                val angleRad = Math.toRadians((i * 6.0) - 90.0)
                val isMajor = i % 5 == 0
                val tickLen = if (isMajor) 6.dp.toPx() else 3.dp.toPx()
                val innerR = tickOuterRadius - tickLen
                val start = Offset(center.x + (innerR * cos(angleRad)).toFloat(), center.y + (innerR * sin(angleRad)).toFloat())
                val end = Offset(center.x + (tickOuterRadius * cos(angleRad)).toFloat(), center.y + (tickOuterRadius * sin(angleRad)).toFloat())
                drawLine(
                    color = if (isMajor) tokens.textSecondary else tokens.border,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            val arcTopLeft = Offset(center.x - radius + 6.dp.toPx(), center.y - radius + 6.dp.toPx())
            val arcDiameter = (radius - 6.dp.toPx()) * 2f
            drawArc(
                color = tokens.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )
            if (fraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = Size(arcDiameter, arcDiameter),
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stateLabel, style = MaterialTheme.typography.labelSmall, color = ringColor)
            Text(
                text = formatSeconds(remainingSeconds),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                ),
                color = digitColor
            )
        }
    }
}

@Composable
private fun MonochromeQueueCard(
    tokens: WorkoutThemeTokens,
    queue: List<WorkoutMoveEntity>,
    currentMoveIndex: Int,
    currentSetNumber: Int,
    scrollable: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .sharpSlateCard(
                backgroundColor = tokens.card,
                borderColor = tokens.border,
                shadowColor = tokens.shadow
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("QUEUE", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)

        val listModifier = if (scrollable) {
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }
        Column(modifier = listModifier) {
            queue.forEachIndexed { idx, move ->
                val isActive = idx == currentMoveIndex
                val isDone = idx < currentMoveIndex
                val unit = if (move.mode == WorkoutMode.TIMED) "SEC" else "REPS"

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .background(if (isActive) tokens.vigorRed else Color.Transparent)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = move.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal),
                        color = when {
                            isActive -> tokens.textPrimary
                            isDone -> tokens.textMuted
                            else -> tokens.textSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = when {
                            isDone -> "DONE"
                            isActive -> "SET $currentSetNumber/${move.targetSets}"
                            else -> "${move.targetSets} X ${move.targetValue} $unit"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) tokens.textPrimary else tokens.textMuted
                    )
                }
                if (idx < queue.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.divider)
                }
            }
        }
    }
}

@Composable
private fun FinishEarlyConfirmDialog(
    tokens: WorkoutThemeTokens,
    onResume: () -> Unit,
    onConfirmFinish: () -> Unit
) {
    Dialog(onDismissRequest = onResume) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("FINISH", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.weight(1f).height(42.dp).background(tokens.pill).border(1.dp, tokens.border).clickable(onClick = onResume),
                    contentAlignment = Alignment.Center
                ) {
                    Text("RESUME", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                }
                Box(
                    modifier = Modifier.weight(1f).height(42.dp).background(tokens.vigorRed).border(1.dp, tokens.border).clickable(onClick = onConfirmFinish),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CONFIRM", style = MaterialTheme.typography.labelSmall, color = tokens.onVigorRed)
                }
            }
        }
    }
}

@Composable
private fun SwapMoveModal(
    tokens: WorkoutThemeTokens,
    currentMove: WorkoutMoveEntity,
    ownedGear: Set<String>,
    askScope: Boolean,
    onDismiss: () -> Unit,
    onSelectSwap: (String, WorkoutMode, Int, Boolean) -> Unit
) {
    var customName by remember { mutableStateOf(currentMove.name) }
    var showAllGear by remember { mutableStateOf(false) }
    var pendingChoice by remember { mutableStateOf<Triple<String, WorkoutMode, Int>?>(null) }

    val filteredLibrary = remember(ownedGear, showAllGear) {
        if (showAllGear) {
            WorkoutMoveEntity.STARTER_LIBRARY
        } else {
            WorkoutMoveEntity.STARTER_LIBRARY.filter { lib ->
                lib.requiredGear == "Bodyweight" || ownedGear.contains(lib.requiredGear)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (askScope && pendingChoice != null) {
                val (chosenName, chosenMode, chosenVal) = pendingChoice!!
                Text("SWAP", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Text(chosenName.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.weight(1f).height(44.dp).background(tokens.pill).border(1.dp, tokens.border).clickable { onSelectSwap(chosenName, chosenMode, chosenVal, false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("TODAY", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                    }
                    Box(
                        modifier = Modifier.weight(1f).height(44.dp).background(tokens.vigorRed).border(1.dp, tokens.border).clickable { onSelectSwap(chosenName, chosenMode, chosenVal, true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("PERMANENT", style = MaterialTheme.typography.labelSmall, color = tokens.onVigorRed)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    PillActionButton(tokens, "BACK", { pendingChoice = null })
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SWAP", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillActionButton(tokens, "GEAR", { showAllGear = false }, active = !showAllGear)
                        PillActionButton(tokens, "ALL", { showAllGear = true }, active = showAllGear)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(tokens.backdrop)
                            .border(1.dp, tokens.border)
                            .padding(8.dp)
                    ) {
                        BasicTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                            cursorBrush = SolidColor(tokens.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PillActionButton(
                        tokens,
                        if (askScope) "NEXT" else "SAVE",
                        {
                            if (customName.isNotBlank()) {
                                if (askScope) {
                                    pendingChoice = Triple(customName, currentMove.mode, currentMove.targetValue)
                                } else {
                                    onSelectSwap(customName, currentMove.mode, currentMove.targetValue, true)
                                }
                            }
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    filteredLibrary.forEachIndexed { idx, lib ->
                        val isOwned = lib.requiredGear == "Bodyweight" || ownedGear.contains(lib.requiredGear)
                        val unit = if (lib.mode == WorkoutMode.TIMED) "SEC" else "REPS"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (askScope) {
                                        pendingChoice = Triple(lib.name, lib.mode, lib.defaultValue)
                                    } else {
                                        onSelectSwap(lib.name, lib.mode, lib.defaultValue, true)
                                    }
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lib.name, style = MaterialTheme.typography.bodyMedium, color = if (isOwned) tokens.textPrimary else tokens.textMuted)
                                Text("${lib.muscleGroup.uppercase()} · ${lib.requiredGear.uppercase()}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                            Text("${lib.defaultValue} $unit", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        }
                        if (idx < filteredLibrary.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = tokens.divider)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PillActionButton(tokens, "CANCEL", onDismiss)
                }
            }
        }
    }
}

@Composable
private fun WorkoutPlansView(
    tokens: WorkoutThemeTokens,
    plans: List<WorkoutPlanEntity>,
    allMoves: List<WorkoutMoveEntity>,
    ownedGear: Set<String>,
    levelUpMoveIds: Set<Long>,
    onLevelUpMove: (WorkoutMoveEntity) -> Unit,
    onApplySplitPreset: (String) -> Unit,
    onUpdatePlan: (WorkoutPlanEntity, String, Boolean) -> Unit,
    onUpdatePlanScale: (WorkoutPlanEntity, Int, Int) -> Unit,
    onAddMove: (Long, String, WorkoutMode, Int, Int, Int, String, String) -> Unit,
    onUpdateMove: (WorkoutMoveEntity, String, WorkoutMode, Int, Int, Int, String, String) -> Unit,
    onReorderMove: (WorkoutMoveEntity, Boolean) -> Unit,
    onDeleteMove: (Long) -> Unit
) {
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    val dayPlan = plans.firstOrNull { it.dayOfWeek == selectedDay }
    val dayMoves = remember(dayPlan?.id, allMoves) {
        if (dayPlan == null) emptyList() else allMoves.filter { it.planId == dayPlan.id }.sortedBy { it.sortOrder }
    }

    var planNameInput by remember(dayPlan?.id, dayPlan?.name) { mutableStateOf(dayPlan?.name ?: "Push") }
    var editingMove by remember { mutableStateOf<WorkoutMoveEntity?>(null) }
    var isAddingMove by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(tokens.track).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("UPPER_LOWER" to "Upper", "PPL" to "Push", "FULL_BODY" to "Full").forEach { (key, label) ->
                Box(
                    modifier = Modifier.weight(1f).background(tokens.pill).clickable { onApplySplitPreset(key) }.padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(tokens.track).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WEEKDAY_SHORT.forEach { (dayInt, label) ->
                val selected = dayInt == selectedDay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) tokens.textPrimary else Color.Transparent)
                        .clickable { selectedDay = dayInt }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (selected) tokens.onPrimaryFill else tokens.textSecondary)
                }
            }
        }

        if (dayPlan != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(
                        backgroundColor = tokens.card,
                        borderColor = tokens.border,
                        shadowColor = tokens.shadow
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f).background(tokens.backdrop).border(1.dp, tokens.border).padding(8.dp)) {
                        BasicTextField(
                            value = planNameInput,
                            onValueChange = { planNameInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = tokens.textPrimary),
                            cursorBrush = SolidColor(tokens.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PillActionButton(tokens, "SAVE", { onUpdatePlan(dayPlan, planNameInput, false) })
                    PillActionButton(
                        tokens,
                        if (dayPlan.isRestDay) "ACTIVE" else "REST",
                        {
                            val nextRest = !dayPlan.isRestDay
                            val nextName = if (nextRest) "Rest" else planNameInput.ifBlank { "Workout" }
                            onUpdatePlan(dayPlan, nextName, nextRest)
                        }
                    )
                }

                if (!dayPlan.isRestDay) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(tokens.backdrop).border(1.dp, tokens.border).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("SCALE", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                                ScaleStatusPill(tokens = tokens, label = dayPlan.scaleBadgeLabel(), isScaled = dayPlan.isScaled)
                            }
                            if (dayPlan.isScaled) {
                                PillActionButton(tokens, "RESET", { onUpdatePlanScale(dayPlan, 0, 0) })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.weight(1f).background(tokens.card).padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("REPS / TIME", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PillActionButton(tokens, "-", { onUpdatePlanScale(dayPlan, dayPlan.repStepOffset - 1, dayPlan.setStepOffset) })
                                    PillActionButton(tokens, "+", { onUpdatePlanScale(dayPlan, dayPlan.repStepOffset + 1, dayPlan.setStepOffset) })
                                }
                            }
                            Row(
                                modifier = Modifier.weight(1f).background(tokens.card).padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PillActionButton(tokens, "-", { onUpdatePlanScale(dayPlan, dayPlan.repStepOffset, dayPlan.setStepOffset - 1) })
                                    PillActionButton(tokens, "+", { onUpdatePlanScale(dayPlan, dayPlan.repStepOffset, dayPlan.setStepOffset + 1) })
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("MOVES", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        PillActionButton(tokens, "ADD", { isAddingMove = true })
                    }

                    Column {
                        dayMoves.forEachIndexed { idx, move ->
                            val unit = if (move.mode == WorkoutMode.TIMED) "SEC" else "REPS"
                            val canLevelUp = levelUpMoveIds.contains(move.id)
                            val activeSets = dayPlan.scaledSetsFor(move.targetSets)
                            val activeVal = dayPlan.scaledValueFor(move.targetValue, move.mode)

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(move.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                                        Text(if (move.isFinisher) "FINISHER" else "MAIN", style = MaterialTheme.typography.labelSmall, color = if (move.isFinisher) tokens.vigorRed else tokens.textMuted)
                                        if (canLevelUp) {
                                            LevelUpBadge(tokens = tokens, mode = move.mode, onClick = { onLevelUpMove(move) })
                                        }
                                    }
                                    Text("$activeSets X $activeVal $unit · REST ${move.restSeconds}S", style = MaterialTheme.typography.labelSmall, color = if (dayPlan.isScaled) tokens.textPrimary else tokens.textMuted)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onReorderMove(move, true) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Sharp.ArrowUpward, contentDescription = "Up", tint = tokens.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(onClick = { onReorderMove(move, false) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Sharp.ArrowDownward, contentDescription = "Down", tint = tokens.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(onClick = { editingMove = move }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Sharp.Edit, contentDescription = "Edit", tint = tokens.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(onClick = { onDeleteMove(move.id) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Sharp.Close, contentDescription = "Delete", tint = tokens.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            if (idx < dayMoves.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = tokens.divider)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (dayPlan != null && (isAddingMove || editingMove != null)) {
        MoveEditorDialog(
            tokens = tokens,
            existing = editingMove,
            ownedGear = ownedGear,
            onDismiss = {
                isAddingMove = false
                editingMove = null
            },
            onSave = { name, mode, sets, targetVal, restSec, weight, block ->
                val current = editingMove
                if (current != null) {
                    onUpdateMove(current, name, mode, sets, targetVal, restSec, weight, block)
                } else {
                    onAddMove(dayPlan.id, name, mode, sets, targetVal, restSec, weight, block)
                }
                isAddingMove = false
                editingMove = null
            }
        )
    }
}

@Composable
private fun MoveEditorDialog(
    tokens: WorkoutThemeTokens,
    existing: WorkoutMoveEntity?,
    ownedGear: Set<String>,
    onDismiss: () -> Unit,
    onSave: (String, WorkoutMode, Int, Int, Int, String, String) -> Unit
) {
    var nameInput by remember { mutableStateOf(existing?.name ?: "Pushups") }
    var selectedMode by remember { mutableStateOf(existing?.mode ?: WorkoutMode.REPS) }
    var selectedBlock by remember { mutableStateOf(existing?.blockType ?: "MAIN") }
    var setsInput by remember { mutableIntStateOf(existing?.targetSets ?: 3) }
    var valueInput by remember { mutableIntStateOf(existing?.targetValue ?: 15) }
    var restInput by remember { mutableIntStateOf(existing?.restSeconds ?: 60) }
    var weightInput by remember { mutableStateOf(existing?.weightLabel ?: "BW") }
    var showAllGear by remember { mutableStateOf(false) }

    val filteredLibrary = remember(ownedGear, showAllGear) {
        if (showAllGear) {
            WorkoutMoveEntity.STARTER_LIBRARY
        } else {
            WorkoutMoveEntity.STARTER_LIBRARY.filter { lib ->
                lib.requiredGear == "Bodyweight" || ownedGear.contains(lib.requiredGear)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "ADD" else "EDIT", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillActionButton(tokens, "GEAR", { showAllGear = false }, active = !showAllGear)
                    PillActionButton(tokens, "ALL", { showAllGear = true }, active = showAllGear)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredLibrary.forEach { lib ->
                    Box(
                        modifier = Modifier
                            .background(tokens.pill)
                            .border(1.dp, tokens.border)
                            .clickable {
                                nameInput = lib.name
                                selectedMode = lib.mode
                                setsInput = lib.defaultSets
                                valueInput = lib.defaultValue
                                restInput = lib.defaultRestSeconds
                                selectedBlock = lib.defaultBlock
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(lib.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().background(tokens.backdrop).border(1.dp, tokens.border).padding(8.dp)) {
                BasicTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                    cursorBrush = SolidColor(tokens.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WorkoutMode.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    Box(
                        modifier = Modifier.weight(1f).background(if (selected) tokens.textPrimary else tokens.pill).clickable { selectedMode = mode }.padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(mode.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (selected) tokens.onPrimaryFill else tokens.textSecondary)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WorkoutBlockType.entries.forEach { block ->
                    val selected = selectedBlock.equals(block.name, ignoreCase = true)
                    Box(
                        modifier = Modifier.weight(1f).background(if (selected) tokens.textPrimary else tokens.pill).clickable { selectedBlock = block.name }.padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(block.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (selected) tokens.onPrimaryFill else tokens.textSecondary)
                    }
                }
            }

            CompactStepperRow(tokens, "SETS", setsInput) { setsInput = (setsInput + it).coerceIn(1, 20) }
            CompactStepperRow(tokens, if (selectedMode == WorkoutMode.TIMED) "SEC" else "REPS", valueInput) { valueInput = (valueInput + it).coerceIn(1, 600) }
            CompactStepperRow(tokens, "REST", restInput) { restInput = (restInput + it * 15).coerceIn(15, 300) }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                PillActionButton(tokens, "CANCEL", onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(tokens.vigorRed)
                        .border(1.dp, tokens.border)
                        .clickable { onSave(nameInput, selectedMode, setsInput, valueInput, restInput, weightInput, selectedBlock) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text("SAVE", style = MaterialTheme.typography.labelSmall, color = tokens.onVigorRed)
                }
            }
        }
    }
}

@Composable
private fun CompactStepperRow(
    tokens: WorkoutThemeTokens,
    label: String,
    value: Int,
    onAdjust: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().background(tokens.backdrop).border(1.dp, tokens.border).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillActionButton(tokens, "-", { onAdjust(-1) })
            Text(value.toString(), style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            PillActionButton(tokens, "+", { onAdjust(1) })
        }
    }
}

@Composable
private fun WorkoutHistoryView(
    tokens: WorkoutThemeTokens,
    weeklyRecap: WeeklyRecapSummary,
    consistencyStats: WeeklyConsistencyStats,
    historyGroups: List<WorkoutDayHistoryGroup>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SundayRecapCard(recap = weeklyRecap)
        ConsistencySparklineCard(tokens = tokens, stats = consistencyStats)

        if (historyGroups.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(100.dp).background(tokens.card).border(1.dp, tokens.border),
                contentAlignment = Alignment.Center
            ) {
                Text("EMPTY", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            }
        } else {
            historyGroups.forEach { group ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharpSlateCard(
                            backgroundColor = tokens.card,
                            borderColor = tokens.border,
                            shadowColor = tokens.shadow
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(group.planName.uppercase(), style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                            Text(group.dateIso, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        }
                        Text("${group.totalSets} SETS · ${group.totalVolume} VOL", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    }

                    Column {
                        group.entries.forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${entry.moveName} (SET ${entry.setNumber})", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (entry.isPr) {
                                        Box(modifier = Modifier.border(1.dp, tokens.vigorRed).padding(horizontal = 5.dp, vertical = 1.dp)) {
                                            Text("PR", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                                        }
                                    }
                                    Text("${entry.achievedValue} (${entry.weightLabel})", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                                }
                            }
                            if (idx < group.entries.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = tokens.divider)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ConsistencySparklineCard(
    tokens: WorkoutThemeTokens,
    stats: WeeklyConsistencyStats
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sharpSlateCard(
                backgroundColor = tokens.card,
                borderColor = tokens.border,
                shadowColor = tokens.shadow
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("CONSISTENCY", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Text("TARGET: ${stats.targetSessionsPerWeek} / WK", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.weight(1f).background(tokens.backdrop).border(1.dp, tokens.border).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text(stats.totalSetsLogged.toString(), style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            }
            Row(
                modifier = Modifier.weight(1f).background(tokens.backdrop).border(1.dp, tokens.border).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("TIME", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text("${stats.estimatedActiveMinutes}M", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(tokens.backdrop).border(1.dp, tokens.border).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                val maxSessions = 7f
                val count = stats.weeklySessionCounts.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.52f).coerceAtLeast(8.dp.toPx())
                val targetRatio = (stats.targetSessionsPerWeek.toFloat() / maxSessions).coerceIn(0f, 1f)
                val targetY = size.height * (1f - targetRatio)

                drawLine(
                    color = tokens.vigorRed,
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                stats.weeklySessionCounts.forEachIndexed { idx, sessions ->
                    val isCurrent = idx == stats.weeklySessionCounts.lastIndex
                    val ratio = (sessions.toFloat() / maxSessions).coerceIn(0.06f, 1f)
                    val barHeight = size.height * ratio
                    val left = (idx * slotWidth) + (slotWidth - barWidth) / 2f
                    drawRect(
                        color = if (isCurrent) tokens.textPrimary else tokens.textMuted,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                stats.weekLabels.forEachIndexed { idx, label ->
                    val isCurrent = idx == stats.weekLabels.lastIndex
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent) tokens.textPrimary else tokens.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineSetupModal(
    tokens: WorkoutThemeTokens,
    ownedGear: Set<String>,
    canDismiss: Boolean,
    onToggleGear: (String) -> Unit,
    onSelectTier: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    val allowedGear = ownedGear + "Bodyweight"
    val validVault = remember(ownedGear) {
        WorkoutMoveEntity.STARTER_LIBRARY.filter { allowedGear.contains(it.requiredGear) }
    }

    Dialog(onDismissRequest = { if (canDismiss) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (step == 1) "GEAR" else "SPLIT", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                if (canDismiss) PillActionButton(tokens, "CLOSE", onDismiss)
            }

            if (step == 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkoutMoveEntity.SETUP_PRIMARY_GEAR.forEach { gear ->
                        val isLocked = gear == "Bodyweight"
                        val isActive = isLocked || ownedGear.contains(gear)
                        val count = WorkoutMoveEntity.STARTER_LIBRARY.count { it.requiredGear == gear }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isActive) tokens.vigorRed.copy(alpha = 0.12f).compositeOver(tokens.backdrop) else tokens.backdrop)
                                .border(1.dp, if (isActive) tokens.vigorRed else tokens.border)
                                .clickable(enabled = !isLocked) { onToggleGear(gear) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(if (isActive) tokens.vigorRed else tokens.card)
                                        .border(1.dp, if (isActive) tokens.vigorRed else tokens.border),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLocked) {
                                        Icon(Icons.Sharp.Lock, contentDescription = "Locked", tint = tokens.onVigorRed, modifier = Modifier.size(11.dp))
                                    } else if (isActive) {
                                        Icon(Icons.Sharp.Check, contentDescription = "Active", tint = tokens.onVigorRed, modifier = Modifier.size(13.dp))
                                    }
                                }
                                val gearIcon = when (gear) {
                                    "Bodyweight" -> Icons.Sharp.AccessibilityNew
                                    "Dumbbells" -> Icons.Sharp.FitnessCenter
                                    "Pullup Bar" -> Icons.Sharp.HorizontalRule
                                    "Bands" -> Icons.Sharp.LinearScale
                                    else -> Icons.Sharp.Weekend
                                }
                                val gearLabel = if (gear == "Pullup Bar") "BAR" else gear.uppercase()
                                Icon(gearIcon, contentDescription = gearLabel, tint = if (isActive) tokens.vigorRed else tokens.textSecondary, modifier = Modifier.size(16.dp))
                                Text(gearLabel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = if (isActive) tokens.textPrimary else tokens.textSecondary)
                            }
                            Text(
                                text = if (isLocked) "LOCKED ($count)" else if (isActive) "ACTIVE ($count)" else "OFF ($count)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) tokens.vigorRed else tokens.textMuted
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(tokens.vigorRed)
                        .border(1.dp, tokens.border)
                        .clickable { step = 2 },
                    contentAlignment = Alignment.Center
                ) {
                    Text("NEXT", style = MaterialTheme.typography.titleMedium, color = tokens.onVigorRed)
                }
            } else {
                val gearFirst = validVault.sortedByDescending { it.requiredGear != "Bodyweight" }
                val samplePush = gearFirst.firstOrNull { it.muscleGroup == "Push" }?.name ?: "Pushups"
                val samplePull = gearFirst.firstOrNull { it.muscleGroup == "Pull" }?.name ?: "Doorway Rows"
                val sampleLegs = gearFirst.firstOrNull { it.muscleGroup == "Legs" }?.name ?: "Air Squats"

                val presets = listOf(
                    Triple("BASE", "2 SETS · +30S REST · 3 DAYS", "$samplePush, $samplePull, $sampleLegs"),
                    Triple("STANDARD", "3 SETS · BALANCED · 5 DAYS", "$samplePush, $samplePull, $sampleLegs"),
                    Triple("HIGH_OUTPUT", "3-4 SETS · FAST REST · 5 DAYS", "$samplePush, $samplePull, $sampleLegs")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (key, meta, preview) ->
                        val title = when (key) {
                            "BASE" -> "BASE"
                            "HIGH_OUTPUT" -> "INTENSE"
                            else -> "STANDARD"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.backdrop)
                                .border(1.dp, if (key == "STANDARD") tokens.vigorRed else tokens.border)
                                .clickable { onSelectTier(key) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text("SELECT", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                            }
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            Text(preview.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    PillActionButton(tokens, "BACK", { step = 1 })
                }
            }
        }
    }
}

@Composable
private fun ScaleStatusPill(tokens: WorkoutThemeTokens, label: String, isScaled: Boolean) {
    Box(
        modifier = Modifier
            .background(tokens.backdrop)
            .border(1.dp, if (isScaled) tokens.vigorRed else tokens.border)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (isScaled) tokens.vigorRed else tokens.textSecondary)
    }
}

@Composable
private fun LevelUpBadge(tokens: WorkoutThemeTokens, mode: WorkoutMode, onClick: () -> Unit) {
    val deltaText = if (mode == WorkoutMode.TIMED) "+5S" else "+2 REPS"
    Box(
        modifier = Modifier
            .border(1.dp, tokens.vigorRed)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text("LEVEL UP $deltaText", style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
    }
}

@Composable
private fun PillActionButton(
    tokens: WorkoutThemeTokens,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    Box(
        modifier = modifier
            .background(if (active) tokens.textPrimary else tokens.pill)
            .border(1.dp, if (active) tokens.textPrimary else tokens.border)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (active) tokens.onPrimaryFill else tokens.textPrimary
        )
    }
}

private fun formatSeconds(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}


@Composable
private fun RestDayDashboardView(
    tokens: WorkoutThemeTokens,
    isWideScreen: Boolean,
    telemetry: RestDayTelemetry,
    onToggleRecoveryItem: (String) -> Unit,
    onTrainSplit: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showUpcomingPreview by remember { mutableStateOf(false) }

    val recoveryProgress by animateFloatAsState(
        targetValue = telemetry.recoveryCompletedCount / 3f,
        animationSpec = tween(durationMillis = 280),
        label = "recoveryProgress"
    )

    val restCardContent: @Composable (Modifier) -> Unit = { mod ->
        Row(
            modifier = mod
                .sharpSlateCard(
                    backgroundColor = tokens.card,
                    borderColor = tokens.border,
                    shadowColor = tokens.shadow
                )
        ) {
            // 4.dp Emerald/Teal HEALTH vertical left accent stripe (contrasting VIGOR red on lift days)
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(tokens.healthGreen)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Prominent REST Hero Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Sharp.Shield,
                                contentDescription = "Rest",
                                tint = tokens.healthGreen,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "REST",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.textPrimary
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(tokens.backdrop)
                                    .border(1.dp, tokens.border)
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = telemetry.todayWeekdayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(tokens.healthGreen.copy(alpha = 0.16f).compositeOver(tokens.backdrop))
                                    .border(1.dp, tokens.healthGreen)
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "OFF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.healthGreen
                                )
                            }
                        }
                    }

                    // Middle RECOVERY Optional Checklist Card (zero streak penalty)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.backdrop)
                            .border(1.dp, if (telemetry.recoveryCompletedCount == 3) tokens.healthGreen else tokens.border)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECOVERY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textSecondary
                            )
                            Text(
                                text = "${telemetry.recoveryCompletedCount} / 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (telemetry.recoveryCompletedCount == 3) tokens.healthGreen else tokens.textMuted
                            )
                        }

                        // Thin emerald fill bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(tokens.pill)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(recoveryProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(tokens.healthGreen)
                            )
                        }

                        val recoveryItems = listOf(
                            "MOBILITY" to telemetry.mobilityDone,
                            "WALK" to telemetry.walkDone,
                            "STRETCH" to telemetry.stretchDone
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recoveryItems.forEach { (label, checked) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (checked) tokens.healthGreen.copy(alpha = 0.12f).compositeOver(tokens.card) else tokens.card)
                                        .border(1.dp, if (checked) tokens.healthGreen else tokens.border)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleRecoveryItem(label)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (checked) tokens.textPrimary else tokens.textSecondary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(if (checked) tokens.healthGreen else tokens.backdrop)
                                            .border(1.dp, if (checked) tokens.healthGreen else tokens.border),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (checked) {
                                            Icon(
                                                imageVector = Icons.Sharp.Check,
                                                contentDescription = label,
                                                tint = Color(0xFF0B0D10),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom-anchored UPCOMING preview + TRAIN ANYWAY override bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tappable UPCOMING card -> read-only preview of tomorrow's moves
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.backdrop)
                            .border(1.dp, tokens.border)
                            .clickable { showUpcomingPreview = true }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("UPCOMING", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            Icon(
                                imageVector = Icons.Sharp.ChevronRight,
                                contentDescription = "Upcoming",
                                tint = tokens.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(telemetry.upcomingDayShort, style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                                Text(telemetry.upcomingSplitName, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                            }
                            Text(
                                text = "${telemetry.upcomingMoveCount} MOVES",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }

                    // TRAIN ANYWAY Override Footer (2-word exception explicitly authorized for clarity)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.backdrop)
                            .border(1.dp, tokens.border)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("TRAIN ANYWAY", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("UPPER", "LOWER", "FULL").forEach { split ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(tokens.pill)
                                        .border(1.dp, tokens.border)
                                        .clickable { onTrainSplit(split) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(split, style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val weeklyCard: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(backgroundColor = tokens.card, borderColor = tokens.border, shadowColor = tokens.shadow)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("WEEKLY", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f).background(tokens.backdrop).padding(8.dp)) {
                    Text("DONE", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text("${telemetry.weeklyCompletedWorkouts} / ${telemetry.weeklyTargetWorkouts}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                }
                Column(modifier = Modifier.weight(1f).background(tokens.backdrop).padding(8.dp)) {
                    Text("STREAK", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text("${telemetry.activeWorkoutStreak}D", style = MaterialTheme.typography.titleMedium, color = tokens.vigorRed)
                }
                Column(modifier = Modifier.weight(1f).background(tokens.backdrop).padding(8.dp)) {
                    Text("SETS", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text("${telemetry.weeklyLoggedSets}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                }
            }
        }
    }

    val previousCard: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(backgroundColor = tokens.card, borderColor = tokens.border, shadowColor = tokens.shadow)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("PREVIOUS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth().background(tokens.backdrop).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(telemetry.previousWeekday, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text(telemetry.previousSplit, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                }
                Text("${telemetry.previousSets} SETS · ${telemetry.previousMinutes}M", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }
    }

    val readinessCard: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(backgroundColor = tokens.card, borderColor = tokens.border, shadowColor = tokens.shadow)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("READINESS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "UPPER" to telemetry.upperReadiness,
                    "LOWER" to telemetry.lowerReadiness,
                    "CORE" to telemetry.coreReadiness
                ).forEach { (group, status) ->
                    val isReady = status == "READY"
                    val statusColor = if (isReady) tokens.healthGreen else Color(0xFFF59E0B)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(tokens.backdrop)
                            .border(1.dp, if (isReady) tokens.healthGreen else Color(0xFFF59E0B))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(group, style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                        Text(status, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = statusColor)
                    }
                }
            }
        }
    }

    if (isWideScreen) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            restCardContent(
                Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                weeklyCard()
                previousCard()
                readinessCard()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            restCardContent(Modifier.fillMaxWidth().height(IntrinsicSize.Min))
            weeklyCard()
            previousCard()
            readinessCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showUpcomingPreview) {
        Dialog(onDismissRequest = { showUpcomingPreview = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(
                        backgroundColor = tokens.card,
                        borderColor = tokens.border,
                        shadowColor = tokens.shadow
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(telemetry.upcomingDayShort, style = MaterialTheme.typography.labelSmall, color = tokens.vigorRed)
                        Text(telemetry.upcomingSplitName, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    }
                    PillActionButton(tokens = tokens, label = "CLOSE", onClick = { showUpcomingPreview = false })
                }

                if (telemetry.upcomingMoves.isEmpty()) {
                    Text(
                        text = "EMPTY",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.backdrop)
                            .border(1.dp, tokens.border)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        telemetry.upcomingMoves.forEachIndexed { idx, move ->
                            val targetStr = if (move.mode == WorkoutMode.TIMED) {
                                "${move.targetSets}x${move.targetValue}S"
                            } else {
                                "${move.targetSets}x${move.targetValue}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = move.name.uppercase(),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = move.blockType.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = tokens.textMuted
                                    )
                                }
                                Text(
                                    text = targetStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            if (idx < telemetry.upcomingMoves.lastIndex) {
                                HorizontalDivider(color = tokens.divider, thickness = 1.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
