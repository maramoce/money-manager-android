package com.camera.qrscanner.barcode.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.AccountType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Hậu thuẫn màn "Loại Tài khoản" — khái niệm MỚI tách biệt hoàn toàn [com.camera.qrscanner.barcode.data.model.AccountGroup]
 * hiện có (ASSET/DEBT/INVESTMENT), KHÔNG thay thế. */
@HiltViewModel
class AccountTypesViewModel @Inject constructor(
    private val repo: MoneyRepository,
) : ViewModel() {

    val accountTypes: StateFlow<List<AccountType>> = repo.accountTypes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun addAccountType(name: String, iconKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.addAccountType(name.trim(), iconKey) }
    }

    fun updateAccountType(id: Int, name: String, iconKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.updateAccountType(id, name.trim(), iconKey) }
    }

    fun toggleActive(id: Int, isActive: Boolean) {
        viewModelScope.launch { repo.toggleAccountTypeActive(id, isActive) }
    }

    /** Gọi sau khi kéo-thả xong (docs #12, ReorderableLazyColumn onMove) — [orderedIds] đã theo đúng
     * thứ tự hiển thị mới trên UI. */
    fun reorder(orderedIds: List<Int>) {
        viewModelScope.launch { repo.reorderAccountTypes(orderedIds) }
    }
}
