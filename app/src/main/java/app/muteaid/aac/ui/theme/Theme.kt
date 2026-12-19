package app.muteaid.aac.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.muteaid.aac.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF166968),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEEEB),
    onPrimaryContainer = Color(0xFF062F2F),
    secondary = Color(0xFF476362),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE9E8),
    onSecondaryContainer = Color(0xFF122625),
    tertiary = Color(0xFFD4651F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE0CC),
    onTertiaryContainer = Color(0xFF3E1800),
    background = Color(0xFFF6F8F8),
    onBackground = Color(0xFF141C1C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141C1C),
    surfaceVariant = Color(0xFFE7EFEF),
    onSurfaceVariant = Color(0xFF3F4E4E),
    outline = Color(0xFFB5C4C4),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6AD5D3),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF0D4F4E),
    onPrimaryContainer = Color(0xFFCDEEEB),
    secondary = Color(0xFFB0CCC9),
    onSecondary = Color(0xFF1C3534),
    secondaryContainer = Color(0xFF2E4746),
    onSecondaryContainer = Color(0xFFD6ECEA),
    tertiary = Color(0xFFFFB68A),
    onTertiary = Color(0xFF542200),
    tertiaryContainer = Color(0xFF7B3507),
    onTertiaryContainer = Color(0xFFFFE0CC),
    background = Color(0xFF0F1414),
    onBackground = Color(0xFFE3ECEC),
    surface = Color(0xFF171E1E),
    onSurface = Color(0xFFE3ECEC),
    surfaceVariant = Color(0xFF232E2E),
    onSurfaceVariant = Color(0xFFBACAC9),
    outline = Color(0xFF475757),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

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
