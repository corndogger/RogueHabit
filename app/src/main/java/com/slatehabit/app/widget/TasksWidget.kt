package com.slatehabit.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.slatehabit.app.MainActivity
import com.slatehabit.app.data.local.SlateDatabase
import com.slatehabit.app.data.preferences.ThemePreferencesRepository
import com.slatehabit.app.data.repository.HabitRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = SlateDatabase.getInstance(context)
        val themeRepo = ThemePreferencesRepository(context)
        val habitRepo = HabitRepository(context, db.habitDao(), themeRepo)

        val today = LocalDate.now()
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        habitRepo.ensureSnapshotForDate(today)

        val palette = themeRepo.getPaletteOnce()
        val categories = db.habitDao().getCategoriesOnce().associateBy { it.id }
        val allTodayLogs = db.habitDao().getLogsForDateOnce(todayIso)
        val uncompletedLogs = allTodayLogs.filter { !it.isCompleted }

        val totalCount = allTodayLogs.size
        val completedCount = allTodayLogs.count { it.isCompleted }

        provideContent {
            val borderColor = ColorProvider(Color(palette.borderHex))
            val cardColor = ColorProvider(Color(palette.cardHex))
            val backdropColor = ColorProvider(Color(palette.backdropHex))
            val textPrimary = ColorProvider(Color(palette.textPrimaryHex))
            val textSecondary = ColorProvider(Color(palette.textSecondaryHex))

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(0.dp)
                    .background(borderColor)
                    .padding(1.dp)
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(0.dp)
                        .background(cardColor)
                        .padding(10.dp)
                ) {
                    // Header bar
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(actionStartActivity<MainActivity>()),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = "TODAY",
                            style = TextStyle(
                                color = textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )

                        Text(
                            text = "$completedCount / $totalCount",
                            style = TextStyle(
                                color = textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    if (uncompletedLogs.isEmpty()) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(backdropColor)
                                .clickable(actionStartActivity<MainActivity>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "COMPLETE",
                                style = TextStyle(
                                    color = ColorProvider(Color(palette.categoryColors[2L] ?: 0xFF10B981L)),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    } else {
                        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                            items(uncompletedLogs, itemId = { it.id }) { log ->
                                val catHex = palette.categoryColors[log.categoryIdSnapshot]
                                    ?: categories[log.categoryIdSnapshot]?.colorHex
                                    ?: 0xFF3B82F6L
                                val catColorProvider = ColorProvider(Color(catHex))

                                Column(modifier = GlanceModifier.fillMaxWidth()) {
                                    Row(
                                        modifier = GlanceModifier
                                            .fillMaxWidth()
                                            .background(backdropColor)
                                            .padding(horizontal = 8.dp, vertical = 7.dp)
                                            .clickable(
                                                actionRunCallback<ToggleTaskWidgetAction>(
                                                    actionParametersOf(ToggleTaskWidgetAction.KEY_LOG_ID to log.id)
                                                )
                                            ),
                                        verticalAlignment = Alignment.Vertical.CenterVertically
                                    ) {
                                        // Sharp category color indicator bar
                                        Box(
                                            modifier = GlanceModifier
                                                .width(4.dp)
                                                .height(16.dp)
                                                .background(catColorProvider)
                                        ) {}

                                        Spacer(modifier = GlanceModifier.width(8.dp))

                                        // Sharp 0.dp checkbox square
                                        Box(
                                            modifier = GlanceModifier
                                                .size(16.dp)
                                                .background(catColorProvider)
                                                .padding(1.dp)
                                        ) {
                                            Box(
                                                modifier = GlanceModifier
                                                    .fillMaxSize()
                                                    .background(backdropColor)
                                            ) {}
                                        }

                                        Spacer(modifier = GlanceModifier.width(10.dp))

                                        Text(
                                            text = log.titleSnapshot,
                                            style = TextStyle(
                                                color = textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            modifier = GlanceModifier.defaultWeight()
                                        )
                                    }

                                    Spacer(modifier = GlanceModifier.height(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class ToggleTaskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val logId = parameters[KEY_LOG_ID] ?: return
        val db = SlateDatabase.getInstance(context)
        val themeRepo = ThemePreferencesRepository(context)
        val habitRepo = HabitRepository(context, db.habitDao(), themeRepo)
        habitRepo.toggleTaskCompletion(logId)
    }

    companion object {
        val KEY_LOG_ID = ActionParameters.Key<Long>("log_id")
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}
