package com.camera.qrscanner.barcode.ui.daily

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.db.NoteEntity
import com.camera.qrscanner.barcode.data.model.Debt
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** 5 lựa chọn kỳ xuất Excel — khớp đúng 5 dòng đã có trong [ExportExcelModal] (Hàng tháng/Tháng
 * trước/Hàng năm/Năm ngoái/Tất cả), không thêm/bớt lựa chọn nào. */
enum class ExportPeriod { THIS_MONTH, PREV_MONTH, THIS_YEAR, LAST_YEAR, ALL }

enum class DailySubTab(val title: String) {
    DAILY("Hàng ngày"),
    DAY("Ngày"),
    MONTHLY("Tháng"),
    SUMMARY("Tổng"),
    NOTE("Ghi chú")
}

data class DailyFilterState(
    val accountId: Int? = null,
    val categoryId: Int? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val minAmount: Long? = null,
    val maxAmount: Long? = null,
    val txType: TxType? = null,
    val keyword: String = ""
) {
    val isActive: Boolean
        get() = accountId != null || categoryId != null || startDate != null ||
                endDate != null || minAmount != null || maxAmount != null ||
                txType != null || keyword.isNotBlank()
}

data class DailyUiState(
    val selectedSubTab: DailySubTab = DailySubTab.DAILY,
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val filterState: DailyFilterState = DailyFilterState(),
    val transactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap(),
    val accountsById: Map<Int, Account> = emptyMap(),
    val unpaidDebtsByTransactionId: Map<Int, List<Debt>> = emptyMap(),
    val notes: List<NoteEntity> = emptyList(),
    val memoDisplayEnabled: Boolean = false,
    val memoButtonEnabled: Boolean = false,
    val showFilterDialog: Boolean = false,
    val showMonthPickerModal: Boolean = false,
    val showExportExcelModal: Boolean = false
)

/** Phần "nặng" của [DailyUiState] — chỉ phụ thuộc dữ liệu thật (transactions/categories/accounts/debts/
 * notes/settings) + bộ lọc, KHÔNG phụ thuộc subTab/ngày đang chọn/trạng thái dialog. Tách riêng khỏi
 * uiState's combine() để chuyển subtab hay chọn ngày không làm filter+associateBy chạy lại vô ích. */
private data class DailyData(
    val transactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap(),
    val accountsById: Map<Int, Account> = emptyMap(),
    val unpaidDebtsByTransactionId: Map<Int, List<Debt>> = emptyMap(),
    val notes: List<NoteEntity> = emptyList(),
    val memoDisplayEnabled: Boolean = false,
    val memoButtonEnabled: Boolean = false,
    val filterState: DailyFilterState = DailyFilterState(),
)

@HiltViewModel
class DailyViewModel @Inject constructor(
    private val repo: MoneyRepository,
    private val settingsRepo: SettingsRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _exportEvent = MutableSharedFlow<Uri>()
    /** Uri (content://, qua FileProvider) của file .xlsx vừa xuất xong — [DailyScreen] chỉ việc mở share sheet. */
    val exportEvent: SharedFlow<Uri> = _exportEvent.asSharedFlow()

    private val _selectedSubTab = MutableStateFlow(DailySubTab.DAILY)
    private val _selectedYearMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _filterState = MutableStateFlow(DailyFilterState())
    private val _showFilterDialog = MutableStateFlow(false)
    private val _showMonthPickerModal = MutableStateFlow(false)
    private val _showExportExcelModal = MutableStateFlow(false)

    private val dailyData: kotlinx.coroutines.flow.Flow<DailyData> = combine(
        repo.transactions,
        repo.categories,
        repo.accounts,
        repo.debts,
        repo.notes,
        settingsRepo.generalSettings,
        _filterState,
    ) { arrayOfTxs ->
        @Suppress("UNCHECKED_CAST")
        val txs = arrayOfTxs[0] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val cats = arrayOfTxs[1] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val accs = arrayOfTxs[2] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val debts = arrayOfTxs[3] as List<Debt>
        @Suppress("UNCHECKED_CAST")
        val notes = arrayOfTxs[4] as List<NoteEntity>
        val settings = arrayOfTxs[5] as com.camera.qrscanner.barcode.data.repository.GeneralSettings
        val filter = arrayOfTxs[6] as DailyFilterState

        val filtered = txs.filter { tx ->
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
        }

        DailyData(
            transactions = txs,
            filteredTransactions = filtered,
            categoriesById = cats.associateBy { it.id },
            accountsById = accs.associateBy { it.id },
            unpaidDebtsByTransactionId = debts.filter { !it.isPaid }.groupBy { it.transactionId },
            notes = notes,
            memoDisplayEnabled = settings.memoDisplayEnabled,
            memoButtonEnabled = settings.memoButtonEnabled,
            filterState = filter,
        )
    }

    val uiState: StateFlow<DailyUiState> = combine(
        dailyData,
        _selectedSubTab,
        _selectedYearMonth,
        _selectedDate,
        _showFilterDialog,
        _showMonthPickerModal,
        _showExportExcelModal,
    ) { arrayOfTxs ->
        @Suppress("UNCHECKED_CAST")
        val data = arrayOfTxs[0] as DailyData
        val subTab = arrayOfTxs[1] as DailySubTab
        val ym = arrayOfTxs[2] as YearMonth
        val date = arrayOfTxs[3] as LocalDate
        val showFilter = arrayOfTxs[4] as Boolean
        val showMonthPicker = arrayOfTxs[5] as Boolean
        val showExport = arrayOfTxs[6] as Boolean

        DailyUiState(
            selectedSubTab = subTab,
            selectedYearMonth = ym,
            selectedDate = date,
            filterState = data.filterState,
            transactions = data.transactions,
            filteredTransactions = data.filteredTransactions,
            categoriesById = data.categoriesById,
            accountsById = data.accountsById,
            unpaidDebtsByTransactionId = data.unpaidDebtsByTransactionId,
            notes = data.notes,
            memoDisplayEnabled = data.memoDisplayEnabled,
            memoButtonEnabled = data.memoButtonEnabled,
            showFilterDialog = showFilter,
            showMonthPickerModal = showMonthPicker,
            showExportExcelModal = showExport
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DailyUiState()
    )

    fun onSubTabSelected(tab: DailySubTab) {
        _selectedSubTab.value = tab
    }

    fun onPreviousMonth() {
        _selectedYearMonth.value = _selectedYearMonth.value.minusMonths(1)
    }

    fun onNextMonth() {
        _selectedYearMonth.value = _selectedYearMonth.value.plusMonths(1)
    }

    fun onYearMonthSelected(yearMonth: YearMonth) {
        _selectedYearMonth.value = yearMonth
        _showMonthPickerModal.value = false
    }

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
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

    fun setShowMonthPickerModal(show: Boolean) {
        _showMonthPickerModal.value = show
    }

    fun setShowExportExcelModal(show: Boolean) {
        _showExportExcelModal.value = show
    }

    fun deleteTransaction(tx: Transaction) {
        viewModelScope.launch {
            repo.deleteTransaction(tx.id)
        }
    }

    /** Xuất .xlsx cho đúng kỳ đã chọn trong [ExportExcelModal] (dùng transactions/categories/accounts đã
     * có sẵn trong uiState, không query DB thêm) vào cacheDir (KHÔNG lưu chỗ user duyệt được), rồi phát
     * Uri (qua FileProvider) để [DailyScreen] mở share sheet (Bluetooth/mạng xã hội/email...). */
    fun exportToExcel(period: ExportPeriod) {
        val state = uiState.value
        val (rangeStart, rangeEnd, fileName) = periodInfo(period, state.selectedYearMonth)

        viewModelScope.launch(Dispatchers.IO) {
            val txs = state.transactions
                .filter { tx ->
                    (rangeStart == null || !tx.date.isBefore(rangeStart)) &&
                        (rangeEnd == null || !tx.date.isAfter(rangeEnd))
                }
                .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })

            val exportDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            FileOutputStream(file).use { os ->
                ExcelExporter.export(os, txs, state.categoriesById, state.accountsById)
            }

            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            _exportEvent.emit(uri)
        }
    }

    private fun periodInfo(period: ExportPeriod, ym: YearMonth): Triple<LocalDate?, LocalDate?, String> =
        when (period) {
            ExportPeriod.THIS_MONTH ->
                Triple(ym.atDay(1), ym.atEndOfMonth(), "GiaoDich_Thang${ym.monthValue}_${ym.year}.xlsx")
            ExportPeriod.PREV_MONTH -> {
                val prev = ym.minusMonths(1)
                Triple(prev.atDay(1), prev.atEndOfMonth(), "GiaoDich_Thang${prev.monthValue}_${prev.year}.xlsx")
            }
            ExportPeriod.THIS_YEAR ->
                Triple(LocalDate.of(ym.year, 1, 1), LocalDate.of(ym.year, 12, 31), "GiaoDich_Nam${ym.year}.xlsx")
            ExportPeriod.LAST_YEAR ->
                Triple(LocalDate.of(ym.year - 1, 1, 1), LocalDate.of(ym.year - 1, 12, 31), "GiaoDich_Nam${ym.year - 1}.xlsx")
            ExportPeriod.ALL -> Triple(null, null, "GiaoDich_TatCa.xlsx")
        }
}