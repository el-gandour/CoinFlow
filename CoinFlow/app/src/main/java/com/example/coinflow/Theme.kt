package com.example.coinflow

import android.app.Activity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// All the colors of one mode (dark or light) in one place.
class Palette(
    val base: Color,           // flat background color
    val glowTopLeft: Color,    // soft purple glow in the top-left corner
    val glowTopRight: Color,   // soft blue glow in the top-right corner
    val glowBottom: Color,     // soft indigo glow at the bottom
    val card: Color,
    val border: Color,
    val text: Color,
    val subText: Color,
    val accent: Color,         // blue
    val onAccent: Color,       // text on top of the accent color
    val expense: Color,        // red / coral
    val onExpense: Color,
    val expenseBg: Color,
    val income: Color,         // green (income)
    val onIncome: Color,
    val incomeBg: Color,
    val blueBg: Color,         // light blue button background
    val warn: Color,           // yellow
    val track: Color,          // empty part of progress bars
    val bar: Color,            // bars in the 7-days chart
    val hero: List<Color>      // big blue balance card gradient
)

val DarkPalette = Palette(
    base = Color(0xFF091221),
    glowTopLeft = Color(0xFF38287C),
    glowTopRight = Color(0xFF163F7F),
    glowBottom = Color(0xFF2A3D8C),
    card = Color(0xFF111B33),
    border = Color(0xFF24325A),
    text = Color(0xFFF3F5FF),
    subText = Color(0xFF9AA8C7),
    accent = Color(0xFF4FC3FF),
    onAccent = Color(0xFF08102A),
    expense = Color(0xFFFF8A75),
    onExpense = Color(0xFF2A0E0A),
    expenseBg = Color(0xFF2A1A22),
    income = Color(0xFF4ADE80),
    onIncome = Color(0xFF04210E),
    incomeBg = Color(0xFF0F2A22),
    blueBg = Color(0xFF10263A),
    warn = Color(0xFFFFD54F),
    track = Color(0xFF1E2A4A),
    bar = Color(0xFF34497A),
    hero = listOf(Color(0xFF3B6BE8), Color(0xFF7B3FDB))
)

val LightPalette = Palette(
    base = Color(0xFFF3F6FD),
    glowTopLeft = Color(0xFFCFC1FE),
    glowTopRight = Color(0xFFBCD7FE),
    glowBottom = Color(0xFFB8C8FC),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFE1E7F5),
    text = Color(0xFF14213D),
    subText = Color(0xFF66738F),
    accent = Color(0xFF0B66C3),
    onAccent = Color(0xFFFFFFFF),
    expense = Color(0xFFC8321A),
    onExpense = Color(0xFFFFFFFF),
    expenseBg = Color(0xFFF7DEDB),
    income = Color(0xFF15803D),
    onIncome = Color(0xFFFFFFFF),
    incomeBg = Color(0xFFDDF3E6),
    blueBg = Color(0xFFDCE9FA),
    warn = Color(0xFF9A6A00),
    track = Color(0xFFDDE4F3),
    bar = Color(0xFFC5D0EA),
    hero = listOf(Color(0xFF2F6BE0), Color(0xFF6D3BD6))
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

@Composable
fun CoinFlowTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette

    // make the status bar icons readable in both modes
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(
            LocalPalette provides p,
            LocalContentColor provides p.text
        ) {
            content()
        }
    }
}