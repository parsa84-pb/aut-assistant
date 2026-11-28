package ir.aut.foodnotifier.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import ir.aut.foodnotifier.data.model.AppThemePalette

private fun lightSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.EMERALD -> lightColorScheme(
        primary = Color(0xFF0F6B57),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFBDF2E2),
        onPrimaryContainer = Color(0xFF002119),
        secondary = Color(0xFF4A635B),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCDE8DE),
        onSecondaryContainer = Color(0xFF062019),
        tertiary = Color(0xFFB26A00),
        onTertiary = Color.White,
        background = Color(0xFFF6FAF8),
        onBackground = Color(0xFF171D1B),
        surface = Color.White,
        onSurface = Color(0xFF171D1B),
        surfaceVariant = Color(0xFFE7EFEC),
        onSurfaceVariant = Color(0xFF3F4945),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.BLUE -> lightColorScheme(
        primary = Color(0xFF1565C0),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF001B3E),
        secondary = Color(0xFF535F70),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD7E3F7),
        onSecondaryContainer = Color(0xFF101C2B),
        tertiary = Color(0xFFC76B00),
        onTertiary = Color.White,
        background = Color(0xFFF7F9FC),
        onBackground = Color(0xFF181C20),
        surface = Color.White,
        onSurface = Color(0xFF181C20),
        surfaceVariant = Color(0xFFE7ECF4),
        onSurfaceVariant = Color(0xFF43474E),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.PURPLE -> lightColorScheme(
        primary = Color(0xFF6A1B9A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF1DAFF),
        onPrimaryContainer = Color(0xFF280047),
        secondary = Color(0xFF655A6F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECDDF6),
        onSecondaryContainer = Color(0xFF20182A),
        tertiary = Color(0xFFC76B00),
        onTertiary = Color.White,
        background = Color(0xFFFAF7FC),
        onBackground = Color(0xFF1D1A20),
        surface = Color.White,
        onSurface = Color(0xFF1D1A20),
        surfaceVariant = Color(0xFFEDE6F2),
        onSurfaceVariant = Color(0xFF49454E),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.AMBER -> lightColorScheme(
        primary = Color(0xFFC75B00),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDCC4),
        onPrimaryContainer = Color(0xFF331200),
        secondary = Color(0xFF735A48),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDCC4),
        onSecondaryContainer = Color(0xFF29180B),
        tertiary = Color(0xFF0F6B57),
        onTertiary = Color.White,
        background = Color(0xFFFCF8F5),
        onBackground = Color(0xFF201A17),
        surface = Color.White,
        onSurface = Color(0xFF201A17),
        surfaceVariant = Color(0xFFF2E8E1),
        onSurfaceVariant = Color(0xFF51443B),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.CRIMSON -> lightColorScheme(
        primary = Color(0xFFB71C1C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDAD6),
        onPrimaryContainer = Color(0xFF410002),
        secondary = Color(0xFF775654),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDAD6),
        onSecondaryContainer = Color(0xFF2C1514),
        tertiary = Color(0xFFC76B00),
        onTertiary = Color.White,
        background = Color(0xFFFCF7F7),
        onBackground = Color(0xFF201A1A),
        surface = Color.White,
        onSurface = Color(0xFF201A1A),
        surfaceVariant = Color(0xFFF4E6E6),
        onSurfaceVariant = Color(0xFF534342),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
}

private fun darkSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.EMERALD -> darkColorScheme(
        primary = Color(0xFF7AD8BE),
        onPrimary = Color(0xFF00382C),
        primaryContainer = Color(0xFF005141),
        onPrimaryContainer = Color(0xFFBDF2E2),
        secondary = Color(0xFFB1CCC2),
        onSecondary = Color(0xFF1D352E),
        secondaryContainer = Color(0xFF334C44),
        onSecondaryContainer = Color(0xFFCDE8DE),
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF472A00),
        background = Color(0xFF101513),
        onBackground = Color(0xFFE0E3E0),
        surface = Color(0xFF171D1B),
        onSurface = Color(0xFFE0E3E0),
        surfaceVariant = Color(0xFF2B3532),
        onSurfaceVariant = Color(0xFFBEC9C4),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.BLUE -> darkColorScheme(
        primary = Color(0xFF9ECAFF),
        onPrimary = Color(0xFF003258),
        primaryContainer = Color(0xFF00497D),
        onPrimaryContainer = Color(0xFFD1E4FF),
        secondary = Color(0xFFBBC7DB),
        onSecondary = Color(0xFF253140),
        secondaryContainer = Color(0xFF3B4858),
        onSecondaryContainer = Color(0xFFD7E3F7),
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF472A00),
        background = Color(0xFF101418),
        onBackground = Color(0xFFE1E2E8),
        surface = Color(0xFF171B20),
        onSurface = Color(0xFFE1E2E8),
        surfaceVariant = Color(0xFF2B323B),
        onSurfaceVariant = Color(0xFFC3C7CF),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.PURPLE -> darkColorScheme(
        primary = Color(0xFFDEB7FF),
        onPrimary = Color(0xFF450072),
        primaryContainer = Color(0xFF62009B),
        onPrimaryContainer = Color(0xFFF1DAFF),
        secondary = Color(0xFFCFC1DA),
        onSecondary = Color(0xFF352C40),
        secondaryContainer = Color(0xFF4C4357),
        onSecondaryContainer = Color(0xFFECDDF6),
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF472A00),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE6E1E8),
        surface = Color(0xFF1B1820),
        onSurface = Color(0xFFE6E1E8),
        surfaceVariant = Color(0xFF322D38),
        onSurfaceVariant = Color(0xFFCBC4D0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.AMBER -> darkColorScheme(
        primary = Color(0xFFFFB786),
        onPrimary = Color(0xFF532200),
        primaryContainer = Color(0xFF763400),
        onPrimaryContainer = Color(0xFFFFDCC4),
        secondary = Color(0xFFE2C1AA),
        onSecondary = Color(0xFF412C1D),
        secondaryContainer = Color(0xFF594232),
        onSecondaryContainer = Color(0xFFFFDCC4),
        tertiary = Color(0xFF7AD8BE),
        onTertiary = Color(0xFF00382C),
        background = Color(0xFF171310),
        onBackground = Color(0xFFECE0DA),
        surface = Color(0xFF1F1A17),
        onSurface = Color(0xFFECE0DA),
        surfaceVariant = Color(0xFF382F29),
        onSurfaceVariant = Color(0xFFD5C4B9),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.CRIMSON -> darkColorScheme(
        primary = Color(0xFFFFB4AB),
        onPrimary = Color(0xFF690005),
        primaryContainer = Color(0xFF93000A),
        onPrimaryContainer = Color(0xFFFFDAD6),
        secondary = Color(0xFFE7BDB9),
        onSecondary = Color(0xFF442927),
        secondaryContainer = Color(0xFF5D3F3D),
        onSecondaryContainer = Color(0xFFFFDAD6),
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF472A00),
        background = Color(0xFF181212),
        onBackground = Color(0xFFEDE0DF),
        surface = Color(0xFF201919),
        onSurface = Color(0xFFEDE0DF),
        surfaceVariant = Color(0xFF3A2D2D),
        onSurfaceVariant = Color(0xFFD8C2C0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
}

@Composable
fun AutFoodTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.EMERALD,
    fontFamily: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit
) {
    val base = Typography()
    val customTypography = if (fontFamily == FontFamily.Default) {
        base
    } else {
        Typography(
            displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
            displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
            displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
            titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
            titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
            labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
            labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
            labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
        )
    }

    MaterialTheme(
        colorScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette),
        typography = customTypography,
        content = content
    )
}
