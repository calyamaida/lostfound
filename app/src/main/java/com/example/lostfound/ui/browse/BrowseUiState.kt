package com.example.lostfound.ui.browse

import com.example.lostfound.data.model.Category
import com.example.lostfound.data.model.Report

data class BrowseUiState(
    val reports: List<Report> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val selectedType: String = "ALL",
    val selectedCategoryId: Int? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val errorMessage: String? = null,
    val categoryError: String? = null
)

data class DetailUiState(
    val report: Report? = null,
    val currentUserId: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)
