package com.slatehabit.app.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slatehabit.app.data.preferences.SlatePalette

val LocalSlatePalette = staticCompositionLocalOf { SlatePalette.PRESET_SLATE }

val SharpShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

val SlateTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 22.sp,
        letterSpacing = 0.8.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 0.6.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun SlateHabitTheme(
    palette: SlatePalette,
    content: @Composable () -> Unit
) {
    val backdropColor = Color(palette.backdropHex)
    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)
    val accentRed = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)

    val colorScheme = darkColorScheme(
        primary = accentRed,
        onPrimary = textPrimary,
        background = backdropColor,
        onBackground = textPrimary,
        surface = cardColor,
        onSurface = textPrimary,
        surfaceVariant = cardColor,
        onSurfaceVariant = textSecondary,
        outline = borderColor
    )

    CompositionLocalProvider(LocalSlatePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = SharpShapes,
            typography = SlateTypography,
            content = content
        )
    }
}

/**
 * Custom Blocky Slate Card Modifier:
 * - Zero blur hard offset drop shadow (4.dp X, 4.dp Y)
 * - Solid surface fill
 * - Crisp 1.dp structural border
 * - Strictly 0.dp sharp corners
 */
fun Modifier.sharpSlateCard(
    backgroundColor: Color,
    borderColor: Color,
    shadowColor: Color,
    borderWidth: Dp = 1.dp,
    shadowOffsetX: Dp = 4.dp,
    shadowOffsetY: Dp = 4.dp
): Modifier = this
    .drawBehind {
        val offsetX = shadowOffsetX.toPx()
        val offsetY = shadowOffsetY.toPx()
        // Solid hard-edge offset shadow
        drawRect(
            color = shadowColor,
            topLeft = Offset(offsetX, offsetY),
            size = Size(size.width, size.height)
        )
        // Main card surface fill
        drawRect(
            color = backgroundColor,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height)
        )
    }
    .border(width = borderWidth, color = borderColor, shape = RoundedCornerShape(0.dp))
