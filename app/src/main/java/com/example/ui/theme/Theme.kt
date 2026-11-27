package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DairyLightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = SoftButterYellow,
    onPrimaryContainer = EspressoText,
    secondary = WarmBrown,
    onSecondary = Color.White,
    secondaryContainer = WarmButterTint,
    onSecondaryContainer = WarmBrown,
    tertiary = SaffronGold,
    onTertiary = Color.White,
    tertiaryContainer = FreshGreenContainer,
    onTertiaryContainer = FreshGreen,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = WarmCardSurface,
    onSurface = EspressoText,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = MutedBrownText,
    outline = WarmOutline,
    outlineVariant = WarmOutline,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRed
)

private val DairyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DairyLightColorScheme,
        typography = Typography,
        shapes = DairyShapes,
        content = content
    )
}
