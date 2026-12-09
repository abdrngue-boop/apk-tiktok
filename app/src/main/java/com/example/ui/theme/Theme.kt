package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FollowPerkDarkColorScheme = darkColorScheme(
    primary = HyperCoral,
    onPrimary = SnowWhite,
    primaryContainer = HyperCoralSoft,
    onPrimaryContainer = SnowWhite,
    secondary = ScanMint,
    onSecondary = DarkInk,
    secondaryContainer = ScanMintSoft,
    onSecondaryContainer = ScanMint,
    tertiary = GoldPerk,
    onTertiary = DarkInk,
    tertiaryContainer = GoldPerkSoft,
    onTertiaryContainer = GoldPerk,
    background = ObsidianCanvas,
    onBackground = SnowWhite,
    surface = ObsidianSurface,
    onSurface = SnowWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = HyperCoral,
    onError = SnowWhite
)

private val FollowPerkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FollowPerkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FollowPerkDarkColorScheme,
        typography = FollowPerkTypography,
        shapes = FollowPerkShapes,
        content = content
    )
}
