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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import tz.mengidata.app.i18n.ThemeMode

// Samsung One UI 8.5 / Android 17 High-Clarity Typography Pairing:
// Native variable SansSerif (Roboto / One UI Sans) renders genuine optical Medium/SemiBold/Bold/ExtraBold
// weights with crisp dark-mode hinting instead of fuzzy synthetic faux-bold on single-weight static TTFs.
val ExpressiveDisplayFamily: FontFamily = FontFamily.SansSerif
val ExpressiveBodyFamily: FontFamily = FontFamily.SansSerif

val ReUiSansFamily: FontFamily = ExpressiveBodyFamily
val ReUiMonoFamily: FontFamily = FontFamily.Monospace

// Signature Palette:
// Light Mode -> Crisp Porcelain Pearl Canvas + Pure Snow White Cards + Deep Midnight Ink + Cherry Red Accents
private val M3LightCanvas = Color(0xFFF3F5F9)          // Clean Airy Porcelain Canvas
private val M3LightSurface = Color(0xFFFFFFFF)         // Pure Snow White Card
private val M3LightContainerLow = Color(0xFFEDF1F7)    // Crisp Pearl Subtle Surface
private val M3LightContainer = Color(0xFFE4E9F2)       // Clean Cool Pearl Container
private val M3LightContainerHigh = Color(0xFFD9E0EC)   // Defined Interactive Container
private val M3LightContainerHighest = Color(0xFFCCD4E3)// Emphasized Container
private val M3LightOutline = Color(0xFF646E82)         // Sharp Slate Outline
private val M3LightOutlineVariant = Color(0xFFD8DFE9)  // Crisp Card Hairline Border

// Dark Mode -> 60% Jet Black + 30% Smoke Grey + 10% Jet Grey (Pure Neutral, Zero Blue Tint, Light-Mode Card Layering)
private val M3DarkCanvas = Color(0xFF050506)           // 60% True Jet Black Canvas
private val M3DarkSurface = Color(0xFF1A1A1C)          // 30% Elevated Smoke Grey Card (crisp lift like Light Mode)
private val M3DarkContainerLow = Color(0xFF0C0C0D)     // Jet Black Recessed Inner Tile inside Smoke Grey Cards
private val M3DarkContainer = Color(0xFF222225)        // 30% Smoke Grey Pill & Chip Container
private val M3DarkContainerHigh = Color(0xFF2C2C30)    // 10% Jet Grey Interactive Container
private val M3DarkContainerHighest = Color(0xFF38383C) // 10% Jet Grey Emphasized Surface
private val M3DarkOutline = Color(0xFF8E8E94)          // Crisp Neutral Jet Grey Outline
private val M3DarkOutlineVariant = Color(0xFF323236)   // 10% Crisp Jet Grey Card Hairline Border

private val InkDark = Color(0xFF0A0F1A)                // Ultra-Crisp Midnight Ink (18.5:1 on white)
private val InkMutedLight = Color(0xFF424B5E)          // High-Contrast Slate Muted (8.1:1 WCAG AAA)
private val InkSnow = Color(0xFFF6F6F7)                // Pure Crisp White Ink (>15:1 on Smoke Grey)
private val InkMutedDark = Color(0xFFB8B8BE)           // Neutral Jet Grey Muted (>9:1 WCAG AAA, zero blue)

// Primary UI Chrome (Buttons, Active Tabs, Floating Dock)
private val PinePrimaryLight = Color(0xFF161C2B)       // Deep Executive Obsidian Slate (16.5:1 on white)
private val PineContainerLight = Color(0xFFE6ECF6)     // Crisp Ice-Slate Active Container
private val PineOnContainerLight = Color(0xFF0D1321)   // Deep Midnight Ink

private val PinePrimaryDark = Color(0xFFF2F2F4)        // Crisp Pure Neutral Primary
private val PineOnPrimaryDark = Color(0xFF0A0A0B)      // Jet Black Ink
private val PineContainerDark = Color(0xFF2A2A2E)      // 10% Jet Grey Active Container
private val PineOnContainerDark = Color(0xFFF6F6F7)    // Pure Crisp Foreground

// Complementary Secondary Chrome
private val SlateSecondaryLight = Color(0xFF3E485C)
private val SlateContainerLight = Color(0xFFE8EDF5)
private val SlateOnContainerLight = Color(0xFF121826)
private val SlateSecondaryDark = Color(0xFFCECED4)     // Neutral Smoke Silver Secondary
private val SlateOnSecondaryDark = Color(0xFF0A0A0B)
private val SlateContainerDark = Color(0xFF222225)     // 30% Smoke Grey Secondary Container
private val SlateOnContainerDark = Color(0xFFF6F6F7)

// Complementary Accent (Tertiary — pure neutral Jet Grey chrome, zero blue)
private val ClayTertiaryLight = Color(0xFF364152)      // Crisp Deep Slate
private val ClayContainerLight = Color(0xFFE7ECF4)
private val ClayOnContainerLight = Color(0xFF121826)

private val ClayTertiaryDark = Color(0xFFB8B8BE)       // Neutral Jet Grey Tertiary
private val ClayOnTertiaryDark = Color(0xFF0A0A0B)
private val ClayContainerDark = Color(0xFF2A2A2E)      // 10% Jet Grey Container
private val ClayOnContainerDark = Color(0xFFF6F6F7)

// Semantic Ledger Tokens (Refined Matte on Jet Black & Smoke Grey, Zero Blue)
private val OchreWarningLight = Color(0xFF8C5A1E)
private val OchreWarningSoftLight = Color(0xFFF7EFE3)
private val OchreWarningDark = Color(0xFFECC374)
private val OchreWarningSoftDark = Color(0xFF241D10)

private val SageIncomeLight = Color(0xFF1B6B50)
private val SageIncomeSoftLight = Color(0xFFE7F2ED)
private val SageIncomeDark = Color(0xFF6AD8A7)
private val SageIncomeSoftDark = Color(0xFF11221A)

private val TerraExpenseLight = Color(0xFFB83B48)      // Calm Matte Expense/Alert
private val TerraExpenseSoftLight = Color(0xFFF7ECEE)
private val TerraExpenseDark = Color(0xFFF28C98)
private val TerraExpenseSoftDark = Color(0xFF261417)

private val MatteSavingsLight = Color(0xFF2D4D7B)
private val MatteSavingsSoftLight = Color(0xFFE9EFF7)
private val MatteSavingsDark = Color(0xFFDCDCE0)       // Crisp Neutral Jet Silver (Zero Blue)
private val MatteSavingsSoftDark = Color(0xFF242428)   // Neutral Smoke-Jet Grey Container

@Stable
data class MengiThemeState(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val isDark: Boolean = false,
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
    val heroBorder: Color,
    val heroTileBg: Color,
    val heroTileBorder: Color,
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

// Shared 70% Architectural Smoke Grey + 30% Executive Cherry Red hero dashboard tokens (Dashboards ONLY)
private val HeroSmokeStart = Color(0xFF1F2127)              // Deep Architectural Smoke Grey (0–50%)
private val HeroSmokeCherryMid = Color(0xFF2B2D35)          // Clean Satin Smoke Grey (50–70%, zero muddy brown)
private val HeroCherryEnd = Color(0xFF9E1938)               // 30% Rich Executive Cherry Red Sweep
private val HeroSmokeCherryBorder = Color(0xFF5A2E3C)       // Crisp Smoke-Cherry Hairline Border
private val HeroInnerTileBg = Color(0xCC111216)             // Translucent Smoked-Glass Tile (80% alpha, >14:1 contrast)
private val HeroInnerTileBorder = Color(0x24FFFFFF)         // Crisp Hairline Light-Catching Tile Border

fun heroDashboardBrush(
    colors: MengiExtendedColors,
    vertical: Boolean = false
): Brush {
    val inflection = lerp(colors.heroMid, colors.heroEnd, 0.24f)
    val deepSweep = lerp(colors.heroMid, colors.heroEnd, 0.72f)
    val stops = arrayOf(
        0.00f to colors.heroStart,
        0.50f to colors.heroMid,
        0.70f to inflection,
        0.86f to deepSweep,
        1.00f to colors.heroEnd
    )
    return if (vertical) {
        Brush.verticalGradient(colorStops = stops)
    } else {
        Brush.linearGradient(colorStops = stops)
    }
}

fun heroDashboardBorderBrush(colors: MengiExtendedColors): Brush =
    Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.24f),
            0.55f to Color.White.copy(alpha = 0.08f),
            0.82f to Color(0xFFD93658).copy(alpha = 0.36f),
            1.00f to Color(0xFFE8486A).copy(alpha = 0.56f)
        )
    )

private val LightExtendedColors = MengiExtendedColors(
    isDark = false,
    heroStart = HeroSmokeStart,              // 70% Matte Smoke Grey
    heroMid = HeroSmokeCherryMid,            // Smoke-Cherry Bridge
    heroEnd = HeroCherryEnd,                 // 30% Matte Cherry Red
    heroBorder = HeroSmokeCherryBorder,
    heroTileBg = HeroInnerTileBg,
    heroTileBorder = HeroInnerTileBorder,
    heroAccentGlow = Color.Transparent,      // Pure Matte — Zero Glow
    heroGoldGlow = Color.Transparent,
    lime = Color(0xFFDCE2EE),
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
    dockBorder = Color(0xFFD2DAE6)
)

private val DarkExtendedColors = MengiExtendedColors(
    isDark = true,
    heroStart = HeroSmokeStart,              // 70% Matte Smoke Grey
    heroMid = HeroSmokeCherryMid,            // Smoke-Cherry Bridge
    heroEnd = HeroCherryEnd,                 // 30% Matte Cherry Red
    heroBorder = HeroSmokeCherryBorder,
    heroTileBg = HeroInnerTileBg,
    heroTileBorder = HeroInnerTileBorder,
    heroAccentGlow = Color.Transparent,      // Pure Matte — Zero Glow
    heroGoldGlow = Color.Transparent,
    lime = Color(0xFFE4E4E8),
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
    dockSurface = Color(0xFF1A1A1C),         // 30% Smoke Grey Floating Dock
    dockBorder = Color(0xFF36363A)           // 10% Crisp Jet Grey Dock Border
)

val LocalMengiColors = staticCompositionLocalOf { LightExtendedColors }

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
    surfaceVariant = M3DarkContainerLow,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = M3DarkContainerLow,
    surfaceContainer = M3DarkContainer,
    surfaceContainerHigh = M3DarkContainerHigh,
    surfaceContainerHighest = M3DarkContainerHighest,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = TerraExpenseDark,
    onError = Color(0xFF140608),
    errorContainer = TerraExpenseSoftDark,
    onErrorContainer = Color(0xFFFFD9DF)
)

// Samsung One UI 8.5 / Android 17 Expressive Typography Scale (Crisp & High-Readability)
val MengiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.35).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.5.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.5.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 21.5.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 22.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.5.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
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

    return base.copy(
        heroStart = HeroSmokeStart,
        heroMid = HeroSmokeCherryMid,
        heroEnd = HeroCherryEnd,
        heroBorder = HeroSmokeCherryBorder,
        heroTileBg = HeroInnerTileBg,
        heroTileBorder = HeroInnerTileBorder,
        heroAccentGlow = Color.Transparent,
        heroGoldGlow = Color.Transparent,
        lime = ContrastAccessibility.ensureAccessibleForeground(scheme.primaryContainer, HeroSmokeStart, 4.5f),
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
    themeMode: ThemeMode = ThemeMode.LIGHT,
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
