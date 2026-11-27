package com.daunpos.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.DaunPOSLogoMark
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenMid
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingSplashScreen(
    onStartSetup: () -> Unit,
    onLoginClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF7FBF3),
                        Color(0xFFFFFFFF),
                        Color(0xFFEEF6E6)
                    )
                )
            )
    ) {
        val compact = maxHeight < 700.dp || maxWidth < 360.dp
        val outerPadding = if (compact) 14.dp else 22.dp

        // Animated Botanical Silk Wave background (inspired by flowing liquid glass ribbon)
        BotanicalSilkWaveBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = outerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))

                // Brand header row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    val logoFrameShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .shadow(
                                elevation = 8.dp,
                                shape = logoFrameShape,
                                ambientColor = Color(0x2E2F7D32),
                                spotColor = Color(0x2E2F7D32)
                            )
                            .clip(logoFrameShape)
                            .background(Color.White)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DaunPOSLogoMark(size = if (compact) 36.dp else 40.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Daun POS",
                        color = GreenDeep,
                        fontSize = if (compact) 19.sp else 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp
                    )
                }

                Spacer(Modifier.height(if (compact) 14.dp else 18.dp))

                // Editorial headline
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFF102016))) {
                            append("Satu Kasir.\n")
                        }
                        withStyle(SpanStyle(color = GreenDeep)) {
                            append("Tiga Bisnis.")
                        }
                    },
                    fontSize = if (compact) 26.sp else 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = if (compact) 31.sp else 35.sp,
                    letterSpacing = (-0.8).sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Tampilan & fitur otomatis menyesuaikan jenis usaha Anda sejak detik pertama.",
                    color = Color(0xFF4D5E54),
                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(Modifier.height(if (compact) 16.dp else 20.dp))

                // 3-Mode Business Glass Showcase Cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                ) {
                    BusinessModeGlassCard(
                        icon = Icons.Filled.Restaurant,
                        iconGradient = listOf(Color(0xFF9BD449), GreenDeep),
                        title = "Kuliner (F&B)",
                        subtitle = "Kelola meja kustom, catatan dapur, stok & barcode opsional bakery",
                        compact = compact
                    )
                    BusinessModeGlassCard(
                        icon = Icons.Filled.ShoppingBag,
                        iconGradient = listOf(GreenMid, Color(0xFF1E6B38)),
                        title = "Retail & Grosir",
                        subtitle = "Scan barcode kamera HP, level pelanggan & promo paket/diskon",
                        compact = compact
                    )
                    BusinessModeGlassCard(
                        icon = Icons.Filled.Handyman,
                        iconGradient = listOf(Color(0xFF3B8F4E), Color(0xFF1B4D3E)),
                        title = "Jasa & Layanan",
                        subtitle = "Invoice DP/Lunas, kalender jadwal berwarna & lokasi Google Maps",
                        compact = compact
                    )
                }

                Spacer(Modifier.height(if (compact) 12.dp else 16.dp))

                // Feature highlight chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HighlightPill("QRIS Dinamis")
                    HighlightPill("Notif Suara")
                    HighlightPill("WA PDF")
                    HighlightPill("100% Offline")
                }
            }

            Spacer(Modifier.height(if (compact) 16.dp else 22.dp))

            // Bottom CTA group
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DaunPOSButton(
                    onClick = onStartSetup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Mulai Setup Toko",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onLoginClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(2.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x14101828)),
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.5.dp, GreenDeep),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.92f),
                        contentColor = GreenDeep
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Masuk dengan PIN",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BotanicalSilkWaveBackground(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "botanicalSilk")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dx1 = sin(phase) * w * 0.045f
        val dy1 = cos(phase) * h * 0.022f
        val dx2 = cos(phase * 0.85f) * w * 0.05f
        val dy2 = sin(phase * 0.85f) * h * 0.024f

        // Ambient radial lime glow top-right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF9BD449).copy(alpha = glowPulse),
                    Color(0xFF9BD449).copy(alpha = glowPulse * 0.30f),
                    Color.Transparent
                ),
                center = Offset(w * 0.86f + dx1 * 0.4f, h * 0.16f + dy1 * 0.4f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.86f + dx1 * 0.4f, h * 0.16f + dy1 * 0.4f)
        )

        // Subtle secondary ambient glow bottom-left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF87C650).copy(alpha = glowPulse * 0.55f),
                    Color.Transparent
                ),
                center = Offset(w * 0.15f - dx2 * 0.3f, h * 0.78f + dy2 * 0.3f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.15f - dx2 * 0.3f, h * 0.78f + dy2 * 0.3f)
        )

        // Top Botanical Silk Glass Ribbon
        val topRibbon = Path().apply {
            moveTo(-w * 0.12f, h * 0.29f + dy1)
            cubicTo(
                w * 0.18f + dx1, h * 0.17f - dy1,
                w * 0.48f - dx1, h * 0.37f + dy1,
                w * 0.76f + dx1, h * 0.24f
            )
            cubicTo(
                w * 0.92f, h * 0.16f - dy1 * 0.7f,
                w * 1.05f, h * 0.08f,
                w * 1.18f, h * 0.13f + dy1
            )
            lineTo(w * 1.18f, h * 0.33f + dy1)
            cubicTo(
                w * 0.94f, h * 0.36f + dy1,
                w * 0.82f - dx1, h * 0.45f,
                w * 0.54f + dx1, h * 0.48f - dy1 * 0.6f
            )
            cubicTo(
                w * 0.26f - dx1, h * 0.51f + dy1,
                w * 0.05f, h * 0.43f,
                -w * 0.12f, h * 0.47f - dy1
            )
            close()
        }
        drawPath(
            path = topRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB9E678).copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.74f),
                    Color(0xFF87C650).copy(alpha = 0.20f)
                ),
                start = Offset(0f, h * 0.15f),
                end = Offset(w, h * 0.48f)
            )
        )
        drawPath(
            path = topRibbon,
            color = Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Bottom Botanical Silk Glass Ribbon
        val bottomRibbon = Path().apply {
            moveTo(-w * 0.14f, h * 0.75f + dy2)
            cubicTo(
                w * 0.15f - dx2, h * 0.66f - dy2,
                w * 0.46f + dx2, h * 0.82f + dy2,
                w * 0.78f - dx2, h * 0.69f
            )
            cubicTo(
                w * 0.94f, h * 0.63f - dy2 * 0.6f,
                w * 1.06f, h * 0.59f,
                w * 1.18f, h * 0.61f + dy2
            )
            lineTo(w * 1.18f, h * 0.79f + dy2)
            cubicTo(
                w * 0.94f, h * 0.82f,
                w * 0.74f + dx2, h * 0.92f - dy2,
                w * 0.44f - dx2, h * 0.90f
            )
            cubicTo(
                w * 0.17f + dx2, h * 0.88f + dy2,
                w * 0.03f, h * 0.85f,
                -w * 0.14f, h * 0.89f - dy2
            )
            close()
        }
        drawPath(
            path = bottomRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF9BD449).copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.70f),
                    Color(0xFF72B844).copy(alpha = 0.22f)
                ),
                start = Offset(0f, h * 0.62f),
                end = Offset(w, h * 0.92f)
            )
        )
        drawPath(
            path = bottomRibbon,
            color = Color.White.copy(alpha = 0.80f),
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}

@Composable
private fun BusinessModeGlassCard(
    icon: ImageVector,
    iconGradient: List<Color>,
    title: String,
    subtitle: String,
    compact: Boolean
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color(0x142F7D32),
                spotColor = Color(0x142F7D32)
            )
            .clip(shape)
            .background(Color.White.copy(alpha = 0.84f))
            .border(1.dp, Color(0xFFDDECC8), shape)
            .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 38.dp else 42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(iconGradient)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (compact) 19.dp else 21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Ink,
                fontSize = if (compact) 13.sp else 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = InkSoft,
                fontSize = if (compact) 11.sp else 11.5.sp,
                lineHeight = 15.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun HighlightPill(label: String) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.86f))
            .border(1.dp, Color(0xFFD5E8C0), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = Color(0xFF256428),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
