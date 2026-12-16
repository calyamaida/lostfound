package com.example.lostfound.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    secondary = Teal80,
    tertiary = Accent80,
    background = Color(0xFF101923),
    surface = Color(0xFF182230),
    onPrimary = Color(0xFF102A43),
    onSecondary = Color(0xFF082F2B),
    onBackground = Color(0xFFE8EEF5),
    onSurface = Color(0xFFE8EEF5)
)

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    secondary = Teal40,
    tertiary = Accent40,
    background = PageBackground,
    surface = SurfaceWhite,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = MainText,
    onSurface = MainText,
    outline = Outline,
    error = ErrorRed
)

@Composable
fun LostfoundTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Design system aplikasi mengikuti warna Stitch agar tidak berubah oleh Dynamic Color perangkat.
    val colorScheme = when {
        dynamicColor -> LightColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
