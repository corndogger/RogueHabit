package com.slatehabit.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.AttachMoney
import androidx.compose.material.icons.sharp.Check
import androidx.compose.material.icons.sharp.Favorite
import androidx.compose.material.icons.sharp.FitnessCenter
import androidx.compose.material.icons.sharp.MenuBook
import androidx.compose.material.icons.sharp.NorthEast
import androidx.compose.material.icons.sharp.Shield
import androidx.compose.material.icons.sharp.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.slatehabit.app.data.repository.DisplayTaskItem
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.sharpSlateCard

@Composable
fun SharpButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentHex: Long? = null,
    enabled: Boolean = true
) {
    val palette = LocalSlatePalette.current
    val bgColor = if (accentHex != null) Color(accentHex) else Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textColor = Color(palette.textPrimaryHex)

    Box(
        modifier = modifier
            .sharpSlateCard(
                backgroundColor = if (enabled) bgColor else bgColor.copy(alpha = 0.5f),
                borderColor = borderColor,
                shadowColor = shadowColor,
                shadowOffsetX = 3.dp,
                shadowOffsetY = 3.dp
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun SharpCheckbox(
    checked: Boolean,
    enabled: Boolean,
    categoryColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val borderColor = if (checked) categoryColor else Color(palette.borderHex)
    val fillColor = if (checked) categoryColor else Color(palette.backdropHex)

    Box(
        modifier = modifier
            .size(20.dp)
            .background(fillColor)
            .border(width = 1.5.dp, color = borderColor)
            .clickable(enabled = enabled, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Sharp.Check,
                contentDescription = "Complete",
                tint = Color(0xFF0B0D10),
                modifier = Modifier.size(14.dp)
            )
        } else if (!enabled) {
            Icon(
                imageVector = Icons.Sharp.Lock,
                contentDescription = "Locked",
                tint = Color(palette.textSecondaryHex),
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

/**
 * Compact 40.dp task row with:
 * - Fast 150ms horizontal strike-through sweep across the habit title
 * - Smooth 150ms row opacity dimming (0.65f)
 * - Subtle haptic tick on check-off
 * - Smart Vigor workout badge and direct launch link
 */
@Composable
fun SharpTaskRow(
    task: DisplayTaskItem,
    onToggle: () -> Unit,
    onOpenWorkout: (() -> Unit)? = null,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val haptic = LocalHapticFeedback.current
    val categoryColor = Color(task.categoryColorHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)

    val rowAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.65f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "rowAlpha"
    )

    val strikeProgress by animateFloatAsState(
        targetValue = if (task.isCompleted) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "strikeProgress"
    )

    val hasWorkoutLink = (task.categoryId == 1L) && onOpenWorkout != null

    val handleCheckboxToggle = {
        if (!task.isFuturePreview) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggle()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .graphicsLayer { alpha = rowAlpha }
            .background(Color(palette.backdropHex))
            .border(width = 1.dp, color = Color(palette.borderHex))
            .clickable(
                enabled = !task.isFuturePreview || hasWorkoutLink,
                onClick = {
                    if (hasWorkoutLink && onOpenWorkout != null) {
                        onOpenWorkout()
                    } else {
                        handleCheckboxToggle()
                    }
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(categoryColor)
        )

        Spacer(modifier = Modifier.width(10.dp))

        SharpCheckbox(
            checked = task.isCompleted,
            enabled = !task.isFuturePreview,
            categoryColor = categoryColor,
            onToggle = handleCheckboxToggle
        )

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            val strikeColor = if (task.isCompleted) textSecondary else textPrimary
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = strikeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.drawWithContent {
                    drawContent()
                    if (strikeProgress > 0f) {
                        val y = size.height * 0.54f
                        drawLine(
                            color = strikeColor,
                            start = Offset(0f, y),
                            end = Offset(size.width * strikeProgress, y),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        if (isCompact) {
            // Compact color-coded square category glyph on folded cover screen so task titles never truncate
            val catIcon = when (task.categoryId) {
                1L -> Icons.Sharp.FitnessCenter
                2L -> Icons.Sharp.Favorite
                3L -> Icons.Sharp.MenuBook
                4L -> Icons.Sharp.AttachMoney
                else -> Icons.Sharp.Shield
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(width = 1.dp, color = categoryColor.copy(alpha = 0.85f))
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catIcon,
                    contentDescription = task.categoryName,
                    tint = categoryColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .border(width = 1.dp, color = categoryColor.copy(alpha = 0.75f))
                    .background(categoryColor.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = task.categoryName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = categoryColor
                )
            }
        }

        if (hasWorkoutLink && onOpenWorkout != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(width = 1.dp, color = categoryColor)
                    .clickable(onClick = onOpenWorkout),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Sharp.NorthEast,
                    contentDescription = "Launch",
                    tint = categoryColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))
    }
}

data class HeatTileVisuals(
    val barColor: Color,
    val tileBackgroundColor: Color,
    val tileBorderColor: Color,
    val progressFraction: Float
)

fun computeHeatTileVisuals(
    completedCount: Int,
    totalCount: Int,
    baseBackdropColor: Color,
    defaultBorderColor: Color,
    trackColor: Color,
    isCurrentMonth: Boolean = true
): HeatTileVisuals {
    if (totalCount <= 0 || completedCount <= 0) {
        val bg = if (isCurrentMonth) baseBackdropColor else baseBackdropColor.copy(alpha = 0.45f)
        return HeatTileVisuals(
            barColor = trackColor,
            tileBackgroundColor = bg,
            tileBorderColor = defaultBorderColor,
            progressFraction = 0f
        )
    }

    val fraction = (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val pct = (fraction * 100f).toInt()

    val spectrumColor: Color
    val tintAlpha: Float
    val borderAlpha: Float

    when {
        completedCount >= totalCount || pct >= 100 -> {
            spectrumColor = Color(0xFF10B981) // Emerald Green (100%)
            tintAlpha = 0.22f
            borderAlpha = 1.0f
        }
        pct >= 76 -> {
            spectrumColor = Color(0xFF84CC16) // Lime (76% - 99%)
            tintAlpha = 0.18f
            borderAlpha = 0.80f
        }
        pct >= 51 -> {
            spectrumColor = Color(0xFFEAB308) // Warm Yellow (51% - 75%)
            tintAlpha = 0.17f
            borderAlpha = 0.72f
        }
        pct >= 26 -> {
            spectrumColor = Color(0xFFF97316) // Vibrant Orange (26% - 50%)
            tintAlpha = 0.16f
            borderAlpha = 0.68f
        }
        else -> {
            spectrumColor = Color(0xFFEF4444) // Crimson Red (1% - 25%)
            tintAlpha = 0.15f
            borderAlpha = 0.65f
        }
    }

    val effectiveAlpha = if (isCurrentMonth) tintAlpha else tintAlpha * 0.5f
    val tintedSurface = spectrumColor.copy(alpha = effectiveAlpha).compositeOver(baseBackdropColor)
    val borderCol = if (completedCount >= totalCount) {
        spectrumColor
    } else {
        spectrumColor.copy(alpha = borderAlpha).compositeOver(defaultBorderColor)
    }

    return HeatTileVisuals(
        barColor = spectrumColor,
        tileBackgroundColor = tintedSurface,
        tileBorderColor = borderCol,
        progressFraction = fraction
    )
}

@Composable
fun HeatSpectrumProgressBar(
    completedCount: Int,
    totalCount: Int,
    barColor: Color,
    modifier: Modifier = Modifier,
    barHeight: Dp = 4.dp
) {
    val palette = LocalSlatePalette.current
    val trackColor = Color(palette.progressTrackHex)
    val fraction = if (totalCount > 0) {
        (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(trackColor)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(barColor)
            )
        }
    }
}

/**
 * Custom sharp geometric flexed-bicep vector icon (zero emojis).
 * Drawn with crisp angular polygon segments matching SlateHabit's blocky slate aesthetic.
 */
@Composable
fun FlexedArmIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            // Fist at upper-left
            moveTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.44f, h * 0.16f)
            lineTo(w * 0.48f, h * 0.34f)
            lineTo(w * 0.36f, h * 0.38f)
            // Forearm angling down to elbow
            lineTo(w * 0.38f, h * 0.62f)
            // Flexed bicep peak
            lineTo(w * 0.56f, h * 0.44f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.90f, h * 0.66f)
            // Lower arm / base
            lineTo(w * 0.86f, h * 0.86f)
            lineTo(w * 0.20f, h * 0.86f)
            lineTo(w * 0.12f, h * 0.68f)
            lineTo(w * 0.16f, h * 0.32f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}
