package app.muteaid.aac.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import app.muteaid.aac.R
import app.muteaid.aac.model.AppLanguage
import app.muteaid.aac.model.ThemeMode

// Palette inspired by the MuteAid "Speak from the heart. Be heard." identity
val MuteAidDeepNavy = Color(0xFF0C1F3A)
val MuteAidTealStart = Color(0xFF15A8A0)
val MuteAidTealMid = Color(0xFF0E7480)
val MuteAidOceanEnd = Color(0xFF0B3B5C)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7480),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0F2F0),
    onPrimaryContainer = Color(0xFF062E35),
    secondary = Color(0xFF0C4A6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8ECF8),
    onSecondaryContainer = Color(0xFF0A2438),
    tertiary = Color(0xFFD4651F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE1CC),
    onTertiaryContainer = Color(0xFF3E1800),
    background = Color(0xFFF6F8F7),
    onBackground = Color(0xFF0E1B2A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0E1B2A),
    surfaceVariant = Color(0xFFE7F0F0),
    onSurfaceVariant = Color(0xFF3B4E56),
    outline = Color(0xFFB1C4C8),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5ADAD3),
    onPrimary = Color(0xFF003638),
    primaryContainer = Color(0xFF0B4E55),
    onPrimaryContainer = Color(0xFFCFF3F1),
    secondary = Color(0xFF8CCCF0),
    onSecondary = Color(0xFF06324A),
    secondaryContainer = Color(0xFF164764),
    onSecondaryContainer = Color(0xFFD7EEFA),
    tertiary = Color(0xFFFFB68A),
    onTertiary = Color(0xFF542200),
    tertiaryContainer = Color(0xFF7B3507),
    onTertiaryContainer = Color(0xFFFFE1CC),
    background = Color(0xFF0B141B),
    onBackground = Color(0xFFE4EEF2),
    surface = Color(0xFF121E26),
    onSurface = Color(0xFFE4EEF2),
    surfaceVariant = Color(0xFF1D2C36),
    onSurfaceVariant = Color(0xFFB5C8D0),
    outline = Color(0xFF425662),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val NotoArmenianFontFamily = FontFamily(Font(R.font.noto_sans_armenian))
val NotoEthiopicFontFamily = FontFamily(Font(R.font.noto_sans_ethiopic))
val NotoArabicFontFamily = FontFamily(Font(R.font.noto_sans_arabic))

fun fontFamilyForLanguage(language: AppLanguage): FontFamily = when (language) {
    AppLanguage.ARMENIAN -> NotoArmenianFontFamily
    AppLanguage.AMHARIC -> NotoEthiopicFontFamily
    AppLanguage.PERSIAN -> NotoArabicFontFamily
    else -> FontFamily.Default
}

fun fontFamilyForText(text: String, preferredLanguage: AppLanguage): FontFamily {
    for (ch in text) {
        val code = ch.code
        if (code in 0x0530..0x058F) return NotoArmenianFontFamily
        if (code in 0x1200..0x137F) return NotoEthiopicFontFamily
        if (code in 0x0600..0x06FF || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF) {
            return NotoArabicFontFamily
        }
    }
    return fontFamilyForLanguage(preferredLanguage)
}

@Composable
fun MuteAidTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
