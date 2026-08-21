
package com.camera.qrscanner.barcode.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatsUiState(
    val transactions: List<Transaction> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap(),
)

@HiltViewModel
class StatsViewModel @Inject constructor(repo: MoneyRepository) : ViewModel() {
    val uiState: StateFlow<StatsUiState> = combine(repo.transactions, repo.categories) { txs, cats ->
        StatsUiState(txs, cats.associateBy { it.id })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}
