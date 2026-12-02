package com.myra.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

object Mx {
    val Black = Color(0xFF03040A)
    val Navy = Color(0xFF0A1128)
    val NavyLight = Color(0xFF121C3D)
    val Purple = Color(0xFF8B5CF6)
    val Blue = Color(0xFF3B82F6)
    val Cyan = Color(0xFF22D3EE)
    val Ink = Color(0xFFE8ECF8)
    val Dim = Color(0xFF8E98B8)
    val Good = Color(0xFF34D399)
    val Warn = Color(0xFFFBBF24)
    val Bad = Color(0xFFF87171)
}

@Composable
fun MyraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Mx.Cyan,
            secondary = Mx.Purple,
            tertiary = Mx.Blue,
            background = Mx.Black,
            surface = Mx.NavyLight,
            onPrimary = Mx.Black,
            onSecondary = Color.White,
            onBackground = Mx.Ink,
            onSurface = Mx.Ink
        ),
        typography = Typography(
            bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, letterSpacing = 0.2.sp),
            bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, letterSpacing = 0.2.sp),
            titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 22.sp, letterSpacing = 0.4.sp)
        ),
        content = content
    )
}
