package com.example.lostfound.data.remote.dto

import com.example.lostfound.data.model.Claim
import com.example.lostfound.data.model.ClaimTarget
import com.google.gson.annotations.SerializedName

/** Relasi ke public.profiles, hasil embed `profiles(full_name)`. */
data class ProfileRelation(
    @SerializedName("full_name") val fullName: String?
)

/**
 * Report yang ikut terbawa di respons klaim lewat embed
 * `reports(item_name,photo_url,contact_whatsapp,user_id,status,profiles(full_name))`.
 */
data class ClaimReportRelation(
    @SerializedName("item_name") val itemName: String?,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("contact_whatsapp") val contactWhatsapp: String?,
    @SerializedName("user_id") val userId: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("profiles") val reporter: ProfileRelation?
)

/** Satu baris tabel claims dari GET/POST/PATCH/DELETE /rest/v1/claims. */
data class ClaimResponse(
    @SerializedName("id") val id: String,
    @SerializedName("report_id") val reportId: String,
    @SerializedName("claimant_id") val claimantId: String,
    @SerializedName("proof_text") val proofText: String,
    @SerializedName("proof_photo_url") val proofPhotoUrl: String?,
    @SerializedName("contact_whatsapp") val contactWhatsapp: String,
    @SerializedName("status") val status: String,
    @SerializedName("reviewer_note") val reviewerNote: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("reviewed_at") val reviewedAt: String?,
    @SerializedName("reports") val report: ClaimReportRelation? = null,
    @SerializedName("profiles") val claimant: ProfileRelation? = null
) {
    fun toClaim(): Claim = Claim(
        id = id,
        reportId = reportId,
        claimantId = claimantId,
        claimantName = claimant?.fullName,
        proofText = proofText,
        proofPhotoUrl = proofPhotoUrl,
        contactWhatsapp = contactWhatsapp,
        status = status,
        reviewerNote = reviewerNote,
        createdAt = createdAt,
        reviewedAt = reviewedAt,
        itemName = report?.itemName,
        reportPhotoUrl = report?.photoUrl,
        reportStatus = report?.status,
        reporterId = report?.userId,
        reporterName = report?.reporter?.fullName,
        reporterWhatsapp = report?.contactWhatsapp
    )
}

/** Body POST /rest/v1/claims. claimant_id, status, dan created_at diisi database. */
data class CreateClaimRequest(
    @SerializedName("report_id") val reportId: String,
    @SerializedName("proof_text") val proofText: String,
    @SerializedName("proof_photo_url") val proofPhotoUrl: String?,
    @SerializedName("contact_whatsapp") val contactWhatsapp: String
)

/** Body PATCH /rest/v1/claims saat pelapor menerima atau menolak klaim. */
data class ClaimDecisionRequest(
    @SerializedName("status") val status: String,
    @SerializedName("reviewer_note") val reviewerNote: String?,
    @SerializedName("reviewed_at") val reviewedAt: String
)

/** Ringkasan report yang akan diklaim, ditampilkan di bagian atas Form Klaim. */
data class ClaimTargetResponse(
    @SerializedName("id") val id: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("type") val type: String,
    @SerializedName("item_name") val itemName: String,
    @SerializedName("location") val location: String,
    @SerializedName("event_date") val eventDate: String,
    @SerializedName("photo_url") val photoUrl: String?,
    @SerializedName("status") val status: String,
    @SerializedName("categories") val category: CategoryRelation?,
    @SerializedName("profiles") val reporter: ProfileRelation?
) {
    fun toClaimTarget(): ClaimTarget = ClaimTarget(
        id = id,
        reporterId = userId,
        reporterName = reporter?.fullName,
        type = type,
        itemName = itemName,
        categoryName = category?.name,
        location = location,
        eventDate = eventDate,
        photoUrl = photoUrl,
        status = status
    )
}

/** Dipakai untuk mengecek apakah user sudah punya klaim PENDING pada report yang sama. */
data class ClaimIdResponse(
    @SerializedName("id") val id: String
)
