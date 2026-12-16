package com.example.lostfound.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostfound.core.SessionManager
import com.example.lostfound.data.repository.AuthRepository
import com.example.lostfound.data.repository.RegisterOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthRepository(SessionManager(application))

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) = _uiState.update {
        it.copy(fullName = value, errorMessage = null)
    }

    fun onNimChange(value: String) = _uiState.update {
        it.copy(nim = value, errorMessage = null)
    }

    fun onWhatsappChange(value: String) = _uiState.update {
        it.copy(whatsapp = value, errorMessage = null)
    }

    fun onEmailChange(value: String) = _uiState.update {
        it.copy(email = value, errorMessage = null)
    }

    fun onPasswordChange(value: String) = _uiState.update {
        it.copy(password = value, errorMessage = null)
    }

    fun onConfirmPasswordChange(value: String) = _uiState.update {
        it.copy(confirmPassword = value, errorMessage = null)
    }

    fun login() {
        val current = _uiState.value
        if (current.email.isBlank() || current.password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Email dan password wajib diisi.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }

            repository.login(current.email, current.password)
                .onSuccess {
                    _uiState.update {
                        it.copy(isLoading = false, navigateToMyReports = true)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Login gagal. Coba lagi."
                        )
                    }
                }
        }
    }

    fun register() {
        val current = _uiState.value
        when {
            current.fullName.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Nama lengkap wajib diisi.") }
                return
            }
            current.email.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Email wajib diisi.") }
                return
            }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(current.email.trim()).matches() -> {
                _uiState.update { it.copy(errorMessage = "Format email belum benar.") }
                return
            }
            current.password.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Password wajib diisi.") }
                return
            }
            current.password != current.confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "Konfirmasi password tidak sama.") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }

            repository.register(
                fullName = current.fullName,
                nim = current.nim,
                whatsapp = current.whatsapp,
                email = current.email,
                password = current.password
            ).onSuccess { outcome ->
                when (outcome) {
                    RegisterOutcome.SIGNED_IN -> _uiState.update {
                        it.copy(isLoading = false, navigateToMyReports = true)
                    }
                    RegisterOutcome.EMAIL_CONFIRMATION_REQUIRED -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Pendaftaran berhasil. Konfirmasi email dari Supabase terlebih dahulu, lalu login.",
                            navigateToLogin = true
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Registrasi gagal. Coba lagi."
                    )
                }
            }
        }
    }

    fun clearNavigationFlags() = _uiState.update {
        it.copy(navigateToMyReports = false, navigateToLogin = false)
    }

    fun clearInfoMessage() = _uiState.update { it.copy(infoMessage = null) }
}