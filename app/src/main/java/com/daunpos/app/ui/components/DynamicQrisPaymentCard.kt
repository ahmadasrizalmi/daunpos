package com.daunpos.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.qris.DynamicQrisConverter
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line

/**
 * Shared QRIS presentation for every business category.
 *
 * The amount is embedded only when local dynamic-payload generation succeeds and
 * the generated payload passes the same structural/CRC validation used by DaunPOS.
 * Otherwise the original merchant QRIS remains available as a static fallback.
 */
@Composable
fun DynamicQrisPaymentCard(
    staticQris: String,
    amount: Int,
    amountLabel: String,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    showCardContainer: Boolean = true
) {
    val converter = remember { DynamicQrisConverter() }
    val dynamicPayload = remember(staticQris, amount) {
        runCatching {
            converter.generateDynamicQris(
                staticQris = staticQris,
                amount = amount.toDouble()
            )
        }.getOrNull()?.takeIf { payload ->
            converter.verifyDynamicQris(payload) &&
                QrisConverter.parseMerchantInfo(payload).amount == amount
        }
    }
    val qrisPayload = remember(dynamicPayload, staticQris) {
        dynamicPayload ?: QrisConverter.normalizeRawQris(staticQris)
    }
    val merchantInfo = remember(qrisPayload) {
        QrisConverter.parseMerchantInfo(qrisPayload)
    }
    val qrBitmap = remember(qrisPayload) {
        runCatching { QrisConverter.generateQrBitmap(qrisPayload, 512) }.getOrNull()
    }
    val amountIsEmbedded = dynamicPayload != null &&
        merchantInfo.isDynamic &&
        merchantInfo.amount == amount &&
        merchantInfo.isValidCrc

    val cardModifier = if (showCardContainer) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFFBFDFB))
            .border(1.5.dp, GreenSoft, RoundedCornerShape(20.dp))
            .padding(if (isTablet) 18.dp else 20.dp)
    } else {
        modifier.fillMaxWidth()
    }

    Box(
        modifier = cardModifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                merchantInfo.merchantName,
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "${merchantInfo.city} · ${merchantInfo.nmid.ifBlank { "NMID tidak terbaca" }}",
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .size(if (isTablet) 172.dp else 240.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = if (amountIsEmbedded) "QRIS dinamis dengan nominal" else "QRIS statis merchant",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        "QRIS tidak dapat ditampilkan. Periksa kembali QRIS merchant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GreenSoft)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "$amountLabel: ${formatRupiah(amount)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GreenDeep,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                if (amountIsEmbedded) {
                    "Nominal sudah tercantum pada payload QR. Pastikan aplikasi pembayaran menerima QR tersebut dan dana benar-benar masuk pada mutasi merchant."
                } else {
                    "QRIS merchant ditampilkan sebagai QRIS statis. Pelanggan perlu memasukkan nominal ini secara manual pada aplikasi bank/e-wallet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft,
                textAlign = TextAlign.Center
            )
        }
    }
}
