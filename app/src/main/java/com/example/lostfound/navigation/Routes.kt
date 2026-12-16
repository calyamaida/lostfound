package com.example.lostfound.navigation

/** Route yang dicantumkan dalam PRD. Gabungkan konstanta ini ke Routes.kt tim jika sudah ada. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val DETAIL = "detail/{reportId}"
    const val MY_REPORTS = "my_reports"
    const val REPORT_FORM = "report_form"
    const val CLAIM_FORM = "claim_form/{reportId}"
    const val CLAIMS = "claims"

    fun detail(reportId: String) = "detail/$reportId"
    fun claimForm(reportId: String) = "claim_form/$reportId"
}