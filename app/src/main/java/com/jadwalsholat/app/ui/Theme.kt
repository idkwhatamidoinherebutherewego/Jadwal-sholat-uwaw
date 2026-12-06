package com.jadwalsholat.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.jadwalsholat.app.data.DarkModePref

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5D47),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2EFE5),
    onPrimaryContainer = Color(0xFF042B20),
    secondary = Color(0xFFB78628),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFAE9C2),
    onSecondaryContainer = Color(0xFF3A2800),
    background = Color(0xFFF4F7F5),
    onBackground = Color(0xFF10201A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF10201A),
    surfaceVariant = Color(0xFFE5EFEA),
    onSurfaceVariant = Color(0xFF3E524A),
    outline = Color(0xFF70857C)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF03261B),
    primaryContainer = Color(0xFF0C4A38),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFFF4C95D),
    onSecondary = Color(0xFF2D1F00),
    secondaryContainer = Color(0xFF523C08),
    onSecondaryContainer = Color(0xFFFFE59E),
    background = Color(0xFF071612),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0E241E),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF16352C),
    onSurfaceVariant = Color(0xFFA7C4B8),
    outline = Color(0xFF4D6E61)
)

@Composable
fun JadwalSholatTheme(
    darkModePref: DarkModePref,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModePref) {
        DarkModePref.SYSTEM -> isSystemInDarkTheme()
        DarkModePref.LIGHT -> false
        DarkModePref.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (isDark) DarkColors else LightColors,
        content = content
    )
}
