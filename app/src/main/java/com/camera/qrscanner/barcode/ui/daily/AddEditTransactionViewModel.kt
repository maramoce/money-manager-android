package com.camera.qrscanner.barcode.ui.daily

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

data class AddEditTransactionUiState(
    val txId: Int? = null,
    val type: TxType = TxType.EXPENSE,
    val amountExpression: String = "0",
    val calculatedAmount: Long = 0L,
    val note: String = "",
    val isRepeat: Boolean = false,
    val selectedCategory: Category? = null,
    val selectedAccount: Account? = null,
    val selectedToAccount: Account? = null,
    val selectedDateTime: LocalDateTime = LocalDateTime.now(),
    val attachedImagePath: String? = null,
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val isLoading: Boolean = false,
    val autocompleteEnabled: Boolean = false,
)

sealed class AddEditEvent {
    object SaveSuccess : AddEditEvent()
    object DeleteSuccess : AddEditEvent()
    data class ShowToast(val message: String) : AddEditEvent()
}

@HiltViewModel
class AddEditTransactionViewModel @Inject constructor(
    private val repo: MoneyRepository,
    private val settingsRepo: SettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navTxId: Int? = savedStateHandle.get<Int>("txId")?.takeIf { it != -1 }

    private val _type = MutableStateFlow(TxType.EXPENSE)
    private val _amountExpression = MutableStateFlow("0")
    private val _note = MutableStateFlow("")
    private val _isRepeat = MutableStateFlow(false)
    private val _selectedCategory = MutableStateFlow<Category?>(null)
    private val _selectedAccount = MutableStateFlow<Account?>(null)
    private val _selectedToAccount = MutableStateFlow<Account?>(null)
    private val _selectedDateTime = MutableStateFlow(LocalDateTime.now())
    private val _attachedImagePath = MutableStateFlow<String?>(null)

    private val _eventFlow = MutableSharedFlow<AddEditEvent>()
    val eventFlow: SharedFlow<AddEditEvent> = _eventFlow.asSharedFlow()

    val uiState: StateFlow<AddEditTransactionUiState> = combine(
        repo.categories,
        repo.accounts,
        _type,
        _amountExpression,
        _note,
        _isRepeat,
        _selectedCategory,
        _selectedAccount,
        _selectedToAccount,
        _selectedDateTime,
        _attachedImagePath,
        settingsRepo.generalSettings,
    ) { arrayOfData ->
        @Suppress("UNCHECKED_CAST")
        val cats = arrayOfData[0] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val accs = arrayOfData[1] as List<Account>
        val currentType = arrayOfData[2] as TxType
        val amountExpr = arrayOfData[3] as String
        val currentNote = arrayOfData[4] as String
        val repeat = arrayOfData[5] as Boolean
        val category = arrayOfData[6] as Category?
        val account = arrayOfData[7] as Account?
        val toAccount = arrayOfData[8] as Account?
        val dateTime = arrayOfData[9] as LocalDateTime
        val imgPath = arrayOfData[10] as String?
        val settings = arrayOfData[11] as com.camera.qrscanner.barcode.data.repository.GeneralSettings

        val currentAmount = parseAmount(amountExpr)

        val filteredCats = cats.filter { it.type == currentType }
        val activeCat = category ?: filteredCats.firstOrNull()
        val activeAcc = account ?: accs.firstOrNull()
        val activeToAcc = toAccount ?: accs.firstOrNull { it.id != activeAcc?.id }

        AddEditTransactionUiState(
            txId = navTxId,
            type = currentType,
            amountExpression = amountExpr,
            calculatedAmount = currentAmount,
            note = currentNote,
            isRepeat = repeat,
            selectedCategory = activeCat,
            selectedAccount = activeAcc,
            selectedToAccount = activeToAcc,
            selectedDateTime = dateTime,
            attachedImagePath = imgPath,
            categories = cats,
            accounts = accs,
            autocompleteEnabled = settings.autocompleteEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddEditTransactionUiState()
    )

    init {
        if (navTxId != null) {
            loadExistingTransaction(navTxId)
        }
    }

    private fun loadExistingTransaction(id: Int) {
        viewModelScope.launch {
            repo.transactions.collect { txs ->
                val tx = txs.find { it.id == id } ?: return@collect
                _type.value = tx.type
                _amountExpression.value = tx.amount.toString()
                _note.value = tx.note
                _selectedDateTime.value = tx.date.atStartOfDay()

                repo.categories.collect { cats ->
                    _selectedCategory.value = cats.find { it.id == tx.categoryId }
                }
                repo.accounts.collect { accs ->
                    _selectedAccount.value = accs.find { it.id == tx.accountId }
                    _selectedToAccount.value = accs.find { it.id == tx.toAccountId }
                }
            }
        }
    }

    fun onTypeSelected(newType: TxType) {
        _type.value = newType
        viewModelScope.launch {
            repo.categories.collect { cats ->
                _selectedCategory.value = cats.firstOrNull { it.type == newType }
            }
        }
    }

    fun onAmountChange(newExpr: String) {
        _amountExpression.value = newExpr
    }

    fun onNoteChange(newNote: String) {
        _note.value = newNote
    }

    fun onRepeatToggle(enabled: Boolean) {
        _isRepeat.value = enabled
    }

    fun onCategorySelect(category: Category) {
        _selectedCategory.value = category
    }

    fun onAccountSelect(account: Account) {
        _selectedAccount.value = account
    }

    fun onToAccountSelect(account: Account) {
        _selectedToAccount.value = account
    }

    fun onDateTimeSelect(dateTime: LocalDateTime) {
        _selectedDateTime.value = dateTime
    }

    fun saveTransaction(continueAdding: Boolean = false) {
        val state = uiState.value
        if (state.calculatedAmount <= 0) {
            viewModelScope.launch { _eventFlow.emit(AddEditEvent.ShowToast("Vui lòng nhập số tiền lớn hơn 0")) }
            return
        }
        val accountId = state.selectedAccount?.id
        if (accountId == null) {
            viewModelScope.launch { _eventFlow.emit(AddEditEvent.ShowToast("Vui lòng chọn tài khoản")) }
            return
        }

        viewModelScope.launch {
            val categoryId = state.selectedCategory?.id ?: 1
            val toAccountId = if (state.type == TxType.TRANSFER) state.selectedToAccount?.id else null

            if (navTxId == null) {
                repo.addTransaction(
                    categoryId = categoryId,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    amount = state.calculatedAmount,
                    note = state.note,
                    date = state.selectedDateTime.toLocalDate(),
                    type = state.type
                )
            } else {
                repo.updateTransaction(
                    id = navTxId,
                    categoryId = categoryId,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    amount = state.calculatedAmount,
                    note = state.note,
                    date = state.selectedDateTime.toLocalDate(),
                    type = state.type
                )
            }

            if (continueAdding) {
                _amountExpression.value = "0"
                _note.value = ""
                _eventFlow.emit(AddEditEvent.ShowToast("Đã lưu. Tiếp tục nhập giao dịch mới"))
            } else {
                _eventFlow.emit(AddEditEvent.SaveSuccess)
            }
        }
    }

    fun duplicateTransaction() {
        val state = uiState.value
        viewModelScope.launch {
            repo.addTransaction(
                categoryId = state.selectedCategory?.id ?: 1,
                accountId = state.selectedAccount?.id ?: 1,
                toAccountId = if (state.type == TxType.TRANSFER) state.selectedToAccount?.id else null,
                amount = state.calculatedAmount,
                note = state.note,
                date = state.selectedDateTime.toLocalDate(),
                type = state.type
            )
            _eventFlow.emit(AddEditEvent.ShowToast("Đã tạo bản sao giao dịch"))
            _eventFlow.emit(AddEditEvent.SaveSuccess)
        }
    }

    fun deleteTransaction() {
        val id = navTxId ?: return
        viewModelScope.launch {
            repo.deleteTransaction(id)
            _eventFlow.emit(AddEditEvent.DeleteSuccess)
        }
    }

    /** Gợi ý autocomplete cho ô Ghi chú — danh sách note đã dùng khớp [query], mới nhất trước, loại
     * bỏ chính giá trị đang gõ (docs/screenshot: autocomplete.jpg). */
    suspend fun suggestNotes(query: String): List<String> =
        repo.suggestNotes(query, 5).filter { !it.equals(query, ignoreCase = true) }

    private fun parseAmount(expr: String): Long = expr.toLongOrNull() ?: 0L
}