package com.kundianli.visitbook.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/* 简约商务风: 深蓝主色 + 浅灰底 + 大字号(外勤看得清) */
val Blue = Color(0xFF1565C0)
val BlueDeep = Color(0xFF0D47A1)
val BlueSoft = Color(0xFFE3F2FD)
val Bg = Color(0xFFF4F5F7)
val Card = Color(0xFFFFFFFF)
val Txt = Color(0xFF1F2328)
val Txt2 = Color(0xFF6B7280)
val Ok = Color(0xFF2E7D32)
val Warn = Color(0xFFEF6C00)
val Bad = Color(0xFFC62828)
val Line = Color(0xFFE5E7EB)

private val scheme = lightColorScheme(
    primary = Blue, onPrimary = Color.White, primaryContainer = BlueSoft,
    onPrimaryContainer = BlueDeep, secondary = Blue, background = Bg,
    surface = Card, onBackground = Txt, onSurface = Txt, error = Bad, outline = Line
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            bodyLarge = TextStyle(fontSize = 16.sp),
            bodyMedium = TextStyle(fontSize = 15.sp),
            labelLarge = TextStyle(fontSize = 15.sp)
        ),
        content = content
    )
}
