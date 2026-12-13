package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CourierSemanticColors(
    val profitContainer: Color,
    val onProfitContainer: Color,
    val profitAccent: Color,
    val fuelContainer: Color,
    val onFuelContainer: Color,
    val fuelAccent: Color,
    val lossContainer: Color,
    val onLossContainer: Color,
    val lossAccent: Color,
    val driveContainer: Color,
    val onDriveContainer: Color,
    val driveAccent: Color,
)

private val LightSemanticColors = CourierSemanticColors(
    profitContainer = ProfitContainerLight,
    onProfitContainer = OnProfitContainerLight,
    profitAccent = ProfitAccentLight,
    fuelContainer = FuelContainerLight,
    onFuelContainer = OnFuelContainerLight,
    fuelAccent = FuelAccentLight,
    lossContainer = LossContainerLight,
    onLossContainer = OnLossContainerLight,
    lossAccent = LossAccentLight,
    driveContainer = DriveContainerLight,
    onDriveContainer = OnDriveContainerLight,
    driveAccent = DriveAccentLight,
)

private val DarkSemanticColors = CourierSemanticColors(
    profitContainer = ProfitContainerDark,
    onProfitContainer = OnProfitContainerDark,
    profitAccent = ProfitAccentDark,
    fuelContainer = FuelContainerDark,
    onFuelContainer = OnFuelContainerDark,
    fuelAccent = FuelAccentDark,
    lossContainer = LossContainerDark,
    onLossContainer = OnLossContainerDark,
    lossAccent = LossAccentDark,
    driveContainer = DriveContainerDark,
    onDriveContainer = OnDriveContainerDark,
    driveAccent = DriveAccentDark,
)

val LocalCourierColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDark,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnProfitContainerDark,
    secondary = SlateBlueDark,
    onSecondary = Color(0xFF0B1F44),
    secondaryContainer = DriveContainerDark,
    onSecondaryContainer = OnDriveContainerDark,
    tertiary = AmberOrangeDark,
    onTertiary = Color(0xFF3E1603),
    tertiaryContainer = FuelContainerDark,
    onTertiaryContainer = OnFuelContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF070C12),
    surfaceContainerLow = Color(0xFF101824),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF233247),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = LossAccentDark,
    onError = Color(0xFF450A0A),
    errorContainer = LossContainerDark,
    onErrorContainer = OnLossContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldLight,
    onPrimary = OnEmeraldLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnProfitContainerLight,
    secondary = SlateBlueLight,
    onSecondary = Color.White,
    secondaryContainer = DriveContainerLight,
    onSecondaryContainer = OnDriveContainerLight,
    tertiary = AmberOrangeLight,
    onTertiary = Color.White,
    tertiaryContainer = FuelContainerLight,
    onTertiaryContainer = OnFuelContainerLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = Color(0xFFEDF2F7),
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LossAccentLight,
    onError = Color.White,
    errorContainer = LossContainerLight,
    onErrorContainer = OnLossContainerLight,
)

val CourierShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object CourierTheme {
    val semantic: CourierSemanticColors
        @Composable get() = LocalCourierColors.current
}

@Composable
fun KurierTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalCourierColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = CourierShapes,
            content = content,
        )
    }
}
