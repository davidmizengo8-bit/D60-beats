package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val D60DarkColorScheme = darkColorScheme(
    primary = StudioGold,
    onPrimary = TextOnGold,
    primaryContainer = StudioGoldDim,
    onPrimaryContainer = StudioGoldBright,
    secondary = FreeMint,
    onSecondary = TextOnMint,
    secondaryContainer = FreeMintDim,
    onSecondaryContainer = FreeMint,
    tertiary = StudioSlate,
    onTertiary = TextPrimary,
    tertiaryContainer = StudioSlateDim,
    onTertiaryContainer = StudioSlate,
    error = StudioCoral,
    onError = TextPrimary,
    errorContainer = StudioCoralDim,
    onErrorContainer = StudioCoral,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighlight,
    surfaceContainerHighest = BorderActive,
    outline = BorderActive,
    outlineVariant = BorderSubtle,
)

private val D60Shapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun D60BeatsTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = false
                insetsController.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = D60DarkColorScheme,
        typography = Typography,
        shapes = D60Shapes,
        content = content,
    )
}
