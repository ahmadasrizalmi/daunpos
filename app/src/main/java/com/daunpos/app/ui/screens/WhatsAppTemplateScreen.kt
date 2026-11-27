package com.daunpos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.SettingsStore
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.LuxuryCard
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.Mint

private val waPresets = listOf(
    "Ramah" to "Halo Kak {nama},\n\nBerikut terlampir struk pesanan Anda di {toko} senilai {total} ({metode}).\nNo. Struk: {invoice}\n\nTerima kasih atas pesanan Anda!",
    "Formal" to "Yth. Bapak/Ibu {nama},\n\nTerlampir bukti pembayaran digital ({invoice}) dari {toko} sebesar {total} via {metode}.\n\nTerima kasih atas kepercayaan Anda.",
    "Singkat" to "Halo {nama}, terima kasih sudah berbelanja di {toko}. Total {total} ({metode}). Terlampir struk PDF {invoice}."
)

private val waTags = listOf(
    "Nama" to "{nama}",
    "Toko" to "{toko}",
    "Total" to "{total}",
    "Metode" to "{metode}",
    "No. Struk" to "{invoice}"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatsAppTemplateScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val savedTemplate by vm.whatsappTemplate.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    var draft by remember(savedTemplate) { mutableStateOf(savedTemplate) }
    var selectedPreset by remember { mutableStateOf("Ramah") }

    val storeLabel = storeProfile.storeName.ifBlank { "Toko Anda" }
    val previewMessage = remember(draft, storeLabel) {
        draft
            .replace("{nama}", "Rina", ignoreCase = true)
            .replace("{toko}", storeLabel, ignoreCase = true)
            .replace("{total}", "Rp 20.000", ignoreCase = true)
            .replace("{metode}", "Tunai", ignoreCase = true)
            .replace("{invoice}", "#INV-0215", ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Column {
                Text("Template Pesan WhatsApp", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                Text("Teks pendamping struk & invoice PDF", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // WhatsApp-style Live Chat Bubble Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFEAE6DF))
                    .border(1.dp, Color(0xFFDCE0DA), RoundedCornerShape(18.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "PRATINJAU DI WHATSAPP PELANGGAN",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkSoft
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 4.dp))
                        .background(Color(0xFFD9FDD3))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFC8F2C0))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFDC2626)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Struk-INV-0215.pdf", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF14251E))
                            Text("1 halaman · PDF", fontSize = 10.sp, color = Color(0xFF475467))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = previewMessage,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = Color(0xFF111B21)
                    )
                }
            }

            // Style Presets
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                waPresets.forEach { (label, body) ->
                    val active = selectedPreset == label
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) GreenDeep else GreenSoft)
                            .border(1.dp, if (active) GreenDeep else Mint, RoundedCornerShape(50))
                            .clickable {
                                selectedPreset = label
                                draft = body
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else GreenDeep)
                    }
                }
            }

            // Editor + Quick-Insert Tag Chips
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text("ISI PESAN (KETUK TAG UNTUK SISIPKAN)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(600) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 5,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Green,
                        unfocusedBorderColor = Line,
                        cursorColor = GreenDeep
                    )
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    waTags.forEach { (label, token) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(50))
                                .clickable { draft = if (draft.endsWith(" ") || draft.isEmpty()) "$draft$token" else "$draft $token" }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { draft = SettingsStore.DEFAULT_WHATSAPP_TEMPLATE },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Reset Default", color = InkSoft, fontWeight = FontWeight.Bold)
                }
                DaunPOSButton(
                    onClick = {
                        vm.setWhatsappTemplate(draft)
                        onBack()
                    },
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text("Simpan Template", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
