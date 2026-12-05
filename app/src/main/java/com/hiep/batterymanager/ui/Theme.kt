package com.hiep.batterymanager.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6D3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA6F4B4),
    onPrimaryContainer = Color(0xFF00210D),
    secondary = Color(0xFF506352),
    secondaryContainer = Color(0xFFD3E8D3),
    tertiary = Color(0xFF3A656F),
    tertiaryContainer = Color(0xFFBDEAF6),
    onTertiaryContainer = Color(0xFF001F26),
    background = Color(0xFFF6FBF3),
    onBackground = Color(0xFF181D18),
    surface = Color(0xFFF6FBF3),
    onSurface = Color(0xFF181D18),
    surfaceVariant = Color(0xFFDDE5DA),
    onSurfaceVariant = Color(0xFF414941),
    surfaceContainer = Color(0xFFEAEFE7),
    surfaceContainerHigh = Color(0xFFE4EAE1),
    outlineVariant = Color(0xFFC1C9BF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8ADA9A),
    onPrimary = Color(0xFF00391B),
    primaryContainer = Color(0xFF005229),
    onPrimaryContainer = Color(0xFFA6F4B4),
    secondary = Color(0xFFB7CCB8),
    secondaryContainer = Color(0xFF384B3B),
    tertiary = Color(0xFFA2CEDA),
    tertiaryContainer = Color(0xFF214D56),
    onTertiaryContainer = Color(0xFFBDEAF6),
    background = Color(0xFF101410),
    onBackground = Color(0xFFE0E4DD),
    surface = Color(0xFF101410),
    onSurface = Color(0xFFE0E4DD),
    surfaceVariant = Color(0xFF414941),
    onSurfaceVariant = Color(0xFFC1C9BF),
    surfaceContainer = Color(0xFF1D211C),
    surfaceContainerHigh = Color(0xFF272B26),
    outlineVariant = Color(0xFF414941)
)

@Composable
fun BatteryTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = if (Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        if (dark) DarkColors else LightColors
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
