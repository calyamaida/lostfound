package com.example.lostfound.ui.report

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val PageBackground = Color(0xFFF5F7FA)
private val PrimaryBlue = Color(0xFF2563A6)
private val DarkBlue = Color(0xFF184A7C)
private val PrimaryContainer = Color(0xFFE7F1FB)
private val Teal = Color(0xFF0F766E)
private val TealContainer = Color(0xFFDDF3EF)
private val MainText = Color(0xFF182230)
private val SecondaryText = Color(0xFF617087)
private val SurfaceWhite = Color(0xFFFFFFFF)
private val SurfaceVariant = Color(0xFFEFF3F8)
private val Outline = Color(0xFFD8E0EA)
private val ErrorRed = Color(0xFFB91C1C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportFormScreen(
    viewModel: ReportFormViewModel,
    onBack: () -> Unit,
    onReportCreated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var locationPickerOpen by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.onPhotoSelected(it.toString()) } }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap -> bitmap?.let(viewModel::onCameraPhotoTaken) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else viewModel.showFormError("Izin kamera diperlukan untuk mengambil foto.")
    }

    LaunchedEffect(Unit) {
        viewModel.loadInitialData()
    }

    LaunchedEffect(state.lastCreatedReportId) {
        state.lastCreatedReportId?.let { reportId ->
            onReportCreated(reportId)
            viewModel.clearCreatedReportId()
        }
    }

    LaunchedEffect(state.formError) {
        state.formError?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearFormError()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Buat Laporan",
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkBlue
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowBack,
                            contentDescription = "Kembali ke Laporan Saya",
                            tint = MainText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite,
                    titleContentColor = DarkBlue
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Outline)
                    .imePadding()
            ) {
                Button(
                    onClick = viewModel::submitReport,
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = Color.White,
                        disabledContainerColor = PrimaryBlue.copy(alpha = 0.55f),
                        disabledContentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.size(8.dp))
                        Text("Mengirim...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Kirim Laporan", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Lengkapi informasi barang agar mudah ditemukan.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = SecondaryText
            )

            // Jenis Laporan
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(label = "Jenis Laporan", required = true, color = DarkBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportTypeButton(
                        modifier = Modifier.weight(1f),
                        selected = state.type == "LOST",
                        label = "Barang Hilang",
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        selectedBackground = PrimaryContainer,
                        selectedBorder = PrimaryBlue,
                        selectedContent = DarkBlue,
                        onClick = { viewModel.setType("LOST") }
                    )
                    ReportTypeButton(
                        modifier = Modifier.weight(1f),
                        selected = state.type == "FOUND",
                        label = "Barang Temuan",
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        selectedBackground = TealContainer,
                        selectedBorder = Teal,
                        selectedContent = Teal,
                        onClick = { viewModel.setType("FOUND") }
                    )
                }
                FieldError(state.fieldErrors["type"])
            }

            // Nama Barang
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequiredLabel("Nama Barang", required = true)
                ReportTextInput(
                    value = state.itemName,
                    onValueChange = viewModel::setItemName,
                    placeholder = "Contoh: Kartu Mahasiswa / Dompet Hitam",
                    isError = state.fieldErrors.containsKey("itemName")
                )
                FieldError(state.fieldErrors["itemName"])
            }

            // Kategori dari Supabase REST API
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequiredLabel("Kategori", required = true)
                Box {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { categoryMenuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (state.fieldErrors.containsKey("categoryId")) ErrorRed else Outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val selectedCategory = state.categories.firstOrNull { it.id == state.categoryId }
                            Text(
                                text = selectedCategory?.name ?: "Pilih kategori barang",
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                color = if (selectedCategory == null) Color(0xFF98A2B3) else MainText
                            )
                            if (state.isLoadingCategories) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = PrimaryBlue,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.ExpandMore,
                                    contentDescription = "Pilih kategori",
                                    tint = SecondaryText
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        state.categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name, fontSize = 14.sp) },
                                onClick = {
                                    viewModel.setCategory(category.id)
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                FieldError(state.fieldErrors["categoryId"])
                state.categoryError?.let { error ->
                    Text(error, color = ErrorRed, fontSize = 12.sp, lineHeight = 16.sp)
                    TextButton(onClick = viewModel::loadCategories) {
                        Text("Muat Ulang Kategori", color = PrimaryBlue)
                    }
                }
                if (!state.isLoadingCategories && state.categories.isEmpty() && state.categoryError == null) {
                    Text(
                        text = "Kategori belum tersedia.",
                        color = SecondaryText,
                        fontSize = 12.sp
                    )
                }
            }

            // Deskripsi Barang (opsional)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequiredLabel("Deskripsi Barang", required = false)
                ReportTextInput(
                    value = state.description,
                    onValueChange = viewModel::setDescription,
                    placeholder = "Jelaskan kondisi umum, warna, atau merek barang...",
                    minHeight = 88.dp,
                    maxLines = 4
                )
            }

            // Ciri Khusus (opsional)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequiredLabel("Ciri Khusus", required = false)
                ReportTextInput(
                    value = state.characteristics,
                    onValueChange = viewModel::setCharacteristics,
                    placeholder = "Contoh: Ada stiker, goresan di sudut, atau gantungan kunci...",
                    minHeight = 76.dp,
                    maxLines = 3
                )
            }

            // Lokasi Kejadian: deskripsi teks tetap disimpan, titik koordinat dipilih lewat peta.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel("Lokasi Kejadian", required = true)
                ReportTextInput(
                    value = state.location,
                    onValueChange = viewModel::setLocation,
                    placeholder = "Contoh: Gedung F, Lantai 2, Ruang F2.3",
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    isError = state.fieldErrors.containsKey("location")
                )
                FieldError(state.fieldErrors["location"])

                OutlinedButton(
                    onClick = { locationPickerOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (state.latitude != null && state.longitude != null) {
                            "Ubah Titik di Peta"
                        } else {
                            "Tentukan Titik di Peta"
                        }
                    )
                }

                if (state.latitude != null && state.longitude != null) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Titik dipilih: %.6f, %.6f",
                            state.latitude,
                            state.longitude
                        ),
                        color = Teal,
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        text = "Pilih titik pada peta sebagai lokasi kejadian barang.",
                        color = SecondaryText,
                        fontSize = 12.sp
                    )
                }
                FieldError(state.fieldErrors["coordinates"])
            }

            if (locationPickerOpen) {
                LocationPickerDialog(
                    initialLatitude = state.latitude,
                    initialLongitude = state.longitude,
                    onDismiss = { locationPickerOpen = false },
                    onConfirm = { latitude, longitude ->
                        viewModel.setCoordinates(latitude, longitude)
                        locationPickerOpen = false
                    }
                )
            }

            // Tanggal Kejadian
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequiredLabel("Tanggal Kejadian", required = true)
                val selectedDate = state.eventDate.takeIf { it.isNotBlank() }
                    ?.let(::formatDisplayDate) ?: "Pilih tanggal kejadian"
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            val calendar = Calendar.getInstance()
                            parseIsoDate(state.eventDate)?.let { calendar.time = it }
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    viewModel.setEventDate("%04d-%02d-%02d".format(year, month + 1, dayOfMonth))
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceWhite,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (state.fieldErrors.containsKey("eventDate")) ErrorRed else Outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(20.dp))
                        Text(
                            text = selectedDate,
                            fontSize = 14.sp,
                            color = if (state.eventDate.isBlank()) Color(0xFF98A2B3) else MainText
                        )
                    }
                }
                FieldError(state.fieldErrors["eventDate"])
            }

            // Nomor WhatsApp
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequiredLabel("Nomor WhatsApp", required = true)
                ReportTextInput(
                    value = state.contactWhatsapp,
                    onValueChange = viewModel::setContactWhatsapp,
                    placeholder = "Contoh: 081234567890",
                    leadingIcon = {
                        Icon(Icons.Outlined.Call, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(20.dp))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = state.fieldErrors.containsKey("contactWhatsapp")
                )
                FieldError(state.fieldErrors["contactWhatsapp"])
            }

            // Foto Barang (opsional)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, Outline),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Foto Barang (Opsional)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DarkBlue
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceVariant)
                            .border(
                                width = 1.dp,
                                color = Outline,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.photoBitmap != null) {
                            Image(
                                bitmap = state.photoBitmap!!.asImageBitmap(),
                                contentDescription = "Pratinjau foto barang",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = viewModel::removePhoto,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Hapus foto",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.AddAPhoto,
                                    contentDescription = null,
                                    tint = SecondaryText,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Belum ada foto dipilih",
                                    fontSize = 12.sp,
                                    color = SecondaryText
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val hasCameraPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCameraPermission) cameraLauncher.launch(null)
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Ambil Foto", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Pilih dari Galeri", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            state.formError?.let { message ->
                Text(message, color = ErrorRed, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RequiredLabel(
    label: String,
    required: Boolean,
    color: Color = MainText
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
        if (required) {
            Text(" *", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ReportTypeButton(
    modifier: Modifier,
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    selectedBackground: Color,
    selectedBorder: Color,
    selectedContent: Color,
    onClick: () -> Unit
) {
    val foreground = if (selected) selectedContent else SecondaryText
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedBackground else SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) selectedBorder else Outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides foreground
            ) {
                icon()
            }
            Spacer(Modifier.size(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    minHeight: androidx.compose.ui.unit.Dp = 48.dp,
    maxLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isError) ErrorRed else Outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = if (maxLines == 1) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            leadingIcon?.invoke()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = if (maxLines == 1) 22.dp else minHeight - 24.dp)
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Color(0xFF98A2B3)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = maxLines == 1,
                    maxLines = maxLines,
                    keyboardOptions = keyboardOptions,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MainText,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(PrimaryBlue)
                )
            }
        }
    }
}

@Composable
private fun FieldError(message: String?) {
    if (!message.isNullOrBlank()) {
        Text(
            text = message,
            color = ErrorRed,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

private fun formatDisplayDate(value: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value.take(10)) ?: return value
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(date)
    } catch (_: Exception) {
        value
    }
}

private fun parseIsoDate(value: String): java.util.Date? {
    if (value.isBlank()) return null
    return try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value.take(10))
    } catch (_: Exception) {
        null
    }
}