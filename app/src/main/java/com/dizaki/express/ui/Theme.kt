package com.dizaki.express.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF0B1F4A)
val Blue = Color(0xFF2457D6)
val Gold = Color(0xFFC9A24B)
val Ok = Color(0xFF12A150)
val Err = Color(0xFFD63A3A)

private val LightColors = lightColorScheme(
    primary = Blue, secondary = Gold, tertiary = Ok, error = Err,
    background = Color(0xFFF3F5FA), surface = Color.White,
    onBackground = Color(0xFF14213D), onSurface = Color(0xFF14213D),
    onSurfaceVariant = Color(0xFF6B7794), outline = Color(0xFFE2E7F2), surfaceVariant = Color(0xFFEAEEF8)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF6C8FF0), secondary = Gold, tertiary = Ok, error = Err,
    background = Color(0xFF0A1226), surface = Color(0xFF131D38),
    onBackground = Color(0xFFEEF2FF), onSurface = Color(0xFFEEF2FF),
    onSurfaceVariant = Color(0xFF9AA7C7), outline = Color(0xFF223059), surfaceVariant = Color(0xFF1B2850)
)

@Composable
fun DizakiTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
