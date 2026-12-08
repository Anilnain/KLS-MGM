package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = KlsNavy,
    onPrimary = Color.White,
    primaryContainer = KlsNavyTint,
    onPrimaryContainer = KlsNavy,
    secondary = KlsSolarOrange,
    onSecondary = Color.White,
    secondaryContainer = KlsSolarTint,
    onSecondaryContainer = KlsSolarOrange,
    tertiary = KlsForestGreen,
    onTertiary = Color.White,
    tertiaryContainer = KlsForestTint,
    onTertiaryContainer = KlsForestGreen,
    error = KlsCrimson,
    onError = Color.White,
    errorContainer = KlsCrimsonTint,
    onErrorContainer = KlsCrimson,
    background = KlsSlateBg,
    onBackground = KlsInk,
    surface = KlsCardWhite,
    onSurface = KlsInk,
    surfaceVariant = KlsSurfaceVariant,
    onSurfaceVariant = KlsMuted,
    outline = KlsBorderStrong,
    outlineVariant = KlsBorder
)

private val DarkColors = darkColorScheme(
    primary = KlsSolarAmber,
    onPrimary = KlsNavyDark,
    primaryContainer = KlsNavy,
    onPrimaryContainer = Color.White,
    secondary = KlsSolarOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E2208),
    onSecondaryContainer = KlsSolarAmber,
    tertiary = Color(0xFF6BCB3A),
    onTertiary = Color(0xFF102A04),
    tertiaryContainer = Color(0xFF1D420B),
    onTertiaryContainer = Color(0xFFC5F2A7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    background = KlsDarkBg,
    onBackground = KlsDarkInk,
    surface = KlsDarkSurface,
    onSurface = KlsDarkInk,
    surfaceVariant = KlsDarkSurfaceVariant,
    onSurfaceVariant = KlsDarkMuted,
    outline = KlsDarkBorder,
    outlineVariant = KlsDarkBorder
)

val KlsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KlsMgmTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = KlsTypography,
        shapes = KlsShapes,
        content = content
    )
}
