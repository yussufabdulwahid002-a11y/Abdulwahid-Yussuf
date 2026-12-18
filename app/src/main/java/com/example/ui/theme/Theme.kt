package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val UshaColorScheme = darkColorScheme(
    primary = UshaPurple,
    onPrimary = Color.White,
    primaryContainer = UshaPurpleDeep,
    onPrimaryContainer = UshaLavender,
    secondary = UshaMagenta,
    onSecondary = Color.White,
    secondaryContainer = UshaSurfaceHighest,
    onSecondaryContainer = UshaLavender,
    tertiary = UshaVerifiedBlue,
    onTertiary = Color.White,
    background = UshaObsidian,
    onBackground = UshaOnDark,
    surface = UshaSurface,
    onSurface = UshaOnDark,
    surfaceVariant = UshaSurfaceElevated,
    onSurfaceVariant = UshaMuted,
    outline = UshaBorder,
    outlineVariant = UshaSurfaceHighest,
    error = UshaErrorRed,
    onError = Color.Black
)

private val UshaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun UshaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UshaColorScheme,
        typography = Typography,
        shapes = UshaShapes,
        content = content
    )
}
