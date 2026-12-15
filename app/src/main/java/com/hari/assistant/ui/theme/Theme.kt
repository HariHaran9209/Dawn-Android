package com.hari.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF234170),
    onPrimaryContainer = Color(0xFFE3ECFF),
    secondary = Color(0xFFBCC7DC),
    onSecondary = Color(0xFF273141),
    background = Color(0xFF0F1115),
    onBackground = Color(0xFFE6E8EE),
    surface = Color(0xFF15181F),
    onSurface = Color(0xFFE6E8EE),
    surfaceVariant = Color(0xFF1F242E),
    onSurfaceVariant = Color(0xFFD5DAE5),
    surfaceContainerHigh = Color(0xFF1B2029),
    outline = Color(0xFF3A4150),
    outlineVariant = Color(0xFF282E3A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF4A1818),
    onErrorContainer = Color(0xFFF9DEDC),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1B5AC6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF001A41),
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF1A1C20),
    surface = Color(0xFFF8F9FC),
    onSurface = Color(0xFF1A1C20),
    surfaceVariant = Color(0xFFE6E9F0),
    onSurfaceVariant = Color(0xFF2A2E37),
)

@Composable
fun AssistantTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
