package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MandoobDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldTintSurface,
    onPrimaryContainer = ChampagneGold,
    secondary = WarmBronzeGold,
    onSecondary = IvoryWhite,
    secondaryContainer = ElevatedCharcoal,
    onSecondaryContainer = ChampagneGold,
    tertiary = ChampagneGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryWhite,
    surface = DeepCharcoal,
    onSurface = IvoryWhite,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = MutedSand,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepCharcoal,
    surfaceContainer = ElevatedCharcoal,
    surfaceContainerHigh = HighSurfaceCharcoal,
    outline = SubtleGoldBorder,
    outlineVariant = DimSand,
    error = RubyError,
    onError = IvoryWhite
)

private val MandoobShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MandoobGhammasTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MandoobDarkColorScheme,
            typography = Typography,
            shapes = MandoobShapes,
            content = content
        )
    }
}
