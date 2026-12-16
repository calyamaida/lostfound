package com.example.lostfound.ui.report

import android.graphics.Bitmap
import com.example.lostfound.data.model.Category
import com.example.lostfound.data.model.Report

data class ReportUiState(
    val categories: List<Category> = emptyList(),
    val isLoadingCategories: Boolean = false,
    val categoryError: String? = null,

    val reports: List<Report> = emptyList(),
    val isLoadingReports: Boolean = false,
    val reportError: String? = null,

    val type: String = "LOST",
    val itemName: String = "",
    val categoryId: Int? = null,
    val description: String = "",
    val characteristics: String = "",
    val location: String = "",
    val eventDate: String = "",
    val contactWhatsapp: String = "",

    val photoBytes: ByteArray? = null,
    val photoBitmap: Bitmap? = null,
    val photoLabel: String? = null,

    val isSubmitting: Boolean = false,
    val formError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val successMessage: String? = null,
    val lastCreatedReportId: String? = null
)