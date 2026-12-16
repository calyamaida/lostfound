package com.example.lostfound.navigation

/** Daftar route aplikasi. Ubah file ini hanya lewat kesepakatan tim. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val DETAIL = "detail/{reportId}"
    const val MY_REPORTS = "my_reports"
    const val REPORT_FORM = "report_form"
    const val CLAIM_FORM = "claim_form/{reportId}"
    const val CLAIMS = "claims"

    /** Nama argumen pada route DETAIL dan CLAIM_FORM. */
    const val ARG_REPORT_ID = "reportId"

    /** Hasil yang dikirim Form Klaim (UC3) kembali ke Detail Report (UC2). */
    const val KEY_CLAIM_SENT = "claim_sent"

    fun detail(reportId: String) = "detail/$reportId"
    fun claimForm(reportId: String) = "claim_form/$reportId"

    /** Route yang menampilkan bottom navigation. */
    val bottomTabs = setOf(HOME, MY_REPORTS, CLAIMS)
}
