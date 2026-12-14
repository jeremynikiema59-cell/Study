package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudyScrollDarkColorScheme = darkColorScheme(
    primary = LuminousViolet,
    onPrimary = MidnightNavy,
    primaryContainer = VioletContainer,
    onPrimaryContainer = VioletBright,
    secondary = MintGreen,
    onSecondary = MidnightNavy,
    secondaryContainer = MintContainer,
    onSecondaryContainer = MintGreen,
    tertiary = CyanFormula,
    onTertiary = MidnightNavy,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = CyanFormula,
    background = MidnightNavy,
    onBackground = TextWhite,
    surface = MidnightSurface,
    onSurface = TextWhite,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = MidnightCardElevated,
    surfaceContainerHighest = MidnightBorder,
    outline = MidnightBorder,
    outlineVariant = MidnightCardElevated,
    error = CoralError,
    onError = MidnightNavy,
    errorContainer = CoralContainer,
    onErrorContainer = CoralError
)

val StudyScrollShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun StudyScrollTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudyScrollDarkColorScheme,
        typography = StudyScrollTypography,
        shapes = StudyScrollShapes,
        content = content
    )
}
