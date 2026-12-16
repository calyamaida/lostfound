package com.example.lostfound.ui.report

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostfound.core.SessionManager
import com.example.lostfound.data.remote.dto.CreateReportRequest
import com.example.lostfound.data.repository.ReportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ReportFormViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ReportRepository(SessionManager(application))

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    fun loadInitialData() {
        if (_uiState.value.categories.isEmpty()) loadCategories()
        if (_uiState.value.reports.isEmpty()) loadMyReports()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true, categoryError = null) }
            repository.getCategories()
                .onSuccess { categories ->
                    _uiState.update {
                        it.copy(
                            categories = categories,
                            isLoadingCategories = false,
                            categoryError = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            categoryError = error.message ?: "Kategori gagal dimuat."
                        )
                    }
                }
        }
    }

    fun loadMyReports() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReports = true, reportError = null) }
            repository.getMyReports()
                .onSuccess { reports ->
                    _uiState.update {
                        it.copy(reports = reports, isLoadingReports = false, reportError = null)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingReports = false,
                            reportError = error.message ?: "Laporan gagal dimuat."
                        )
                    }
                }
        }
    }

    fun setType(value: String) = _uiState.update { it.copy(type = value, fieldErrors = it.fieldErrors - "type") }
    fun setItemName(value: String) = _uiState.update { it.copy(itemName = value, fieldErrors = it.fieldErrors - "itemName") }
    fun setCategory(value: Int) = _uiState.update { it.copy(categoryId = value, fieldErrors = it.fieldErrors - "categoryId") }
    fun setDescription(value: String) = _uiState.update { it.copy(description = value) }
    fun setCharacteristics(value: String) = _uiState.update { it.copy(characteristics = value) }
    fun setLocation(value: String) = _uiState.update {
        it.copy(location = value, fieldErrors = it.fieldErrors - "location")
    }

    fun setCoordinates(latitude: Double, longitude: Double) = _uiState.update {
        it.copy(
            latitude = latitude,
            longitude = longitude,
            fieldErrors = it.fieldErrors - "coordinates"
        )
    }

    fun clearCoordinates() = _uiState.update {
        it.copy(latitude = null, longitude = null)
    }
    fun setEventDate(value: String) = _uiState.update { it.copy(eventDate = value, fieldErrors = it.fieldErrors - "eventDate") }
    fun setContactWhatsapp(value: String) = _uiState.update { it.copy(contactWhatsapp = value, fieldErrors = it.fieldErrors - "contactWhatsapp") }

    fun onPhotoSelected(uriString: String) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    val bytes = resolver.openInputStream(android.net.Uri.parse(uriString))
                        ?.use { it.readBytes() }
                        ?: throw IllegalStateException("Foto tidak dapat dibaca.")
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: throw IllegalStateException("Format foto tidak didukung.")
                    decoded
                }
                savePhoto(bitmap, "Foto dari galeri")
            } catch (error: Exception) {
                _uiState.update { it.copy(formError = error.message ?: "Gagal membaca foto.") }
            }
        }
    }

    fun onCameraPhotoTaken(bitmap: Bitmap) {
        viewModelScope.launch { savePhoto(bitmap, "Foto dari kamera") }
    }

    private suspend fun savePhoto(bitmap: Bitmap, label: String) {
        val bytes = withContext(Dispatchers.IO) {
            ByteArrayOutputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
                output.toByteArray()
            }
        }
        _uiState.update {
            it.copy(photoBytes = bytes, photoBitmap = bitmap, photoLabel = label, formError = null)
        }
    }

    fun removePhoto() {
        _uiState.update { it.copy(photoBytes = null, photoBitmap = null, photoLabel = null) }
    }

    fun submitReport() {
        val current = _uiState.value
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, formError = "Periksa kembali field yang wajib diisi.") }
            return
        }

        val request = CreateReportRequest(
            type = current.type,
            itemName = current.itemName.trim(),
            categoryId = current.categoryId!!,
            description = current.description.trim().ifBlank { null },
            characteristics = current.characteristics.trim().ifBlank { null },
            location = current.location.trim(),
            latitude = current.latitude!!,
            longitude = current.longitude!!,
            eventDate = current.eventDate,
            photoUrl = null, // Diisi repository setelah foto berhasil di-upload.
            contactWhatsapp = current.contactWhatsapp.trim()
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, formError = null, fieldErrors = emptyMap()) }
            repository.createReport(request, current.photoBytes)
                .onSuccess { report ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            reports = listOf(report) + it.reports.filterNot { old -> old.id == report.id },
                            successMessage = "Report berhasil dibuat",
                            lastCreatedReportId = report.id,
                            type = "LOST",
                            itemName = "",
                            categoryId = null,
                            description = "",
                            characteristics = "",
                            location = "",
                            latitude = null,
                            longitude = null,
                            eventDate = "",
                            contactWhatsapp = "",
                            photoBytes = null,
                            photoBitmap = null,
                            photoLabel = null,
                            formError = null,
                            fieldErrors = emptyMap()
                        )
                    }
                    // Ambil ulang dari server agar data list persis seperti respons database.
                    loadMyReports()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formError = error.message ?: "Report gagal dikirim. Periksa koneksi lalu coba lagi."
                        )
                    }
                }
        }
    }

    fun clearSuccessMessage() = _uiState.update { it.copy(successMessage = null) }
    fun clearCreatedReportId() = _uiState.update { it.copy(lastCreatedReportId = null) }
    fun clearFormError() = _uiState.update { it.copy(formError = null) }
    fun showFormError(message: String) = _uiState.update { it.copy(formError = message) }

    private fun validate(state: ReportUiState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        if (state.type != "LOST" && state.type != "FOUND") errors["type"] = "Pilih tipe laporan."
        if (state.itemName.isBlank()) errors["itemName"] = "Nama barang wajib diisi."
        if (state.categoryId == null) errors["categoryId"] = "Pilih kategori barang."
        if (state.location.isBlank()) errors["location"] = "Lokasi wajib diisi."
        if (state.latitude == null || state.longitude == null) {
            errors["coordinates"] = "Pilih titik lokasi barang pada peta."
        }
        if (state.eventDate.isBlank()) errors["eventDate"] = "Tanggal kejadian wajib diisi."
        if (state.contactWhatsapp.isBlank()) errors["contactWhatsapp"] = "Nomor WhatsApp wajib diisi."
        return errors
    }
}