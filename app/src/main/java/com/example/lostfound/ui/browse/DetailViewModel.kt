package com.example.lostfound.ui.browse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostfound.core.SessionManager
import com.example.lostfound.data.repository.BrowseRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrowseRepository(SessionManager(application))
    private val sessionManager = SessionManager(application)

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun load(reportId: String) {
        if (reportId.isBlank()) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "ID laporan tidak valid.") }
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = DetailUiState(isLoading = true)
            val currentUserId = runCatching { sessionManager.getSession()?.userId }.getOrNull()
            repository.getReportDetail(reportId)
                .onSuccess { report ->
                    _uiState.value = DetailUiState(
                        report = report,
                        currentUserId = currentUserId,
                        isLoading = false
                    )
                }
                .onFailure { error ->
                    _uiState.value = DetailUiState(
                        currentUserId = currentUserId,
                        isLoading = false,
                        errorMessage = error.message ?: "Detail laporan gagal dimuat."
                    )
                }
        }
    }

    fun retry(reportId: String) = load(reportId)
}
