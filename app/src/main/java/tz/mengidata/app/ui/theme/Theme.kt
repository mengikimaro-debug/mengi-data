package tz.mengidata.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import tz.mengidata.app.R
import tz.mengidata.app.i18n.ThemeMode

// Samsung One UI 8.5 / Android 17 Expressive Typography Pairing:
// Outfit (geometric expressive headlines) + Plus Jakarta Sans (clean high-readability UI & figures)
val ExpressiveDisplayFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
    Font(R.font.outfit, FontWeight.ExtraBold)
)

val ExpressiveBodyFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val ReUiSansFamily = ExpressiveBodyFamily
val ReUiMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

// Signature Palette:
// Light Mode -> 60% Warm White Milk + Smoke Grey Chrome + Cherry Red Edge Backlight
private val M3LightCanvas = Color(0xFFFAF7F2)          // 60% Warm White Milk Canvas
private val M3LightSurface = Color(0xFFFFFFFF)         // Crisp Elevated Milk Card
private val M3LightContainerLow = Color(0xFFF4EFE6)    // Soft Warm Milk Low
private val M3LightContainer = Color(0xFFEDE6DA)       // Warm Milk Container
private val M3LightContainerHigh = Color(0xFFE4DDD1)   // Warm Beige Milk High
private val M3LightContainerHighest = Color(0xFFDAD1C3)// Warm Milk Highest
private val M3LightOutline = Color(0xFF746F68)         // Calm Stone Outline
private val M3LightOutlineVariant = Color(0xFFE4DDD1)  // Hairline Warm Milk Border

// Dark Mode -> True Jet Black Matte + Calm Smoke Grey + Serene Cherry Red Edge Backlight
private val M3DarkCanvas = Color(0xFF060608)           // True Jet Black Matte Canvas
private val M3DarkSurface = Color(0xFF101116)          // Matte Dark Elevated Card
private val M3DarkContainerLow = Color(0xFF15171D)     // Jet Black Container Low
private val M3DarkContainer = Color(0xFF1D2028)        // Calm Smoke Grey Container
private val M3DarkContainerHigh = Color(0xFF252832)    // Smoke Grey Mid
private val M3DarkContainerHighest = Color(0xFF2F3340) // Smoke Grey High
private val M3DarkOutline = Color(0xFF6E7382)          // Calm Smoke Grey Outline
private val M3DarkOutlineVariant = Color(0xFF282C36)   // Crisp Dark Smoke Hairline

private val InkDark = Color(0xFF101218)                // Crisp Deep Ink
private val InkMutedLight = Color(0xFF5C5852)          // Warm Slate Muted (WCAG AA+)
private val InkSnow = Color(0xFFF2F3F7)                // Clean High-Readability Snow Ink
private val InkMutedDark = Color(0xFFA0A6B4)           // Soft Smoke Grey Muted

// Calm Smoke Grey Primary UI Chrome (Buttons, Active Tabs, Floating Dock)
private val PinePrimaryLight = Color(0xFF363A46)       // Crisp Smoke Charcoal (11.5:1 on white)
private val PineContainerLight = Color(0xFFEDE6DA)     // Warm Milk Active Container
private val PineOnContainerLight = Color(0xFF1A1C23)   // Deep Charcoal Ink

private val PinePrimaryDark = Color(0xFFB4B8C4)        // Calm Smoke Grey Primary
private val PineOnPrimaryDark = Color(0xFF08090C)      // Jet Black on Smoke Grey
private val PineContainerDark = Color(0xFF242730)      // Matte Smoke Grey Container
private val PineOnContainerDark = Color(0xFFECEEF3)    // Crisp Smoke Foreground

// Complementary Smoke Grey Secondary Chrome
private val SlateSecondaryLight = Color(0xFF565A66)
private val SlateContainerLight = Color(0xFFEBE5DA)
private val SlateOnContainerLight = Color(0xFF1E2026)
private val SlateSecondaryDark = Color(0xFF969BA8)
private val SlateOnSecondaryDark = Color(0xFF08090C)
private val SlateContainerDark = Color(0xFF1E2129)
private val SlateOnContainerDark = Color(0xFFE6E8ED)

// Cherry Red Accent (Tertiary & Edge Backlight)
private val ClayTertiaryLight = Color(0xFFC81D3E)      // Signature Cherry Red
private val ClayContainerLight = Color(0xFFFCE8EC)
private val ClayOnContainerLight = Color(0xFF7A1026)

private val ClayTertiaryDark = Color(0xFFE84863)       // Luminous Cherry Red Dark
private val ClayOnTertiaryDark = Color(0xFF08090C)
private val ClayContainerDark = Color(0xFF2D1219)
private val ClayOnContainerDark = Color(0xFFF8CBD3)

// Semantic Ledger Tokens (Clear, Calm, WCAG AA+)
private val OchreWarningLight = Color(0xFF8C6223)
private val OchreWarningSoftLight = Color(0xFFF6EFE3)
private val OchreWarningDark = Color(0xFFD4AE72)
private val OchreWarningSoftDark = Color(0xFF251E14)

private val SageIncomeLight = Color(0xFF1F6E52)
private val SageIncomeSoftLight = Color(0xFFE9F4EF)
private val SageIncomeDark = Color(0xFF6EC4A3)
private val SageIncomeSoftDark = Color(0xFF13241D)

private val TerraExpenseLight = Color(0xFFB81D3A)      // Cherry Red Expense/Alert
private val TerraExpenseSoftLight = Color(0xFFFBE7EB)
private val TerraExpenseDark = Color(0xFFE8526B)
private val TerraExpenseSoftDark = Color(0xFF2C1218)

private val MatteSavingsLight = Color(0xFF474C59)
private val MatteSavingsSoftLight = Color(0xFFECEEE8)
private val MatteSavingsDark = Color(0xFF9FA6B5)
private val MatteSavingsSoftDark = Color(0xFF1C2029)

@Stable
data class MengiThemeState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val isDark: Boolean = true,
    val dynamicColorEnabled: Boolean = false,
    val dynamicColorSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    val highContrastEnabled: Boolean = false,
    val onSetThemeMode: (ThemeMode) -> Unit = {},
    val onSetDynamicColor: (Boolean) -> Unit = {},
    val onSetHighContrast: (Boolean) -> Unit = {}
)

val LocalMengiThemeState = staticCompositionLocalOf { MengiThemeState() }

@Immutable
data class MengiExtendedColors(
    val isDark: Boolean,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroAccentGlow: Color,
    val heroGoldGlow: Color,
    val lime: Color,
    val limeSoft: Color,
    val limeInk: Color,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val savings: Color,
    val savingsSoft: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val glassHighlight: Color,
    val dockSurface: Color,
    val dockBorder: Color
)

private val LightExtendedColors = MengiExtendedColors(
    isDark = false,
    heroStart = Color(0xFF0A0B0F),           // Executive Jet Black Hero Surface
    heroMid = Color(0xFF13151C),
    heroEnd = Color(0xFF1B1E28),
    heroAccentGlow = Color(0xFFE11D48).copy(alpha = 0.24f), // Serene Cherry Red Ambient Edge
    heroGoldGlow = Color(0xFF8C92A3).copy(alpha = 0.14f),
    lime = Color(0xFFB4B8C4),
    limeSoft = PineContainerLight,
    limeInk = PineOnContainerLight,
    income = SageIncomeLight,
    incomeSoft = SageIncomeSoftLight,
    expense = TerraExpenseLight,
    expenseSoft = TerraExpenseSoftLight,
    warning = OchreWarningLight,
    warningSoft = OchreWarningSoftLight,
    savings = MatteSavingsLight,
    savingsSoft = MatteSavingsSoftLight,
    cardBorder = M3LightOutlineVariant,
    subtleSurface = M3LightContainerLow,
    glassHighlight = M3LightContainerHigh,
    dockSurface = Color(0xFFFFFFFF),
    dockBorder = M3LightOutlineVariant
)

private val DarkExtendedColors = MengiExtendedColors(
    isDark = true,
    heroStart = Color(0xFF08090C),           // Jet Black Matte Hero Surface
    heroMid = Color(0xFF101218),
    heroEnd = Color(0xFF181B24),
    heroAccentGlow = Color(0xFFE11D48).copy(alpha = 0.28f), // Serene Cherry Red Ambient Edge
    heroGoldGlow = Color(0xFF7D8496).copy(alpha = 0.14f),
    lime = Color(0xFFB4B8C4),
    limeSoft = PineContainerDark,
    limeInk = PineOnContainerDark,
    income = SageIncomeDark,
    incomeSoft = SageIncomeSoftDark,
    expense = TerraExpenseDark,
    expenseSoft = TerraExpenseSoftDark,
    warning = OchreWarningDark,
    warningSoft = OchreWarningSoftDark,
    savings = MatteSavingsDark,
    savingsSoft = MatteSavingsSoftDark,
    cardBorder = M3DarkOutlineVariant,
    subtleSurface = M3DarkContainerLow,
    glassHighlight = M3DarkContainerHigh,
    dockSurface = Color(0xFF111318),         // Solid Opaque One UI Floating Capsule Dock
    dockBorder = M3DarkOutlineVariant
)

val LocalMengiColors = staticCompositionLocalOf { DarkExtendedColors }

internal val MengiLightColorScheme = lightColorScheme(
    primary = PinePrimaryLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = PineContainerLight,
    onPrimaryContainer = PineOnContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = SlateOnContainerLight,
    tertiary = ClayTertiaryLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = ClayContainerLight,
    onTertiaryContainer = ClayOnContainerLight,
    background = M3LightCanvas,
    onBackground = InkDark,
    surface = M3LightSurface,
    onSurface = InkDark,
    surfaceVariant = M3LightContainerLow,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = M3LightContainerLow,
    surfaceContainer = M3LightContainer,
    surfaceContainerHigh = M3LightContainerHigh,
    surfaceContainerHighest = M3LightContainerHighest,
    outline = M3LightOutline,
    outlineVariant = M3LightOutlineVariant,
    error = TerraExpenseLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = TerraExpenseSoftLight,
    onErrorContainer = Color(0xFF7A1026)
)

internal val MengiDarkColorScheme = darkColorScheme(
    primary = PinePrimaryDark,
    onPrimary = PineOnPrimaryDark,
    primaryContainer = PineContainerDark,
    onPrimaryContainer = PineOnContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = SlateOnContainerDark,
    tertiary = ClayTertiaryDark,
    onTertiary = ClayOnTertiaryDark,
    tertiaryContainer = ClayContainerDark,
    onTertiaryContainer = ClayOnContainerDark,
    background = M3DarkCanvas,
    onBackground = InkSnow,
    surface = M3DarkSurface,
    onSurface = InkSnow,
    surfaceVariant = M3DarkContainer,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color(0xFF060608),
    surfaceContainerLow = M3DarkContainerLow,
    surfaceContainer = M3DarkContainer,
    surfaceContainerHigh = M3DarkContainerHigh,
    surfaceContainerHighest = M3DarkContainerHighest,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = TerraExpenseDark,
    onError = Color(0xFF08090C),
    errorContainer = Color(0xFF2C1218),
    onErrorContainer = Color(0xFFF8CBD3)
)

// Samsung One UI 8.5 / Android 17 Expressive Typography Scale
val MengiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.35).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.35.sp
    )
)

// Samsung One UI 8.5 / Android 17 Expressive Squircle Shape System
val MengiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private fun deriveExtendedColors(
    scheme: ColorScheme,
    isDark: Boolean,
    dynamicColorActive: Boolean,
    highContrast: Boolean
): MengiExtendedColors {
    val base = if (isDark) DarkExtendedColors else LightExtendedColors
    val minRatio = if (highContrast) ContrastAccessibility.WCAG_AAA_NORMAL else ContrastAccessibility.WCAG_AA_NORMAL

    val income = ContrastAccessibility.ensureAccessibleForeground(base.income, base.incomeSoft, minRatio)
    val expense = ContrastAccessibility.ensureAccessibleForeground(base.expense, base.expenseSoft, minRatio)
    val warning = ContrastAccessibility.ensureAccessibleForeground(base.warning, base.warningSoft, minRatio)
    val savings = ContrastAccessibility.ensureAccessibleForeground(base.savings, base.savingsSoft, minRatio)

    if (!dynamicColorActive) {
        return base.copy(
            income = income,
            expense = expense,
            warning = warning,
            savings = savings,
            cardBorder = scheme.outlineVariant,
            subtleSurface = scheme.surfaceContainerLow
        )
    }

    val heroStart = if (isDark) {
        lerp(Color(0xFF08080A), scheme.primaryContainer, 0.20f)
    } else {
        lerp(Color(0xFF0D0E12), scheme.primary, 0.25f)
    }
    val heroMid = if (isDark) {
        lerp(Color(0xFF16181E), scheme.primary, 0.16f)
    } else {
        lerp(Color(0xFF191B22), scheme.primary, 0.28f)
    }
    val heroEnd = if (isDark) {
        lerp(Color(0xFF282B34), scheme.secondary, 0.18f)
    } else {
        lerp(Color(0xFF2E323C), scheme.secondary, 0.24f)
    }

    return base.copy(
        heroStart = heroStart,
        heroMid = heroMid,
        heroEnd = heroEnd,
        heroAccentGlow = heroMid,
        heroGoldGlow = heroEnd,
        lime = ContrastAccessibility.ensureAccessibleForeground(scheme.primaryContainer, heroStart, 4.5f),
        limeSoft = scheme.primaryContainer,
        limeInk = scheme.onPrimaryContainer,
        income = income,
        expense = expense,
        warning = warning,
        savings = savings,
        cardBorder = scheme.outlineVariant,
        subtleSurface = scheme.surfaceContainerLow,
        glassHighlight = scheme.surfaceContainerHigh,
        dockSurface = scheme.surfaceContainer,
        dockBorder = scheme.outlineVariant
    )
}

@Composable
fun MengidataTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColorEnabled: Boolean = false,
    highContrastEnabled: Boolean = false,
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetDynamicColor: (Boolean) -> Unit = {},
    onSetHighContrast: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val useDynamic = dynamicColorEnabled && dynamicSupported

    val baseScheme = remember(isDark, useDynamic) {
        when {
            useDynamic && isDark -> dynamicDarkColorScheme(context)
            useDynamic && !isDark -> dynamicLightColorScheme(context)
            isDark -> MengiDarkColorScheme
            else -> MengiLightColorScheme
        }
    }

    val accessibleScheme = remember(baseScheme, isDark, highContrastEnabled) {
        ContrastAccessibility.enforceAccessibleColorScheme(
            scheme = baseScheme,
            isDark = isDark,
            highContrast = highContrastEnabled
        )
    }

    val extended = remember(accessibleScheme, isDark, useDynamic, highContrastEnabled) {
        deriveExtendedColors(
            scheme = accessibleScheme,
            isDark = isDark,
            dynamicColorActive = useDynamic,
            highContrast = highContrastEnabled
        )
    }

    val themeState = remember(
        themeMode,
        isDark,
        dynamicColorEnabled,
        dynamicSupported,
        highContrastEnabled,
        onSetThemeMode,
        onSetDynamicColor,
        onSetHighContrast
    ) {
        MengiThemeState(
            themeMode = themeMode,
            isDark = isDark,
            dynamicColorEnabled = dynamicColorEnabled,
            dynamicColorSupported = dynamicSupported,
            highContrastEnabled = highContrastEnabled,
            onSetThemeMode = onSetThemeMode,
            onSetDynamicColor = onSetDynamicColor,
            onSetHighContrast = onSetHighContrast
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
            runCatching {
                window.decorView.setBackgroundColor(accessibleScheme.background.toArgb())
            }
        }
    }

    CompositionLocalProvider(
        LocalMengiColors provides extended,
        LocalMengiThemeState provides themeState
    ) {
        MaterialTheme(
            colorScheme = accessibleScheme,
            typography = MengiTypography,
            shapes = MengiShapes,
            content = content
        )
    }
}
