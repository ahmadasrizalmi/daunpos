package com.daunpos.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.data.entitlement.DaunPosPlan
import com.daunpos.app.data.entitlement.EntitlementProduct
import com.daunpos.app.ui.components.CircleActionButton
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.DaunPOSLogoMark
import com.daunpos.app.ui.components.IconSquircle
import com.daunpos.app.ui.components.LuxuryCard
import com.daunpos.app.ui.components.SoftPillBadge
import com.daunpos.app.ui.theme.Amber
import com.daunpos.app.ui.theme.AmberSoft
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.DaunBrandGradientBrush
import com.daunpos.app.ui.theme.DaunHeaderSoftBrush
import com.daunpos.app.ui.theme.GreenAccent
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.GreenTintSelected
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import com.daunpos.app.ui.theme.isExpandedTablet

private data class PlanFeatureItem(
    val icon: ImageVector,
    val title: String,
    val description: String
)

@Composable
fun PricingScreen(
    viewModel: PricingViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val isTablet = LocalConfiguration.current.isExpandedTablet

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val selectedPlan = state.selectedPlan
    val isYearly = state.isYearly
    val currentPlanLabel = when (state.currentEntitlements.plan) {
        DaunPosPlan.FREE -> "Free"
        DaunPosPlan.PLUS -> "Plus"
        DaunPosPlan.PRO -> "Pro"
        DaunPosPlan.LIFETIME -> "Lifetime"
    }

    val featuresForPlan = remember(selectedPlan) {
        when (selectedPlan) {
            DaunPosPlan.PRO -> listOf(
                PlanFeatureItem(
                    icon = Icons.Filled.Storefront,
                    title = "3 Workspace Bisnis Sekaligus",
                    description = "Kelola F&B, Retail, dan Jasa dalam 1 HP dengan database terpisah."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.WorkspacePremium,
                    title = "Hapus Watermark Sudah Termasuk",
                    description = "Struk & invoice bersih tanpa logo DaunPOS tanpa biaya tambahan."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.CheckCircle,
                    title = "100% Bebas Iklan",
                    description = "Pengalaman kasir profesional tanpa iklan di seluruh workspace usaha."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.AddCircle,
                    title = "Dukungan Tambah Slot Usaha",
                    description = "Bisa menambah workspace ke-4 dan seterusnya sesuai kebutuhan ekspansi."
                )
            )
            DaunPosPlan.LIFETIME -> listOf(
                PlanFeatureItem(
                    icon = Icons.Filled.Storefront,
                    title = "3 Workspace Usaha Sekaligus (3-in-1)",
                    description = "Kelola Kuliner (F&B), Retail, dan Jasa dalam 1 HP selamanya."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.WorkspacePremium,
                    title = "Bayar Sekali, Bebas Iklan & Tanpa Watermark",
                    description = "Lisensi permanen tanpa biaya bulanan berulang, struk bersih tanpa logo DaunPOS."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.PointOfSale,
                    title = "Seluruh Fitur Inti POS + BYOK Webhook",
                    description = "QRIS suara, anti-fraud kamera audit, barcode, laporan, & webhook server sendiri."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.Security,
                    title = "Opsional Add-on Pantau Telegram 2-Arah",
                    description = "Harga khusus pemilik Lifetime cuma Rp9.900/bln atau Rp99.000/thn."
                )
            )
            else -> listOf(
                PlanFeatureItem(
                    icon = Icons.Filled.CheckCircle,
                    title = "100% Bebas Iklan",
                    description = "Kasir bersih dan fokus tanpa jeda atau banner iklan sama sekali."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.Storefront,
                    title = "1 Workspace Usaha Maksimal",
                    description = "Performa kilat offline-first untuk satu bisnis yang terus berkembang."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.Star,
                    title = "Akses Fitur Baru",
                    description = "Otomatis mendapatkan pembaruan dan rilis fitur baru selama aktif."
                ),
                PlanFeatureItem(
                    icon = Icons.Filled.Image,
                    title = "Dukungan Add-on Hapus Watermark",
                    description = "Tersedia opsi add-on untuk menghilangkan identitas DaunPOS di struk."
                )
            )
        }
    }

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isTablet) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), ambientColor = Color(0x18101828))
                        .background(Color.White)
                        .border(BorderStroke(1.dp, LineSoft))
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val buttonLabel = when (selectedPlan) {
                        DaunPosPlan.PRO -> if (isYearly) "Langganan Pro + Online · Rp399.000/tahun" else "Langganan Pro + Online · Rp39.900/bulan"
                        DaunPosPlan.LIFETIME -> "Beli Lisensi Lifetime · Rp300.000"
                        else -> if (isYearly) "Langganan Plus + Online · Rp199.000/tahun" else "Langganan Plus + Online · Rp19.900/bulan"
                    }

                    DaunPOSButton(
                        onClick = { viewModel.selectPlan(selectedPlan) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = !state.isProcessing
                    ) {
                        Text(
                            text = buttonLabel,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = InkSoft, modifier = Modifier.size(12.dp))
                        Text(
                            text = "Pembayaran aman via Google Play · Batal kapan saja",
                            color = InkSoft,
                            fontSize = 11.sp
                        )
                    }

                    TextButton(
                        onClick = { viewModel.restore() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Pulihkan Pembelian (Restore Purchases)",
                            color = GreenDeep,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Seamless Soft-Green Header with Official DaunPOS Logo
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DaunHeaderSoftBrush)
                        .statusBarsPadding()
                        .padding(horizontal = if (isTablet) 24.dp else 20.dp, vertical = if (isTablet) 8.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleActionButton(
                            icon = Icons.Filled.Close,
                            contentDescription = "Tutup",
                            onClick = onBack,
                            size = 34.dp
                        )
                        if (isTablet) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DaunPOSLogoMark(size = 30.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("DaunPOS", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = GreenDeep)
                            }
                        }
                        SoftPillBadge(
                            text = "Paket Saat Ini: $currentPlanLabel",
                            backgroundColor = Color.White,
                            contentColor = InkSoft,
                            borderColor = LineSoft
                        )
                    }

                    if (!isTablet) {
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DaunPOSLogoMark(size = 40.dp)
                            Spacer(Modifier.width(9.dp))
                            Text("DaunPOS", fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = GreenDeep)
                        }
                    }

                    Spacer(Modifier.height(if (isTablet) 4.dp else 12.dp))
                    Text(
                        text = if (isTablet) "Pilih Paket Terbaik untuk Bisnis Anda" else "Upgrade DaunPOS",
                        style = if (isTablet) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Kelola usaha lebih tenang, 100% bebas iklan & siap berkembang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Billing Cycle Switcher (Above the fold!)
            item {
                Box(
                    modifier = Modifier
                        .padding(horizontal = if (isTablet) 28.dp else 20.dp)
                        .fillMaxWidth()
                        .widthIn(max = if (isTablet) 420.dp else 600.dp)
                        .clip(RoundedCornerShape(if (isTablet) 50 else 14))
                        .background(Color(0xFFE4F0DC))
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (!isYearly) Modifier.shadow(2.dp, RoundedCornerShape(if (isTablet) 50 else 11), ambientColor = Color(0x16101828))
                                    else Modifier
                                )
                                .clip(RoundedCornerShape(if (isTablet) 50 else 11))
                                .background(if (!isYearly) Color.White else Color.Transparent)
                                .clickable { viewModel.toggleBillingCycle(false) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Bulanan",
                                fontWeight = if (!isYearly) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (!isYearly) GreenDeep else InkSoft,
                                fontSize = 13.5.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .then(
                                    if (isYearly) Modifier.shadow(2.dp, RoundedCornerShape(if (isTablet) 50 else 11), ambientColor = Color(0x16101828))
                                    else Modifier
                                )
                                .clip(RoundedCornerShape(if (isTablet) 50 else 11))
                                .background(if (isYearly) Color.White else Color.Transparent)
                                .clickable { viewModel.toggleBillingCycle(true) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Tahunan",
                                    fontWeight = if (isYearly) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isYearly) GreenDeep else InkSoft,
                                    fontSize = 13.5.sp
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Mint)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Hemat 2 Bln",
                                        color = GreenDeep,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isTablet) {
                // Tablet 3-Column Comparison Grid (equal-height cards, 1-screen fit on Landscape)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(androidx.compose.foundation.layout.IntrinsicSize.Max)
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TabletTierCard(
                            title = "DaunPOS Plus",
                            badge = "POPULER + ONLINE",
                            badgeBg = GreenAccent,
                            badgeFg = Color(0xFF1A4B1C),
                            price = if (isYearly) "Rp199.000" else "Rp19.900",
                            period = if (isYearly) "/ tahun" else "/ bulan",
                            desc = "Kasir bebas iklan + Pantau Online Telegram 2-Arah untuk 1 usaha.",
                            bullets = listOf(
                                "100% Bebas Iklan (1 Workspace Usaha)",
                                "Termasuk Pantau Online Telegram 2-Arah",
                                "Notif Omzet, Void & Anti-Fraud ke HP Owner",
                                "Tarik Laporan /hari_ini & Export CSV kapan saja"
                            ),
                            ctaLabel = "Pilih DaunPOS Plus",
                            featured = false,
                            amberAccent = false,
                            enabled = !state.isProcessing,
                            onSelect = {
                                viewModel.setSelectedPlan(DaunPosPlan.PLUS)
                                viewModel.selectPlan(DaunPosPlan.PLUS)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TabletTierCard(
                            title = "DaunPOS Pro",
                            badge = "MULTI-USAHA + ONLINE",
                            badgeBg = GreenDeep,
                            badgeFg = Color.White,
                            price = if (isYearly) "Rp399.000" else "Rp39.900",
                            period = if (isYearly) "/ tahun" else "/ bulan",
                            desc = "Kelola hingga 3 bisnis sekaligus, tanpa watermark + Pantau Online 3 toko.",
                            bullets = listOf(
                                "3 Workspace Bisnis (F&B, Retail, Jasa)",
                                "Termasuk Pantau Online Telegram 2-Arah (3 Toko)",
                                "Hapus Watermark & 100% Bebas Iklan",
                                "Dukungan Add-on Tambah Slot Usaha"
                            ),
                            ctaLabel = "Langganan DaunPOS Pro",
                            featured = true,
                            amberAccent = false,
                            enabled = !state.isProcessing,
                            onSelect = {
                                viewModel.setSelectedPlan(DaunPosPlan.PRO)
                                viewModel.selectPlan(DaunPosPlan.PRO)
                            },
                            modifier = Modifier.weight(1.06f)
                        )
                        TabletTierCard(
                            title = "Pro Lifetime",
                            badge = "HEMAT 50%",
                            badgeBg = AmberSoft,
                            badgeFg = Amber,
                            price = "Rp300.000",
                            originalPrice = "Rp600.000",
                            period = "sekali bayar",
                            desc = "Lisensi permanen 3 usaha (F&B, Retail, Jasa) + Tanpa Watermark + BYOK.",
                            bullets = listOf(
                                "3 Workspace Usaha Sekaligus (F&B, Retail, Jasa)",
                                "Bebas Iklan & Tanpa Watermark Selamanya",
                                "Gratis Integrasi BYOK Webhook / Server Sendiri",
                                "Opsional Add-on Pantau Telegram Rp9.900/bln"
                            ),
                            ctaLabel = "Beli Lisensi Lifetime",
                            featured = false,
                            amberAccent = true,
                            enabled = !state.isProcessing,
                            onSelect = {
                                viewModel.setSelectedPlan(DaunPosPlan.LIFETIME)
                                viewModel.selectPlan(DaunPosPlan.LIFETIME)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Tablet Add-ons Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AddOnLuxuryCard(
                            title = "Add-on Pantau Online Telegram 2-Arah",
                            subtitle = if (isYearly) "Rp99.000 / tahun · Harga Khusus Pemilik Lifetime" else "Rp9.900 / bulan · Harga Khusus Pemilik Lifetime",
                            ctaText = "Aktifkan Online",
                            onClick = {
                                val prod = if (isYearly) EntitlementProduct.PLUS_YEARLY else EntitlementProduct.PLUS_MONTHLY
                                viewModel.selectAddOn(prod)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        AddOnLuxuryCard(
                            title = "Add-on Hapus Watermark Struk",
                            subtitle = if (isYearly) "Rp39.000 / tahun · Untuk paket Plus" else "Rp3.900 / bulan · Untuk paket Plus",
                            ctaText = "Beli Add-on",
                            onClick = {
                                val prod = if (isYearly) EntitlementProduct.REMOVE_BRANDING_YEARLY else EntitlementProduct.REMOVE_BRANDING_MONTHLY
                                viewModel.selectAddOn(prod)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        AddOnLuxuryCard(
                            title = "Add-on Tambah Slot Usaha (+1)",
                            subtitle = if (isYearly) "Rp49.000 / slot / tahun · Untuk paket Pro" else "Rp4.900 / slot / bulan · Untuk paket Pro",
                            ctaText = "Tambah Slot",
                            onClick = {
                                val prod = if (isYearly) EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY else EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY
                                viewModel.selectAddOn(prod)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp)) {
                        WhatsAppAddOnCard(isYearly = isYearly, viewModel = viewModel, modifier = Modifier.fillMaxWidth())
                    }
                }

                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = InkSoft, modifier = Modifier.size(13.dp))
                            Text("Pembayaran aman via Google Play · Batal kapan saja", color = InkSoft, fontSize = 12.sp)
                        }
                        Text("|", color = Line)
                        TextButton(onClick = { viewModel.restore() }) {
                            Text("Pulihkan Pembelian (Restore Purchases)", color = GreenDeep, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            } else {
                // Phone: 3 Plan Radio Cards (Above the Fold!)
                item {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlanRadioCard(
                            title = "DaunPOS Plus",
                            badge = "POPULER + ONLINE",
                            badgeColor = GreenAccent,
                            badgeTextColor = Color(0xFF1A4B1C),
                            subtitle = "1 Usaha · Bebas Iklan · Pantau Telegram 2-Arah",
                            price = if (isYearly) "Rp199.000" else "Rp19.900",
                            period = if (isYearly) "/ tahun" else "/ bulan",
                            isSelected = selectedPlan == DaunPosPlan.PLUS,
                            onClick = { viewModel.setSelectedPlan(DaunPosPlan.PLUS) }
                        )
                        PlanRadioCard(
                            title = "DaunPOS Pro",
                            badge = "MULTI-USAHA + ONLINE",
                            badgeColor = GreenDeep,
                            badgeTextColor = Color.White,
                            subtitle = "3 Usaha · Tanpa Watermark · Pantau Telegram",
                            price = if (isYearly) "Rp399.000" else "Rp39.900",
                            period = if (isYearly) "/ tahun" else "/ bulan",
                            isSelected = selectedPlan == DaunPosPlan.PRO,
                            onClick = { viewModel.setSelectedPlan(DaunPosPlan.PRO) }
                        )
                        PlanRadioCard(
                            title = "Pro Lifetime",
                            badge = "HEMAT 50%",
                            badgeColor = AmberSoft,
                            badgeTextColor = Amber,
                            subtitle = "3 Usaha · Tanpa Watermark · Sekali Bayar Selamanya",
                            price = "Rp300.000",
                            originalPrice = "Rp600.000",
                            period = "sekali bayar",
                            isSelected = selectedPlan == DaunPosPlan.LIFETIME,
                            onClick = { viewModel.setSelectedPlan(DaunPosPlan.LIFETIME) }
                        )
                    }
                }

                // Phone: Dynamic Benefits Card
                item {
                    val benefitsTitle = when (selectedPlan) {
                        DaunPosPlan.PRO -> "Keuntungan DaunPOS Pro"
                        DaunPosPlan.LIFETIME -> "Keuntungan DaunPOS Lifetime"
                        else -> "Keuntungan DaunPOS Plus"
                    }
                    LuxuryCard(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text(benefitsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GreenDeep)
                        Spacer(Modifier.height(12.dp))
                        AnimatedContent(
                            targetState = featuresForPlan,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "plan_features_animation"
                        ) { targetFeatures ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                targetFeatures.forEach { feature ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconSquircle(icon = feature.icon, size = 36.dp, iconSize = 18.dp, cornerRadius = 11.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(feature.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
                                            Spacer(Modifier.height(2.dp))
                                            Text(feature.description, fontSize = 11.5.sp, color = InkSoft, lineHeight = 16.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Phone: Contextual Add-on Card
                if (selectedPlan == DaunPosPlan.PLUS || selectedPlan == DaunPosPlan.PRO || selectedPlan == DaunPosPlan.LIFETIME) {
                    item {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            when (selectedPlan) {
                                DaunPosPlan.LIFETIME -> {
                                    AddOnLuxuryCard(
                                        title = "Add-on Pantau Online Telegram 2-Arah",
                                        subtitle = if (isYearly) "Rp99.000 / tahun · Harga Khusus Lifetime (Notif + Report 2-Arah)" else "Rp9.900 / bulan · Harga Khusus Lifetime (Notif + Report 2-Arah)",
                                        ctaText = "Add-on Online",
                                        onClick = {
                                            val prod = if (isYearly) EntitlementProduct.PLUS_YEARLY else EntitlementProduct.PLUS_MONTHLY
                                            viewModel.selectAddOn(prod)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                DaunPosPlan.PLUS -> {
                                    AddOnLuxuryCard(
                                        title = "Add-on Hapus Watermark Struk",
                                        subtitle = if (isYearly) "Rp39.000 / tahun · Khusus Plus" else "Rp3.900 / bulan · Khusus Plus",
                                        ctaText = "Beli Add-on",
                                        onClick = {
                                            val prod = if (isYearly) EntitlementProduct.REMOVE_BRANDING_YEARLY else EntitlementProduct.REMOVE_BRANDING_MONTHLY
                                            viewModel.selectAddOn(prod)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                else -> {
                                    AddOnLuxuryCard(
                                        title = "Add-on Tambah Slot Usaha (+1)",
                                        subtitle = if (isYearly) "Rp49.000 / slot / tahun · Khusus Pro" else "Rp4.900 / slot / bulan · Khusus Pro",
                                        ctaText = "Tambah",
                                        onClick = {
                                            val prod = if (isYearly) EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY else EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY
                                            viewModel.selectAddOn(prod)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            WhatsAppAddOnCard(isYearly = isYearly, viewModel = viewModel, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

/** Add-on WhatsApp otomatis (API resmi Meta) untuk semua paket berbayar. */
@Composable
private fun WhatsAppAddOnCard(
    isYearly: Boolean,
    viewModel: PricingViewModel,
    modifier: Modifier = Modifier
) {
    AddOnLuxuryCard(
        title = "Add-on WhatsApp Otomatis (API Resmi)",
        subtitle = if (isYearly) {
            "Rp299.000 / tahun · Kirim struk, brosur & produk digital ke WA pelanggan · Plus, Pro & Lifetime"
        } else {
            "Rp29.900 / bulan · Kirim struk, brosur & produk digital ke WA pelanggan · Plus, Pro & Lifetime"
        },
        ctaText = "Aktifkan WA",
        onClick = {
            val prod = if (isYearly) EntitlementProduct.WHATSAPP_AUTOSEND_YEARLY else EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY
            viewModel.selectAddOn(prod)
        },
        modifier = modifier
    )
}

@Composable
private fun TabletTierCard(
    title: String,
    badge: String,
    badgeBg: Color,
    badgeFg: Color,
    price: String,
    period: String,
    desc: String,
    bullets: List<String>,
    ctaLabel: String,
    featured: Boolean,
    amberAccent: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    originalPrice: String? = null
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .shadow(
                elevation = if (featured) 10.dp else 4.dp,
                shape = shape,
                ambientColor = if (featured) Color(0x382F7D32) else Color(0x14101828),
                spotColor = if (featured) Color(0x382F7D32) else Color(0x14101828)
            )
            .clip(shape)
            .background(if (featured) GreenTintSelected else Color.White)
            .border(if (featured) 2.dp else 1.dp, if (featured) GreenDeep else LineSoft, shape)
    ) {
        if (featured) {
            Box(Modifier.fillMaxWidth().height(5.dp).background(DaunBrandGradientBrush))
        }
        Column(Modifier.padding(16.dp).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Ink)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(badge, color = badgeFg, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(price, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = if (featured) GreenDeep else Ink)
                if (originalPrice != null) {
                    Text(
                        text = originalPrice,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkSoft,
                        textDecoration = TextDecoration.LineThrough,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Text(period, fontSize = 11.5.sp, color = InkSoft, modifier = Modifier.padding(bottom = 3.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(desc, fontSize = 11.5.sp, color = InkSoft, lineHeight = 15.5.sp, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = if (featured) Mint else LineSoft)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bullets.forEach { b ->
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (amberAccent) Amber else GreenDeep,
                            modifier = Modifier.size(15.dp).padding(top = 1.dp)
                        )
                        Text(b, fontSize = 12.sp, color = Ink, fontWeight = if (featured) FontWeight.Medium else FontWeight.Normal, lineHeight = 16.sp)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(12.dp))
            if (featured) {
                DaunPOSButton(
                    onClick = onSelect,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(ctaLabel, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = Color.White)
                }
            } else {
                DaunPOSButton(
                    onClick = onSelect,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (amberAccent) AmberSoft else GreenSoft,
                        contentColor = if (amberAccent) Color(0xFF9A5B00) else GreenDeep
                    ),
                    border = BorderStroke(1.dp, if (amberAccent) Color(0xFFF2DCAC) else Mint)
                ) {
                    Text(ctaLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun AddOnLuxuryCard(
    title: String,
    subtitle: String,
    ctaText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LuxuryCard(modifier = modifier, cornerRadius = 16.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.5.sp, color = InkSoft)
            }
            Spacer(Modifier.width(10.dp))
            SoftPillBadge(
                text = ctaText,
                modifier = Modifier.clickable(onClick = onClick),
                backgroundColor = GreenSoft,
                contentColor = GreenDeep
            )
        }
    }
}

@Composable
private fun PlanRadioCard(
    title: String,
    badge: String?,
    badgeColor: Color,
    badgeTextColor: Color,
    subtitle: String,
    price: String,
    period: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    originalPrice: String? = null
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isSelected) 7.dp else 3.dp,
                shape = shape,
                ambientColor = if (isSelected) Color(0x362F7D32) else Color(0x14101828),
                spotColor = if (isSelected) Color(0x362F7D32) else Color(0x14101828)
            )
            .clip(shape)
            .background(if (isSelected) GreenTintSelected else Color.White)
            .border(
                BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) GreenDeep else LineSoft
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badge,
                                color = badgeTextColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(text = subtitle, fontSize = 11.5.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (originalPrice != null) {
                    Text(
                        text = originalPrice,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkSoft,
                        textDecoration = TextDecoration.LineThrough,
                        maxLines = 1
                    )
                }
                Text(
                    text = price,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = if (isSelected) GreenDeep else Ink,
                    maxLines = 1
                )
                Text(text = period, fontSize = 10.5.sp, color = InkSoft, maxLines = 1)
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) GreenDeep else Color.Transparent)
                    .border(
                        BorderStroke(
                            width = if (isSelected) 0.dp else 1.5.dp,
                            color = if (isSelected) Color.Transparent else Line
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Terpilih",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
