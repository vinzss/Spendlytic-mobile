package com.spendlytic.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = BrandPurpleLight,
    onPrimary = Color.White,
    primaryContainer = BrandSoftLight,
    onPrimaryContainer = BrandPurpleLight,
    secondary = ExpenseOrange,
    onSecondary = Color.White,
    tertiary = SafeEmerald,
    onTertiary = Color.White,
    background = BgLight,
    onBackground = TextMainLight,
    surface = SurfaceLight,
    onSurface = TextMainLight,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextMutedLight,
    outline = BorderLight,
    error = ErrorRose,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = BrandPurpleDark,
    onPrimary = Color.White,
    primaryContainer = BrandSoftDark,
    onPrimaryContainer = BrandPinkDark,
    secondary = ExpenseOrange,
    onSecondary = Color.White,
    tertiary = SafeEmerald,
    onTertiary = Color.White,
    background = BgDark,
    onBackground = TextMainDark,
    surface = SurfaceDark,
    onSurface = TextMainDark,
    surfaceVariant = Color(0xFF2B1B3D),
    onSurfaceVariant = TextMutedDark,
    outline = BorderDark,
    error = ErrorRose,
    onError = Color.White
)

@Composable
fun SpendlyticTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SpendlyticTypography,
        content = content
    )
}
