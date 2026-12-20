package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestEmeraldSoft,
    onPrimaryContainer = ForestEmeraldDark,
    secondary = SchoolNavy,
    onSecondary = Color.White,
    secondaryContainer = SchoolNavySoft,
    onSecondaryContainer = SchoolNavy,
    tertiary = SchoolGoldRich,
    onTertiary = Color.White,
    tertiaryContainer = SchoolGoldSoft,
    onTertiaryContainer = Color(0xFF5D460A),
    background = SurfacePage,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFFE7ECF2),
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF042619),
    primaryContainer = Color(0xFF0D4430),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF93B4E0),
    onSecondary = Color(0xFF081B33),
    secondaryContainer = Color(0xFF1A3152),
    onSecondaryContainer = Color(0xFFDCE7F7),
    tertiary = DarkGold,
    onTertiary = Color(0xFF332603),
    tertiaryContainer = Color(0xFF4F3C0A),
    onTertiaryContainer = SchoolGoldLight,
    background = DarkBg,
    onBackground = Color(0xFFEAF0F6),
    surface = DarkSurface,
    onSurface = Color(0xFFEAF0F6),
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFB3C2D4),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1B2E46),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

private val BarkhadleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BarkhadleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BarkhadleShapes,
        content = content,
    )
}
