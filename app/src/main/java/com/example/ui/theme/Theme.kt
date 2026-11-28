package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IvaaLuxuryLightColorScheme = lightColorScheme(
    primary = ChampagneGold,
    onPrimary = PureWhite,
    primaryContainer = ChampagneGoldSoft,
    onPrimaryContainer = ChampagneGoldDark,
    secondary = DeepCharcoal,
    onSecondary = PureWhite,
    secondaryContainer = SoftAlabaster,
    onSecondaryContainer = DeepCharcoal,
    tertiary = ChampagneGoldDark,
    onTertiary = PureWhite,
    background = PureWhite,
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
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = TerracottaError,
    onError = PureWhite,
    errorContainer = TerracottaErrorBg,
    onErrorContainer = TerracottaError
)

val IvaaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun IvaaTheme(
    content: @Composable () -> Unit
) {
    // Strictly pure luxury white + champagne gold theme (never dark mode by default)
    MaterialTheme(
        colorScheme = IvaaLuxuryLightColorScheme,
        typography = IvaaTypography,
        shapes = IvaaShapes,
        content = content
    )
}
