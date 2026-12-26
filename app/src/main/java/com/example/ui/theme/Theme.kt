package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = HairlineSlate.copy(alpha = 0.55f)

private val ArtConnectDarkScheme = darkColorScheme(
    primary = LuxuryGold,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = OnGold,
    secondaryContainer = ElevatedCharcoal,
    onSecondaryContainer = SoftWhite,
    tertiary = AntiqueGold,
    onTertiary = IvoryWhite,
    tertiaryContainer = DarkCharcoal,
    onTertiaryContainer = ChampagneGold,
    background = ObsidianBlack,
    onBackground = IvoryWhite,
    surface = DarkCharcoal,
    onSurface = IvoryWhite,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepObsidian,
    surfaceContainer = DarkCharcoal,
    surfaceContainerHigh = ElevatedCharcoal,
    surfaceContainerHighest = SoftCharcoal,
    outline = HairlineSlate,
    outlineVariant = ColorOutlineSubtle,
    error = CrimsonError,
    onError = IvoryWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = IvoryWhite
)

val ArtConnectShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ArtConnectTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArtConnectDarkScheme,
        typography = ArtConnectTypography,
        shapes = ArtConnectShapes,
        content = content
    )
}
