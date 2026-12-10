package com.slatehabit.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SharpParticle(
    val startXRatio: Float,
    val startYRatio: Float,
    val velocityX: Float,
    val velocityY: Float,
    val widthPx: Float,
    val heightPx: Float,
    val baseRotation: Float,
    val rotationSpeed: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(
    triggerKey: Int,
    categoryColorHexes: List<Long>,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val progress = remember(triggerKey) { Animatable(0f) }

    val activeColors = remember(triggerKey, categoryColorHexes) {
        if (categoryColorHexes.isNotEmpty()) {
            categoryColorHexes.map { Color(it) }
        } else {
            listOf(
                Color(0xFFEF4444),
                Color(0xFF10B981),
                Color(0xFF3B82F6),
                Color(0xFFF59E0B),
                Color(0xFF8B5CF6)
            )
        }
    }

    // Generate exactly 120 sharp rectangular/square confetti strips
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey + System.currentTimeMillis().toInt())
        List(120) { index ->
            val angle = rng.nextDouble(-Math.PI * 0.92, -Math.PI * 0.08)
            val speed = rng.nextFloat() * 950f + 420f
            val isSquare = index % 3 == 0
            SharpParticle(
                startXRatio = rng.nextFloat() * 0.84f + 0.08f,
                startYRatio = rng.nextFloat() * 0.18f + 0.05f,
                velocityX = (cos(angle) * speed).toFloat() * 0.55f,
                velocityY = (sin(angle) * speed).toFloat() * 0.45f,
                widthPx = if (isSquare) 14f else 22f,
                heightPx = if (isSquare) 14f else 9f,
                baseRotation = rng.nextFloat() * 360f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 720f,
                color = activeColors[index % activeColors.size]
            )
        }
    }

    LaunchedEffect(triggerKey) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        triggerConfirmVibration(context)
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2300, easing = LinearEasing)
        )
        onFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val gravity = 1950f
        val alpha = (1f - (t - 0.72f).coerceAtLeast(0f) / 0.28f).coerceIn(0f, 1f)

        particles.forEach { p ->
            val startX = p.startXRatio * size.width
            val startY = p.startYRatio * size.height
            val x = startX + p.velocityX * t
            val y = startY + p.velocityY * t + 0.5f * gravity * t * t
            val angle = p.baseRotation + p.rotationSpeed * t

            if (y in -60f..(size.height + 60f) && x in -60f..(size.width + 60f)) {
                withTransform({
                    translate(left = x, top = y)
                    rotate(degrees = angle, pivot = Offset(p.widthPx / 2f, p.heightPx / 2f))
                }) {
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset.Zero,
                        size = Size(p.widthPx, p.heightPx)
                    )
                }
            }
        }
    }
}

private fun triggerConfirmVibration(context: Context) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }
}
