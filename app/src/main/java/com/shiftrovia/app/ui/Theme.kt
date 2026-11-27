package com.shiftrovia.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF172B42)
val Teal = Color(0xFF147563)
val Ivory = Color(0xFFFAF8F3)
val Mint = Color(0xFFE1F4ED)
@Composable fun ShiftroviaTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF83D7C3), secondary = Color(0xFFD9B77D), background = Color(0xFF101D2A), surface = Color(0xFF192B3C))
        else lightColorScheme(primary = Teal, secondary = Color(0xFF835D23), secondaryContainer = Mint, onSecondaryContainer = Navy, background = Ivory, surface = Color.White, primaryContainer = Mint, onPrimaryContainer = Navy)
    MaterialTheme(colorScheme = colors, typography = Typography(), content = content)
}
