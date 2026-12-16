package com.example.lostfound.ui.claim

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.lostfound.data.model.Claim
import com.example.lostfound.data.model.ClaimStatus
import com.example.lostfound.ui.browse.MainBottomNavigation
import com.example.lostfound.ui.claim.ClaimsUiState.Companion.TAB_INCOMING
import com.example.lostfound.ui.claim.ClaimsUiState.Companion.TAB_MY_CLAIMS

/** Aksi yang menunggu konfirmasi dialog. */
private sealed interface PendingAction {
    val claim: Claim

    data class Cancel(override val claim: Claim) : PendingAction
    data class Approve(override val claim: Claim) : PendingAction
    data class Reject(override val claim: Claim) : PendingAction
}

/**
 * UC3 — tab Klaim.
 * Klaim Saya   : READ klaim yang diajukan user + DELETE (batalkan) klaim PENDING.
 * Klaim Masuk  : READ klaim atas report milik user + UPDATE (terima/tolak).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimsScreen(
    onHomeClick: () -> Unit,
    onMyReportsClick: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ClaimsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingAction by remember { mutableStateOf<PendingAction?>(null) }

    // Muat ulang setiap kali tab Klaim dibuka, agar klaim baru langsung terlihat.
    LaunchedEffect(Unit) { viewModel.refresh() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = { Text("Klaim", fontWeight = FontWeight.Bold, color = DarkBlue) },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Keluar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            MainBottomNavigation(
                selectedTab = "claims",
                onHomeClick = onHomeClick,
                onReportsClick = onMyReportsClick,
                onClaimsClick = {}
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = state.selectedTab, containerColor = SurfaceWhite) {
                Tab(
                    selected = state.selectedTab == TAB_MY_CLAIMS,
                    onClick = { viewModel.selectTab(TAB_MY_CLAIMS) },
                    text = { Text("Klaim Saya") }
                )
                Tab(
                    selected = state.selectedTab == TAB_INCOMING,
                    onClick = { viewModel.selectTab(TAB_INCOMING) },
                    text = { Text("Klaim Masuk") }
                )
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.selectedTab == TAB_MY_CLAIMS) {
                    ClaimList(
                        claims = state.myClaims,
                        isLoading = state.isLoadingMy,
                        error = state.myError,
                        emptyText = "Kamu belum mengajukan klaim.\nAjukan dari halaman detail barang temuan.",
                        onRetry = viewModel::refresh
                    ) { claim ->
                        MyClaimCard(
                            claim = claim,
                            isProcessing = state.processingClaimId == claim.id,
                            onCancel = { pendingAction = PendingAction.Cancel(claim) },
                            onContact = {
                                openWhatsApp(
                                    context,
                                    claim.reporterWhatsapp,
                                    "Halo, klaim saya untuk \"${claim.itemName}\" di Lost & Found sudah diterima. " +
                                            "Kapan saya bisa mengambil barangnya?"
                                )
                            }
                        )
                    }
                } else {
                    ClaimList(
                        claims = state.incomingClaims,
                        isLoading = state.isLoadingIncoming,
                        error = state.incomingError,
                        emptyText = "Belum ada klaim masuk untuk barang temuanmu.",
                        onRetry = viewModel::refresh
                    ) { claim ->
                        IncomingClaimCard(
                            claim = claim,
                            isProcessing = state.processingClaimId == claim.id,
                            onApprove = { pendingAction = PendingAction.Approve(claim) },
                            onReject = { pendingAction = PendingAction.Reject(claim) },
                            onContact = {
                                openWhatsApp(
                                    context,
                                    claim.contactWhatsapp,
                                    "Halo, klaimmu untuk \"${claim.itemName}\" di Lost & Found sudah saya terima. " +
                                            "Mari atur waktu serah terima."
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        ConfirmDialog(
            action = action,
            onDismiss = { pendingAction = null },
            onConfirm = { note ->
                when (action) {
                    is PendingAction.Cancel -> viewModel.cancel(action.claim)
                    is PendingAction.Approve -> viewModel.approve(action.claim, note)
                    is PendingAction.Reject -> viewModel.reject(action.claim, note)
                }
                pendingAction = null
            }
        )
    }
}

/** LazyColumn dengan state loading, error, dan kosong. */
@Composable
private fun ClaimList(
    claims: List<Claim>,
    isLoading: Boolean,
    error: String?,
    emptyText: String,
    onRetry: () -> Unit,
    itemContent: @Composable (Claim) -> Unit
) {
    when {
        // Spinner tengah hanya untuk muat pertama; muat ulang memakai indikator pull-to-refresh.
        isLoading && claims.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = PrimaryBlue)
        }

        error != null && claims.isEmpty() -> Box(Modifier.fillMaxSize().padding(16.dp)) {
            ErrorBox(message = error, onRetry = onRetry)
        }

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (claims.isEmpty()) {
                item {
                    Text(
                        emptyText,
                        color = SecondaryText,
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                    )
                }
            }
            items(claims, key = { it.id }) { claim -> itemContent(claim) }
        }
    }
}

@Composable
private fun MyClaimCard(
    claim: Claim,
    isProcessing: Boolean,
    onCancel: () -> Unit,
    onContact: () -> Unit
) {
    ClaimCardFrame(
        photoUrl = claim.reportPhotoUrl,
        title = claim.itemName ?: "Barang",
        subtitle = "Pelapor: ${claim.reporterName ?: "-"} · diajukan ${formatDate(claim.createdAt)}",
        status = claim.status
    ) {
        Text(claim.proofText, color = MainText, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        claim.reviewerNote?.let { NoteText("Catatan pelapor: $it") }

        when (claim.status) {
            ClaimStatus.PENDING -> OutlinedButton(
                onClick = onCancel,
                enabled = !isProcessing,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                border = BorderStroke(1.dp, ErrorRed)
            ) { ProcessingLabel(isProcessing, "Batalkan Klaim") }

            ClaimStatus.APPROVED -> Button(
                onClick = onContact,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Hubungi Pelapor")
            }

            else -> Unit // REJECTED: tidak ada aksi
        }
    }
}

@Composable
private fun IncomingClaimCard(
    claim: Claim,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onContact: () -> Unit
) {
    ClaimCardFrame(
        photoUrl = claim.reportPhotoUrl,
        title = claim.itemName ?: "Barang",
        subtitle = "Dari: ${claim.claimantName ?: "-"} · ${formatDate(claim.createdAt)}",
        status = claim.status
    ) {
        Text("Bukti kepemilikan", color = SecondaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(claim.proofText, color = MainText, fontSize = 13.sp)

        claim.proofPhotoUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = "Foto bukti",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
        claim.reviewerNote?.let { NoteText("Catatanmu: $it") }

        when (claim.status) {
            ClaimStatus.PENDING -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReject,
                    enabled = !isProcessing,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text("Tolak") }
                Button(
                    onClick = onApprove,
                    enabled = !isProcessing,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.weight(1f)
                ) { ProcessingLabel(isProcessing, "Terima") }
            }

            ClaimStatus.APPROVED -> Button(
                onClick = onContact,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Hubungi Pengklaim")
            }

            else -> Unit // REJECTED: tidak ada aksi
        }
    }
}

/** Kerangka kartu: foto barang, judul, subjudul, chip status, lalu isi khusus tiap tab. */
@Composable
private fun ClaimCardFrame(
    photoUrl: String?,
    title: String,
    subtitle: String,
    status: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineColor)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (photoUrl != null) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        Modifier.size(48.dp).background(SurfaceVariant, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Outlined.Image, contentDescription = null, tint = SecondaryText) }
                }
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, color = MainText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, color = SecondaryText, fontSize = 12.sp, maxLines = 2)
                }
                ClaimStatusChip(status)
            }
            content()
        }
    }
}

@Composable
private fun NoteText(text: String) {
    Text(
        text,
        color = SecondaryText,
        fontSize = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceVariant, RoundedCornerShape(8.dp))
            .padding(8.dp)
    )
}

@Composable
private fun ProcessingLabel(isProcessing: Boolean, label: String) {
    if (isProcessing) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
    } else {
        Text(label)
    }
}

/** Dialog konfirmasi. Terima/Tolak menyediakan kolom catatan opsional untuk pengklaim. */
@Composable
private fun ConfirmDialog(
    action: PendingAction,
    onDismiss: () -> Unit,
    onConfirm: (note: String) -> Unit
) {
    var note by rememberSaveable { mutableStateOf("") }
    val itemName = action.claim.itemName ?: "barang ini"

    val (title, body, confirmLabel) = when (action) {
        is PendingAction.Cancel -> Triple(
            "Batalkan klaim?",
            "Klaim untuk \"$itemName\" akan dihapus. Kamu bisa mengajukan ulang selama barang belum diklaim orang lain.",
            "Batalkan Klaim"
        )
        is PendingAction.Approve -> Triple(
            "Terima klaim?",
            "Barang \"$itemName\" akan ditandai sudah diklaim, dan klaim lain untuk barang ini otomatis ditolak.",
            "Terima"
        )
        is PendingAction.Reject -> Triple(
            "Tolak klaim?",
            "Pengklaim akan melihat klaimnya ditolak. Tambahkan alasan agar jelas.",
            "Tolak"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(body)
                if (action !is PendingAction.Cancel) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(200) },
                        label = { Text("Catatan (opsional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note) }) {
                Text(confirmLabel, color = if (action is PendingAction.Approve) PrimaryBlue else ErrorRed)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kembali") } }
    )
}
