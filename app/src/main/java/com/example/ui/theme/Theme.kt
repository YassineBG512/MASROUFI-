package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MasroufiColors(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceSubtle: Color,
  val softBlueBg: Color,
  val border: Color,
  val primary: Color,
  val primaryDeepText: Color,
  val inkPrimary: Color,
  val inkSecondary: Color,
  val inkOnHeroMuted: Color,
  val emerald: Color,
  val emeraldBg: Color,
  val emeraldText: Color,
  val warning: Color,
  val warningBg: Color,
  val warningText: Color,
  val danger: Color,
  val dangerBg: Color,
  val dangerText: Color,
  val skyBlueSoft: Color,
  val blueChartMuted: Color,
  val heroGradientStart: Color,
  val heroGradientMid: Color,
  val heroGradientEnd: Color,
  val shadowColor: Color,
)

private val LightExtendedColors =
  MasroufiColors(
    isDark = false,
    background = BackgroundPearl,
    surface = SurfaceWhite,
    surfaceSubtle = SurfaceSlateSubtle,
    softBlueBg = SoftBlueBg,
    border = BorderSlate,
    primary = RoyalBlue,
    primaryDeepText = RoyalBlueDeep,
    inkPrimary = InkPrimary,
    inkSecondary = InkSecondary,
    inkOnHeroMuted = InkOnBlueMuted,
    emerald = EmeraldMint,
    emeraldBg = EmeraldMintBg,
    emeraldText = EmeraldMintDark,
    warning = WarningAmber,
    warningBg = WarningBg,
    warningText = WarningAmberDark,
    danger = DangerCoral,
    dangerBg = DangerBg,
    dangerText = DangerCoralDark,
    skyBlueSoft = SkyBlueSoft,
    blueChartMuted = BlueChartMuted,
    heroGradientStart = RoyalBlue,
    heroGradientMid = RoyalBlueDark,
    heroGradientEnd = RoyalBlueDeep,
    shadowColor = InkPrimary,
  )

private val DarkExtendedColors =
  MasroufiColors(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceSubtle = DarkSurfaceSubtle,
    softBlueBg = DarkSoftBlueBg,
    border = DarkBorderSlate,
    primary = DarkRoyalBlue,
    primaryDeepText = DarkRoyalBlueText,
    inkPrimary = DarkInkPrimary,
    inkSecondary = DarkInkSecondary,
    inkOnHeroMuted = InkOnBlueMuted,
    emerald = DarkEmeraldMint,
    emeraldBg = DarkEmeraldMintBg,
    emeraldText = DarkEmeraldMintText,
    warning = DarkWarningAmber,
    warningBg = DarkWarningBg,
    warningText = DarkWarningText,
    danger = DarkDangerCoral,
    dangerBg = DarkDangerBg,
    dangerText = DarkDangerText,
    skyBlueSoft = DarkSkyBlueSoft,
    blueChartMuted = DarkBlueChartMuted,
    heroGradientStart = DarkRoyalBlueMid,
    heroGradientMid = DarkRoyalBlueDeep,
    heroGradientEnd = Color(0xFF0F1F4B),
    shadowColor = Color.Black,
  )

val LocalMasroufiColors = staticCompositionLocalOf { LightExtendedColors }

private val MasroufiLightColorScheme =
  lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = SoftBlueBg,
    onPrimaryContainer = RoyalBlueDeep,
    secondary = EmeraldMint,
    onSecondary = Color.White,
    secondaryContainer = EmeraldMintBg,
    onSecondaryContainer = EmeraldMintDark,
    tertiary = WarningAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarningBg,
    onTertiaryContainer = WarningAmberDark,
    background = BackgroundPearl,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSlateSubtle,
    onSurfaceVariant = InkSecondary,
    outline = BorderSlate,
    error = DangerCoral,
    onError = Color.White,
    errorContainer = DangerBg,
    onErrorContainer = DangerCoralDark,
  )

private val MasroufiDarkColorScheme =
  darkColorScheme(
    primary = DarkRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = DarkSoftBlueBg,
    onPrimaryContainer = DarkRoyalBlueText,
    secondary = DarkEmeraldMint,
    onSecondary = DarkBackground,
    secondaryContainer = DarkEmeraldMintBg,
    onSecondaryContainer = DarkEmeraldMintText,
    tertiary = DarkWarningAmber,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkWarningBg,
    onTertiaryContainer = DarkWarningText,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorderSlate,
    error = DarkDangerCoral,
    onError = Color.White,
    errorContainer = DarkDangerBg,
    onErrorContainer = DarkDangerText,
  )

val MasroufiShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

object MasroufiTheme {
  val colors: MasroufiColors
    @Composable
    @ReadOnlyComposable
    get() = LocalMasroufiColors.current
}

@Composable
fun MasroufiTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) MasroufiDarkColorScheme else MasroufiLightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalMasroufiColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MasroufiTypography,
      shapes = MasroufiShapes,
      content = content,
    )
  }
}
