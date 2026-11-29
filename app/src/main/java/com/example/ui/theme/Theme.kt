package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IvaaLuxuryLightColorScheme = lightColorScheme(
    primary = ChampagneGoldDark,
    onPrimary = PureWhite,
    primaryContainer = ChampagneGoldSoft,
    onPrimaryContainer = DeepCharcoal,
    secondary = DeepCharcoal,
    onSecondary = PureWhite,
    secondaryContainer = SoftAlabaster,
    onSecondaryContainer = DeepCharcoal,
    tertiary = ChampagneGold,
    onTertiary = DeepCharcoal,
    background = WarmIvory,
    onBackground = DeepCharcoal,
    surface = PureWhite,
    onSurface = DeepCharcoal,
    surfaceVariant = WarmIvory,
    onSurfaceVariant = SecondaryGray,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = WarmIvory,
    surfaceContainer = WarmIvory,
    surfaceContainerHigh = SoftAlabaster,
    surfaceContainerHighest = SoftAlabaster,
    outline = ChampagneGold,
    outlineVariant = HairlineBorder,
    error = TerracottaError,
    onError = PureWhite,
    errorContainer = TerracottaErrorBg,
    onErrorContainer = TerracottaError
)

val IvaaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun IvaaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IvaaLuxuryLightColorScheme,
        typography = IvaaTypography,
        shapes = IvaaShapes,
        content = content
    )
}
