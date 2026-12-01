package com.nvmkdream.clouddreamstudio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF0A0D16)
val ObsidianSurface = Color(0xFF121727)
val ObsidianCard = Color(0xFF181F33)
val VioletAccent = Color(0xFF8B5CF6)
val CyanAccent = Color(0xFF06B6D4)
val EmeraldOk = Color(0xFF10B981)
val RoseError = Color(0xFFF43F5E)

private val StudioColorScheme = darkColorScheme(
    primary = VioletAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2D1E5F),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = CyanAccent,
    onSecondary = Color(0xFF022C36),
    secondaryContainer = Color(0xFF0E3A4A),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = EmeraldOk,
    background = ObsidianBg,
    onBackground = Color(0xFFF8FAFC),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF2E3856),
    error = RoseError
)

private val StudioTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun CloudDreamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        content = content
    )
}
