package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorEmeraldLight = androidx.compose.ui.graphics.Color(0xFF86EFAC)

private val StudioDarkColorScheme = darkColorScheme(
    primary = StudioCyan,
    onPrimary = StudioCyanDark,
    primaryContainer = StudioCyanContainer,
    onPrimaryContainer = StudioTextPrimary,
    secondary = StudioEmerald,
    onSecondary = StudioEmeraldDark,
    secondaryContainer = StudioEmeraldContainer,
    onSecondaryContainer = ColorEmeraldLight,
    tertiary = StudioViolet,
    onTertiary = StudioTextPrimary,
    tertiaryContainer = StudioVioletContainer,
    onTertiaryContainer = StudioTextPrimary,
    background = StudioBg,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioCard,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = StudioBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioCard,
    surfaceContainerHigh = StudioCardElevated,
    surfaceContainerHighest = StudioBorder,
    outline = StudioBorder,
    outlineVariant = StudioBorderSubtle,
    error = StudioCoral,
    onError = StudioTextPrimary,
    errorContainer = StudioCoralContainer,
    onErrorContainer = StudioTextPrimary,
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun CartoonStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content,
    )
}
