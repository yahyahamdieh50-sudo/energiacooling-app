package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val EnergiaLightColorScheme = lightColorScheme(
    primary = EnergiaBabyBlue,
    onPrimary = EnergiaWhite,
    primaryContainer = EnergiaBabyBlueContainer,
    onPrimaryContainer = EnergiaNavy,
    secondary = EnergiaOrange,
    onSecondary = EnergiaWhite,
    secondaryContainer = EnergiaOrangeContainer,
    onSecondaryContainer = EnergiaNavy,
    tertiary = EnergiaNavyVariant,
    onTertiary = EnergiaWhite,
    tertiaryContainer = EnergiaSurfaceVariant,
    onTertiaryContainer = EnergiaNavy,
    background = EnergiaCoolingIce,
    onBackground = EnergiaNavy,
    surface = EnergiaWhite,
    onSurface = EnergiaNavy,
    surfaceVariant = EnergiaSurfaceVariant,
    onSurfaceVariant = EnergiaSlate,
    outline = EnergiaMutedSlate,
    outlineVariant = EnergiaBorder,
    error = StatusErrorRed,
    onError = EnergiaWhite,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusErrorRed
)

val EnergiaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun EnergiaCoolingTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = EnergiaLightColorScheme,
            typography = buildEnergiaTypography(isArabic),
            shapes = EnergiaShapes,
            content = content
        )
    }
}
