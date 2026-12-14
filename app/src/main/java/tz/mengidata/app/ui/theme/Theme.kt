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

// ReUI Typography Pairing:
// Inter (--font-sans: crisp geometric UI & headlines) + JetBrains Mono (--font-mono: tabular figures & codes)
val ReUiSansFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val ReUiMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

// Backwards-compatible aliases used across existing screens
val ExpressiveDisplayFamily = ReUiSansFamily
val ExpressiveBodyFamily = ReUiSansFamily

// ReUI Matte 60-30-10 Design System: 60% Jet Black · 30% Matte Smoke Grey · 10% Matte Cherry Red (zero glow/glare)
// Light Mode: Soft Smoke canvas (#F4F4F6), flat white cards (#FFFFFF), Jet Black ink (#0B0B0D), Smoke Grey chrome
private val M3LightCanvas = Color(0xFFF4F4F6)          // --background (Soft Light Smoke)
private val M3LightSurface = Color(0xFFFFFFFF)         // --card (Flat White)
private val M3LightContainerLow = Color(0xFFEEEFF2)    // --muted (Light Smoke)
private val M3LightContainer = Color(0xFFE5E7EC)       // --secondary (Smoke Grey tint)
private val M3LightContainerHigh = Color(0xFFD9DCE3)   // --accent (Smoke Grey)
private val M3LightContainerHighest = Color(0xFFCCCED6) // Smoke Grey High
private val M3LightOutline = Color(0xFF646873)         // --input (Smoke Grey)
private val M3LightOutlineVariant = Color(0xFFD8DAE0)  // --border (Hairline Smoke Grey)

// Dark Mode (Primary 60% Jet Black · 30% Smoke Grey · 10% Cherry Red):
private val M3DarkCanvas = Color(0xFF0A0A0C)           // --background (60% Matte Jet Black)
private val M3DarkSurface = Color(0xFF121215)          // --card (Matte Jet Black Elevated)
private val M3DarkContainerLow = Color(0xFF16171B)     // --muted low (Jet Black Low)
private val M3DarkContainer = Color(0xFF1E2026)        // --secondary (30% Matte Smoke Grey)
private val M3DarkContainerHigh = Color(0xFF262931)    // --accent (Smoke Grey Mid)
private val M3DarkContainerHighest = Color(0xFF30343E) // Smoke Grey High
private val M3DarkOutline = Color(0xFF6B707D)          // --input (Smoke Grey)
private val M3DarkOutlineVariant = Color(0xFF2C2F38)   // --border (Hairline Smoke Grey)

private val InkDark = Color(0xFF0B0B0D)                // --foreground (Jet Black)
private val InkMutedLight = Color(0xFF555863)          // --muted-foreground (Smoke Grey, WCAG AA+)
private val InkSnow = Color(0xFFF0F1F4)                // --foreground dark (Soft matte off-white)
private val InkMutedDark = Color(0xFF9EA3B0)           // --muted-foreground dark (Smoke Grey)

// 30% Matte Smoke Grey Primary UI Accent (Buttons, Active Tabs, Nav Dock, Badges — WCAG AA+ verified)
private val PinePrimaryLight = Color(0xFF424652)       // --primary (Matte Smoke Grey — 9.5:1 on white)
private val PineContainerLight = Color(0xFFE8EAEE)     // --primary-soft (Soft Smoke Grey)
private val PineOnContainerLight = Color(0xFF1D2027)   // Deep Smoke Ink

private val PinePrimaryDark = Color(0xFFB4B8C4)        // --primary dark (Matte Smoke Grey — 8.8:1 on #121215)
private val PineOnPrimaryDark = Color(0xFF0B0B0D)      // Jet Black ink on Matte Smoke Grey
private val PineContainerDark = Color(0xFF242730)      // Matte Smoke Grey Container
private val PineOnContainerDark = Color(0xFFECEEF3)    // Crisp Smoke Grey Foreground

// Complementary Smoke Grey Secondary Chrome
private val SlateSecondaryLight = Color(0xFF565A66)    // Matte Smoke Grey Mid
private val SlateContainerLight = Color(0xFFECEDF1)    // Light Smoke Grey container
private val SlateOnContainerLight = Color(0xFF1E2026)
private val SlateSecondaryDark = Color(0xFF969BA8)     // Matte Smoke Grey (Dark)
private val SlateOnSecondaryDark = Color(0xFF0B0B0D)   // Jet Black on Smoke Grey
private val SlateContainerDark = Color(0xFF1F2128)     // Dark Smoke Grey container
private val SlateOnContainerDark = Color(0xFFE6E8ED)

// 10% Matte Cherry Red Subtle Accent (Tertiary & Expense/Alert Highlight)
private val ClayTertiaryLight = Color(0xFF9E1B32)      // Matte Cherry Red (10% accent)
private val ClayContainerLight = Color(0xFFF7E7EA)
private val ClayOnContainerLight = Color(0xFF691020)

private val ClayTertiaryDark = Color(0xFFDC4F5F)       // Matte Cherry Red (10% accent Dark)
private val ClayOnTertiaryDark = Color(0xFF0B0B0D)
private val ClayContainerDark = Color(0xFF2B1117)
private val ClayOnContainerDark = Color(0xFFF3C6CC)

// Calm Matte Semantic Ledger Tokens (Jet Black 60% · Smoke Grey 30% · Cherry Red 10% — zero neon)
private val OchreWarningLight = Color(0xFF855E27)      // Matte Ochre
private val OchreWarningSoftLight = Color(0xFFF5F0E6)
private val OchreWarningDark = Color(0xFFC2A373)       // Matte Warm Sand
private val OchreWarningSoftDark = Color(0xFF241E15)

private val SageIncomeLight = Color(0xFF2D634E)        // Matte Muted Sage
private val SageIncomeSoftLight = Color(0xFFECF3F0)
private val SageIncomeDark = Color(0xFF78A38F)         // Matte Desaturated Sage
private val SageIncomeSoftDark = Color(0xFF16221D)

private val TerraExpenseLight = Color(0xFF9E1B32)      // Matte Cherry Red (--destructive / 10% accent)
private val TerraExpenseSoftLight = Color(0xFFF7E7EA)
private val TerraExpenseDark = Color(0xFFDC4F5F)       // Matte Cherry Red (Dark)
private val TerraExpenseSoftDark = Color(0xFF2B1117)

private val MatteSavingsLight = Color(0xFF4C515E)      // Matte Smoke Grey
private val MatteSavingsSoftLight = Color(0xFFECEEF2)
private val MatteSavingsDark = Color(0xFF9BA1AE)       // Matte Smoke Grey
private val MatteSavingsSoftDark = Color(0xFF1C1F26)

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
    heroStart = Color(0xFF0B0B0D),           // 60% Matte Jet Black executive hero card (flat, zero glow)
    heroMid = Color(0xFF121317),
    heroEnd = Color(0xFF181A20),
    heroAccentGlow = Color.Transparent,
    heroGoldGlow = Color.Transparent,
    lime = Color(0xFFB4B8C4),                // 30% Matte Smoke Grey chart highlight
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
    heroStart = Color(0xFF0B0B0D),           // 60% Matte Jet Black hero card (flat, zero glow)
    heroMid = Color(0xFF111216),
    heroEnd = Color(0xFF17191F),
    heroAccentGlow = Color.Transparent,
    heroGoldGlow = Color.Transparent,
    lime = Color(0xFFB4B8C4),                // 30% Matte Smoke Grey chart highlight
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
    dockSurface = Color(0xFF0F1013),         // Matte Jet Black dock
    dockBorder = M3DarkOutlineVariant        // Matte Smoke Grey hairline dock border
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
    onErrorContainer = Color(0xFF691020)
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
    surfaceContainerLowest = Color(0xFF09090B),
    surfaceContainerLow = M3DarkContainerLow,
    surfaceContainer = M3DarkContainer,
    surfaceContainerHigh = M3DarkContainerHigh,
    surfaceContainerHighest = M3DarkContainerHighest,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = TerraExpenseDark,
    onError = Color(0xFF0B0B0D),
    errorContainer = Color(0xFF2B1117),
    onErrorContainer = Color(0xFFF3C6CC)
)

// ReUI Precision Inter Typography Scale (Tailwind/shadcn crisp hierarchy)
val MengiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.9).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ReUiSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.35.sp
    )
)

// ReUI Structured Shape Tokens (rounded-sm 6dp · rounded-md 8dp · rounded-lg 10dp · rounded-xl 14dp · rounded-2xl 16dp)
val MengiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(16.dp)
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
