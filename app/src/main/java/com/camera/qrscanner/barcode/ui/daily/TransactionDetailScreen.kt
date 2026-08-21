package com.camera.qrscanner.barcode.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.common.PlainAmountText
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TextPrimary
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// ------------------- VIEWMODEL -------------------

data class TransactionDetailUiState(
    val transaction: Transaction? = null,
    val category: Category? = null,
    val account: Account? = null
)

/** Màn chi tiết 1 giao dịch (chỉ xem) mở từ kết quả [TransactionSearchScreen] — dữ liệu vẫn lấy
 * từ [MoneyRepository.getTransaction] có sẵn, không thêm truy vấn DB mới. */
@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repo: MoneyRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val txId: Int = checkNotNull(savedStateHandle["txId"])

    private val _transaction = MutableStateFlow<Transaction?>(null)

    val uiState: StateFlow<TransactionDetailUiState> = combine(
        _transaction,
        repo.categories,
        repo.accounts
    ) { tx, cats, accs ->
        TransactionDetailUiState(
            transaction = tx,
            category = cats.find { it.id == tx?.categoryId },
            account = accs.find { it.id == tx?.accountId }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionDetailUiState()
    )

    /** Gọi lại mỗi lần màn hình vào lại (kể cả sau khi Sửa xong quay về) để luôn hiện đúng dữ liệu mới nhất. */
    fun reload() {
        viewModelScope.launch {
            _transaction.value = repo.getTransaction(txId)
        }
    }
}

// ------------------- SCREEN -------------------

@Composable
fun TransactionDetailScreen(
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tx = uiState.transaction

    LaunchedEffect(Unit) { viewModel.reload() }

    Scaffold(
        topBar = {
            AppTopBar(
                title = when (tx?.type) {
                    TxType.EXPENSE -> "Chi"
                    TxType.INCOME -> "Thu"
                    TxType.TRANSFER -> "Chuyển khoản"
                    null -> ""
                },
                onBack = onBack,
                actions = {
                    if (tx != null) {
                        IconButton(onClick = { onEdit(tx.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Sửa")
                        }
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
            if (tx == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Không tìm thấy giao dịch", color = TextSecondary)
                }
            } else {
                DetailFieldRow(label = "Ngày") {
                    Text(formatDetailDate(tx.date), style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
                Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                DetailFieldRow(label = "Số tiền") {
                    PlainAmountText(amount = tx.amount, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                }
                Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                if (tx.type != TxType.TRANSFER) {
                    DetailFieldRow(label = "Thể loại") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = uiState.category?.icon ?: Icons.Default.Receipt,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(uiState.category?.name ?: "Khác", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                    }
                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                }

                DetailFieldRow(label = "Tài khoản") {
                    Text(uiState.account?.name ?: "", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
                Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                DetailFieldRow(label = "Ghi chú") {
                    Text(tx.note.ifBlank { "Không có ghi chú" }, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun DetailFieldRow(label: String, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary, modifier = Modifier.width(90.dp))
        Box(modifier = Modifier.fillMaxWidth()) { content() }
    }
}

private fun formatDetailDate(date: LocalDate): String {
    val weekdayShort = if (date.dayOfWeek.value == 7) "CN" else "T.${date.dayOfWeek.value + 1}"
    return "${date.format(DateTimeFormatter.ofPattern("d/M/yy"))} ($weekdayShort)"
}
