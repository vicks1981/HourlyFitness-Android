package com.hourlyfitness.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BrandBackground = Color(0xFF0A0D14)
val BrandSurface = Color(0xFF141923)
val BrandSurfaceVariant = Color(0xFF1E2636)
val BrandBlue = Color(0xFF0A84FF)
val BrandGreen = Color(0xFF30D158)
val BrandOrange = Color(0xFFFF9F0A)
val BrandPurple = Color(0xFFBF5AF2)
val BrandCyan = Color(0xFF5AC8FA)
val BrandPink = Color(0xFFFF375F)
val BrandTeal = Color(0xFF40C8E0)
val BrandAmber = Color(0xFFFFD60A)
val BrandTextSecondary = Color(0xFF98A3B8)

fun exerciseColor(colorKey: String): Color = when (colorKey.lowercase()) {
    "blue" -> BrandBlue
    "green" -> BrandGreen
    "orange" -> BrandOrange
    "purple" -> BrandPurple
    "cyan" -> BrandCyan
    "pink" -> BrandPink
    "amber" -> BrandAmber
    else -> BrandTeal
}

private val HourlyFitnessDarkScheme = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    secondary = BrandCyan,
    onSecondary = Color.Black,
    tertiary = BrandGreen,
    background = BrandBackground,
    onBackground = Color.White,
    surface = BrandSurface,
    onSurface = Color.White,
    surfaceVariant = BrandSurfaceVariant,
    onSurfaceVariant = BrandTextSecondary,
    outline = Color(0xFF2B3548)
)

private val HourlyTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun HourlyFitnessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HourlyFitnessDarkScheme,
        typography = HourlyTypography,
        content = content
    )
}
