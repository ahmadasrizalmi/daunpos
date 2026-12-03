package com.daunpos.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// DaunPOS visual system — seamless luxury surfaces, readable neutral hairlines, accessible greens.
val GreenDeep = Color(0xFF2F7D32)
val Green = Color(0xFF2F7D32)
val GreenMid = Color(0xFF58AE3A)
val GreenAccent = Color(0xFF93C83E)
val GreenGlow = Color(0xFF9BD449)
val GreenHeroMid = Color(0xFF226026)
val GreenHeroDark = Color(0xFF18471B)
val GreenSoft = Color(0xFFF0F7E8)
val GreenTintSelected = Color(0xFFF3FAF0)
val GreenHeaderSoft = Color(0xFFEBF5E2)
val Mint = Color(0xFFDDECC8)
val Ink = Color(0xFF1F2937)
val InkSoft = Color(0xFF667085)
val Line = Color(0xFFD9DDE2)
val LineSoft = Color(0xFFE8ECEF)
val Bg = Color(0xFFF5F6F7)
val Surface = Color(0xFFFFFFFF)
val SurfaceMuted = Color(0xFFF5F6F7)
val Danger = Color(0xFFC62828)
val DangerSoft = Color(0xFFFFF0F0)
val Amber = Color(0xFF9A5B00)
val AmberSoft = Color(0xFFFFF6E7)

val DaunBrandGradientBrush: Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF3A8734), GreenDeep, GreenHeroMid)
)

val DaunHeroGradientBrush: Brush = Brush.linearGradient(
    colors = listOf(GreenDeep, GreenHeroMid, GreenHeroDark)
)

val DaunHeaderSoftBrush: Brush = Brush.verticalGradient(
    colors = listOf(GreenHeaderSoft, Bg)
)
