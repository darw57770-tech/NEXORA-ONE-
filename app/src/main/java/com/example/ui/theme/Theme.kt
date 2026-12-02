package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightNexoraScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = CrispWhite,
    primaryContainer = IceBlueContainer,
    onPrimaryContainer = NavyPrimary,
    secondary = AccentBlue,
    onSecondary = CrispWhite,
    secondaryContainer = ColorTokens.SubtleBlueBg,
    onSecondaryContainer = NavySecondary,
    tertiary = VerifiedEmerald,
    onTertiary = CrispWhite,
    tertiaryContainer = VerifiedEmeraldContainer,
    onTertiaryContainer = NavyPrimary,
    background = SoftIceBackground,
    onBackground = NavyPrimary,
    surface = CrispWhite,
    onSurface = NavyPrimary,
    surfaceVariant = ColorTokens.SurfaceTint,
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    error = DangerRed,
    onError = CrispWhite,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRed
)

private val DarkNexoraScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = NavyDeep,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = CrispWhite,
    secondary = AccentSky,
    onSecondary = NavyDeep,
    secondaryContainer = NavySecondary,
    onSecondaryContainer = CrispWhite,
    tertiary = VerifiedEmerald,
    onTertiary = CrispWhite,
    background = DarkSurface,
    onBackground = CrispWhite,
    surface = DarkSurfaceVariant,
    onSurface = CrispWhite,
    surfaceVariant = NavySecondary,
    onSurfaceVariant = IceBlueContainer,
    outline = DarkOutline,
    error = DangerRed,
    onError = CrispWhite
)

private object ColorTokens {
    val SubtleBlueBg = androidx.compose.ui.graphics.Color(0xFFEDF4FF)
    val SurfaceTint = androidx.compose.ui.graphics.Color(0xFFEAF0F8)
}

val NexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NexoraOneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkNexoraScheme else LightNexoraScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexoraTypography,
        shapes = NexoraShapes,
        content = content
    )
}
