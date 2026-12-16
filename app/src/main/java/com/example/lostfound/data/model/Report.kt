package com.example.lostfound.data.model

data class Report(
    val id: String,
    val userId: String,
    val type: String,
    val itemName: String,
    val categoryId: Int,
    val categoryName: String?,
    val description: String?,
    val characteristics: String?,
    val location: String,
    val eventDate: String,
    val photoUrl: String?,
    val contactWhatsapp: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String?,
    // Null diperbolehkan untuk report lama yang dibuat sebelum fitur peta.
    val latitude: Double? = null,
    val longitude: Double? = null,
    // Diisi pada respons Detail Report dari relasi profiles(full_name).
    // Default null menjaga kompatibilitas pemanggil Report yang sudah ada.
    val reporterName: String? = null,
)
