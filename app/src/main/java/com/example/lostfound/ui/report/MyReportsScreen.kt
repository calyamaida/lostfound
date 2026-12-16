package com.example.lostfound.ui.report

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.lostfound.data.model.Report
import java.text.SimpleDateFormat
import java.util.Locale

private val PageBackground = Color(0xFFF5F7FA)
private val PrimaryBlue = Color(0xFF2563A6)
private val DarkBlue = Color(0xFF184A7C)
private val PrimaryContainer = Color(0xFFE7F1FB)
private val Teal = Color(0xFF0F766E)
private val TealContainer = Color(0xFFDDF3EF)
private val Success = Color(0xFF15803D)
private val SuccessContainer = Color(0xFFDCFCE7)
private val NeutralText = Color(0xFF64748B)
private val NeutralContainer = Color(0xFFE9EFF5)
private val MainText = Color(0xFF182230)
private val SurfaceWhite = Color(0xFFFFFFFF)
private val SurfaceVariant = Color(0xFFEFF3F8)
private val Outline = Color(0xFFD8E0EA)

/**
 * Layar UC1: Laporan Saya.
 * onHomeClick dan onClaimsClick diisi jika bottom navigation dikelola layar ini.
 * Jika aplikasi sudah memiliki bottom navigation pada root Scaffold, biarkan keduanya null
 * agar navigasi tidak tampil dua kali.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyReportsScreen(
    viewModel: ReportFormViewModel,
    onAddClick: () -> Unit,
    onHomeClick: (() -> Unit)? = null,
    onClaimsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val showBottomNavigation = onHomeClick != null && onClaimsClick != null

    LaunchedEffect(Unit) {
        viewModel.loadInitialData()
    }

    LaunchedEffect(state.successMessage) {
        state.successMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSuccessMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Laporan Saya",
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkBlue
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite,
                    titleContentColor = DarkBlue
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                shape = RoundedCornerShape(12.dp),
                containerColor = PrimaryBlue,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Buat laporan",
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        bottomBar = {
            if (showBottomNavigation) {
                ReportBottomNavigation(
                    onHomeClick = onHomeClick!!,
                    onClaimsClick = onClaimsClick!!
                )
            }
        }
    ) { innerPadding ->
        when {
            state.isLoadingReports && state.reports.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                    Spacer(Modifier.height(12.dp))
                    Text("Memuat laporan...", color = NeutralText, fontSize = 14.sp)
                }
            }

            state.reportError != null && state.reports.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Laporan belum dapat dimuat",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MainText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.reportError ?: "Periksa koneksi internetmu.",
                        fontSize = 14.sp,
                        color = NeutralText,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = viewModel::loadMyReports) {
                        Text("Coba Lagi", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 16.dp,
                        end = 16.dp,
                        bottom = if (showBottomNavigation) 24.dp else 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "intro") {
                        Text(
                            text = "Pantau laporan barang hilang dan temuan yang kamu buat.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = NeutralText,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    if (state.reportError != null) {
                        item(key = "list-error") {
                            Text(
                                text = state.reportError ?: "",
                                color = Color(0xFFB91C1C),
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (state.reports.isEmpty()) {
                        item(key = "empty-state") {
                            EmptyReportsCard(onAddClick = onAddClick)
                        }
                    } else {
                        items(
                            items = state.reports,
                            key = { report -> report.id }
                        ) { report ->
                            ReportListItem(report = report)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportListItem(report: Report) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (!report.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = report.photoUrl,
                    contentDescription = "Foto ${report.itemName}",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceVariant),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PostAdd,
                        contentDescription = "Tidak ada foto",
                        tint = NeutralText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = report.itemName,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MainText
                    )
                    Text(
                        text = formatEventDate(report.eventDate),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = NeutralText,
                        maxLines = 1
                    )
                }

                val categoryAndLocation = listOfNotNull(
                    report.categoryName?.takeIf { it.isNotBlank() },
                    report.location.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                Text(
                    text = categoryAndLocation,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = NeutralText
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReportBadge(
                        text = if (report.type == "FOUND") "Temuan" else "Hilang",
                        background = if (report.type == "FOUND") TealContainer else PrimaryContainer,
                        foreground = if (report.type == "FOUND") Teal else DarkBlue
                    )
                    ReportBadge(
                        text = statusLabel(report.status),
                        background = if (report.status == "CLAIMED") SuccessContainer else NeutralContainer,
                        foreground = if (report.status == "CLAIMED") Success else Color(0xFF475569)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportBadge(
    text: String,
    background: Color,
    foreground: Color
) {
    Surface(color = background, contentColor = foreground, shape = CircleShape) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun EmptyReportsCard(onAddClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PostAdd,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "Belum Ada Laporan",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MainText
            )
            Text(
                text = "Kamu belum membuat laporan barang. Yuk, mulai laporkan barang yang hilang atau ditemukan.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = NeutralText,
                textAlign = TextAlign.Center
            )
            androidx.compose.material3.Button(
                onClick = onAddClick,
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text("Buat Laporan", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ReportBottomNavigation(
    onHomeClick: () -> Unit,
    onClaimsClick: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Outline),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavigationItem(
                modifier = Modifier.weight(1f),
                label = "Beranda",
                selected = false,
                icon = { Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(22.dp)) },
                onClick = onHomeClick
            )
            BottomNavigationItem(
                modifier = Modifier.weight(1f),
                label = "Lapor",
                selected = true,
                icon = { Icon(Icons.Outlined.AddBox, contentDescription = null, modifier = Modifier.size(22.dp)) },
                onClick = {}
            )
            BottomNavigationItem(
                modifier = Modifier.weight(1f),
                label = "Klaim",
                selected = false,
                icon = { Icon(Icons.Outlined.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(22.dp)) },
                onClick = onClaimsClick
            )
        }
    }
}

@Composable
private fun BottomNavigationItem(
    modifier: Modifier,
    label: String,
    selected: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val contentColor = if (selected) PrimaryBlue else NeutralText
    Column(
        modifier = modifier
            .clickable(enabled = !selected, onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) PrimaryContainer else Color.Transparent)
                .padding(horizontal = 20.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor
            ) {
                icon()
            }
        }
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor
        )
    }
}

private fun statusLabel(status: String): String = when (status.uppercase(Locale.ROOT)) {
    "OPEN" -> "Terbuka"
    "CLAIMED" -> "Sudah Diklaim"
    "CLOSED" -> "Ditutup"
    else -> status
}

private fun formatEventDate(value: String): String {
    if (value.isBlank()) return ""
    return try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = input.parse(value.take(10)) ?: return value
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(date)
    } catch (_: Exception) {
        value
    }
}