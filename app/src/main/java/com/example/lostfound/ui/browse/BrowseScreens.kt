package com.example.lostfound.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/*
 * STUB UC2 — isi kedua fungsi di file ini diganti oleh PIC UC2.
 * Signature (nama fungsi dan parameternya) jangan diubah tanpa kesepakatan,
 * karena dipanggil dari navigation/AppNavGraph.kt.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenDetail: (reportId: String) -> Unit,
    onLogout: () -> Unit
) {
    // Sementara: id report ditempel manual (salin dari Table Editor Supabase),
    // supaya UC3 bisa diuji sebelum daftar report UC2 jadi.
    var reportId by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Beranda (stub UC2)") },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Keluar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Daftar report akan dibuat oleh UC2. Untuk uji coba, tempel id report:")
            OutlinedTextField(
                value = reportId,
                onValueChange = { reportId = it.trim() },
                label = { Text("Report id (uuid)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onOpenDetail(reportId) },
                enabled = reportId.isNotBlank()
            ) { Text("Buka detail") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    reportId: String,
    claimSent: Boolean,
    onClaimSentShown: () -> Unit,
    onClaim: () -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Hasil dari Form Klaim (UC3). UC2 wajib mempertahankan blok ini.
    LaunchedEffect(claimSent) {
        if (claimSent) {
            snackbarHostState.showSnackbar("Klaim terkirim. Pantau statusnya di tab Klaim.")
            onClaimSentShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Report (stub UC2)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Report: $reportId")
            // UC2: tampilkan tombol ini hanya untuk report FOUND, berstatus OPEN,
            // dan bukan milik user yang sedang login.
            Button(onClick = onClaim) { Text("Ajukan Klaim") }
        }
    }
}
