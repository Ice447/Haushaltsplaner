package de.haushaltsplaner.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import de.haushaltsplaner.app.data.model.AppColorPalette
import de.haushaltsplaner.app.data.model.AppCurrency

@Immutable
data class AppSemanticColors(
    val income: Color,
    val expense: Color,
    val budgetAmber: Color,
    val budgetRed: Color
)

private val LightSemanticColors = AppSemanticColors(
    income = IncomeGreen,
    expense = ExpenseCoral,
    budgetAmber = BudgetAmber,
    budgetRed = BudgetRed
)

private val DarkSemanticColors = AppSemanticColors(
    income = IncomeGreenDark,
    expense = ExpenseCoralDark,
    budgetAmber = BudgetAmberDark,
    budgetRed = BudgetRedDark
)

val LocalAppSemanticColors = staticCompositionLocalOf { LightSemanticColors }
val LocalAppCurrency = compositionLocalOf { AppCurrency.EUR }

private fun buildLightScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    background = GLightBackground,
    onBackground = GLightOnSurface,
    surface = GLightSurface,
    onSurface = GLightOnSurface,
    surfaceVariant = GLightSurfaceHigh,
    onSurfaceVariant = GLightOnSurfaceVariant,
    outline = GLightOutline,
    outlineVariant = GLightOutlineVariant,
    surfaceContainerLowest = GLightSurfaceLowest,
    surfaceContainerLow = GLightSurfaceLow,
    surfaceContainer = GLightSurfaceContainer,
    surfaceContainerHigh = GLightSurfaceHigh,
    surfaceContainerHighest = GLightSurfaceHighest
)

private fun buildDarkScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color(0xFF102027),
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    background = GDarkBackground,
    onBackground = GDarkOnSurface,
    surface = GDarkSurface,
    onSurface = GDarkOnSurface,
    surfaceVariant = GDarkSurfaceHigh,
    onSurfaceVariant = GDarkOnSurfaceVariant,
    outline = GDarkOutline,
    outlineVariant = GDarkOutlineVariant,
    surfaceContainerLowest = GDarkSurfaceLowest,
    surfaceContainerLow = GDarkSurfaceLow,
    surfaceContainer = GDarkSurfaceContainer,
    surfaceContainerHigh = GDarkSurfaceHigh,
    surfaceContainerHighest = GDarkSurfaceHighest
)

private fun lightSchemeFor(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.GOOGLE_BLUE -> buildLightScheme(
        primary = GoogleBluePrimaryLight,
        onPrimary = GoogleBlueOnPrimaryLight,
        primaryContainer = GoogleBlueContainerLight,
        onPrimaryContainer = GoogleBlueOnContainerLight,
        secondary = GoogleBlueSecondaryLight,
        secondaryContainer = GoogleBlueSecondaryContainerLight,
        onSecondaryContainer = GoogleBlueOnSecondaryContainerLight
    )
    AppColorPalette.EMERALD -> buildLightScheme(
        primary = EmeraldPrimaryLight,
        onPrimary = EmeraldOnPrimaryLight,
        primaryContainer = EmeraldContainerLight,
        onPrimaryContainer = EmeraldOnContainerLight,
        secondary = EmeraldSecondaryLight,
        secondaryContainer = EmeraldSecondaryContainerLight,
        onSecondaryContainer = EmeraldOnSecondaryContainerLight
    )
    AppColorPalette.KEEP_AMBER -> buildLightScheme(
        primary = AmberPrimaryLight,
        onPrimary = AmberOnPrimaryLight,
        primaryContainer = AmberContainerLight,
        onPrimaryContainer = AmberOnContainerLight,
        secondary = AmberSecondaryLight,
        secondaryContainer = AmberSecondaryContainerLight,
        onSecondaryContainer = AmberOnSecondaryContainerLight
    )
    AppColorPalette.LAVENDER -> buildLightScheme(
        primary = LavenderPrimaryLight,
        onPrimary = LavenderOnPrimaryLight,
        primaryContainer = LavenderContainerLight,
        onPrimaryContainer = LavenderOnContainerLight,
        secondary = LavenderSecondaryLight,
        secondaryContainer = LavenderSecondaryContainerLight,
        onSecondaryContainer = LavenderOnSecondaryContainerLight
    )
    AppColorPalette.TERRACOTTA -> buildLightScheme(
        primary = TerracottaPrimaryLight,
        onPrimary = TerracottaOnPrimaryLight,
        primaryContainer = TerracottaContainerLight,
        onPrimaryContainer = TerracottaOnContainerLight,
        secondary = TerracottaSecondaryLight,
        secondaryContainer = TerracottaSecondaryContainerLight,
        onSecondaryContainer = TerracottaOnSecondaryContainerLight
    )
    AppColorPalette.OCEAN -> buildLightScheme(
        primary = OceanPrimaryLight,
        onPrimary = OceanOnPrimaryLight,
        primaryContainer = OceanContainerLight,
        onPrimaryContainer = OceanOnContainerLight,
        secondary = OceanSecondaryLight,
        secondaryContainer = OceanSecondaryContainerLight,
        onSecondaryContainer = OceanOnSecondaryContainerLight
    )
}

private fun darkSchemeFor(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.GOOGLE_BLUE -> buildDarkScheme(
        primary = GoogleBluePrimaryDark,
        onPrimary = GoogleBlueOnPrimaryDark,
        primaryContainer = GoogleBlueContainerDark,
        onPrimaryContainer = GoogleBlueOnContainerDark,
        secondary = GoogleBlueSecondaryDark,
        secondaryContainer = GoogleBlueSecondaryContainerDark,
        onSecondaryContainer = GoogleBlueOnSecondaryContainerDark
    )
    AppColorPalette.EMERALD -> buildDarkScheme(
        primary = EmeraldPrimaryDark,
        onPrimary = EmeraldOnPrimaryDark,
        primaryContainer = EmeraldContainerDark,
        onPrimaryContainer = EmeraldOnContainerDark,
        secondary = EmeraldSecondaryDark,
        secondaryContainer = EmeraldSecondaryContainerDark,
        onSecondaryContainer = EmeraldOnSecondaryContainerDark
    )
    AppColorPalette.KEEP_AMBER -> buildDarkScheme(
        primary = AmberPrimaryDark,
        onPrimary = AmberOnPrimaryDark,
        primaryContainer = AmberContainerDark,
        onPrimaryContainer = AmberOnContainerDark,
        secondary = AmberSecondaryDark,
        secondaryContainer = AmberSecondaryContainerDark,
        onSecondaryContainer = AmberOnSecondaryContainerDark
    )
    AppColorPalette.LAVENDER -> buildDarkScheme(
        primary = LavenderPrimaryDark,
        onPrimary = LavenderOnPrimaryDark,
        primaryContainer = LavenderContainerDark,
        onPrimaryContainer = LavenderOnContainerDark,
        secondary = LavenderSecondaryDark,
        secondaryContainer = LavenderSecondaryContainerDark,
        onSecondaryContainer = LavenderOnSecondaryContainerDark
    )
    AppColorPalette.TERRACOTTA -> buildDarkScheme(
        primary = TerracottaPrimaryDark,
        onPrimary = TerracottaOnPrimaryDark,
        primaryContainer = TerracottaContainerDark,
        onPrimaryContainer = TerracottaOnContainerDark,
        secondary = TerracottaSecondaryDark,
        secondaryContainer = TerracottaSecondaryContainerDark,
        onSecondaryContainer = TerracottaOnSecondaryContainerDark
    )
    AppColorPalette.OCEAN -> buildDarkScheme(
        primary = OceanPrimaryDark,
        onPrimary = OceanOnPrimaryDark,
        primaryContainer = OceanContainerDark,
        onPrimaryContainer = OceanOnContainerDark,
        secondary = OceanSecondaryDark,
        secondaryContainer = OceanSecondaryContainerDark,
        onSecondaryContainer = OceanOnSecondaryContainerDark
    )
}

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun HaushaltsplanerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    colorPalette: AppColorPalette = AppColorPalette.GOOGLE_BLUE,
    amoledDark: Boolean = false,
    currency: AppCurrency = AppCurrency.EUR,
    content: @Composable () -> Unit
) {
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkSchemeFor(colorPalette)
        else -> lightSchemeFor(colorPalette)
    }

    val colorScheme = if (darkTheme && amoledDark) {
        baseScheme.copy(
            background = AmoledBlack,
            surface = AmoledBlack,
            surfaceContainerLowest = AmoledBlack,
            surfaceContainerLow = AmoledSurfaceLow,
            surfaceContainer = AmoledSurfaceContainer,
            surfaceContainerHigh = AmoledSurfaceHigh,
            surfaceContainerHighest = AmoledSurfaceHighest
        )
    } else {
        baseScheme
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalAppSemanticColors provides semanticColors,
        LocalAppCurrency provides currency
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
