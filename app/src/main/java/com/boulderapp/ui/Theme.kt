package com.boulderapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Boulderhallen sind dunkel -> App ist immer im Dark Theme
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7043),
    onPrimary = Color.Black,
    secondary = Color(0xFF8D6E63),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    surfaceVariant = Color(0xFF2C2C2C)
)

@Composable
fun BoulderAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
