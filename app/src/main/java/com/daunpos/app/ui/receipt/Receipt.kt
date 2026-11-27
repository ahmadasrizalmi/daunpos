package com.daunpos.app.ui.receipt

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.data.ReceiptSettings
import com.daunpos.app.data.Transaction
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.formatDurationMinutes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val ReceiptFontFamily = FontFamily.Monospace

enum class ReceiptPreviewMode {
    DIGITAL,
    THERMAL
}

object ReceiptBuilder {
    fun buildText(tx: Transaction, settings: ReceiptSettings): String {
        val columns = if (settings.paperWidth == 80) 48 else 32
        val output = StringBuilder()
        val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date(tx.dateTime))

        fun line(value: String = "") {
            output.append(value).append('\n')
        }

        fun wrap(value: String, maxWidth: Int = columns): List<String> {
            val text = value.trim()
            if (text.isEmpty()) return listOf("")
            val result = mutableListOf<String>()
            var remaining = text
            while (remaining.length > maxWidth) {
                var split = remaining.lastIndexOf(' ', maxWidth)
                if (split <= 0) split = maxWidth
                result += remaining.substring(0, split).trimEnd()
                remaining = remaining.substring(split).trimStart()
            }
            if (remaining.isNotEmpty()) result += remaining
            return result
        }

        fun wrappedLine(value: String) {
            wrap(value).forEach(::line)
        }

        fun center(value: String) {
            wrap(value).forEach { part ->
                val left = ((columns - part.length) / 2).coerceAtLeast(0)
                line(" ".repeat(left) + part)
            }
        }

        fun divider(character: Char = '-') {
            line(character.toString().repeat(columns))
        }

        fun row(label: String, value: String) {
            val right = value.trim()
            val leftWidth = (columns - right.length - 1).coerceAtLeast(8)
            val leftLines = wrap(label, leftWidth)
            if (right.length >= columns - 5) {
                leftLines.forEach(::line)
                line(right)
            } else {
                leftLines.dropLast(1).forEach(::line)
                val last = leftLines.lastOrNull().orEmpty()
                val gap = (columns - last.length - right.length).coerceAtLeast(1)
                line(last + " ".repeat(gap) + right)
            }
        }

        settings.headerLines.filter { it.isNotBlank() }.forEach(::center)
        divider('=')
        row("No. Transaksi", tx.id)
        row("Tanggal", date)
        wrappedLine("Tipe  : ${tx.tableNumber.ifBlank { "Take Away" }}")
        row("Metode", tx.paymentMethod.label)
        if (tx.status != "SUKSES") row("Status", tx.status)
        divider()
        center("RINCIAN PESANAN")
        divider()

        tx.items.forEach { item ->
            wrappedLine(item.name)
            row("${item.quantity} ${item.unitLabel} x ${formatRupiah(item.price)}", formatRupiah(item.total))
            if (item.description.isNotBlank()) wrappedLine("Detail: ${item.description}")
            if (item.durationMinutes > 0) wrappedLine("Durasi: ${formatDurationMinutes(item.durationMinutes)} per item")
            if (item.note.isNotBlank()) wrappedLine("Catatan: ${item.note}")
            // Preserve historical staff attribution on old receipts; staff assignment is no longer offered in the UI.
            if (item.staffName.isNotBlank()) wrappedLine("Staf  : ${item.staffName}")
        }

        divider()
        row("Subtotal", formatRupiah(tx.subtotal))
        if (tx.discount > 0) row("Diskon", "-${formatRupiah(tx.discount)}")
        if (tx.tax > 0) row("Pajak", formatRupiah(tx.tax))
        divider('=')
        row("TOTAL", formatRupiah(tx.total))
        divider('=')
        tx.cashReceived?.let { row("Tunai", formatRupiah(it)) }
        tx.change?.let { row("Kembalian", formatRupiah(it)) }
        divider('-')
        settings.footerText.split('\n').filter { it.isNotBlank() }.forEach(::center)
        line()
        center(com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_LINE)
        center(com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_DISPLAY_URL)
        line()
        return output.toString()
    }
}

fun buildReceiptText(tx: Transaction, settings: ReceiptSettings): String =
    ReceiptBuilder.buildText(tx, settings)

@Composable
fun ReceiptPreview(
    tx: Transaction,
    settings: ReceiptSettings,
    modifier: Modifier = Modifier
) {
    var previewMode by remember { mutableStateOf(ReceiptPreviewMode.DIGITAL) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Toggle: Struk Digital vs Kertas Thermal
        Row(
            modifier = Modifier
                .padding(bottom = 12.dp)
                .background(Color(0xFFF1F5F2), RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            val isDigital = previewMode == ReceiptPreviewMode.DIGITAL
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDigital) Color(0xFF1F5C43) else Color.Transparent)
                    .clickable { previewMode = ReceiptPreviewMode.DIGITAL }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "Struk Digital",
                    fontSize = 12.sp,
                    fontWeight = if (isDigital) FontWeight.Bold else FontWeight.Medium,
                    color = if (isDigital) Color.White else Color(0xFF556059)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (!isDigital) Color(0xFF1F5C43) else Color.Transparent)
                    .clickable { previewMode = ReceiptPreviewMode.THERMAL }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "Kertas Thermal",
                    fontSize = 12.sp,
                    fontWeight = if (!isDigital) FontWeight.Bold else FontWeight.Medium,
                    color = if (!isDigital) Color.White else Color(0xFF556059)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 560.dp)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            if (previewMode == ReceiptPreviewMode.DIGITAL) {
                DigitalReceiptCard(tx = tx, settings = settings, maxWidth = maxWidth)
            } else {
                ThermalReceiptCard(tx = tx, settings = settings, maxWidth = maxWidth)
            }
        }
    }
}

@Composable
private fun DigitalReceiptCard(
    tx: Transaction,
    settings: ReceiptSettings,
    maxWidth: Dp
) {
    val cardWidth = minOf(380.dp, (maxWidth - 12.dp).coerceAtLeast(1.dp))
    val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date(tx.dateTime))

    Box(
        modifier = Modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Lines
            val headerLines = settings.headerLines.filter { it.isNotBlank() }
            if (headerLines.isNotEmpty()) {
                Text(
                    text = headerLines.first(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14251E),
                    textAlign = TextAlign.Center
                )
                headerLines.drop(1).forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF556059),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text = "Struk Pembayaran",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14251E)
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFEEF2EE), thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            // Metadata Grid
            ReceiptMetaRow("No. Transaksi", tx.id)
            ReceiptMetaRow("Tanggal", date)
            ReceiptMetaRow("Tipe", tx.tableNumber.ifBlank { "Take Away" })
            ReceiptMetaRow("Metode", tx.paymentMethod.label)
            if (tx.status != "SUKSES") {
                ReceiptMetaRow("Status", tx.status)
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFEEF2EE), thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            // Items List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tx.items.forEach { item ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF14251E),
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = formatRupiah(item.total),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF14251E)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.quantity} ${item.unitLabel} × ${formatRupiah(item.price)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF556059)
                            )
                        }
                        if (item.description.isNotBlank()) {
                            Text(
                                text = "Detail: ${item.description}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B7280)
                            )
                        }
                        if (item.durationMinutes > 0) {
                            Text(
                                text = "Durasi: ${formatDurationMinutes(item.durationMinutes)}/item",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B7280)
                            )
                        }
                        if (item.note.isNotBlank()) {
                            Text(
                                text = "Catatan: ${item.note}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1F5C43)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFEEF2EE), thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            // Financial Summary
            ReceiptSummaryLine("Subtotal", formatRupiah(tx.subtotal))
            if (tx.discount > 0) {
                ReceiptSummaryLine("Diskon", "-${formatRupiah(tx.discount)}")
            }
            if (tx.tax > 0) {
                ReceiptSummaryLine("Pajak (${settings.taxPercentage}%)", formatRupiah(tx.tax))
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = Color(0xFF1F5C43), thickness = 1.5.dp)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14251E)
                )
                Text(
                    text = formatRupiah(tx.total),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F5C43)
                )
            }

            tx.cashReceived?.let {
                Spacer(Modifier.height(6.dp))
                ReceiptSummaryLine("Tunai Diterima", formatRupiah(it))
            }
            tx.change?.let {
                ReceiptSummaryLine("Kembalian", formatRupiah(it))
            }

            if (settings.footerText.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFEEF2EE), thickness = 1.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = settings.footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF556059),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_LINE} · ${com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_DISPLAY_URL}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF2F7D32),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReceiptMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF556059))
        Text(text = value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF14251E))
    }
}

@Composable
private fun ReceiptSummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF556059))
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF14251E))
    }
}

@Composable
private fun ThermalReceiptCard(
    tx: Transaction,
    settings: ReceiptSettings,
    maxWidth: Dp
) {
    val targetWidth = if (settings.paperWidth == 58) 220.dp else 300.dp
    val availableWidth = (maxWidth - 8.dp).coerceAtLeast(1.dp)
    val previewWidth = minOf(targetWidth, availableWidth)

    Box(
        modifier = Modifier
            .width(previewWidth)
            .background(Color.White, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE1E7E1), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 16.dp)
    ) {
        Text(
            text = buildReceiptText(tx, settings),
            fontFamily = ReceiptFontFamily,
            fontSize = if (settings.paperWidth == 58) 8.5.sp else 9.sp,
            lineHeight = if (settings.paperWidth == 58) 10.5.sp else 11.sp,
            color = Color(0xFF14251E),
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
