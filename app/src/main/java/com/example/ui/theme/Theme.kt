package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IndusDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = OnGold,
    primaryContainer = ChampagneGoldContainer,
    onPrimaryContainer = ChampagneGoldBright,
    secondary = EmeraldMint,
    onSecondary = ObsidianVoid,
    secondaryContainer = EmeraldMintContainer,
    onSecondaryContainer = EmeraldMint,
    tertiary = SapphireCyan,
    onTertiary = ObsidianVoid,
    tertiaryContainer = SapphireContainer,
    onTertiaryContainer = SapphireCyan,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CoralRose,
    onError = ObsidianVoid,
    errorContainer = CoralRoseContainer,
    onErrorContainer = CoralRose,
)

val IndusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun IndusTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = IndusDarkColorScheme,
        typography = IndusTypography,
        shapes = IndusShapes,
        content = content,
    )
}
