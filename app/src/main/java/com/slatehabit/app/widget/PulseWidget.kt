package com.slatehabit.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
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

class PulseWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = SlateDatabase.getInstance(context)
        val themeRepo = ThemePreferencesRepository(context)
        val habitRepo = HabitRepository(context, db.habitDao(), themeRepo)

        val today = LocalDate.now()
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        habitRepo.ensureSnapshotForDate(today)

        val palette = themeRepo.getPaletteOnce()
        val categories = db.habitDao().getCategoriesOnce().associateBy { it.id }
        val todayLogs = db.habitDao().getLogsForDateOnce(todayIso)

        val total = todayLogs.size
        val completed = todayLogs.count { it.isCompleted }
        val percent = if (total > 0) (completed * 100) / total else 0

        val categoryBars = todayLogs
            .filter { it.isCompleted }
            .map { log ->
                palette.categoryColors[log.categoryIdSnapshot]
                    ?: categories[log.categoryIdSnapshot]?.colorHex
                    ?: 0xFF10B981L
            }

        provideContent {
            val borderColor = ColorProvider(Color(palette.borderHex))
            val cardColor = ColorProvider(Color(palette.cardHex))
            val backdropColor = ColorProvider(Color(palette.backdropHex))
            val textPrimary = ColorProvider(Color(palette.textPrimaryHex))
            val textSecondary = ColorProvider(Color(palette.textSecondaryHex))

            // Sharp 1.dp structural border frame via nested 1.dp padded Box
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(0.dp)
                    .background(borderColor)
                    .padding(1.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(0.dp)
                        .background(cardColor)
                        .padding(12.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "TODAY",
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    Text(
                        text = "$percent%",
                        style = TextStyle(
                            color = textPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Text(
                        text = "$completed / $total",
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(10.dp))

                    // Segmented Category Color Bars
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(backdropColor)
                            .padding(1.dp)
                    ) {
                        if (categoryBars.isEmpty()) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .background(backdropColor)
                            ) {}
                        } else {
                            categoryBars.take(8).forEach { hex ->
                                Box(
                                    modifier = GlanceModifier
                                        .defaultWeight()
                                        .height(6.dp)
                                        .background(ColorProvider(Color(hex)))
                                ) {}
                                Spacer(modifier = GlanceModifier.width(2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

class PulseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PulseWidget()
}
