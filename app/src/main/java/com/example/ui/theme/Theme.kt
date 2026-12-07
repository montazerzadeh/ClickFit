package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.AppAccentTheme

val LocalAccentTheme = staticCompositionLocalOf { AppAccentTheme.VIOLET }

@Composable
fun rememberBrandGradient(alpha: Float = 1f): Brush {
    val accent = LocalAccentTheme.current
    return Brush.linearGradient(
        listOf(
            Color(accent.gradientStartHex).copy(alpha = alpha),
            Color(accent.gradientEndHex).copy(alpha = alpha)
        )
    )
}

val RadinShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RadinFitTheme(
    accentTheme: AppAccentTheme = AppAccentTheme.VIOLET,
    isDarkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isDarkTheme) {
        val primaryColor = Color(accentTheme.primaryHex)
        val primaryBright = Color(accentTheme.primaryBrightHex)
        val secondaryColor = Color(accentTheme.secondaryHex)
        val containerColor = Color(accentTheme.containerHex)

        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFF0D0818),
            primaryContainer = containerColor,
            onPrimaryContainer = primaryBright,
            secondary = secondaryColor,
            onSecondary = Color(0xFF06151A),
            secondaryContainer = ObsidianSurfaceHighest,
            onSecondaryContainer = TextPrimary,
            tertiary = Color(accentTheme.gradientEndHex),
            onTertiary = Color.White,
            background = ObsidianBg,
            onBackground = TextPrimary,
            surface = ObsidianSurface,
            onSurface = TextPrimary,
            surfaceVariant = ObsidianSurfaceHighest,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceHigh,
            surfaceContainerHigh = ObsidianSurfaceHighest,
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutlineSubtle,
            error = StatusDanger,
            onError = Color.White
        )
    } else {
        val primaryColor = Color(accentTheme.lightPrimaryHex)
        val secondaryColor = Color(accentTheme.lightSecondaryHex)
        val containerColor = Color(accentTheme.lightContainerHex)
        val endAccent = Color(accentTheme.gradientEndHex)

        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = containerColor,
            onPrimaryContainer = Color(0xFF1F1247),
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceHighest,
            onSecondaryContainer = LightTextPrimary,
            tertiary = endAccent,
            onTertiary = Color.White,
            background = LightBg,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceHighest,
            onSurfaceVariant = LightTextSecondary,
            surfaceContainerLow = LightBg,
            surfaceContainer = LightSurfaceHigh,
            surfaceContainerHigh = LightSurfaceHighest,
            outline = LightOutline,
            outlineVariant = LightOutlineSubtle,
            error = StatusDanger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalAccentTheme provides accentTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RadinTypography,
            shapes = RadinShapes,
            content = content
        )
    }
}
