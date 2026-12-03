package com.daunpos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daunpos.app.data.license.LicenseManager
import com.daunpos.app.data.license.LicenseState
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.DaunPOSLogoMark
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import kotlinx.coroutines.launch

/** Menampilkan aplikasi hanya bila lisensi aktif; selain itu layar aktivasi. */
@Composable
fun LicenseGate(manager: LicenseManager, content: @Composable () -> Unit) {
    val state by manager.state.collectAsState()
    LaunchedEffect(manager) {
        manager.loadCached()
        manager.refreshIfNeeded()
    }
    when (val s = state) {
        LicenseState.Checking -> Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GreenDeep)
        }
        is LicenseState.Active -> content()
        is LicenseState.Inactive -> LicenseActivationScreen(manager, s.reason)
    }
}

@Composable
private fun LicenseActivationScreen(manager: LicenseManager, reason: String?) {
    var code by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember(reason) { mutableStateOf(reason) }
    val scope = rememberCoroutineScope()

    Box(
        Modifier.fillMaxSize().background(Bg).safeDrawingPadding().imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DaunPOSLogoMark(size = 72.dp)
            Text("Aktivasi DaunPOS", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)
            Text(
                "Masukkan kode lisensi yang Anda terima dari Asri Digital. Satu kode berlaku untuk satu HP dan cukup diaktifkan sekali dengan internet.",
                color = InkSoft, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
            )
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().take(24) },
                label = { Text("Kode lisensi") },
                placeholder = { Text("DPOS-XXXX-XXXX-XXXX") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
            DaunPOSButton(
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        error = manager.activate(code)
                        busy = false
                    }
                },
                enabled = !busy && code.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (busy) "Memeriksa..." else "Aktifkan", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Belum punya kode atau ganti HP? Hubungi halo@asridigital.com\nID perangkat: ${manager.deviceId.takeLast(8)}",
                color = InkSoft, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center
            )
        }
    }
}
