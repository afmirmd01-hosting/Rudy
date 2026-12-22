package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RubyDarkColorScheme = darkColorScheme(
    primary = RubyPink,
    onPrimary = TextPrimary,
    primaryContainer = RubyDeep,
    onPrimaryContainer = RubyGlow,
    secondary = ChampagneGold,
    onSecondary = OnGold,
    secondaryContainer = GoldWarningBg,
    onSecondaryContainer = ChampagneGold,
    tertiary = EmeraldSuccess,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = DangerCoral,
    onError = TextPrimary,
    errorContainer = DangerBg,
    onErrorContainer = DangerCoral
)

private val RubyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RubyRestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RubyDarkColorScheme,
        typography = RubyTypography,
        shapes = RubyShapes,
        content = content
    )
}
