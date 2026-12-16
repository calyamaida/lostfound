package com.example.lostfound.ui.claim

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.lostfound.data.model.ClaimTarget

/**
 * UC3 — Form Klaim. Dibuka dari Detail Report (UC2) dengan route claim_form/{reportId}.
 * Input: bukti kepemilikan, nomor WhatsApp, foto bukti (opsional).
 * Output: klaim baru berstatus PENDING; layar kembali ke Detail dengan hasil "terkirim".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimFormScreen(
    onSubmitted: () -> Unit,
    onBack: () -> Unit,
    viewModel: ClaimFormViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::onPhotoSelected) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap -> bitmap?.let(viewModel::onCameraPhotoTaken) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else viewModel.showMessage("Izin kamera diperlukan untuk mengambil foto bukti.")
    }

    // Klaim berhasil dikirim → kembali ke Detail Report.
    LaunchedEffect(state.submitted) {
        if (state.submitted) {
            viewModel.consumeSubmitted()
            onSubmitted()
        }
    }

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
                title = { Text("Ajukan Klaim", fontWeight = FontWeight.Bold, color = DarkBlue) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (state.target != null && state.blockReason == null) {
                Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
                    Button(
                        onClick = viewModel::submit,
                        enabled = state.canSubmit,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .height(48.dp)
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                color = SurfaceWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.size(8.dp))
                            Text("Mengirim…")
                        } else {
                            Text("Kirim Klaim", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                state.isLoadingTarget -> Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = PrimaryBlue) }

                state.targetError != null -> ErrorBox(
                    message = state.targetError!!,
                    onRetry = viewModel::loadTarget
                )

                else -> {
                    state.target?.let { TargetCard(it) }

                    val blockReason = state.blockReason
                    if (blockReason != null) {
                        InfoBox(blockReason)
                    } else {
                        ClaimFields(
                            proofText = state.proofText,
                            proofError = state.fieldErrors[ClaimFormViewModel.FIELD_PROOF],
                            onProofChange = viewModel::setProofText,
                            whatsapp = state.contactWhatsapp,
                            whatsappError = state.fieldErrors[ClaimFormViewModel.FIELD_WHATSAPP],
                            onWhatsappChange = viewModel::setContactWhatsapp,
                            enabled = !state.isSubmitting
                        )

                        PhotoSection(
                            preview = state.photoBitmap?.asImageBitmap(),
                            enabled = !state.isSubmitting,
                            onCamera = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) cameraLauncher.launch(null)
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onGallery = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemove = viewModel::removePhoto
                        )
                    }
                }
            }
        }
    }
}

/** Ringkasan barang yang diklaim. */
@Composable
private fun TargetCard(target: ClaimTarget) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineColor)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (target.photoUrl != null) {
                AsyncImage(
                    model = target.photoUrl,
                    contentDescription = target.itemName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(SurfaceVariant, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Image, contentDescription = null, tint = SecondaryText) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(target.itemName, fontWeight = FontWeight.Bold, color = MainText, fontSize = 16.sp)
                Text(
                    listOfNotNull(target.categoryName, target.location).joinToString(" · "),
                    color = SecondaryText,
                    fontSize = 12.sp
                )
                Text(
                    "Ditemukan ${formatDate(target.eventDate)} · oleh ${target.reporterName ?: "-"}",
                    color = SecondaryText,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ClaimFields(
    proofText: String,
    proofError: String?,
    onProofChange: (String) -> Unit,
    whatsapp: String,
    whatsappError: String?,
    onWhatsappChange: (String) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = proofText,
            onValueChange = onProofChange,
            enabled = enabled,
            label = { Text("Bukti kepemilikan *") },
            placeholder = { Text("Contoh: di dalam dompet ada KTM atas nama saya dan foto keluarga") },
            isError = proofError != null,
            supportingText = {
                Text(
                    proofError ?: "${proofText.length}/${ClaimFormViewModel.MAX_PROOF_LENGTH} · " +
                    "sebutkan ciri yang hanya pemilik tahu"
                )
            },
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = whatsapp,
            onValueChange = onWhatsappChange,
            enabled = enabled,
            label = { Text("Nomor WhatsApp *") },
            placeholder = { Text("08xxxxxxxxxx") },
            isError = whatsappError != null,
            supportingText = { Text(whatsappError ?: "Dipakai pelapor untuk menghubungimu") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PhotoSection(
    preview: androidx.compose.ui.graphics.ImageBitmap?,
    enabled: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Foto bukti (opsional)", fontWeight = FontWeight.Medium, color = MainText, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
                .border(1.dp, OutlineColor, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = "Foto bukti",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(SurfaceWhite, CircleShape)
                ) { Icon(Icons.Outlined.Close, contentDescription = "Hapus foto") }
            } else {
                Text(
                    "Misal foto barang yang sama saat masih kamu pakai",
                    color = SecondaryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCamera,
                enabled = enabled,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Kamera", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onGallery,
                enabled = enabled,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Galeri", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun InfoBox(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceVariant, RoundedCornerShape(12.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = PrimaryBlue)
        Text(message, color = MainText, fontSize = 14.sp)
    }
}

@Composable
internal fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(message, color = ErrorRed, fontSize = 14.sp)
        OutlinedButton(onClick = onRetry, shape = CircleShape) { Text("Coba lagi") }
    }
}
