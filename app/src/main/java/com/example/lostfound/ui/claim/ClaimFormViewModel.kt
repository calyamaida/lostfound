package com.example.lostfound.ui.claim

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.lostfound.core.SessionManager
import com.example.lostfound.data.repository.ClaimRepository
import com.example.lostfound.navigation.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * ViewModel Form Klaim. reportId dibaca dari argumen navigasi `claim_form/{reportId}`
 * lewat SavedStateHandle, sehingga layar tidak perlu meneruskannya secara manual.
 */
class ClaimFormViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = ClaimRepository(SessionManager(application))
    private val reportId: String = savedStateHandle.get<String>(Routes.ARG_REPORT_ID).orEmpty()

    private val _uiState = MutableStateFlow(ClaimFormUiState())
    val uiState: StateFlow<ClaimFormUiState> = _uiState.asStateFlow()

    init {
        loadTarget()
    }

    fun loadTarget() {
        if (reportId.isBlank()) {
            _uiState.update { it.copy(isLoadingTarget = false, targetError = "Id report tidak valid.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTarget = true, targetError = null) }
            repository.getClaimTarget(reportId)
                .onSuccess { check ->
                    _uiState.update {
                        it.copy(
                            target = check.target,
                            blockReason = check.blockReason,
                            isLoadingTarget = false
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingTarget = false,
                            targetError = error.message ?: "Data barang gagal dimuat."
                        )
                    }
                }
        }
    }

    fun setProofText(value: String) = _uiState.update {
        it.copy(proofText = value.take(MAX_PROOF_LENGTH), fieldErrors = it.fieldErrors - FIELD_PROOF)
    }

    fun setContactWhatsapp(value: String) = _uiState.update {
        it.copy(contactWhatsapp = value.filter { c -> c.isDigit() || c == '+' }, fieldErrors = it.fieldErrors - FIELD_WHATSAPP)
    }

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Foto tidak dapat dibaca.")
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: throw IllegalStateException("Format foto tidak didukung.")
                }
                savePhoto(bitmap)
            } catch (error: Exception) {
                _uiState.update { it.copy(message = error.message ?: "Gagal membaca foto.") }
            }
        }
    }

    fun onCameraPhotoTaken(bitmap: Bitmap) {
        viewModelScope.launch { savePhoto(bitmap) }
    }

    fun removePhoto() = _uiState.update { it.copy(photoBytes = null, photoBitmap = null) }

    fun showMessage(message: String) = _uiState.update { it.copy(message = message) }
    fun clearMessage() = _uiState.update { it.copy(message = null) }
    fun consumeSubmitted() = _uiState.update { it.copy(submitted = false) }

    fun submit() {
        val current = _uiState.value
        if (!current.canSubmit) return

        val errors = validate(current)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, message = "Periksa kembali isian klaim.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, fieldErrors = emptyMap()) }
            repository.submitClaim(
                reportId = reportId,
                proofText = current.proofText.trim(),
                contactWhatsapp = current.contactWhatsapp.trim(),
                photoBytes = current.photoBytes
            )
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false, submitted = true) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = error.message ?: "Klaim gagal dikirim. Coba lagi."
                        )
                    }
                }
        }
    }

    private fun validate(state: ClaimFormUiState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        if (state.proofText.trim().length < MIN_PROOF_LENGTH) {
            errors[FIELD_PROOF] =
                "Jelaskan bukti kepemilikan minimal $MIN_PROOF_LENGTH karakter (ciri yang hanya pemilik tahu)."
        }
        val digits = state.contactWhatsapp.filter { it.isDigit() }
        if (digits.length !in 10..15) {
            errors[FIELD_WHATSAPP] = "Nomor WhatsApp tidak valid (10–15 digit)."
        }
        return errors
    }

    /** Perkecil foto (sisi terpanjang maks. 1280 px) lalu kompres ke JPEG agar upload cepat. */
    private suspend fun savePhoto(original: Bitmap) {
        val (bitmap, bytes) = withContext(Dispatchers.Default) {
            val scaled = scaleDown(original, MAX_PHOTO_SIDE)
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
            scaled to output.toByteArray()
        }
        _uiState.update { it.copy(photoBitmap = bitmap, photoBytes = bytes) }
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt(),
            (bitmap.height * ratio).toInt(),
            true
        )
    }

    companion object {
        const val FIELD_PROOF = "proof"
        const val FIELD_WHATSAPP = "whatsapp"
        const val MIN_PROOF_LENGTH = 20
        const val MAX_PROOF_LENGTH = 500
        private const val MAX_PHOTO_SIDE = 1280
    }
}
