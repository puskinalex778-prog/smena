package com.smena.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SmenaBlue = Color(0xFF1E40AF)
val SmenaBlueBright = Color(0xFF2563EB)
val SmenaYellow = Color(0xFFF59E0B)
val SmenaYellowSoft = Color(0xFFFEF3C7)
val SmenaBg = Color(0xFFF1F5F9)
val SmenaSurface = Color(0xFFFFFFFF)
val SmenaTextPrimary = Color(0xFF0F172A)
val SmenaTextSecondary = Color(0xFF64748B)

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

@Composable
fun SmenaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
