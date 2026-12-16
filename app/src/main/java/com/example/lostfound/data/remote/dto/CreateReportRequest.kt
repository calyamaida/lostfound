package com.example.lostfound.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Body POST ke /rest/v1/reports. Kolom otomatis tidak dikirim dari Android. */
data class CreateReportRequest(
    @SerializedName("type") val type: String,
    @SerializedName("item_name") val itemName: String,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("description") val description: String?,
    @SerializedName("characteristics") val characteristics: String?,
    @SerializedName("location") val location: String,
    @SerializedName("event_date") val eventDate: String,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("contact_whatsapp") val contactWhatsapp: String,
    val latitude: Double,
    val longitude: Double
)