package com.hari.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object DawnGlassColors {
    val Canvas = Color(0xFF050506)
    val GlassFillTop = Color(0x19FFFFFF)
    val GlassFillBottom = Color(0x08FFFFFF)
    val GlassElevatedTop = Color(0x24FFFFFF)
    val GlassElevatedBottom = Color(0x0CFFFFFF)
    val ChromeFillTop = Color(0xD4141518)
    val ChromeFillBottom = Color(0xC4090A0C)
    val BorderTop = Color(0x42FFFFFF)
    val BorderMid = Color(0x12FFFFFF)
    val BorderBottom = Color(0x26FFFFFF)
    val ActivePillFill = Color(0x28FFFFFF)
    val ActivePillBorder = Color(0x4DFFFFFF)

    val TextPrimary = Color(0xFFF7F8FA)
    val TextMuted = Color(0x99EBEFF5)

    // Monochrome frosted glass tokens (no saturated accent blocks)
    val GlassNeutral = Color(0x16FFFFFF)
    val GlassNeutralBorder = Color(0x2EFFFFFF)

    val Mint = Color(0xFFFFFFFF)
    val MintGlass = Color(0x18FFFFFF)
    val MintBorder = Color(0x36FFFFFF)

    val Amber = Color(0xFFE5E8EE)
    val AmberGlass = Color(0x16FFFFFF)
    val AmberBorder = Color(0x2EFFFFFF)

    val Coral = Color(0xFFFFB8C4)
    val CoralGlass = Color(0x18FFFFFF)
    val CoralBorder = Color(0x36FFFFFF)

    val Purple = Color(0xFFEBEEF5)
    val PurpleGlass = Color(0x18FFFFFF)
    val PurpleBorder = Color(0x36FFFFFF)

    val IceBlue = Color(0xFFF0F3F8)
    val IceBlueGlass = Color(0x16FFFFFF)
    val IceBlueBorder = Color(0x30FFFFFF)
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF07080A),
    primaryContainer = Color(0x26FFFFFF),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFDADDE3),
    onSecondary = Color(0xFF101114),
    secondaryContainer = Color(0x24FFFFFF),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = DawnGlassColors.Canvas,
    onBackground = DawnGlassColors.TextPrimary,
    surface = Color(0xFF0B0C0F),
    onSurface = DawnGlassColors.TextPrimary,
    surfaceVariant = Color(0xFF141519),
    onSurfaceVariant = Color(0xB8EBEFF5),
    surfaceContainerHigh = Color(0xFF16171C),
    outline = Color(0x2BFFFFFF),
    outlineVariant = Color(0x18FFFFFF),
    error = DawnGlassColors.Coral,
    onError = Color(0xFF1E0A0E),
    errorContainer = DawnGlassColors.CoralGlass,
    onErrorContainer = Color(0xFFFFE5EA),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF111216),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E6EB),
    onPrimaryContainer = Color(0xFF0B0C0F),
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF14161A),
    surface = Color(0xFFF8F9FC),
    onSurface = Color(0xFF14161A),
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
