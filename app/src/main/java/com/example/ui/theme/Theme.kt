package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DiecastDarkColorScheme = darkColorScheme(
    primary = TrackOrange,
    onPrimary = PrimaryInk,
    primaryContainer = TrackOrangeSoft,
    onPrimaryContainer = TrackOrange,
    secondary = SpectraBlue,
    onSecondary = PitAsphalt,
    secondaryContainer = SpectraBlueSoft,
    onSecondaryContainer = SpectraBlue,
    tertiary = SpectraGold,
    onTertiary = PitAsphalt,
    tertiaryContainer = SpectraGoldSoft,
    onTertiaryContainer = SpectraGold,
    background = PitAsphalt,
    onBackground = PrimaryInk,
    surface = DisplaySurface,
    onSurface = PrimaryInk,
    surfaceVariant = GunmetalCard,
    onSurfaceVariant = SecondaryInk,
    surfaceContainerLowest = PitAsphalt,
    surfaceContainerLow = DisplaySurface,
    surfaceContainer = GunmetalCard,
    surfaceContainerHigh = GunmetalCard,
    surfaceContainerHighest = ChromeBorder,
    outline = ChromeBorder,
    outlineVariant = GunmetalCard,
    error = SignalCoral,
    onError = PrimaryInk,
)

val DiecastShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DiecastVaultTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DiecastDarkColorScheme,
        typography = DiecastTypography,
        shapes = DiecastShapes,
        content = content,
    )
}
