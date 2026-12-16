package com.example.lostfound.data.model

/** Status klaim, sama dengan nilai CHECK constraint di tabel claims. */
object ClaimStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

data class Claim(
    val id: String,
    val reportId: String,
    val claimantId: String,
    val claimantName: String?,
    val proofText: String,
    val proofPhotoUrl: String?,
    val contactWhatsapp: String,
    val status: String,
    val reviewerNote: String?,
    val createdAt: String,
    val reviewedAt: String?,
    // Data report yang diklaim (dari embed)
    val itemName: String?,
    val reportPhotoUrl: String?,
    val reportStatus: String?,
    val reporterId: String?,
    val reporterName: String?,
    val reporterWhatsapp: String?
)

/** Report yang sedang diklaim di Form Klaim. */
data class ClaimTarget(
    val id: String,
    val reporterId: String,
    val reporterName: String?,
    val type: String,
    val itemName: String,
    val categoryName: String?,
    val location: String,
    val eventDate: String,
    val photoUrl: String?,
    val status: String
)
