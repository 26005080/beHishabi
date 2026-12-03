package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor

@Immutable
data class FinanceColors(
    val income: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color
)

val LocalFinanceColors = staticCompositionLocalOf {
    FinanceColors(
        income = IncomeGreenLight,
        incomeContainer = IncomeGreenContainerLight,
        onIncomeContainer = OnIncomeGreenContainerLight,
        expense = ExpenseRedLight,
        expenseContainer = ExpenseRedContainerLight,
        onExpenseContainer = OnExpenseRedContainerLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    error = ExpenseRedLight,
    onError = Color.White,
    errorContainer = ExpenseRedContainerLight,
    onErrorContainer = OnExpenseRedContainerLight,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldPrimaryContainer,
    onPrimaryContainer = DarkEmeraldOnPrimaryContainer,
    secondary = DarkSlateSecondary,
    onSecondary = DarkSlateOnSecondary,
    secondaryContainer = DarkSlateSecondaryContainer,
    onSecondaryContainer = DarkSlateOnSecondaryContainer,
    tertiary = DarkAmberTertiary,
    onTertiary = DarkAmberOnTertiary,
    tertiaryContainer = DarkAmberTertiaryContainer,
    onTertiaryContainer = DarkAmberOnTertiaryContainer,
    error = ExpenseRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ExpenseRedContainerDark,
    onErrorContainer = OnExpenseRedContainerDark,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val OceanLightColorScheme = LightColorScheme.copy(
    primary = OceanPrimary,
    onPrimary = OceanOnPrimary,
    primaryContainer = OceanPrimaryContainer,
    onPrimaryContainer = OceanOnPrimaryContainer,
    background = OceanBackground,
    surfaceVariant = OceanSurfaceVariant
)

private val OceanDarkColorScheme = DarkColorScheme.copy(
    primary = DarkOceanPrimary,
    onPrimary = DarkOceanOnPrimary,
    primaryContainer = DarkOceanPrimaryContainer,
    onPrimaryContainer = DarkOceanOnPrimaryContainer,
    background = DarkOceanBackground,
    surface = DarkOceanSurface,
    surfaceVariant = DarkOceanSurfaceVariant
)

private val IndigoLightColorScheme = LightColorScheme.copy(
    primary = IndigoPrimary,
    onPrimary = IndigoOnPrimary,
    primaryContainer = IndigoPrimaryContainer,
    onPrimaryContainer = IndigoOnPrimaryContainer,
    background = IndigoBackground,
    surfaceVariant = IndigoSurfaceVariant
)

private val IndigoDarkColorScheme = DarkColorScheme.copy(
    primary = DarkIndigoPrimary,
    onPrimary = DarkIndigoOnPrimary,
    primaryContainer = DarkIndigoPrimaryContainer,
    onPrimaryContainer = DarkIndigoOnPrimaryContainer,
    background = DarkIndigoBackground,
    surface = DarkIndigoSurface,
    surfaceVariant = DarkIndigoSurfaceVariant
)

private val AmberLightColorScheme = LightColorScheme.copy(
    primary = AmberSunsetPrimary,
    onPrimary = AmberSunsetOnPrimary,
    primaryContainer = AmberSunsetPrimaryContainer,
    onPrimaryContainer = AmberSunsetOnPrimaryContainer,
    background = AmberSunsetBackground,
    surfaceVariant = AmberSunsetSurfaceVariant
)

private val AmberDarkColorScheme = DarkColorScheme.copy(
    primary = DarkAmberSunsetPrimary,
    onPrimary = DarkAmberSunsetOnPrimary,
    primaryContainer = DarkAmberSunsetPrimaryContainer,
    onPrimaryContainer = DarkAmberSunsetOnPrimaryContainer,
    background = DarkAmberSunsetBackground,
    surface = DarkAmberSunsetSurface,
    surfaceVariant = DarkAmberSunsetSurfaceVariant
)

private val PlumLightColorScheme = LightColorScheme.copy(
    primary = PlumPrimary,
    onPrimary = PlumOnPrimary,
    primaryContainer = PlumPrimaryContainer,
    onPrimaryContainer = PlumOnPrimaryContainer,
    background = PlumBackground,
    surfaceVariant = PlumSurfaceVariant
)

private val PlumDarkColorScheme = DarkColorScheme.copy(
    primary = DarkPlumPrimary,
    onPrimary = DarkPlumOnPrimary,
    primaryContainer = DarkPlumPrimaryContainer,
    onPrimaryContainer = DarkPlumOnPrimaryContainer,
    background = DarkPlumBackground,
    surface = DarkPlumSurface,
    surfaceVariant = DarkPlumSurfaceVariant
)

private val BeHisabiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object BeHisabiThemeExtras {
    val financeColors: FinanceColors
        @Composable
        get() = LocalFinanceColors.current

    val strings: AppStrings
        @Composable
        get() = LocalAppStrings.current
}

@Composable
fun BeHisabiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorTheme: AppColorTheme = AppColorTheme.EMERALD,
    language: AppLanguage = AppLanguage.BENGALI,
    content: @Composable () -> Unit
) {
    val colorScheme = when (colorTheme) {
        AppColorTheme.EMERALD -> if (darkTheme) DarkColorScheme else LightColorScheme
        AppColorTheme.OCEAN_BLUE -> if (darkTheme) OceanDarkColorScheme else OceanLightColorScheme
        AppColorTheme.INDIGO -> if (darkTheme) IndigoDarkColorScheme else IndigoLightColorScheme
        AppColorTheme.AMBER_SUNSET -> if (darkTheme) AmberDarkColorScheme else AmberLightColorScheme
        AppColorTheme.PLUM_VIOLET -> if (darkTheme) PlumDarkColorScheme else PlumLightColorScheme
    }

    val financeColors = if (darkTheme) {
        FinanceColors(
            income = IncomeGreenDark,
            incomeContainer = IncomeGreenContainerDark,
            onIncomeContainer = OnIncomeGreenContainerDark,
            expense = ExpenseRedDark,
            expenseContainer = ExpenseRedContainerDark,
            onExpenseContainer = OnExpenseRedContainerDark
        )
    } else {
        FinanceColors(
            income = IncomeGreenLight,
            incomeContainer = IncomeGreenContainerLight,
            onIncomeContainer = OnIncomeGreenContainerLight,
            expense = ExpenseRedLight,
            expenseContainer = ExpenseRedContainerLight,
            onExpenseContainer = OnExpenseRedContainerLight
        )
    }

    val appStrings = stringsFor(language)

    CompositionLocalProvider(
        LocalFinanceColors provides financeColors,
        LocalAppStrings provides appStrings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BeHisabiTypography,
            shapes = BeHisabiShapes,
            content = content
        )
    }
}
