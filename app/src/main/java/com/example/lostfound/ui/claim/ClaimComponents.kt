package com.example.lostfound.ui.claim

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lostfound.data.model.ClaimStatus
import java.text.SimpleDateFormat
import java.util.Locale

// Palet disamakan dengan layar UC1 agar tampilan aplikasi konsisten.
internal val PageBackground = Color(0xFFF5F7FA)
internal val PrimaryBlue = Color(0xFF2563A6)
internal val DarkBlue = Color(0xFF184A7C)
internal val MainText = Color(0xFF182230)
internal val SecondaryText = Color(0xFF64748B)
internal val SurfaceWhite = Color(0xFFFFFFFF)
internal val SurfaceVariant = Color(0xFFEFF3F8)
internal val OutlineColor = Color(0xFFD8E0EA)
internal val ErrorRed = Color(0xFFB91C1C)
private val PendingText = Color(0xFF92400E)
private val PendingContainer = Color(0xFFFEF3C7)
private val SuccessText = Color(0xFF15803D)
private val SuccessContainer = Color(0xFFDCFCE7)
private val RejectedContainer = Color(0xFFFEE2E2)

/** Chip status klaim: Menunggu (kuning), Diterima (hijau), Ditolak (merah). */
@Composable
internal fun ClaimStatusChip(status: String, modifier: Modifier = Modifier) {
    val (label, textColor, container) = when (status) {
        ClaimStatus.APPROVED -> Triple("Diterima", SuccessText, SuccessContainer)
        ClaimStatus.REJECTED -> Triple("Ditolak", ErrorRed, RejectedContainer)
        else -> Triple("Menunggu", PendingText, PendingContainer)
    }
    Text(
        text = label,
        color = textColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** "2026-12-16T04:27:44.004+00:00" → "16 Des 2026". */
internal fun formatDate(isoDate: String?): String {
    if (isoDate.isNullOrBlank() || isoDate.length < 10) return "-"
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate.take(10))
        SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("id-ID")).format(parsed!!)
    }.getOrDefault(isoDate.take(10))
}

/**
 * Buka chat WhatsApp lewat intent https://wa.me/<nomor>.
 * Nomor 08xx diubah menjadi 628xx sesuai format internasional.
 */
internal fun openWhatsApp(context: Context, phone: String?, message: String) {
    val digits = phone.orEmpty().filter { it.isDigit() }
    if (digits.isBlank()) {
        Toast.makeText(context, "Nomor WhatsApp tidak tersedia.", Toast.LENGTH_SHORT).show()
        return
    }
    val international = if (digits.startsWith("0")) "62" + digits.drop(1) else digits
    val uri = Uri.parse("https://wa.me/$international?text=${Uri.encode(message)}")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi untuk membuka WhatsApp.", Toast.LENGTH_SHORT).show()
    }
}
