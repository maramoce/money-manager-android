package com.camera.qrscanner.barcode.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.AccountGroup
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountsViewModel @Inject constructor(private val repo: MoneyRepository) : ViewModel() {
    /** Danh sách chính (tab Tài khoản) — chỉ account chưa xoá, để account đã soft-delete biến mất
     * khỏi list + tổng số dư. */
    val accounts: StateFlow<List<Account>> = repo.selectableAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Dùng cho biểu đồ "Thống kê tổng số" (thu/chi theo tháng). */
    val transactions: StateFlow<List<Transaction>> = repo.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Dùng cho màn "Tài khoản/tài sản đã xoá" (AccountConfigScreen). */
    val deletedAccounts: StateFlow<List<Account>> = repo.deletedAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addAccount(name: String, group: AccountGroup, initialBalance: Long) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.addAccount(name, group, initialBalance) }
    }

    /** Khôi phục 1 account đã soft-delete — hiện lại ở danh sách chính + picker ngay lập tức. */
    fun restoreAccount(id: Int) {
        viewModelScope.launch { repo.restoreAccount(id) }
    }
}
