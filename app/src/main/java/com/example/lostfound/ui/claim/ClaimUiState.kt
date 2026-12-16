package com.example.lostfound.ui.claim

import android.graphics.Bitmap
import com.example.lostfound.data.model.Claim
import com.example.lostfound.data.model.ClaimTarget

/** State layar Form Klaim. Disimpan di ViewModel sehingga aman saat layar diputar. */
data class ClaimFormUiState(
    val target: ClaimTarget? = null,
    val blockReason: String? = null,
    val isLoadingTarget: Boolean = true,
    val targetError: String? = null,

    val proofText: String = "",
    val contactWhatsapp: String = "",
    val photoBytes: ByteArray? = null,
    val photoBitmap: Bitmap? = null,

    val fieldErrors: Map<String, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val message: String? = null,
    val submitted: Boolean = false
) {
    val canSubmit: Boolean
        get() = target != null && blockReason == null && !isSubmitting
}

/** State layar Klaim Saya / Klaim Masuk. */
data class ClaimsUiState(
    val selectedTab: Int = TAB_MY_CLAIMS,

    val myClaims: List<Claim> = emptyList(),
    val isLoadingMy: Boolean = false,
    val myError: String? = null,

    val incomingClaims: List<Claim> = emptyList(),
    val isLoadingIncoming: Boolean = false,
    val incomingError: String? = null,

    /** Id klaim yang sedang diproses (terima/tolak/batalkan), untuk menonaktifkan tombolnya. */
    val processingClaimId: String? = null,
    val message: String? = null
) {
    /** Indikator pull-to-refresh; muat pertama (daftar masih kosong) memakai spinner di tengah. */
    val isRefreshing: Boolean
        get() = if (selectedTab == TAB_MY_CLAIMS) {
            isLoadingMy && myClaims.isNotEmpty()
        } else {
            isLoadingIncoming && incomingClaims.isNotEmpty()
        }

    companion object {
        const val TAB_MY_CLAIMS = 0
        const val TAB_INCOMING = 1
    }
}
