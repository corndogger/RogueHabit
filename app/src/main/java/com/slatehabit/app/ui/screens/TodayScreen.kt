package com.slatehabit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.ChevronLeft
import androidx.compose.material.icons.sharp.HealthAndSafety
import androidx.compose.material.icons.sharp.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.slatehabit.app.data.repository.DisplayTaskItem
import com.slatehabit.app.ui.components.FlexedArmIcon
import com.slatehabit.app.ui.components.HeatSpectrumProgressBar
import com.slatehabit.app.ui.components.SharpTaskRow
import com.slatehabit.app.ui.components.computeHeatTileVisuals
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.sharpSlateCard
import com.slatehabit.app.ui.viewmodel.CalendarStatsSummary
import com.slatehabit.app.ui.viewmodel.DayCellSummary
import com.slatehabit.app.ui.viewmodel.SelectedDateTasksState
import com.slatehabit.app.ui.viewmodel.WeeklyRecapSummary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val SHORT_WEEKDAYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

@Composable
fun TodayScreen(
    displayedMonth: YearMonth,
    calendarCells: List<DayCellSummary>,
    weekStripCells: List<DayCellSummary>,
    calendarStats: CalendarStatsSummary,
    dateTasksState: SelectedDateTasksState,
    isSelectedDateRecovery: Boolean = false,
    weeklyRecap: WeeklyRecapSummary = WeeklyRecapSummary(),
    onToggleRecovery: () -> Unit = {},
    onSelectDate: (LocalDate) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onJumpToday: () -> Unit,
    onToggleTask: (DisplayTaskItem) -> Unit,
    onOpenWorkoutForDate: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CalendarMonthCard(
                    displayedMonth = displayedMonth,
                    selectedDate = dateTasksState.selectedDate,
                    calendarCells = calendarCells,
                    calendarStats = calendarStats,
                    onSelectDate = onSelectDate,
                    onShiftMonth = onShiftMonth,
                    onJumpToday = onJumpToday,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                )

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (weeklyRecap.isSunday) {
                        SundayRecapCard(recap = weeklyRecap)
                    }

                    TodayQuickWorkoutAndRecoveryRow(
                        workoutStatusLabel = dateTasksState.workoutStatusLabel,
                        moveCountLabel = dateTasksState.workoutMoveCountLabel,
                        isScheduledWorkout = dateTasksState.isScheduledWorkoutDay,
                        isRecovery = isSelectedDateRecovery,
                        onOpenWorkout = { onOpenWorkoutForDate(dateTasksState.selectedDate) },
                        onToggleRecovery = onToggleRecovery
                    )

                    TaskSectionCard(
                        cardTitle = "Daily",
                        tasks = dateTasksState.dailyTasks,
                        isCompact = false,
                        onToggleTask = onToggleTask,
                        onOpenWorkout = { onOpenWorkoutForDate(dateTasksState.selectedDate) }
                    )

                    TaskSectionCard(
                        cardTitle = dateTasksState.weekdayLabel,
                        tasks = dateTasksState.weekdayTasks,
                        isCompact = false,
                        onToggleTask = onToggleTask,
                        onOpenWorkout = { onOpenWorkoutForDate(dateTasksState.selectedDate) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (weeklyRecap.isSunday) {
                    SundayRecapCard(recap = weeklyRecap)
                }

                CompactSevenDayStrip(
                    selectedDate = dateTasksState.selectedDate,
                    weekStripCells = weekStripCells,
                    onSelectDate = onSelectDate,
                    onShiftWeek = onShiftWeek,
                    onJumpToday = onJumpToday
                )

                TodayQuickWorkoutAndRecoveryRow(
                    workoutStatusLabel = dateTasksState.workoutStatusLabel,
                    moveCountLabel = dateTasksState.workoutMoveCountLabel,
                    isScheduledWorkout = dateTasksState.isScheduledWorkoutDay,
                    isRecovery = isSelectedDateRecovery,
                    onOpenWorkout = { onOpenWorkoutForDate(dateTasksState.selectedDate) },
                    onToggleRecovery = onToggleRecovery
                )

                TaskSectionCard(
                    cardTitle = "Daily",
                    tasks = dateTasksState.dailyTasks,
                    isCompact = true,
                    onToggleTask = onToggleTask,
                    onOpenWorkout = { onOpenWorkoutForDate(dateTasksState.selectedDate) }
                )

                TaskSectionCard(
                    cardTitle = dateTasksState.weekdayLabel,
                    tasks = dateTasksState.weekdayTasks,
                    isCompact = true,
                    onToggleTask = onToggleTask,
                    onOpenWorkout = { onOpenWorkoutForDate(dateTasksState.selectedDate) }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CalendarMonthCard(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    calendarCells: List<DayCellSummary>,
    calendarStats: CalendarStatsSummary,
    onSelectDate: (LocalDate) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onJumpToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)
    val monthHeader = "${displayedMonth.month.getDisplayName(TextStyle.SHORT, Locale.US).uppercase()} ${displayedMonth.year}"
    val isNotOnToday = selectedDate != LocalDate.now() || displayedMonth != YearMonth.now()

    Column(
        modifier = modifier
            .sharpSlateCard(
                backgroundColor = cardColor,
                borderColor = borderColor,
                shadowColor = shadowColor
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CALENDAR",
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isNotOnToday) {
                        Box(
                            modifier = Modifier
                                .background(Color(palette.backdropHex))
                                .border(1.dp, textPrimary)
                                .clickable(onClick = onJumpToday)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TODAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = textPrimary
                            )
                        }
                    }

                    SharpIconPageButton(
                        icon = Icons.Sharp.ChevronLeft,
                        contentDescription = "Previous",
                        onClick = { onShiftMonth(-1L) }
                    )

                    Text(
                        text = monthHeader,
                        style = MaterialTheme.typography.labelSmall,
                        color = textPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    SharpIconPageButton(
                        icon = Icons.Sharp.ChevronRight,
                        contentDescription = "Next",
                        onClick = { onShiftMonth(1L) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SHORT_WEEKDAYS.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val rows = calendarCells.chunked(7)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekRow.forEach { cell ->
                            CalendarDaySquare(
                                cell = cell,
                                onClick = { onSelectDate(cell.date) },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.05f)
                            )
                        }
                    }
                }
            }
        }

        // Bottom 2-Column Summary Strip: Streak & Perfect
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalendarStatBox(
                title = "STREAK",
                valueText = "${calendarStats.streakDays} DAYS",
                accentHex = 0xFFF59E0BL,
                modifier = Modifier.weight(1f)
            )
            CalendarStatBox(
                title = "PERFECT",
                valueText = "${calendarStats.perfectMonthDays} DAYS",
                accentHex = 0xFF10B981L,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarStatBox(
    title: String,
    valueText: String,
    accentHex: Long,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    Row(
        modifier = modifier
            .background(Color(palette.backdropHex))
            .border(1.dp, Color(palette.borderHex))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = Color(palette.textSecondaryHex)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            color = Color(accentHex)
        )
    }
}

@Composable
private fun CalendarDaySquare(
    cell: DayCellSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val heat = computeHeatTileVisuals(
        completedCount = cell.completedCount,
        totalCount = cell.totalCount,
        baseBackdropColor = Color(palette.backdropHex),
        defaultBorderColor = Color(palette.borderHex),
        trackColor = Color(palette.progressTrackHex),
        isCurrentMonth = cell.isCurrentMonth
    )

    val vigorRed = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
    val borderWidth = when {
        cell.isSelected || cell.isToday -> 2.dp
        cell.isFullyCompleted -> 1.5.dp
        else -> 1.dp
    }

    val borderColor = when {
        cell.isSelected && cell.isToday -> vigorRed
        cell.isSelected -> Color(palette.textPrimaryHex)
        cell.isToday -> vigorRed
        cell.isRecovery -> Color(0xFF64748B)
        cell.isFullyCompleted -> Color(0xFF10B981)
        else -> Color(palette.borderHex)
    }

    val numberColor = if (cell.isCurrentMonth) {
        Color(palette.textPrimaryHex)
    } else {
        Color(palette.textSecondaryHex).copy(alpha = 0.45f)
    }

    Column(
        modifier = modifier
            .background(heat.tileBackgroundColor)
            .border(width = borderWidth, color = borderColor)
            .clickable(onClick = onClick)
            .padding(4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = numberColor
            )
            if (cell.hasCompletedWorkout) {
                val iconTint = when {
                    cell.isFullyCompleted -> if (palette.isLightTheme) Color(0xFF0B0D10) else Color(0xFFF8FAFC)
                    else -> Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
                }
                FlexedArmIcon(
                    tint = iconTint,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (cell.isRecovery) {
            Text(
                text = "REC",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
        } else if (cell.isCurrentMonth || cell.completedCount > 0) {
            HeatSpectrumProgressBar(
                completedCount = cell.completedCount,
                totalCount = cell.totalCount,
                barColor = heat.barColor,
                barHeight = 4.dp
            )
        }
    }
}

@Composable
private fun CompactSevenDayStrip(
    selectedDate: LocalDate,
    weekStripCells: List<DayCellSummary>,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onJumpToday: () -> Unit
) {
    val palette = LocalSlatePalette.current
    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)
    val isNotToday = selectedDate != LocalDate.now()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sharpSlateCard(
                backgroundColor = cardColor,
                borderColor = borderColor,
                shadowColor = shadowColor
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CALENDAR",
                style = MaterialTheme.typography.titleMedium,
                color = textPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isNotToday) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, textPrimary)
                            .background(Color(palette.backdropHex))
                            .clickable(onClick = onJumpToday)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "TODAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = textPrimary
                        )
                    }
                }

                SharpIconPageButton(
                    icon = Icons.Sharp.ChevronLeft,
                    contentDescription = "Previous",
                    onClick = { onShiftWeek(-1L) }
                )

                SharpIconPageButton(
                    icon = Icons.Sharp.ChevronRight,
                    contentDescription = "Next",
                    onClick = { onShiftWeek(1L) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekStripCells.forEach { cell ->
                val date = cell.date
                val heat = computeHeatTileVisuals(
                    completedCount = cell.completedCount,
                    totalCount = cell.totalCount,
                    baseBackdropColor = Color(palette.backdropHex),
                    defaultBorderColor = borderColor,
                    trackColor = Color(palette.progressTrackHex),
                    isCurrentMonth = true
                )

                val vigorRed = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
                val boxBorder = when {
                    cell.isSelected && cell.isToday -> vigorRed
                    cell.isSelected -> textPrimary
                    cell.isToday -> vigorRed
                    cell.isRecovery -> Color(0xFF64748B)
                    cell.isFullyCompleted -> Color(0xFF10B981)
                    else -> borderColor
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(heat.tileBackgroundColor)
                        .border(width = if (cell.isSelected) 2.dp else 1.dp, color = boxBorder)
                        .clickable { onSelectDate(date) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = textPrimary
                    )
                    if (cell.hasCompletedWorkout) {
                        val iconTint = when {
                            cell.isFullyCompleted -> if (palette.isLightTheme) Color(0xFF0B0D10) else Color(0xFFF8FAFC)
                            else -> Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
                        }
                        FlexedArmIcon(
                            tint = iconTint,
                            modifier = Modifier.size(10.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    HeatSpectrumProgressBar(
                        completedCount = cell.completedCount,
                        totalCount = cell.totalCount,
                        barColor = heat.barColor,
                        barHeight = 4.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun SharpIconPageButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val palette = LocalSlatePalette.current
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(Color(palette.backdropHex))
            .border(1.dp, Color(palette.borderHex))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(palette.textPrimaryHex),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TaskSectionCard(
    cardTitle: String,
    tasks: List<DisplayTaskItem>,
    isCompact: Boolean = false,
    onToggleTask: (DisplayTaskItem) -> Unit,
    onOpenWorkout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)

    val completedCount = tasks.count { it.isCompleted }
    val totalCount = tasks.size

    Column(
        modifier = modifier
            .fillMaxWidth()
            .sharpSlateCard(
                backgroundColor = cardColor,
                borderColor = borderColor,
                shadowColor = shadowColor
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cardTitle.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = textPrimary
            )

            Box(
                modifier = Modifier
                    .background(Color(palette.backdropHex))
                    .border(width = 1.dp, color = borderColor)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$completedCount / $totalCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (totalCount > 0 && completedCount == totalCount) {
                        Color(0xFF10B981)
                    } else {
                        textSecondary
                    }
                )
            }
        }

        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(palette.backdropHex))
                    .border(1.dp, borderColor)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "EMPTY",
                    style = MaterialTheme.typography.labelSmall,
                    color = textSecondary
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tasks.forEach { task ->
                    SharpTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onOpenWorkout = if (task.categoryId == 1L) onOpenWorkout else null,
                        isCompact = isCompact
                    )
                }
            }
        }
    }
}


@Composable
private fun RecoveryToggleStrip(
    isRecovery: Boolean,
    onToggleRecovery: () -> Unit
) {
    val palette = LocalSlatePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(palette.cardHex))
            .border(1.dp, if (isRecovery) Color(0xFF64748B) else Color(palette.borderHex))
            .clickable(onClick = onToggleRecovery)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "SICK",
            style = MaterialTheme.typography.labelSmall,
            color = Color(palette.textPrimaryHex)
        )
        Text(
            text = if (isRecovery) "ACTIVE · STREAK SAFE" else "OFF",
            style = MaterialTheme.typography.labelSmall,
            color = if (isRecovery) Color(0xFF94A3B8) else Color(palette.textSecondaryHex)
        )
    }
}

@Composable
fun SundayRecapCard(
    recap: WeeklyRecapSummary,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sharpSlateCard(
                backgroundColor = Color(palette.cardHex),
                borderColor = Color(palette.borderHex),
                shadowColor = Color(palette.shadowHex)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECAP",
                style = MaterialTheme.typography.titleMedium,
                color = Color(palette.textPrimaryHex)
            )
            Text(
                text = "${recap.vigorSessionsThisWeek} WORKOUTS",
                style = MaterialTheme.typography.labelSmall,
                color = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            recap.categoryBreakdown.take(5).forEach { row ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(palette.backdropHex))
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = row.name.take(3).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(row.colorHex)
                    )
                    Text(
                        text = "${row.percent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(palette.textPrimaryHex)
                    )
                }
            }
        }

        Text(
            text = "WEIGHT: ${recap.weightDisplay} LB",
            style = MaterialTheme.typography.labelSmall,
            color = Color(palette.textSecondaryHex)
        )
    }
}


@Composable
private fun TodayQuickWorkoutAndRecoveryRow(
    workoutStatusLabel: String,
    moveCountLabel: String,
    isScheduledWorkout: Boolean,
    isRecovery: Boolean,
    onOpenWorkout: () -> Unit,
    onToggleRecovery: () -> Unit
) {
    val palette = LocalSlatePalette.current
    val vigorRed = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)
    val amberAccent = Color(0xFFF59E0B)

    // Neutral muted border when REST / OPEN; Vigor-red border exclusively for scheduled active workout days
    val bannerBorder = if (isScheduledWorkout) vigorRed else Color(palette.borderHex)
    val bannerAccentText = if (isScheduledWorkout) vigorRed else Color(palette.textSecondaryHex)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .background(Color(palette.cardHex))
                .border(1.dp, bannerBorder)
                .clickable(onClick = onOpenWorkout)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = workoutStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isScheduledWorkout) Color(palette.textPrimaryHex) else Color(palette.textSecondaryHex),
                    maxLines = 1
                )
                if (moveCountLabel.isNotEmpty()) {
                    Text(
                        text = "$moveCountLabel MOVES",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(palette.textSecondaryHex),
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "OPEN",
                style = MaterialTheme.typography.labelSmall,
                color = bannerAccentText
            )
        }

        // Compact SICK Emergency Streak-Shield Toggle (paired across from REST/split banner)
        Row(
            modifier = Modifier
                .height(34.dp)
                .background(if (isRecovery) amberAccent.copy(alpha = 0.22f) else Color(palette.cardHex))
                .border(1.dp, if (isRecovery) amberAccent else Color(palette.borderHex))
                .clickable(onClick = onToggleRecovery)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Sharp.HealthAndSafety,
                contentDescription = "Sick",
                tint = if (isRecovery) amberAccent else Color(palette.textSecondaryHex),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "SICK",
                style = MaterialTheme.typography.labelSmall,
                color = if (isRecovery) amberAccent else Color(palette.textSecondaryHex)
            )
        }
    }
}
