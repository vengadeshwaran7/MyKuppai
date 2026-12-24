package com.example.admin

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GreenBinShapes
import com.example.ui.theme.GreenBinTypography

val AdminNavyPrimary = Color(0xFF0F2942)
val AdminNavyDark = Color(0xFF091A2C)
val AdminEmeraldOps = Color(0xFF0E8F5B)
val AdminEmeraldContainer = Color(0xFFCFF7E3)
val AdminTealAccent = Color(0xFF0F766E)
val AdminAmberAlert = Color(0xFFD97706)
val AdminAmberContainer = Color(0xFFFEF3C7)
val AdminCrimsonUrgent = Color(0xFFDC2626)

private val AdminLightColors = lightColorScheme(
    primary = AdminNavyPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F5),
    onPrimaryContainer = Color(0xFF091E34),
    secondary = AdminEmeraldOps,
    onSecondary = Color.White,
    secondaryContainer = AdminEmeraldContainer,
    onSecondaryContainer = Color(0xFF05331E),
    tertiary = AdminAmberAlert,
    onTertiary = Color.White,
    tertiaryContainer = AdminAmberContainer,
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF3F6FA),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6ECF4),
    onSurfaceVariant = Color(0xFF475569),
    outlineVariant = Color(0xFFCBD5E1),
    error = AdminCrimsonUrgent,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val AdminDarkColors = darkColorScheme(
    primary = Color(0xFF8EC5FF),
    onPrimary = Color(0xFF05213D),
    primaryContainer = Color(0xFF13385C),
    onPrimaryContainer = Color(0xFFD6E4F5),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF0F4C3A),
    onSecondaryContainer = Color(0xFFCFF7E3),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF422006),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111B2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8)
)

@Composable
fun NammaKuppaiAdminTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AdminDarkColors else AdminLightColors,
        typography = GreenBinTypography,
        shapes = GreenBinShapes,
        content = content
    )
}
