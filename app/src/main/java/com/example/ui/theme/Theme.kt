package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SacredDarkColorScheme = darkColorScheme(
    primary = ClayPrimaryDark,
    onPrimary = OnClayDark,
    primaryContainer = ClayContainerDark,
    onPrimaryContainer = OnClayContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = OnSageDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = TurquoiseTertiaryDark,
    onTertiary = OnTurquoiseDark,
    tertiaryContainer = TurquoiseContainerDark,
    onTertiaryContainer = OnTurquoiseContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = OnObsidianDark,
    surface = BarkSurfaceDark,
    onSurface = OnObsidianDark,
    surfaceVariant = BarkSurfaceVariantDark,
    onSurfaceVariant = OnBarkVariantDark,
    outline = BarkOutlineDark,
    outlineVariant = BarkOutlineVariantDark,
)

private val SacredLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = OnSage,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = TurquoiseTertiary,
    onTertiary = OnTurquoise,
    tertiaryContainer = TurquoiseContainer,
    onTertiaryContainer = OnTurquoiseContainer,
    background = ParchmentBackground,
    onBackground = OnParchment,
    surface = SandstoneSurface,
    onSurface = OnParchment,
    surfaceVariant = SandstoneSurfaceVariant,
    onSurfaceVariant = OnSandstoneVariant,
    outline = SandstoneOutline,
    outlineVariant = SandstoneOutlineVariant,
)

private val SacredShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SacredEarthTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SacredDarkColorScheme else SacredLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SacredTypography,
        shapes = SacredShapes,
        content = content,
    )
}
