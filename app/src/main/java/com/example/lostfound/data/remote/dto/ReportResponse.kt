package com.example.lostfound.data.remote.dto

import com.example.lostfound.data.model.Report
import com.google.gson.annotations.SerializedName

data class ReportResponse(
    @SerializedName("id") val id: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("type") val type: String,
    @SerializedName("item_name") val itemName: String,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("categories") val category: CategoryRelation?,
    @SerializedName("description") val description: String?,
    @SerializedName("characteristics") val characteristics: String?,
    @SerializedName("location") val location: String,
    @SerializedName("event_date") val eventDate: String,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("contact_whatsapp") val contactWhatsapp: String,
    @SerializedName("status") val status: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String?,
    @SerializedName("profiles") val profile: ProfileRelation? = null
) {
    fun toReport(): Report = Report(
        id = id,
        userId = userId,
        type = type,
        itemName = itemName,
        categoryId = categoryId,
        categoryName = category?.name,
        description = description,
        characteristics = characteristics,
        location = location,
        eventDate = eventDate,
        photoUrl = photoUrl,
        contactWhatsapp = contactWhatsapp,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
        reporterName = profile?.fullName
    )
}

data class CategoryRelation(
    @SerializedName("name") val name: String
)

data class ProfileRelation(
    @SerializedName("full_name") val fullName: String?
)
