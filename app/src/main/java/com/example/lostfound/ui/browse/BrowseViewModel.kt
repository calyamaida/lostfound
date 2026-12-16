package com.example.lostfound.ui.browse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostfound.core.SessionManager
import com.example.lostfound.data.repository.BrowseRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BrowseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrowseRepository(SessionManager(application))
    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var requestJob: Job? = null
    private var hasLoaded = false

    fun loadInitialData() {
        if (!hasLoaded) {
            hasLoaded = true
            loadCategories()
            fetchReports()
        }
    }

    fun setSearchQuery(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(400)
            fetchReports()
        }
    }

    fun setType(type: String) {
        if (_uiState.value.selectedType == type) return
        _uiState.update { it.copy(selectedType = type, reports = emptyList(), errorMessage = null) }
        searchJob?.cancel()
        fetchReports()
    }

    fun setCategory(categoryId: Int?) {
        if (_uiState.value.selectedCategoryId == categoryId) return
        _uiState.update { it.copy(selectedCategoryId = categoryId, reports = emptyList(), errorMessage = null) }
        searchJob?.cancel()
        fetchReports()
    }

    fun refresh() {
        searchJob?.cancel()
        fetchReports(manualRefresh = true)
    }

    fun retry() {
        if (_uiState.value.categories.isEmpty()) loadCategories()
        fetchReports()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true, categoryError = null) }
            repository.getCategories()
                .onSuccess { categories ->
                    _uiState.update { it.copy(categories = categories, isLoadingCategories = false) }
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

    private fun fetchReports(manualRefresh: Boolean = false) {
        requestJob?.cancel()
        val filter = _uiState.value
        requestJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.reports.isEmpty(),
                    isRefreshing = manualRefresh,
                    errorMessage = null
                )
            }
            repository.getBrowseReports(
                keyword = filter.searchQuery,
                type = filter.selectedType,
                categoryId = filter.selectedCategoryId
            ).onSuccess { reports ->
                _uiState.update {
                    it.copy(
                        reports = reports,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = error.message ?: "Laporan gagal dimuat."
                    )
                }
            }
        }
    }
}
