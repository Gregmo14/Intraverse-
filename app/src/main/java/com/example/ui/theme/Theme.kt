package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IntraverseDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = PrimaryInk,
    primaryContainer = VioletWash,
    onPrimaryContainer = LuminousLavender,
    secondary = TelemetryCyan,
    onSecondary = CanvasBlack,
    secondaryContainer = ElevatedConsole,
    onSecondaryContainer = TelemetryCyan,
    tertiary = RecordingAmber,
    onTertiary = CanvasBlack,
    background = CanvasBlack,
    onBackground = PrimaryInk,
    surface = StudioSurface,
    onSurface = PrimaryInk,
    surfaceVariant = ConsoleCard,
    onSurfaceVariant = SecondaryInk,
    surfaceContainerLowest = CanvasBlack,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = ElevatedConsole,
    surfaceContainerHigh = ConsoleCard,
    surfaceContainerHighest = ConsoleBorder,
    outline = ConsoleBorder,
    outlineVariant = ConsoleCard,
    error = SignalRed,
    onError = PrimaryInk,
)

val IntraverseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun IntraverseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = IntraverseDarkColorScheme,
        typography = IntraverseTypography,
        shapes = IntraverseShapes,
        content = content,
    )
}
