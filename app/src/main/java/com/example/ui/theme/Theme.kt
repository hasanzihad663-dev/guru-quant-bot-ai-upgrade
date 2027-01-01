package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Dark/Light theme state (v1.5) — default ager dark design
object ThemeState {
    var light by mutableStateOf(false)
}

// Original APK theke paoa color gula
val VoidBlack: Color get() = if (ThemeState.light) Color(0xFFF2F5FA) else Color(0xFF05080F)
val TerminalSurface: Color get() = if (ThemeState.light) Color(0xFFFFFFFF) else Color(0xFF0C121D)
val CardSurface: Color get() = if (ThemeState.light) Color(0xFFFFFFFF) else Color(0xFF101A2C)
val CardElevated: Color get() = if (ThemeState.light) Color(0xFFE8EEF7) else Color(0xFF18263F)
val CardHighlight: Color get() = if (ThemeState.light) Color(0xFFDCE7F5) else Color(0xFF1B2A45)
val BorderSubtle: Color get() = if (ThemeState.light) Color(0xFFC9D6E8) else Color(0xFF1D2C43)
val BorderHairline: Color get() = if (ThemeState.light) Color(0xFFB7C9DF) else Color(0xFF243650)
val TextPrimary: Color get() = if (ThemeState.light) Color(0xFF10203A) else Color(0xFFF1F5FB)
val TextSecondary: Color get() = if (ThemeState.light) Color(0xFF33506F) else Color(0xFFC3D2E6)
val TextMuted: Color get() = if (ThemeState.light) Color(0xFF5B7594) else Color(0xFF8FA3BF)
// v1.7 theme polish: accent color light mode-e dark version —
// age halka sobuj/lal sada background-e pora kothin chilo
// (contrast kom). Dark mode-e ager premium color-i thaklo.
val EmeraldBull: Color get() =
    if (ThemeState.light) Color(0xFF007A5C) else Color(0xFF00E6A8)
val EmeraldBullDark = Color(0xFF00B386)
val EmeraldBullContainer: Color get() =
    if (ThemeState.light) Color(0xFFD9F2E6) else Color(0xFF06382B)
val CrimsonBear: Color get() =
    if (ThemeState.light) Color(0xFFC81E3A) else Color(0xFFFF5470)
val CrimsonContainer: Color get() =
    if (ThemeState.light) Color(0xFFFBE3E8) else Color(0xFF3D1220)
val CyanVector: Color get() =
    if (ThemeState.light) Color(0xFF0369A1) else Color(0xFF38BDF8)
val CyanContainer: Color get() =
    if (ThemeState.light) Color(0xFFE0F2FE) else Color(0xFF0C2E44)
val AmberNeutral: Color get() =
    if (ThemeState.light) Color(0xFFB45309) else Color(0xFFFFB020)
val AmberContainer: Color get() =
    if (ThemeState.light) Color(0xFFFEF3C7) else Color(0xFF3A2A08)

val InterFontFamily = FontFamily(Font(R.font.inter))
val SpaceGroteskFontFamily = FontFamily(Font(R.font.space_grotesk))
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono))

val MonoStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp)

private val QuantDarkColorScheme = darkColorScheme(
    primary = EmeraldBull,
    onPrimary = Color(0xFF04241A),
    primaryContainer = EmeraldBullContainer,
    onPrimaryContainer = EmeraldBull,
    secondary = CyanVector,
    onSecondary = Color(0xFF06283D),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanVector,
    tertiary = AmberNeutral,
    error = CrimsonBear,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonBear,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = TerminalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderHairline
)

private val QuantTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp
    ),
    bodyLarge = TextStyle(fontFamily = InterFontFamily, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = InterFontFamily, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp
    )
)

private val QuantShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val QuantLightColorScheme = lightColorScheme(
    primary = Color(0xFF007A5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F2E6),
    onPrimaryContainer = Color(0xFF004D3A),
    secondary = Color(0xFF0369A1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFB45309),
    error = Color(0xFFC81E3A),
    errorContainer = Color(0xFFFBE3E8),
    onErrorContainer = Color(0xFF7F1D2D),
    background = Color(0xFFF2F5FA),
    onBackground = Color(0xFF10203A),
    surface = Color.White,
    onSurface = Color(0xFF10203A),
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF33506F),
    outline = Color(0xFFC9D6E8)
)

@Composable
fun GuruQuantTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    ThemeState.light = !darkTheme
    MaterialTheme(
        colorScheme = if (darkTheme) QuantDarkColorScheme
        else QuantLightColorScheme,
        typography = QuantTypography,
        shapes = QuantShapes,
        content = content
    )
}
