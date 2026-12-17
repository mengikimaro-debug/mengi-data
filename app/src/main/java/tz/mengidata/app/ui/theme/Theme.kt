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
// Register each static Regular (.ttf) once at FontWeight.Normal so Android/Compose
// FontSynthesis.All renders genuine crisp SemiBold/Bold/ExtraBold strokes instead of thin 400 weight.
val ExpressiveDisplayFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal)
)

val ExpressiveBodyFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

val ReUiSansFamily = ExpressiveBodyFamily
val ReUiMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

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

// Dark Mode -> Crisp Midnight Obsidian Canvas + Elevated Midnight Slate Cards + Luminous Pearl Primary + Cherry Red Edge
private val M3DarkCanvas = Color(0xFF070A10)           // Deep Midnight Obsidian Canvas
private val M3DarkSurface = Color(0xFF111622)          // Crisp Elevated Midnight Card
private val M3DarkContainerLow = Color(0xFF171E2E)     // Recessed Cool Slate Surface
private val M3DarkContainer = Color(0xFF1E273B)        // Defined Interactive Slate Container
private val M3DarkContainerHigh = Color(0xFF26314A)    // Elevated Interactive Container
private val M3DarkContainerHighest = Color(0xFF313F5E) // Emphasized Slate Container
private val M3DarkOutline = Color(0xFF7A869F)          // Sharp Cool Slate Outline
private val M3DarkOutlineVariant = Color(0xFF273147)   // Crisp Card Hairline Border

private val InkDark = Color(0xFF0A0F1A)                // Ultra-Crisp Midnight Ink (18.5:1 on white)
private val InkMutedLight = Color(0xFF424B5E)          // High-Contrast Slate Muted (8.1:1 WCAG AAA)
private val InkSnow = Color(0xFFF8FAFC)                // Ultra-Crisp Ice White Ink (17.5:1 on card)
private val InkMutedDark = Color(0xFFA7B3C9)           // High-Contrast Cool Slate Muted (8.4:1 WCAG AAA)

// Primary UI Chrome (Buttons, Active Tabs, Floating Dock)
private val PinePrimaryLight = Color(0xFF161C2B)       // Deep Executive Obsidian Slate (16.5:1 on white)
private val PineContainerLight = Color(0xFFE6ECF6)     // Crisp Ice-Slate Active Container
private val PineOnContainerLight = Color(0xFF0D1321)   // Deep Midnight Ink

private val PinePrimaryDark = Color(0xFFF1F5FB)        // Luminous Pearl White Primary (16.2:1 on dark card)
private val PineOnPrimaryDark = Color(0xFF0A0F1A)      // Ultra-Crisp Midnight Ink on Pearl White
private val PineContainerDark = Color(0xFF1D273B)      // Crisp Midnight Slate Active Container
private val PineOnContainerDark = Color(0xFFF4F7FC)    // Crisp Ice White Foreground

// Complementary Secondary Chrome
private val SlateSecondaryLight = Color(0xFF3E485C)
private val SlateContainerLight = Color(0xFFE8EDF5)
private val SlateOnContainerLight = Color(0xFF121826)
private val SlateSecondaryDark = Color(0xFF94A3BC)
private val SlateOnSecondaryDark = Color(0xFF0A0F1A)
private val SlateContainerDark = Color(0xFF192233)
private val SlateOnContainerDark = Color(0xFFEAF0FA)

// Cherry Red Accent (Tertiary & Edge Backlight)
private val ClayTertiaryLight = Color(0xFFC81D3E)      // Signature Cherry Red
private val ClayContainerLight = Color(0xFFFDECEF)
private val ClayOnContainerLight = Color(0xFF841028)

private val ClayTertiaryDark = Color(0xFFFF4D6D)       // Luminous Cherry Red Dark
private val ClayOnTertiaryDark = Color(0xFF140408)
private val ClayContainerDark = Color(0xFF35121D)
private val ClayOnContainerDark = Color(0xFFFFCCD6)

// Semantic Ledger Tokens (Clear, Vivid, WCAG AA+/AAA)
private val OchreWarningLight = Color(0xFF9A5B13)
private val OchreWarningSoftLight = Color(0xFFFEF3E2)
private val OchreWarningDark = Color(0xFFF5B74F)
private val OchreWarningSoftDark = Color(0xFF2D210E)

private val SageIncomeLight = Color(0xFF0E7450)
private val SageIncomeSoftLight = Color(0xFFE6F6EF)
private val SageIncomeDark = Color(0xFF34D399)
private val SageIncomeSoftDark = Color(0xFF0E2920)

private val TerraExpenseLight = Color(0xFFC21B3A)      // Crisp Cherry Red Expense/Alert
private val TerraExpenseSoftLight = Color(0xFFFDECEF)
private val TerraExpenseDark = Color(0xFFFB5370)
private val TerraExpenseSoftDark = Color(0xFF33121C)

private val MatteSavingsLight = Color(0xFF2B4C7E)
private val MatteSavingsSoftLight = Color(0xFFEAF0FA)
private val MatteSavingsDark = Color(0xFF6BA6FF)
private val MatteSavingsSoftDark = Color(0xFF11223D)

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
    heroStart = Color(0xFF121723),           // Executive Midnight Slate Hero Surface
    heroMid = Color(0xFF1A2233),
    heroEnd = Color(0xFF232D42),
    heroAccentGlow = Color(0xFFE11D48).copy(alpha = 0.24f), // Serene Cherry Red Ambient Edge
    heroGoldGlow = Color(0xFF8C96AD).copy(alpha = 0.14f),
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
    dockBorder = Color(0xFFD2DAE6)
)

private val DarkExtendedColors = MengiExtendedColors(
    isDark = true,
    heroStart = Color(0xFF0D121D),           // Executive Midnight Slate Hero Surface
    heroMid = Color(0xFF151E30),
    heroEnd = Color(0xFF1F2B42),
    heroAccentGlow = Color(0xFFE11D48).copy(alpha = 0.28f), // Serene Cherry Red Ambient Edge
    heroGoldGlow = Color(0xFF8C96AD).copy(alpha = 0.16f),
    lime = Color(0xFFE2E8F4),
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
    dockSurface = Color(0xFF121826),         // Solid Elevated Midnight Capsule Dock
    dockBorder = Color(0xFF2B3750)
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
    surfaceVariant = M3DarkContainerLow,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color(0xFF070A10),
    surfaceContainerLow = M3DarkContainerLow,
    surfaceContainer = M3DarkContainer,
    surfaceContainerHigh = M3DarkContainerHigh,
    surfaceContainerHighest = M3DarkContainerHighest,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = TerraExpenseDark,
    onError = Color(0xFF0A0F1A),
    errorContainer = TerraExpenseSoftDark,
    onErrorContainer = Color(0xFFFFD6DF)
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
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.5.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.5.sp,
        lineHeight = 22.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 20.5.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 18.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ExpressiveBodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.5.sp,
        letterSpacing = 0.25.sp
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
