package com.cryozerg.viajerentable.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FreshGreen = Color(0xFF1DB954)
private val DeepGreen = Color(0xFF0B6E4F)
private val Mint = Color(0xFFB7F0C2)
private val LightBg = Color(0xFFF2FBF5)
private val LightSurface = Color(0xFFFFFFFF)
private val DarkBg = Color(0xFF0F1713)
private val DarkSurface = Color(0xFF18231D)

private val LightColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Color(0xFF073B2A),
    secondary = FreshGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF7E5),
    onSecondaryContainer = Color(0xFF0A3D1F),
    background = LightBg,
    onBackground = Color(0xFF142019),
    surface = LightSurface,
    onSurface = Color(0xFF142019),
    surfaceVariant = Color(0xFFE3F1E8),
    onSurfaceVariant = Color(0xFF3E5648),
)

private val DarkColors = darkColorScheme(
    primary = FreshGreen,
    onPrimary = Color(0xFF052914),
    primaryContainer = Color(0xFF1A4A35),
    onPrimaryContainer = Mint,
    secondary = Mint,
    onSecondary = Color(0xFF0A3D1F),
    background = DarkBg,
    onBackground = Color(0xFFE4EFE8),
    surface = DarkSurface,
    onSurface = Color(0xFFE4EFE8),
    surfaceVariant = Color(0xFF24362D),
    onSurfaceVariant = Color(0xFFC0D6C9),
)

@Composable
fun ViajeRentableTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
