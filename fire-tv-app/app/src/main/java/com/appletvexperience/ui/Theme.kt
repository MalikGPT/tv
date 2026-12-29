package com.appletvexperience.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import java.util.Calendar

class Palette(val dark: Boolean, val accent: Color) {
    val text = if (dark) Color.White else Color(0xFF101014)
    val textDim = if (dark) Color(0xB3FFFFFF) else Color(0x99000000)
    val glass = if (dark) Color(0x26FFFFFF) else Color(0xB3FFFFFF)
    val glassStrong = if (dark) Color(0x40FFFFFF) else Color(0xE6FFFFFF)
    val border = if (dark) Color(0x33FFFFFF) else Color(0x33000000)
    val scrim = if (dark) Color(0x66000000) else Color(0x33FFFFFF)
}

val LocalPalette = compositionLocalOf { Palette(true, Color(0xFF0A84FF)) }
/** 0..1, from the dashboard's animation intensity. 0 turns decorative motion off. */
val LocalIntensity = compositionLocalOf { 0.7f }

fun parseAccent(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF0A84FF))

@Composable
fun AppTheme(theme: String, accentHex: String, intensity: Float, content: @Composable () -> Unit) {
    // "auto": dark in the evening/night (18:00-07:00), light by day. TVs rarely report a useful system night mode.
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val dark = when (theme) { "dark" -> true; "light" -> false; else -> if (isSystemInDarkTheme()) true else (hour >= 18 || hour < 7) }
    CompositionLocalProvider(LocalPalette provides Palette(dark, parseAccent(accentHex)), LocalIntensity provides intensity, content = content)
}
