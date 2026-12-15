package com.hari.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object DawnGlassColors {
    val Canvas = Color(0xFF050608)
    val GlassFillTop = Color(0x18FFFFFF)
    val GlassFillBottom = Color(0x08FFFFFF)
    val GlassElevatedTop = Color(0x21FFFFFF)
    val GlassElevatedBottom = Color(0x0BFFFFFF)
    val ChromeFillTop = Color(0xD4141720)
    val ChromeFillBottom = Color(0xC4090B10)
    val BorderTop = Color(0x40FFFFFF)
    val BorderMid = Color(0x12FFFFFF)
    val BorderBottom = Color(0x24FFFFFF)
    val ActivePillFill = Color(0x26FFFFFF)
    val ActivePillBorder = Color(0x47FFFFFF)

    val TextPrimary = Color(0xFFF5F7FA)
    val TextMuted = Color(0x99E8EEF8)

    val Mint = Color(0xFF7EF0BF)
    val MintGlass = Color(0x1C7EF0BF)
    val MintBorder = Color(0x3D7EF0BF)

    val Amber = Color(0xFFFFC478)
    val AmberGlass = Color(0x1CFFC478)
    val AmberBorder = Color(0x3DFFC478)

    val Coral = Color(0xFFFF8CA0)
    val CoralGlass = Color(0x1EFF8CA0)
    val CoralBorder = Color(0x42FF8CA0)

    val Purple = Color(0xFFD8A7E8)
    val PurpleGlass = Color(0x1CD8A7E8)
    val PurpleBorder = Color(0x3DD8A7E8)

    val IceBlue = Color(0xFF9EC5FF)
    val IceBlueGlass = Color(0x1C9EC5FF)
    val IceBlueBorder = Color(0x3D9EC5FF)
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF07090D),
    primaryContainer = Color(0x26FFFFFF),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFD6DCE8),
    onSecondary = Color(0xFF10131A),
    secondaryContainer = Color(0x22FFFFFF),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = DawnGlassColors.Canvas,
    onBackground = DawnGlassColors.TextPrimary,
    surface = Color(0xFF0D1017),
    onSurface = DawnGlassColors.TextPrimary,
    surfaceVariant = Color(0xFF161A24),
    onSurfaceVariant = Color(0xB8E8EEF8),
    surfaceContainerHigh = Color(0xFF171B26),
    outline = Color(0x29FFFFFF),
    outlineVariant = Color(0x17FFFFFF),
    error = DawnGlassColors.Coral,
    onError = Color(0xFF28070D),
    errorContainer = DawnGlassColors.CoralGlass,
    onErrorContainer = Color(0xFFFFD9E0),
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
