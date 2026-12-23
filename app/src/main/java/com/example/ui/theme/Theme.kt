package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlHamLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = PureWhite,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = EmeraldPrimaryDark,
    secondary = EmeraldAccent,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldSoftTint,
    onSecondaryContainer = EmeraldPrimaryDark,
    tertiary = GoldNib,
    onTertiary = PureWhite,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberText,
    background = PureWhite,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SurfaceSubtle,
    surfaceContainer = SurfaceVariantTint,
    outline = HairlineStrong,
    outlineVariant = HairlineBorder,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorRed
)

val AlHamShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AlHamNibrasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlHamLightColorScheme,
        typography = AlHamTypography,
        shapes = AlHamShapes,
        content = content
    )
}
