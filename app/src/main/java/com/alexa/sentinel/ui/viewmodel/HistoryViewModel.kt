package com.alexa.sentinel.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alexa.sentinel.AppContainer
import com.alexa.sentinel.data.repository.ScanHistoryRepository
import com.alexa.sentinel.domain.model.HistorySortOption
import com.alexa.sentinel.domain.model.MessageAnalysisResult
import com.alexa.sentinel.domain.model.RiskLevel
import com.alexa.sentinel.domain.model.ScamCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HistoryFilterState(
    val query: String = "",
    val selectedRisk: RiskLevel? = null,
    val selectedCategory: ScamCategory? = null,
    val sortOption: HistorySortOption = HistorySortOption.DATE_DESC,
    val selectedIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false
)

data class HistoryUiState(
    val items: List<MessageAnalysisResult> = emptyList(),
    val totalCount: Int = 0,
    val filter: HistoryFilterState = HistoryFilterState(),
    val availableCategories: List<ScamCategory> = emptyList()
)

class HistoryViewModel(
    private val historyRepository: ScanHistoryRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(HistoryFilterState())

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.observeAll(),
        filterState
    ) { allItems, filter ->
        val filtered = allItems.filter { item ->
            val matchesQuery = filter.query.isBlank() ||
                item.redactedText.contains(filter.query, ignoreCase = true) ||
                item.category.displayName.contains(filter.query, ignoreCase = true) ||
                item.matchedPhrases.any { it.contains(filter.query, ignoreCase = true) }

            val matchesRisk = filter.selectedRisk == null || item.riskLevel == filter.selectedRisk
            val matchesCategory = filter.selectedCategory == null || item.category == filter.selectedCategory
            matchesQuery && matchesRisk && matchesCategory
        }

        val sorted = when (filter.sortOption) {
            HistorySortOption.DATE_DESC -> filtered.sortedByDescending { it.timestampMillis }
            HistorySortOption.DATE_ASC -> filtered.sortedBy { it.timestampMillis }
            HistorySortOption.RISK_DESC -> filtered.sortedByDescending { it.score }
            HistorySortOption.RISK_ASC -> filtered.sortedBy { it.score }
            HistorySortOption.CATEGORY -> filtered.sortedBy { it.category.displayName }
        }

        HistoryUiState(
            items = sorted,
            totalCount = allItems.size,
            filter = filter,
            availableCategories = allItems.map { it.category }.distinct().sortedBy { it.displayName }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun updateQuery(query: String) {
        filterState.update { it.copy(query = query) }
    }

    fun selectRisk(level: RiskLevel?) {
        filterState.update { it.copy(selectedRisk = if (it.selectedRisk == level) null else level) }
    }

    fun selectCategory(category: ScamCategory?) {
        filterState.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun setSortOption(option: HistorySortOption) {
        filterState.update { it.copy(sortOption = option) }
    }

    fun clearFilters() {
        filterState.update {
            it.copy(query = "", selectedRisk = null, selectedCategory = null)
        }
    }

    fun toggleSelection(id: Long) {
        filterState.update { state ->
            val next = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
            state.copy(selectedIds = next, isSelectionMode = next.isNotEmpty())
        }
    }

    fun clearSelection() {
        filterState.update { it.copy(selectedIds = emptySet(), isSelectionMode = false) }
    }

    fun deleteSingle(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            historyRepository.deleteById(id)
        }
    }

    fun deleteSelected() {
        val ids = filterState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { historyRepository.deleteByIds(ids) }
            clearSelection()
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { historyRepository.clearAll() }
            clearSelection()
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(container.scanHistoryRepository) as T
        }
    }
}
