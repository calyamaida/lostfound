package com.example.lostfound.ui.auth

data class AuthUiState(
    val fullName: String = "",
    val nim: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val navigateToMyReports: Boolean = false,
    val navigateToLogin: Boolean = false
)