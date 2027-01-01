package tz.mengidata.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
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
import tz.mengidata.app.data.accounting.SpendingAlertSeverity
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
    val spendingAlert: SpendingAlertSeverity = SpendingAlertSeverity.NORMAL,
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
    val dockBorder: Color,
    val luxuryGold: Color = Color(0xFFD8B25C),
    val luxuryGoldSoft: Color = Color(0xFF282215),
    val luxuryGoldBorder: Color = Color(0x55E4C16B),
    val luxuryCardTop: Color = Color(0xFF222226),
    val luxuryCardBottom: Color = Color(0xFF141417)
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
            0.00f to colors.luxuryGold.copy(alpha = if (colors.isDark) 0.58f else 0.72f),
            0.35f to Color.White.copy(alpha = if (colors.isDark) 0.24f else 0.34f),
            0.70f to Color(0xFFD93658).copy(alpha = 0.42f),
            1.00f to Color(0xFFE8486A).copy(alpha = 0.72f)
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
    dockBorder = Color(0xFFD2DAE6),
    luxuryGold = Color(0xFF9E7217),
    luxuryGoldSoft = Color(0xFFFBF3DC),
    luxuryGoldBorder = Color(0x52C99A3B),
    luxuryCardTop = Color(0xFFFFFFFF),
    luxuryCardBottom = Color(0xFFF5F7FB)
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
    dockBorder = Color(0xFF36363A),          // 10% Crisp Jet Grey Dock Border
    luxuryGold = Color(0xFFE6C26E),
    luxuryGoldSoft = Color(0xFF282113),
    luxuryGoldBorder = Color(0x5EE8C675),
    luxuryCardTop = Color(0xFF222226),
    luxuryCardBottom = Color(0xFF141416)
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

// ============================================================================
// SPENDING ALERT THEMES: Distressed / Warning palettes triggered when expenses
// climb dangerously high compared to income ("Matumizi Makubwa -> Ovyo / Tahadhari")
// ============================================================================

internal val MengiWarningLightColorScheme = lightColorScheme(
    primary = Color(0xFF8C4900),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DEC0),
    onPrimaryContainer = Color(0xFF3E1E00),
    secondary = Color(0xFF6B4C2B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEDCC3),
    onSecondaryContainer = Color(0xFF36220E),
    tertiary = Color(0xFF7B3E16),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2D6C1),
    onTertiaryContainer = Color(0xFF3A1905),
    background = Color(0xFFF4E7D2),              // Distressed Amber-Parchment Canvas
    onBackground = Color(0xFF21160A),
    surface = Color(0xFFFFFAF0),                 // Tinted Warning Card Surface
    onSurface = Color(0xFF21160A),
    surfaceVariant = Color(0xFFEDE0CB),
    onSurfaceVariant = Color(0xFF5D4830),
    surfaceContainerLowest = Color(0xFFFFFCF6),
    surfaceContainerLow = Color(0xFFF5E9D6),
    surfaceContainer = Color(0xFFECDAC0),
    surfaceContainerHigh = Color(0xFFE3CCB0),
    surfaceContainerHighest = Color(0xFFD9BE9D),
    outline = Color(0xFF9C7644),
    outlineVariant = Color(0xFFD4B483),          // Distinct Amber Border Hairline
    error = Color(0xFFA82032),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF8DEE2),
    onErrorContainer = Color(0xFF6E0E1D)
)

internal val MengiWarningDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF4BF68),
    onPrimary = Color(0xFF1F1202),
    primaryContainer = Color(0xFF473012),
    onPrimaryContainer = Color(0xFFFBE7C4),
    secondary = Color(0xFFD8BA8F),
    onSecondary = Color(0xFF1E1407),
    secondaryContainer = Color(0xFF362612),
    onSecondaryContainer = Color(0xFFF4E4CA),
    tertiary = Color(0xFFE6A57E),
    onTertiary = Color(0xFF241106),
    tertiaryContainer = Color(0xFF402213),
    onTertiaryContainer = Color(0xFFF7DCD0),
    background = Color(0xFF120C05),              // Charred Dark-Amber Canvas
    onBackground = Color(0xFFF9EFE0),
    surface = Color(0xFF21180D),                 // Smoked Amber-Charcoal Card
    onSurface = Color(0xFFF9EFE0),
    surfaceVariant = Color(0xFF181108),
    onSurfaceVariant = Color(0xFFD4BE9B),
    surfaceContainerLowest = Color(0xFF0B0702),
    surfaceContainerLow = Color(0xFF181108),
    surfaceContainer = Color(0xFF2B1F11),
    surfaceContainerHigh = Color(0xFF362716),
    surfaceContainerHighest = Color(0xFF42301C),
    outline = Color(0xFFA6814D),
    outlineVariant = Color(0xFF5D4220),
    error = Color(0xFFF28C98),
    onError = Color(0xFF1A0508),
    errorContainer = Color(0xFF38161C),
    onErrorContainer = Color(0xFFFFD9DF)
)

internal val MengiCriticalLightColorScheme = lightColorScheme(
    primary = Color(0xFF9E142D),                 // Urgent Danger Crimson
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF0CBD0),
    onPrimaryContainer = Color(0xFF470612),
    secondary = Color(0xFF6E3B43),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECD5D8),
    onSecondaryContainer = Color(0xFF38141A),
    tertiary = Color(0xFF7D2E2E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDD0D0),
    onTertiaryContainer = Color(0xFF3B0D0D),
    background = Color(0xFFEED9DC),              // Distressed Dull Ash-Rose Canvas ("Ovyo / Hatari")
    onBackground = Color(0xFF240B10),
    surface = Color(0xFFFDF2F3),                 // Tinted Alarm Card Surface
    onSurface = Color(0xFF240B10),
    surfaceVariant = Color(0xFFE8CED2),
    onSurfaceVariant = Color(0xFF663C44),
    surfaceContainerLowest = Color(0xFFFFF8F8),
    surfaceContainerLow = Color(0xFFF3DFE2),
    surfaceContainer = Color(0xFFEACBCE),
    surfaceContainerHigh = Color(0xFFE1B8BD),
    surfaceContainerHighest = Color(0xFFD7A5AC),
    outline = Color(0xFF9E4E5A),
    outlineVariant = Color(0xFFC97B86),          // Urgent Crimson-Tinted Card Hairline
    error = Color(0xFFB0122A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF7CCD2),
    onErrorContainer = Color(0xFF610614)
)

internal val MengiCriticalDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB2BD),
    onPrimary = Color(0xFF29040B),
    primaryContainer = Color(0xFF541824),
    onPrimaryContainer = Color(0xFFFFE1E6),
    secondary = Color(0xFFE3ACB4),
    onSecondary = Color(0xFF22090E),
    secondaryContainer = Color(0xFF3B1920),
    onSecondaryContainer = Color(0xFFFCE4E7),
    tertiary = Color(0xFFECA69E),
    onTertiary = Color(0xFF260907),
    tertiaryContainer = Color(0xFF421916),
    onTertiaryContainer = Color(0xFFFCE0DC),
    background = Color(0xFF140609),              // Deep Charred Danger-Crimson Canvas
    onBackground = Color(0xFFFCECEE),
    surface = Color(0xFF240E13),                 // Smoked Burgundy-Ash Alarm Card
    onSurface = Color(0xFFFCECEE),
    surfaceVariant = Color(0xFF1A090D),
    onSurfaceVariant = Color(0xFFD9A6AE),
    surfaceContainerLowest = Color(0xFF0A0204),
    surfaceContainerLow = Color(0xFF1A090D),
    surfaceContainer = Color(0xFF2F141A),
    surfaceContainerHigh = Color(0xFF3C1B22),
    surfaceContainerHighest = Color(0xFF4A222A),
    outline = Color(0xFFB55B6A),
    outlineVariant = Color(0xFF692330),          // Crimson Alarm Card Hairline
    error = Color(0xFFFF8C9C),
    onError = Color(0xFF260309),
    errorContainer = Color(0xFF48121B),
    onErrorContainer = Color(0xFFFFDADF)
)

internal fun schemeForSpendingAlert(
    isDark: Boolean,
    spendingAlert: SpendingAlertSeverity
): ColorScheme = when (spendingAlert) {
    SpendingAlertSeverity.NORMAL -> if (isDark) MengiDarkColorScheme else MengiLightColorScheme
    SpendingAlertSeverity.WARNING -> if (isDark) MengiWarningDarkColorScheme else MengiWarningLightColorScheme
    SpendingAlertSeverity.CRITICAL -> if (isDark) MengiCriticalDarkColorScheme else MengiCriticalLightColorScheme
}

// Samsung One UI 8.5 / Android 17 Expressive Typography Scale (Crisp & High-Readability)
val MengiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.35).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.5.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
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
    highContrast: Boolean,
    spendingAlert: SpendingAlertSeverity
): MengiExtendedColors {
    val base = if (isDark) DarkExtendedColors else LightExtendedColors
    val minRatio = if (highContrast) ContrastAccessibility.WCAG_AAA_NORMAL else ContrastAccessibility.WCAG_AA_NORMAL

    val income = ContrastAccessibility.ensureAccessibleForeground(base.income, base.incomeSoft, minRatio)
    val expense = ContrastAccessibility.ensureAccessibleForeground(base.expense, base.expenseSoft, minRatio)
    val warning = ContrastAccessibility.ensureAccessibleForeground(base.warning, base.warningSoft, minRatio)
    val savings = ContrastAccessibility.ensureAccessibleForeground(base.savings, base.savingsSoft, minRatio)

    val (heroStart, heroMid, heroEnd, heroBorder) = when (spendingAlert) {
        SpendingAlertSeverity.NORMAL -> listOf(
            HeroSmokeStart,
            HeroSmokeCherryMid,
            HeroCherryEnd,
            HeroSmokeCherryBorder
        )
        SpendingAlertSeverity.WARNING -> listOf(
            Color(0xFF291D0F),
            Color(0xFF422C12),
            Color(0xFFB35B09),
            Color(0xFF7D4B19)
        )
        SpendingAlertSeverity.CRITICAL -> listOf(
            Color(0xFF240F14),
            Color(0xFF3E121C),
            Color(0xFFC21236),
            Color(0xFF8C2437)
        )
    }

    val alertDockSurface = when {
        spendingAlert == SpendingAlertSeverity.NORMAL && dynamicColorActive -> scheme.surfaceContainer
        spendingAlert != SpendingAlertSeverity.NORMAL -> scheme.surface
        else -> base.dockSurface
    }
    val alertDockBorder = when {
        spendingAlert != SpendingAlertSeverity.NORMAL || dynamicColorActive -> scheme.outlineVariant
        else -> base.dockBorder
    }

    val alertGold = when (spendingAlert) {
        SpendingAlertSeverity.NORMAL -> base.luxuryGold
        SpendingAlertSeverity.WARNING -> if (isDark) Color(0xFFF4BF68) else Color(0xFF8C4900)
        SpendingAlertSeverity.CRITICAL -> if (isDark) Color(0xFFFF8C9C) else Color(0xFF9E142D)
    }
    val alertCardTop = lerp(scheme.surface, scheme.surfaceContainerHigh, if (isDark) 0.28f else 0.0f)
    val alertCardBottom = lerp(scheme.surface, scheme.surfaceContainerLow, if (isDark) 0.45f else 0.55f)

    if (!dynamicColorActive || spendingAlert != SpendingAlertSeverity.NORMAL) {
        return base.copy(
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd,
            heroBorder = heroBorder,
            income = income,
            expense = expense,
            warning = warning,
            savings = savings,
            cardBorder = scheme.outlineVariant,
            subtleSurface = scheme.surfaceContainerLow,
            glassHighlight = scheme.surfaceContainerHigh,
            dockSurface = alertDockSurface,
            dockBorder = alertDockBorder,
            luxuryGold = alertGold,
            luxuryGoldBorder = alertGold.copy(alpha = if (highContrast) 0.72f else 0.38f),
            luxuryCardTop = if (spendingAlert == SpendingAlertSeverity.NORMAL) base.luxuryCardTop else alertCardTop,
            luxuryCardBottom = if (spendingAlert == SpendingAlertSeverity.NORMAL) base.luxuryCardBottom else alertCardBottom
        )
    }

    return base.copy(
        heroStart = heroStart,
        heroMid = heroMid,
        heroEnd = heroEnd,
        heroBorder = heroBorder,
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
        dockSurface = alertDockSurface,
        dockBorder = alertDockBorder,
        luxuryGold = scheme.primary,
        luxuryGoldSoft = scheme.primaryContainer,
        luxuryGoldBorder = scheme.primary.copy(alpha = 0.42f),
        luxuryCardTop = alertCardTop,
        luxuryCardBottom = alertCardBottom
    )
}

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 420),
        label = label
    )
    return animated
}

@Composable
fun MengidataTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    dynamicColorEnabled: Boolean = false,
    highContrastEnabled: Boolean = false,
    spendingAlert: SpendingAlertSeverity = SpendingAlertSeverity.NORMAL,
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
    // Spending Alert takes priority over Material You wallpaper colors so high spending warnings are always unmistakable
    val useDynamic = dynamicColorEnabled && dynamicSupported && spendingAlert == SpendingAlertSeverity.NORMAL

    val baseScheme = remember(isDark, useDynamic, spendingAlert) {
        when {
            spendingAlert != SpendingAlertSeverity.NORMAL -> schemeForSpendingAlert(isDark, spendingAlert)
            useDynamic && isDark -> dynamicDarkColorScheme(context)
            useDynamic && !isDark -> dynamicLightColorScheme(context)
            else -> schemeForSpendingAlert(isDark, SpendingAlertSeverity.NORMAL)
        }
    }

    val accessibleScheme = remember(baseScheme, isDark, highContrastEnabled) {
        ContrastAccessibility.enforceAccessibleColorScheme(
            scheme = baseScheme,
            isDark = isDark,
            highContrast = highContrastEnabled
        )
    }

    val animatedScheme = accessibleScheme.copy(
        primary = animateThemeColor(accessibleScheme.primary, "m3_primary"),
        primaryContainer = animateThemeColor(accessibleScheme.primaryContainer, "m3_primary_c"),
        onPrimaryContainer = animateThemeColor(accessibleScheme.onPrimaryContainer, "m3_on_primary_c"),
        background = animateThemeColor(accessibleScheme.background, "m3_bg"),
        onBackground = animateThemeColor(accessibleScheme.onBackground, "m3_on_bg"),
        surface = animateThemeColor(accessibleScheme.surface, "m3_surface"),
        onSurface = animateThemeColor(accessibleScheme.onSurface, "m3_on_surface"),
        surfaceVariant = animateThemeColor(accessibleScheme.surfaceVariant, "m3_surface_v"),
        onSurfaceVariant = animateThemeColor(accessibleScheme.onSurfaceVariant, "m3_on_surface_v"),
        surfaceContainerLow = animateThemeColor(accessibleScheme.surfaceContainerLow, "m3_c_low"),
        surfaceContainer = animateThemeColor(accessibleScheme.surfaceContainer, "m3_c"),
        surfaceContainerHigh = animateThemeColor(accessibleScheme.surfaceContainerHigh, "m3_c_high"),
        outline = animateThemeColor(accessibleScheme.outline, "m3_outline"),
        outlineVariant = animateThemeColor(accessibleScheme.outlineVariant, "m3_outline_v")
    )

    val rawExtended = remember(accessibleScheme, isDark, useDynamic, highContrastEnabled, spendingAlert) {
        deriveExtendedColors(
            scheme = accessibleScheme,
            isDark = isDark,
            dynamicColorActive = useDynamic,
            highContrast = highContrastEnabled,
            spendingAlert = spendingAlert
        )
    }
    val extended = rawExtended.copy(
        heroStart = animateThemeColor(rawExtended.heroStart, "ext_hero_start"),
        heroMid = animateThemeColor(rawExtended.heroMid, "ext_hero_mid"),
        heroEnd = animateThemeColor(rawExtended.heroEnd, "ext_hero_end"),
        heroBorder = animateThemeColor(rawExtended.heroBorder, "ext_hero_border"),
        cardBorder = animateThemeColor(rawExtended.cardBorder, "ext_card_border"),
        subtleSurface = animateThemeColor(rawExtended.subtleSurface, "ext_subtle"),
        glassHighlight = animateThemeColor(rawExtended.glassHighlight, "ext_glass"),
        dockSurface = animateThemeColor(rawExtended.dockSurface, "ext_dock"),
        dockBorder = animateThemeColor(rawExtended.dockBorder, "ext_dock_border"),
        luxuryGold = animateThemeColor(rawExtended.luxuryGold, "ext_lux_gold"),
        luxuryGoldSoft = animateThemeColor(rawExtended.luxuryGoldSoft, "ext_lux_gold_soft"),
        luxuryGoldBorder = animateThemeColor(rawExtended.luxuryGoldBorder, "ext_lux_gold_border"),
        luxuryCardTop = animateThemeColor(rawExtended.luxuryCardTop, "ext_lux_card_top"),
        luxuryCardBottom = animateThemeColor(rawExtended.luxuryCardBottom, "ext_lux_card_bottom")
    )

    val themeState = remember(
        themeMode,
        isDark,
        dynamicColorEnabled,
        dynamicSupported,
        highContrastEnabled,
        spendingAlert,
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
            spendingAlert = spendingAlert,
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
                window.decorView.setBackgroundColor(animatedScheme.background.toArgb())
            }
        }
    }

    CompositionLocalProvider(
        LocalMengiColors provides extended,
        LocalMengiThemeState provides themeState
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = MengiTypography,
            shapes = MengiShapes,
            content = content
        )
    }
}
