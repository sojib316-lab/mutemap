package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemePreference

private val MuteMapDarkColorScheme = darkColorScheme(
    primary = ElectricBlueBright,
    onPrimary = Color.White,
    primaryContainer = DeepBlueContainer,
    onPrimaryContainer = CyanGlow,
    secondary = CyanGlow,
    onSecondary = DeepNavy,
    secondaryContainer = NavyElevated,
    onSecondaryContainer = CrispWhite,
    tertiary = IndigoSilent,
    onTertiary = Color.White,
    tertiaryContainer = IndigoContainerDark,
    onTertiaryContainer = IndigoContainerLight,
    background = DeepNavy,
    onBackground = CrispWhite,
    surface = NavySurface,
    onSurface = CrispWhite,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = MutedSlate,
    outline = NavyBorder,
    outlineVariant = Color(0xFF1B2B52),
    error = RoseAlert,
    onError = Color.White,
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseContainerLight
)

private val MuteMapLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = DeepNavy,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = IceSurfaceVariant,
    onSecondaryContainer = NavyInk,
    tertiary = IndigoSilent,
    onTertiary = Color.White,
    tertiaryContainer = IndigoContainerLight,
    onTertiaryContainer = IndigoContainerDark,
    background = IceBackground,
    onBackground = NavyInk,
    surface = IceSurface,
    onSurface = NavyInk,
    surfaceVariant = IceSurfaceVariant,
    onSurfaceVariant = SlateInk,
    outline = IceBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = RoseAlert,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = RoseContainerDark
)

val MuteMapShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MuteMapTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) MuteMapDarkColorScheme else MuteMapLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MuteMapTypography,
        shapes = MuteMapShapes,
        content = content
    )
}
