package com.example.lostfound.ui.report

import android.graphics.Bitmap
import com.example.lostfound.data.model.Category
import com.example.lostfound.data.model.Report

/** Satu state untuk Form Report dan Laporan Saya. */
data class ReportUiState(
    val reports: List<Report> = emptyList(),
    val categories: List<Category> = emptyList(),

    val type: String = "LOST",
    val itemName: String = "",
    val categoryId: Int? = null,
    val description: String = "",
    val characteristics: String = "",
    val location: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val eventDate: String = "",
    val contactWhatsapp: String = "",

    val photoBytes: ByteArray? = null,
    val photoBitmap: Bitmap? = null,
    val photoLabel: String? = null,

    val isLoadingReports: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val isSubmitting: Boolean = false,
    val reportError: String? = null,
    val categoryError: String? = null,
    val formError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val successMessage: String? = null,
    val lastCreatedReportId: String? = null
)