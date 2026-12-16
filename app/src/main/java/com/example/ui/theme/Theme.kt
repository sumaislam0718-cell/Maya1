package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MayaDarkColorScheme = darkColorScheme(
    primary = LuminousCyan,
    onPrimary = MidnightVoid,
    primaryContainer = Color(0xFF0E3A5C),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = SoftRose,
    onSecondary = MidnightVoid,
    secondaryContainer = Color(0xFF52183B),
    onSecondaryContainer = Color(0xFFFBCFE8),
    tertiary = MysticViolet,
    onTertiary = MidnightVoid,
    tertiaryContainer = Color(0xFF2E2252),
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = DeepCosmicNavy,
    onBackground = TextPrimary,
    surface = CosmicSurface,
    onSurface = TextPrimary,
    surfaceVariant = CosmicSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CosmicOutline,
    error = CoralAlert,
    onError = MidnightVoid
)

private val MayaLightColorScheme = lightColorScheme(
    primary = DeepCyanPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = DeepRoseSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF831843),
    tertiary = DeepVioletTertiary,
    onTertiary = Color.White,
    background = LightMistBg,
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun MayaLiveTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MayaDarkColorScheme else MayaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MayaTypography,
        content = content
    )
}
