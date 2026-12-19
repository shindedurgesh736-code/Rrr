package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = UltronRed,
    onPrimary = Color.White,
    primaryContainer = UltronRedDark,
    onPrimaryContainer = Color.White,
    secondary = MilitaryGold,
    onSecondary = Color.Black,
    tertiary = CyberBlue,
    background = TacticalCarbon,
    surface = TacticalSurface,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
