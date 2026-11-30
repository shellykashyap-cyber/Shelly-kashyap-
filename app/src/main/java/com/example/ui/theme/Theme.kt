package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VaelorisSleekBlackColorScheme = darkColorScheme(
    primary = PlatinumSilverPrimary,
    onPrimary = OnPlatinumBlack,
    primaryContainer = TitaniumContainer,
    onPrimaryContainer = OnTitaniumContainer,
    secondary = ChampagneGoldSecondary,
    onSecondary = OnPlatinumBlack,
    secondaryContainer = ChampagneContainer,
    onSecondaryContainer = OnChampagneContainer,
    tertiary = WarmAmber,
    onTertiary = OnPlatinumBlack,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = OnWarmAmberContainer,
    background = CarbonBlackBg,
    onBackground = PlatinumWhiteText,
    surface = CharcoalCardSurface,
    onSurface = PlatinumWhiteText,
    surfaceVariant = GraphiteSurfaceElevated,
    onSurfaceVariant = SilverSecondaryText,
    surfaceContainerLowest = CarbonBlackBg,
    surfaceContainerLow = CharcoalCardSurface,
    surfaceContainer = GraphiteSurfaceElevated,
    surfaceContainerHigh = GraphiteSurfaceHigh,
    outline = GunmetalBorder,
    outlineVariant = GunmetalBorder.copy(alpha = 0.65f),
    error = RoseError,
    onError = OnPlatinumBlack,
    errorContainer = RoseContainer,
    onErrorContainer = OnRoseContainer
)

val VaelorisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun VaelorisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VaelorisSleekBlackColorScheme,
        typography = VaelorisTypography,
        shapes = VaelorisShapes,
        content = content
    )
}
