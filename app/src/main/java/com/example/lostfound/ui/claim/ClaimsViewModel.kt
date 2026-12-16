package com.example.lostfound.ui.claim

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostfound.core.SessionManager
import com.example.lostfound.data.model.Claim
import com.example.lostfound.data.repository.ClaimRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel layar Klaim (tab Klaim Saya dan Klaim Masuk). */
class ClaimsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ClaimRepository(SessionManager(application))

    private val _uiState = MutableStateFlow(ClaimsUiState())
    val uiState: StateFlow<ClaimsUiState> = _uiState.asStateFlow()

    fun selectTab(index: Int) = _uiState.update { it.copy(selectedTab = index) }

    /** Muat kedua daftar sekaligus. Dua coroutine berjalan paralel. */
    fun refresh() {
        loadMyClaims()
        loadIncomingClaims()
    }

    private fun loadMyClaims() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMy = true, myError = null) }
            repository.getMyClaims()
                .onSuccess { claims -> _uiState.update { it.copy(myClaims = claims, isLoadingMy = false) } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoadingMy = false, myError = error.message ?: "Klaim Saya gagal dimuat.")
                    }
                }
        }
    }

    private fun loadIncomingClaims() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingIncoming = true, incomingError = null) }
            repository.getIncomingClaims()
                .onSuccess { claims ->
                    _uiState.update { it.copy(incomingClaims = claims, isLoadingIncoming = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingIncoming = false,
                            incomingError = error.message ?: "Klaim Masuk gagal dimuat."
                        )
                    }
                }
        }
    }

    fun approve(claim: Claim, note: String) = decide(claim, approve = true, note = note)
    fun reject(claim: Claim, note: String) = decide(claim, approve = false, note = note)

    private fun decide(claim: Claim, approve: Boolean, note: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(processingClaimId = claim.id) }
            repository.decideClaim(claim.id, approve, note)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            processingClaimId = null,
                            message = if (approve) {
                                "Klaim diterima. Hubungi pengklaim untuk serah terima barang."
                            } else {
                                "Klaim ditolak."
                            }
                        )
                    }
                    // Menerima satu klaim ikut menolak klaim lain di database (trigger),
                    // jadi kedua daftar dimuat ulang.
                    refresh()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(processingClaimId = null, message = error.message) }
                    refresh()
                }
        }
    }

    fun cancel(claim: Claim) {
        viewModelScope.launch {
            _uiState.update { it.copy(processingClaimId = claim.id) }
            repository.cancelClaim(claim.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            processingClaimId = null,
                            myClaims = it.myClaims.filterNot { c -> c.id == claim.id },
                            message = "Klaim dibatalkan."
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(processingClaimId = null, message = error.message) }
                    refresh()
                }
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }
}
