package com.example.lostfound.ui.browse

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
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
private val ErrorRed = Color(0xFFB91C1C)
private val ErrorContainer = Color(0xFFFEE2E2)
private val MainText = Color(0xFF182230)
private val SecondaryText = Color(0xFF64748B)
private val SurfaceWhite = Color(0xFFFFFFFF)
private val SurfaceVariant = Color(0xFFEFF3F8)
private val Outline = Color(0xFFD8E0EA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenDetail: (String) -> Unit,
    onMyReportsClick: () -> Unit,
    onClaimsClick: () -> Unit,
    viewModel: BrowseViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadInitialData() }

    Scaffold(
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = "Lost & Found Kampus",
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )
                        Text(
                            text = "Temukan barang, bantu sesama",
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = SecondaryText
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang", tint = PrimaryBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            MainBottomNavigation(
                selectedTab = "home",
                onHomeClick = {},
                onReportsClick = onMyReportsClick,
                onClaimsClick = onClaimsClick
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "welcome") {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Halo, Mahasiswa!",
                            fontSize = 23.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )
                        Text(
                            text = "Cari barang yang hilang atau bantu pemiliknya menemukannya kembali.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = SecondaryText
                        )
                    }
                }

                item(key = "search") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Cari nama barang atau deskripsi...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = SecondaryText) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = Outline,
                            cursorColor = PrimaryBlue
                        )
                    )
                }

                item(key = "type-filters") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = state.selectedType == "ALL",
                            onClick = { viewModel.setType("ALL") },
                            label = { Text("Semua") }
                        )
                        FilterChip(
                            selected = state.selectedType == "LOST",
                            onClick = { viewModel.setType("LOST") },
                            label = { Text("Hilang") }
                        )
                        FilterChip(
                            selected = state.selectedType == "FOUND",
                            onClick = { viewModel.setType("FOUND") },
                            label = { Text("Temuan") }
                        )
                    }
                }

                item(key = "category-filter") {
                    Box {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .clickable { categoryMenuExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Tune, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                                Text(
                                    text = state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name
                                        ?: "Semua Kategori",
                                    modifier = Modifier.weight(1f),
                                    color = MainText,
                                    fontSize = 14.sp
                                )
                                Icon(Icons.Outlined.ExpandMore, contentDescription = "Pilih kategori", tint = SecondaryText)
                            }
                        }
                        DropdownMenu(
                            expanded = categoryMenuExpanded,
                            onDismissRequest = { categoryMenuExpanded = false },
                            modifier = Modifier.background(SurfaceWhite)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Semua Kategori") },
                                onClick = {
                                    categoryMenuExpanded = false
                                    viewModel.setCategory(null)
                                }
                            )
                            state.categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.name) },
                                    onClick = {
                                        categoryMenuExpanded = false
                                        viewModel.setCategory(category.id)
                                    }
                                )
                            }
                        }
                    }
                    state.categoryError?.let {
                        Text(it, color = ErrorRed, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }

                item(key = "section-title") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Laporan Terbaru",
                            modifier = Modifier.weight(1f),
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MainText
                        )
                        Text(
                            text = "${state.reports.size} laporan",
                            fontSize = 12.sp,
                            color = SecondaryText
                        )
                    }
                }

                if (state.isLoading && state.reports.isEmpty()) {
                    item(key = "loading") { LoadingState("Memuat laporan...") }
                } else if (state.errorMessage != null && state.reports.isEmpty()) {
                    item(key = "error") {
                        ErrorState(message = state.errorMessage ?: "Laporan gagal dimuat.", onRetry = viewModel::retry)
                    }
                } else if (state.reports.isEmpty()) {
                    item(key = "empty") { EmptyBrowseState() }
                } else {
                    if (state.errorMessage != null) {
                        item(key = "inline-error") {
                            Text(
                                text = state.errorMessage ?: "",
                                color = ErrorRed,
                                fontSize = 12.sp
                            )
                        }
                    }
                    items(items = state.reports, key = { it.id }) { report ->
                        BrowseReportCard(report = report, onClick = { onOpenDetail(report.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseReportCard(report: Report, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!report.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = report.photoUrl,
                        contentDescription = "Foto ${report.itemName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(27.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = report.itemName,
                        modifier = Modifier.weight(1f),
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MainText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(formatDate(report.eventDate), fontSize = 11.sp, color = SecondaryText)
                }
                Text(
                    text = listOfNotNull(report.categoryName, report.location).joinToString(" • "),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TypeBadge(report.type)
                    StatusBadge(report.status)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    reportId: String,
    onBack: () -> Unit,
    onClaim: () -> Unit,
    viewModel: DetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(reportId) { viewModel.load(reportId) }

    val report = state.report
    val isOwnReport = report != null && state.currentUserId != null && report.userId == state.currentUserId
    val canClaim = report != null && report.type == "FOUND" && report.status == "OPEN" && !isOwnReport
    val canContact = report != null && report.type == "LOST" && !isOwnReport

    Scaffold(
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text("Detail Laporan", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkBlue)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali", tint = MainText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            if (report != null && (canClaim || canContact)) {
                Surface(color = SurfaceWhite, border = BorderStroke(1.dp, Outline), shadowElevation = 2.dp) {
                    Button(
                        onClick = {
                            if (canClaim) onClaim()
                            else openWhatsApp(context, report.contactWhatsapp)
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(50.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = if (canClaim) Icons.Outlined.CheckCircle else Icons.Outlined.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (canClaim) "Ajukan Klaim" else "Hubungi via WhatsApp", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            state.isLoading -> LoadingState(
                message = "Memuat detail laporan...",
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            )
            state.errorMessage != null || report == null -> ErrorState(
                message = state.errorMessage ?: "Detail laporan tidak tersedia.",
                onRetry = { viewModel.retry(reportId) },
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            )
            else -> {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(224.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!report.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = report.photoUrl,
                                    contentDescription = "Foto ${report.itemName}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(56.dp))
                            }
                        }
                    }
                    item(key = "headline") {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                TypeBadge(report.type)
                                StatusBadge(report.status)
                            }
                            Text(
                                report.itemName,
                                fontSize = 23.sp,
                                lineHeight = 29.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkBlue
                            )
                            Text(
                                report.categoryName ?: "Kategori tidak tersedia",
                                fontSize = 13.sp,
                                color = SecondaryText
                            )
                        }
                    }
                    item(key = "description") {
                        DetailInfoCard {
                            DetailSection(
                                icon = { Icon(Icons.Outlined.Description, contentDescription = null, tint = PrimaryBlue) },
                                title = "Deskripsi Barang",
                                value = report.description?.takeIf { it.isNotBlank() } ?: "Tidak ada deskripsi tambahan."
                            )
                            Spacer(Modifier.height(15.dp))
                            DetailSection(
                                icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = PrimaryBlue) },
                                title = "Ciri Khusus",
                                value = report.characteristics?.takeIf { it.isNotBlank() } ?: "Tidak ada ciri khusus yang ditambahkan."
                            )
                        }
                    }
                    item(key = "location-date") {
                        DetailInfoCard {
                            DetailSection(
                                icon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = PrimaryBlue) },
                                title = "Lokasi Kejadian",
                                value = report.location
                            )
                            Spacer(Modifier.height(15.dp))
                            DetailSection(
                                icon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = PrimaryBlue) },
                                title = "Tanggal Kejadian",
                                value = formatDate(report.eventDate)
                            )
                        }
                    }
                    item(key = "reporter") {
                        DetailInfoCard {
                            DetailSection(
                                icon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = PrimaryBlue) },
                                title = "Informasi Pelapor",
                                value = report.reporterName?.takeIf { it.isNotBlank() } ?: "Pengguna Kampus"
                            )
                        }
                    }
                    if (isOwnReport || (!canClaim && report.type == "FOUND")) {
                        item(key = "notice") {
                            val message = when {
                                isOwnReport -> "Ini laporan yang kamu buat. Pengajuan klaim hanya tersedia untuk laporan milik pengguna lain."
                                report.status == "CLAIMED" -> "Barang ini sudah diklaim oleh pemiliknya."
                                report.status == "CLOSED" -> "Laporan ini sudah ditutup."
                                else -> "Pengajuan klaim tidak tersedia untuk laporan ini."
                            }
                            NoticeCard(message)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) { content() }
    }
}

@Composable
private fun DetailSection(icon: @Composable () -> Unit, title: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(PrimaryContainer),
            contentAlignment = Alignment.Center
        ) { icon() }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DarkBlue)
            Text(value, fontSize = 14.sp, lineHeight = 20.sp, color = MainText)
        }
    }
}

@Composable
private fun NoticeCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = PrimaryContainer
    ) {
        Text(message, modifier = Modifier.padding(14.dp), fontSize = 13.sp, lineHeight = 19.sp, color = DarkBlue)
    }
}

@Composable
private fun TypeBadge(type: String) {
    val found = type.equals("FOUND", ignoreCase = true)
    SmallBadge(
        text = if (found) "Temuan" else "Hilang",
        background = if (found) TealContainer else PrimaryContainer,
        foreground = if (found) Teal else DarkBlue
    )
}

@Composable
private fun StatusBadge(status: String) {
    val isClaimed = status.equals("CLAIMED", ignoreCase = true)
    val isClosed = status.equals("CLOSED", ignoreCase = true)
    SmallBadge(
        text = when (status.uppercase(Locale.ROOT)) {
            "OPEN" -> "Terbuka"
            "CLAIMED" -> "Sudah Diklaim"
            "CLOSED" -> "Ditutup"
            else -> status
        },
        background = if (isClaimed) SuccessContainer else if (isClosed) SurfaceVariant else Color(0xFFE9EFF5),
        foreground = if (isClaimed) Success else SecondaryText
    )
}

@Composable
private fun SmallBadge(text: String, background: Color, foreground: Color) {
    Surface(color = background, contentColor = foreground, shape = CircleShape) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = PrimaryBlue)
        Spacer(Modifier.height(12.dp))
        Text(message, fontSize = 14.sp, color = SecondaryText, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(10.dp))
        Text("Laporan belum dapat dimuat", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MainText)
        Text(message, modifier = Modifier.padding(top = 5.dp), fontSize = 13.sp, lineHeight = 19.sp, color = SecondaryText, textAlign = TextAlign.Center)
        TextButton(onClick = onRetry) { Text("Coba Lagi", color = PrimaryBlue, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun EmptyBrowseState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape).background(PrimaryContainer),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.Search, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(30.dp)) }
        Text("Barang Tidak Ditemukan", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MainText)
        Text(
            "Coba gunakan kata kunci atau kategori lain.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SecondaryText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MainBottomNavigation(
    selectedTab: String,
    onHomeClick: () -> Unit,
    onReportsClick: () -> Unit,
    onClaimsClick: () -> Unit
) {
    Surface(color = SurfaceWhite, border = BorderStroke(1.dp, Outline), shadowElevation = 1.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavigationItem(
                modifier = Modifier.weight(1f),
                label = "Beranda",
                selected = selectedTab == "home",
                icon = { Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(22.dp)) },
                onClick = onHomeClick
            )
            BottomNavigationItem(
                modifier = Modifier.weight(1f),
                label = "Lapor",
                selected = selectedTab == "reports",
                icon = { Icon(Icons.Outlined.AddBox, contentDescription = null, modifier = Modifier.size(22.dp)) },
                onClick = onReportsClick
            )
            BottomNavigationItem(
                modifier = Modifier.weight(1f),
                label = "Klaim",
                selected = selectedTab == "claims",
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
    val contentColor = if (selected) PrimaryBlue else SecondaryText
    Column(
        modifier = modifier.clickable(enabled = !selected, onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier.clip(CircleShape)
                .background(if (selected) PrimaryContainer else Color.Transparent)
                .padding(horizontal = 20.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor
            ) { icon() }
        }
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = contentColor)
    }
}

/** Placeholder sementara sampai PIC UC3 mengintegrasikan layar Klaim. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimsPlaceholderScreen(
    onHomeClick: () -> Unit,
    onMyReportsClick: () -> Unit
) {
    Scaffold(
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = { Text("Klaim", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkBlue) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            MainBottomNavigation(
                selectedTab = "claims",
                onHomeClick = onHomeClick,
                onReportsClick = onMyReportsClick,
                onClaimsClick = {}
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.AssignmentTurnedIn, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Fitur Klaim", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DarkBlue)
            Text(
                "Halaman Klaim akan tersedia setelah integrasi use case 3.",
                modifier = Modifier.padding(top = 6.dp),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = SecondaryText,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Placeholder route agar tombol Ajukan Klaim dari UC2 tidak menuju route yang belum terdaftar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimFormPlaceholderScreen(reportId: String, onBack: () -> Unit) {
    Scaffold(
        containerColor = PageBackground,
        topBar = {
            TopAppBar(
                title = { Text("Ajukan Klaim", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkBlue) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali", tint = MainText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Form Klaim", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DarkBlue)
            Text("Form UC3 akan diintegrasikan oleh anggota yang menangani fitur klaim.", modifier = Modifier.padding(top = 8.dp), color = SecondaryText, textAlign = TextAlign.Center)
            Text("Report ID: $reportId", modifier = Modifier.padding(top = 12.dp), fontSize = 11.sp, color = SecondaryText)
        }
    }
}

private fun openWhatsApp(context: android.content.Context, phone: String) {
    val digits = phone.filter { it.isDigit() }
    val international = when {
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("62") -> digits
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
    if (international.isBlank()) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$international"))
    runCatching { context.startActivity(intent) }
}

private fun formatDate(value: String): String {
    if (value.isBlank()) return "-"
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(value.take(10)) ?: return value
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(date)
    }.getOrDefault(value)
}
