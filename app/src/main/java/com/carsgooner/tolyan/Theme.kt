package com.carsgooner.tolyan

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF35D6B0),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF174D40),
    onPrimaryContainer = Color(0xFFA2F5DD),
    secondary = Color(0xFF83B4FF),
    background = Color(0xFF101412),
    surface = Color(0xFF181E1C),
    surfaceVariant = Color(0xFF26312E),
    surfaceContainer = Color(0xFF1C2421),
    onBackground = Color(0xFFEAF3EF),
    onSurface = Color(0xFFEAF3EF),
    onSurfaceVariant = Color(0xFFA5B8B1),
    outline = Color(0xFF758D84),
    outlineVariant = Color(0xFF34443E),
    error = Color(0xFFFF8080)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF006B54),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA2F5DD),
    onPrimaryContainer = Color(0xFF00382C),
    secondary = Color(0xFF3868A8),
    background = Color(0xFFF3F7F6),
    surface = Color.White,
    surfaceVariant = Color(0xFFE5EEEB),
    surfaceContainer = Color(0xFFEDF3F0),
    onBackground = Color(0xFF17211F),
    onSurface = Color(0xFF17211F),
    onSurfaceVariant = Color(0xFF526460),
    outline = Color(0xFF73847E),
    outlineVariant = Color(0xFFD9E5E1),
    error = Color(0xFFC62828)
)

@Composable
fun TolyanTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}

private val ratingColors = listOf(
    0xFFE53935, 0xFFF45146, 0xFFFF7043,
    0xFFFF9800, 0xFFFFB300, 0xFFD4C42E,
    0xFF9CCC65, 0xFF66BB6A, 0xFF26C281,
    0xFF00D6A0
)

private val ratingLabels = listOf(
    "Больше никогда", "Очень плохо", "Плохо",
    "Так себе", "Пойдёт", "Неплохо",
    "Хорошо", "Очень хорошо",
    "Великолепно", "Шедевр"
)

fun ratingColor(rating: Int) =
    Color(ratingColors[rating.coerceIn(1, 10) - 1])

fun ratingLabel(rating: Int) =
    ratingLabels[rating.coerceIn(1, 10) - 1]

fun repurchaseColor(status: String) = when (status) {
    "YES" -> Color(0xFF21C98A)
    "NO" -> Color(0xFFFF6363)
    else -> Color(0xFFFFB74D)
}
