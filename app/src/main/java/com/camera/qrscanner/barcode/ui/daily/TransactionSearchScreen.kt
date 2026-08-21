package com.camera.qrscanner.barcode.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.Debt
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.PrimaryAccent
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// ------------------- VIEWMODEL -------------------

data class TransactionSearchUiState(
    val filterState: DailyFilterState = DailyFilterState(),
    val results: List<Transaction> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap(),
    val accountsById: Map<Int, Account> = emptyMap(),
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val unpaidDebtsByTransactionId: Map<Int, List<Debt>> = emptyMap(),
    val showFilterDialog: Boolean = false
)

/** Màn "Tìm" mở từ tab Hàng ngày — tái dùng [DailyFilterState] làm bộ lọc (không tạo data class mới),
 * ô tìm kiếm chính là field [DailyFilterState.keyword] của cùng bộ lọc đó. */
@HiltViewModel
class TransactionSearchViewModel @Inject constructor(
    private val repo: MoneyRepository,
) : ViewModel() {

    private val _filterState = MutableStateFlow(DailyFilterState())
    private val _showFilterDialog = MutableStateFlow(false)

    val uiState: StateFlow<TransactionSearchUiState> = combine(
        repo.transactions,
        repo.categories,
        repo.accounts,
        repo.debts,
        _filterState,
        _showFilterDialog
    ) { arrayOfData ->
        @Suppress("UNCHECKED_CAST")
        val txs = arrayOfData[0] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val cats = arrayOfData[1] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val accs = arrayOfData[2] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val debts = arrayOfData[3] as List<Debt>
        val filter = arrayOfData[4] as DailyFilterState
        val showFilter = arrayOfData[5] as Boolean

        // Chỉ trả kết quả khi có ít nhất 1 tiêu chí lọc/từ khoá — khớp màn hình tham chiếu (chưa
        // gõ gì thì để trống, không liệt kê toàn bộ giao dịch).
        val results = if (!filter.isActive) {
            emptyList()
        } else {
            txs.filter { tx ->
                val matchAccount = filter.accountId == null || tx.accountId == filter.accountId || tx.toAccountId == filter.accountId
                val matchCategory = filter.categoryId == null || tx.categoryId == filter.categoryId
                val matchStartDate = filter.startDate == null || !tx.date.isBefore(filter.startDate)
                val matchEndDate = filter.endDate == null || !tx.date.isAfter(filter.endDate)
                val matchMinAmount = filter.minAmount == null || tx.amount >= filter.minAmount
                val matchMaxAmount = filter.maxAmount == null || tx.amount <= filter.maxAmount
                val matchType = filter.txType == null || tx.type == filter.txType
                val matchKeyword = filter.keyword.isBlank() || tx.note.contains(filter.keyword, ignoreCase = true)

                matchAccount && matchCategory && matchStartDate && matchEndDate &&
                    matchMinAmount && matchMaxAmount && matchType && matchKeyword
            }.sortedByDescending { it.date }
        }

        TransactionSearchUiState(
            filterState = filter,
            results = results,
            categoriesById = cats.associateBy { it.id },
            accountsById = accs.associateBy { it.id },
            categories = cats,
            accounts = accs,
            unpaidDebtsByTransactionId = debts.filter { !it.isPaid }.groupBy { it.transactionId },
            showFilterDialog = showFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionSearchUiState()
    )

    fun onKeywordChange(keyword: String) {
        _filterState.value = _filterState.value.copy(keyword = keyword)
    }

    fun setFilterState(filter: DailyFilterState) {
        _filterState.value = filter
        _showFilterDialog.value = false
    }

    fun resetFilter() {
        _filterState.value = DailyFilterState()
        _showFilterDialog.value = false
    }

    fun setShowFilterDialog(show: Boolean) {
        _showFilterDialog.value = show
    }

    fun deleteTransaction(tx: Transaction) {
        viewModelScope.launch {
            repo.deleteTransaction(tx.id)
        }
    }
}

// ------------------- SCREEN -------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionSearchScreen(
    onBack: () -> Unit,
    onOpenDetail: (Int) -> Unit,
    viewModel: TransactionSearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Tìm",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.setShowFilterDialog(true) }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Lọc",
                            tint = if (uiState.filterState.isActive) PrimaryAccent else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            OutlinedTextField(
                value = uiState.filterState.keyword,
                onValueChange = { viewModel.onKeywordChange(it) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            if (uiState.results.isEmpty()) {
                if (uiState.filterState.isActive) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Không tìm thấy giao dịch", color = TextSecondary)
                    }
                }
                // Chưa có tiêu chí nào (chưa gõ / chưa lọc) → để trống, khớp màn hình tham chiếu.
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(uiState.results, key = { it.id }) { tx ->
                        TransactionRow(
                            tx = tx,
                            category = uiState.categoriesById[tx.categoryId],
                            account = uiState.accountsById[tx.accountId],
                            unpaidDebts = uiState.unpaidDebtsByTransactionId[tx.id] ?: emptyList(),
                            onClick = { onOpenDetail(tx.id) },
                            onDelete = { viewModel.deleteTransaction(tx) }
                        )
                    }
                }
            }
        }
    }

    if (uiState.showFilterDialog) {
        DailyFilterDialog(
            filterState = uiState.filterState,
            categories = uiState.categories,
            accounts = uiState.accounts,
            onDismiss = { viewModel.setShowFilterDialog(false) },
            onApply = { viewModel.setFilterState(it) },
            onReset = { viewModel.resetFilter() }
        )
    }
}
