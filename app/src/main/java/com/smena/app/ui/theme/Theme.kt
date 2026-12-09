package com.smena.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val SmenaBlue = Color(0xFF1E40AF)
val SmenaBlueBright = Color(0xFF2563EB)
val SmenaYellow = Color(0xFFF59E0B)
val SmenaYellowSoft = Color(0xFFFEF3C7)
val SmenaBg = Color(0xFFF1F5F9)
val SmenaSurface = Color(0xFFFFFFFF)
val SmenaTextPrimary = Color(0xFF0F172A)
val SmenaTextSecondary = Color(0xFF64748B)

data class SmenaColors(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val topBar: Color,
    val navBar: Color,
    val accentBlue: Color
)

val LocalSmenaColors = staticCompositionLocalOf {
    SmenaColors(
        isDark = false,
        bg = SmenaBg,
        card = SmenaSurface,
        cardAlt = Color(0xFFF8FAFC),
        border = Color(0xFFE2E8F0),
        textPrimary = SmenaTextPrimary,
        textSecondary = SmenaTextSecondary,
        topBar = SmenaBlue,
        navBar = Color.White,
        accentBlue = SmenaBlueBright
    )
}

private val LightColors = lightColorScheme(
    primary = SmenaBlueBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = SmenaBlue,
    secondary = SmenaYellow,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = SmenaYellowSoft,
    onSecondaryContainer = Color(0xFF78350F),
    background = SmenaBg,
    onBackground = SmenaTextPrimary,
    surface = SmenaSurface,
    onSurface = SmenaTextPrimary,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = SmenaTextSecondary
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8)
)

@Composable
fun SmenaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val customColors = if (darkTheme) {
        SmenaColors(
            isDark = true,
            bg = Color(0xFF0B1120),
            card = Color(0xFF162032),
            cardAlt = Color(0xFF1E293B),
            border = Color(0xFF334155),
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFF94A3B8),
            topBar = Color(0xFF0F172A),
            navBar = Color(0xFF111827),
            accentBlue = Color(0xFF60A5FA)
        )
    } else {
        SmenaColors(
            isDark = false,
            bg = SmenaBg,
            card = SmenaSurface,
            cardAlt = Color(0xFFF8FAFC),
            border = Color(0xFFE2E8F0),
            textPrimary = SmenaTextPrimary,
            textSecondary = SmenaTextSecondary,
            topBar = SmenaBlue,
            navBar = Color.White,
            accentBlue = SmenaBlueBright
        )
    }

    CompositionLocalProvider(LocalSmenaColors provides customColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
