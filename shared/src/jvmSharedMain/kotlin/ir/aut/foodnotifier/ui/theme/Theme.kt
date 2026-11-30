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
    AppThemePalette.INDIGO -> lightColorScheme(
        primary = Color(0xFF3949AB),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDDE1FF),
        onPrimaryContainer = Color(0xFF001159),
        secondary = Color(0xFF5A5D72),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDFE1F9),
        onSecondaryContainer = Color(0xFF171B2C),
        tertiary = Color(0xFF00838F),
        onTertiary = Color.White,
        background = Color(0xFFF7F8FC),
        onBackground = Color(0xFF1A1B22),
        surface = Color.White,
        onSurface = Color(0xFF1A1B22),
        surfaceVariant = Color(0xFFE6E8F4),
        onSurfaceVariant = Color(0xFF454652),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.CYAN -> lightColorScheme(
        primary = Color(0xFF00838F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFB4F0F7),
        onPrimaryContainer = Color(0xFF002024),
        secondary = Color(0xFF4A6267),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCDE7EC),
        onSecondaryContainer = Color(0xFF051F23),
        tertiary = Color(0xFFB26A00),
        onTertiary = Color.White,
        background = Color(0xFFF5FAFB),
        onBackground = Color(0xFF171D1E),
        surface = Color.White,
        onSurface = Color(0xFF171D1E),
        surfaceVariant = Color(0xFFE3EFF1),
        onSurfaceVariant = Color(0xFF3F484A),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.PURPLE -> lightColorScheme(
        primary = Color(0xFF6809A2),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF1DAFF),
        onPrimaryContainer = Color(0xFF280047),
        secondary = Color(0xFF655A6F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECDDF6),
        onSecondaryContainer = Color(0xFF20182A),
        tertiary = Color(0xFFC76B00),
        onTertiary = Color.White,
        background = Color(0xFFFBF8FD),
        onBackground = Color(0xFF1D1A20),
        surface = Color.White,
        onSurface = Color(0xFF1D1A20),
        surfaceVariant = Color(0xFFEDE6F2),
        onSurfaceVariant = Color(0xFF49454E),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.MAGENTA -> lightColorScheme(
        primary = Color(0xFFAD1457),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD9E3),
        onPrimaryContainer = Color(0xFF3D001C),
        secondary = Color(0xFF74565F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFD9E3),
        onSecondaryContainer = Color(0xFF2B151D),
        tertiary = Color(0xFF6809A2),
        onTertiary = Color.White,
        background = Color(0xFFFCF7F9),
        onBackground = Color(0xFF201A1C),
        surface = Color.White,
        onSurface = Color(0xFF201A1C),
        surfaceVariant = Color(0xFFF3E5EA),
        onSurfaceVariant = Color(0xFF514348),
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
    AppThemePalette.CORAL -> lightColorScheme(
        primary = Color(0xFFD84315),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDBD0),
        onPrimaryContainer = Color(0xFF3D0A00),
        secondary = Color(0xFF77574D),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDBD0),
        onSecondaryContainer = Color(0xFF2C160E),
        tertiary = Color(0xFF00838F),
        onTertiary = Color.White,
        background = Color(0xFFFCF8F6),
        onBackground = Color(0xFF211A18),
        surface = Color.White,
        onSurface = Color(0xFF211A18),
        surfaceVariant = Color(0xFFF4E7E3),
        onSurfaceVariant = Color(0xFF53433E),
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
    AppThemePalette.OLIVE -> lightColorScheme(
        primary = Color(0xFF558B2F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD5F1B9),
        onPrimaryContainer = Color(0xFF112004),
        secondary = Color(0xFF58624D),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDBE7CD),
        onSecondaryContainer = Color(0xFF151E0E),
        tertiary = Color(0xFFB26A00),
        onTertiary = Color.White,
        background = Color(0xFFF8FAF5),
        onBackground = Color(0xFF1A1C18),
        surface = Color.White,
        onSurface = Color(0xFF1A1C18),
        surfaceVariant = Color(0xFFEAEFE3),
        onSurfaceVariant = Color(0xFF44483E),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.GOLD -> lightColorScheme(
        primary = Color(0xFF9E7700),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE08C),
        onPrimaryContainer = Color(0xFF281C00),
        secondary = Color(0xFF6B5D3F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF5E1BA),
        onSecondaryContainer = Color(0xFF241A04),
        tertiary = Color(0xFF0F6B57),
        onTertiary = Color.White,
        background = Color(0xFFFCF9F2),
        onBackground = Color(0xFF1E1B16),
        surface = Color.White,
        onSurface = Color(0xFF1E1B16),
        surfaceVariant = Color(0xFFF0EAE0),
        onSurfaceVariant = Color(0xFF4D4639),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.SLATE -> lightColorScheme(
        primary = Color(0xFF455A64),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD5E4EC),
        onPrimaryContainer = Color(0xFF0F1F26),
        secondary = Color(0xFF526068),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD6E4EC),
        onSecondaryContainer = Color(0xFF0F1D23),
        tertiary = Color(0xFF0F6B57),
        onTertiary = Color.White,
        background = Color(0xFFF6F8F9),
        onBackground = Color(0xFF181C1E),
        surface = Color.White,
        onSurface = Color(0xFF181C1E),
        surfaceVariant = Color(0xFFE4EBEF),
        onSurfaceVariant = Color(0xFF42484C),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
    AppThemePalette.MONOCHROME -> lightColorScheme(
        primary = Color(0xFF141414),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE4E4E7),
        onPrimaryContainer = Color(0xFF09090B),
        secondary = Color(0xFF3F3F46),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECECEE),
        onSecondaryContainer = Color(0xFF18181B),
        tertiary = Color(0xFF52525B),
        onTertiary = Color.White,
        background = Color(0xFFFAFAFA),
        onBackground = Color(0xFF111111),
        surface = Color.White,
        onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFEDEDEF),
        onSurfaceVariant = Color(0xFF3F3F46),
        outlineVariant = Color(0xFFD4D4D8),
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
    AppThemePalette.INDIGO -> darkColorScheme(
        primary = Color(0xFFB9C3FF),
        onPrimary = Color(0xFF0D217B),
        primaryContainer = Color(0xFF273793),
        onPrimaryContainer = Color(0xFFDDE1FF),
        secondary = Color(0xFFC3C5DD),
        onSecondary = Color(0xFF2C2F42),
        secondaryContainer = Color(0xFF434659),
        onSecondaryContainer = Color(0xFFDFE1F9),
        tertiary = Color(0xFF6CE5F3),
        onTertiary = Color(0xFF00363C),
        background = Color(0xFF11131B),
        onBackground = Color(0xFFE2E2EB),
        surface = Color(0xFF181A23),
        onSurface = Color(0xFFE2E2EB),
        surfaceVariant = Color(0xFF2E303D),
        onSurfaceVariant = Color(0xFFC5C6D4),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.CYAN -> darkColorScheme(
        primary = Color(0xFF70E0EE),
        onPrimary = Color(0xFF00363D),
        primaryContainer = Color(0xFF004F58),
        onPrimaryContainer = Color(0xFFB4F0F7),
        secondary = Color(0xFFB1CBD0),
        onSecondary = Color(0xFF1C3438),
        secondaryContainer = Color(0xFF334B4F),
        onSecondaryContainer = Color(0xFFCDE7EC),
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF472A00),
        background = Color(0xFF0E1416),
        onBackground = Color(0xFFDEE3E5),
        surface = Color(0xFF151C1E),
        onSurface = Color(0xFFDEE3E5),
        surfaceVariant = Color(0xFF293437),
        onSurfaceVariant = Color(0xFFBEC8CA),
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
        background = Color(0xFF140321),
        onBackground = Color(0xFFE6E1E8),
        surface = Color(0xFF1D1128),
        onSurface = Color(0xFFE6E1E8),
        surfaceVariant = Color(0xFF342740),
        onSurfaceVariant = Color(0xFFCBC4D0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.MAGENTA -> darkColorScheme(
        primary = Color(0xFFFFB1C8),
        onPrimary = Color(0xFF640031),
        primaryContainer = Color(0xFF8C0046),
        onPrimaryContainer = Color(0xFFFFD9E3),
        secondary = Color(0xFFE3BDC6),
        onSecondary = Color(0xFF422931),
        secondaryContainer = Color(0xFF5B3F47),
        onSecondaryContainer = Color(0xFFFFD9E3),
        tertiary = Color(0xFFDEB7FF),
        onTertiary = Color(0xFF450072),
        background = Color(0xFF191114),
        onBackground = Color(0xFFEEE0E3),
        surface = Color(0xFF21181B),
        onSurface = Color(0xFFEEE0E3),
        surfaceVariant = Color(0xFF3A2C31),
        onSurfaceVariant = Color(0xFFD5C2C7),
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
    AppThemePalette.CORAL -> darkColorScheme(
        primary = Color(0xFFFFB59D),
        onPrimary = Color(0xFF601400),
        primaryContainer = Color(0xFF872100),
        onPrimaryContainer = Color(0xFFFFDBD0),
        secondary = Color(0xFFE7BDB1),
        onSecondary = Color(0xFF442A21),
        secondaryContainer = Color(0xFF5D4036),
        onSecondaryContainer = Color(0xFFFFDBD0),
        tertiary = Color(0xFF70E0EE),
        onTertiary = Color(0xFF00363D),
        background = Color(0xFF191210),
        onBackground = Color(0xFFEEE0DC),
        surface = Color(0xFF211917),
        onSurface = Color(0xFFEEE0DC),
        surfaceVariant = Color(0xFF3C2E2A),
        onSurfaceVariant = Color(0xFFD8C2BB),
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
    AppThemePalette.OLIVE -> darkColorScheme(
        primary = Color(0xFFB8D49B),
        onPrimary = Color(0xFF22370B),
        primaryContainer = Color(0xFF395020),
        onPrimaryContainer = Color(0xFFD5F1B9),
        secondary = Color(0xFFBFCBB2),
        onSecondary = Color(0xFF2A3322),
        secondaryContainer = Color(0xFF404A37),
        onSecondaryContainer = Color(0xFFDBE7CD),
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF472A00),
        background = Color(0xFF12140F),
        onBackground = Color(0xFFE2E4DC),
        surface = Color(0xFF191C16),
        onSurface = Color(0xFFE2E4DC),
        surfaceVariant = Color(0xFF30352B),
        onSurfaceVariant = Color(0xFFC4C8BC),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.GOLD -> darkColorScheme(
        primary = Color(0xFFF2C44D),
        onPrimary = Color(0xFF3F2E00),
        primaryContainer = Color(0xFF5A4300),
        onPrimaryContainer = Color(0xFFFFE08C),
        secondary = Color(0xFFD8C59F),
        onSecondary = Color(0xFF3A2F15),
        secondaryContainer = Color(0xFF524529),
        onSecondaryContainer = Color(0xFFF5E1BA),
        tertiary = Color(0xFF7AD8BE),
        onTertiary = Color(0xFF00382C),
        background = Color(0xFF16130E),
        onBackground = Color(0xFFEAE2D6),
        surface = Color(0xFF1E1A13),
        onSurface = Color(0xFFEAE2D6),
        surfaceVariant = Color(0xFF373125),
        onSurfaceVariant = Color(0xFFD0C6B4),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.SLATE -> darkColorScheme(
        primary = Color(0xFFA9C7D6),
        onPrimary = Color(0xFF16323E),
        primaryContainer = Color(0xFF2D4855),
        onPrimaryContainer = Color(0xFFD5E4EC),
        secondary = Color(0xFFBAC8D0),
        onSecondary = Color(0xFF243239),
        secondaryContainer = Color(0xFF3B4950),
        onSecondaryContainer = Color(0xFFD6E4EC),
        tertiary = Color(0xFF7AD8BE),
        onTertiary = Color(0xFF00382C),
        background = Color(0xFF111416),
        onBackground = Color(0xFFE0E3E6),
        surface = Color(0xFF181C1F),
        onSurface = Color(0xFFE0E3E6),
        surfaceVariant = Color(0xFF2D3337),
        onSurfaceVariant = Color(0xFFC0C7CC),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
    AppThemePalette.MONOCHROME -> darkColorScheme(
        primary = Color(0xFFF4F4F5),
        onPrimary = Color(0xFF09090B),
        primaryContainer = Color(0xFF27272A),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFFD4D4D8),
        onSecondary = Color(0xFF18181B),
        secondaryContainer = Color(0xFF232326),
        onSecondaryContainer = Color(0xFFE4E4E7),
        tertiary = Color(0xFFA1A1AA),
        onTertiary = Color(0xFF111111),
        background = Color(0xFF0C0C0E),
        onBackground = Color(0xFFF4F4F5),
        surface = Color(0xFF141416),
        onSurface = Color(0xFFF4F4F5),
        surfaceVariant = Color(0xFF222226),
        onSurfaceVariant = Color(0xFFC4C4CA),
        outlineVariant = Color(0xFF34343A),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
}

@Composable
fun AutFoodTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.EMERALD,
    amoledBlack: Boolean = false,
    fontFamily: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit
) {
    val baseScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette)
    val finalScheme = if (darkTheme && amoledBlack) {
        baseScheme.copy(
            background = Color(0xFF000000),
            onBackground = Color(0xFFF5F5F5),
            surface = Color(0xFF070708),
            onSurface = Color(0xFFF5F5F5),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF08080A),
            surfaceContainer = Color(0xFF0D0D10),
            surfaceContainerHigh = Color(0xFF131317),
            surfaceContainerHighest = Color(0xFF1A1A1F),
            surfaceVariant = Color(0xFF161619),
            outlineVariant = Color(0xFF2A2A30)
        )
    } else {
        baseScheme
    }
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
        colorScheme = finalScheme,
        typography = customTypography,
        content = content
    )
}
