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

// Android 17 Material 3 Expressive Typography Pairing:
// Space Grotesk (geometric expressive display & figures) + DM Sans (crisp humanist UI body & labels)
val ExpressiveDisplayFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val ExpressiveBodyFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

// Android 17 Luxury Matte Jet Black · Smoke Grey · Cherry Red Accent Palette (WCAG AA/AAA Verified)
// Light Mode: Cool Smoke-Mist Canvas (#F3F4F7) & Pure White Cards with Jet Black ink and layered Smoke Grey
private val M3LightCanvas = Color(0xFFF3F4F7)          // Refined Smoke-Mist Canvas for Crisp Card Separation
private val M3LightSurface = Color(0xFFFFFFFF)         // Pure Crisp White Card Surface
private val M3LightContainerLow = Color(0xFFECEEF3)    // Light Smoke Grey Container Low
private val M3LightContainer = Color(0xFFE3E6ED)       // Smoke Grey Container
private val M3LightContainerHigh = Color(0xFFD8DCE5)   // Elevated Smoke Grey Container
private val M3LightContainerHighest = Color(0xFFCBD0DC)
private val M3LightOutline = Color(0xFF525866)         // Matte Smoke Grey Outline
private val M3LightOutlineVariant = Color(0xFFD5D9E2)  // Crisp Architectural Hairline Border

// Dark Mode: Deep Obsidian Jet Black (#08080A) & Carbon Jet Cards (#111216)
// Paired with precision-stepped Smoke Grey surfaces and crisp Silver-Smoke ink
private val M3DarkCanvas = Color(0xFF08080A)           // Deep True Jet Black Canvas
private val M3DarkSurface = Color(0xFF111216)          // Carbon Obsidian Card Surface
private val M3DarkContainerLow = Color(0xFF16181E)     // Dark Smoke Grey Container Low
private val M3DarkContainer = Color(0xFF1D2028)        // Smoke Grey Container
private val M3DarkContainerHigh = Color(0xFF262A34)    // Elevated Smoke Grey Container
private val M3DarkContainerHighest = Color(0xFF323744) // Highest Smoke Grey Container
private val M3DarkOutline = Color(0xFF555B6A)          // Matte Smoke Grey Outline
private val M3DarkOutlineVariant = Color(0xFF242832)   // Subtle Precision Smoke Hairline Border

private val InkDark = Color(0xFF0A0B0E)                // True Jet Black Ink on Light
private val InkMutedLight = Color(0xFF454A57)          // Smoke Charcoal Secondary Text
private val InkSnow = Color(0xFFF3F4F6)                // Crisp Platinum-White Text
private val InkMutedDark = Color(0xFFA4AAB7)           // Silver Smoke Grey Secondary Text

private val PinePrimaryLight = Color(0xFF353A46)       // Deep Matte Smoke Charcoal Primary on Light
private val PineContainerLight = Color(0xFFE4E7EE)     // Soft Smoke Grey Pill Container
private val PineOnContainerLight = Color(0xFF0E1015)   // Jet Black Ink on Smoke Container

private val PinePrimaryDark = Color(0xFFB0B6C4)        // Brushed Silver-Smoke Primary on Jet Black
private val PineOnPrimaryDark = Color(0xFF08080A)      // True Jet Black Ink on Silver-Smoke
private val PineContainerDark = Color(0xFF2E323E)      // Elevated Smoke Grey Active Pill
private val PineOnContainerDark = Color(0xFFF3F4F6)    // Crisp Smoke-White on Active Pill

private val SlateSecondaryLight = Color(0xFF22252E)    // Deep Jet-Smoke Secondary
private val SlateContainerLight = Color(0xFFE8EAF0)    // Smoke Grey Secondary Pill
private val SlateOnContainerLight = Color(0xFF0E1015)
private val SlateSecondaryDark = Color(0xFF989EAE)     // Matte Smoke Secondary
private val SlateOnSecondaryDark = Color(0xFF0A0B0E)
private val SlateContainerDark = Color(0xFF232730)     // Smoke Grey Secondary Container
private val SlateOnContainerDark = Color(0xFFECEEF2)

private val ClayTertiaryLight = Color(0xFF4C5261)      // Mid Matte Smoke Grey Accent
private val ClayContainerLight = Color(0xFFECEEF3)
private val ClayOnContainerLight = Color(0xFF12141A)

private val ClayTertiaryDark = Color(0xFFC4C9D6)       // Soft Platinum Smoke Accent
private val ClayOnTertiaryDark = Color(0xFF0C0E12)
private val ClayContainerDark = Color(0xFF2A2E39)      // Smoked Slate Container
private val ClayOnContainerDark = Color(0xFFECEEF2)

private val OchreWarningLight = Color(0xFF8A4B0F)
private val OchreWarningSoftLight = Color(0xFFFCF2E4)
private val OchreWarningDark = Color(0xFFE0A96D)       // Smoked Amber Warning
private val OchreWarningSoftDark = Color(0xFF2A2117)

// Semantic Ledger Tokens harmonized with Jet Black, Smoke Grey & Cherry Red
private val SageIncomeLight = Color(0xFF1D354B)        // Deep Smoke-Steel Income on Light
private val SageIncomeSoftLight = Color(0xFFE8EEF4)
private val SageIncomeDark = Color(0xFF9FBBD8)         // Cool Platinum-Smoke Income on Jet Black
private val SageIncomeSoftDark = Color(0xFF18202A)

private val TerraExpenseLight = Color(0xFFC41438)      // Jewel Cherry Red Expense on Light
private val TerraExpenseSoftLight = Color(0xFFFCEBEF)
private val TerraExpenseDark = Color(0xFFFB5A77)       // Crisp Neon Cherry Red Expense on Jet Black
private val TerraExpenseSoftDark = Color(0xFF2B131A)

private val MatteSavingsLight = Color(0xFF3D3456)      // Smoked Indigo Savings on Light
private val MatteSavingsSoftLight = Color(0xFFEDEAF5)
private val MatteSavingsDark = Color(0xFFBAB1D8)       // Muted Platinum-Lavender Savings on Jet Black
private val MatteSavingsSoftDark = Color(0xFF201D2A)

@Stable
data class MengiThemeState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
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
    heroStart = Color(0xFF090A0D),
    heroMid = Color(0xFF151820),
    heroEnd = Color(0xFF262A34),
    heroAccentGlow = Color(0xFF444A58),
    heroGoldGlow = Color(0xFF2A2E38),
    lime = Color(0xFFE6E9F0),
    limeSoft = PineContainerLight,
    limeInk = InkDark,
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
    dockBorder = Color(0xFFD2D6E0)
)

private val DarkExtendedColors = MengiExtendedColors(
    isDark = true,
    heroStart = Color(0xFF070709),
    heroMid = Color(0xFF13151B),
    heroEnd = Color(0xFF232731),
    heroAccentGlow = Color(0xFF3E4452),
    heroGoldGlow = Color(0xFF2A2E39),
    lime = Color(0xFFB8BECA),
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
    dockSurface = Color(0xFF101116),
    dockBorder = Color(0xFF262A34)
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
    surfaceVariant = M3LightContainerHigh,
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
    onErrorContainer = Color(0xFF4D121A)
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
    surfaceVariant = M3DarkContainerHigh,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color(0xFF060608),
    surfaceContainerLow = M3DarkContainerLow,
    surfaceContainer = M3DarkContainer,
    surfaceContainerHigh = M3DarkContainerHigh,
    surfaceContainerHighest = M3DarkContainerHighest,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = Color(0xFFF45B74),
    onError = Color(0xFF29070E),
    errorContainer = Color(0xFF3B121B),
    onErrorContainer = Color(0xFFFFDCE2)
)

val MengiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 37.sp,
        lineHeight = 43.sp,
        letterSpacing = (-1.1).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.75).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ExpressiveDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 17.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp
    )
)

// Android 17 Material 3 Expressive Shape Tokens
val MengiShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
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
