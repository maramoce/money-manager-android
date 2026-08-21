package com.camera.qrscanner.barcode.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Hậu thuẫn [BackupRestoreScreen] — chỉ lo "Đặt lại toàn bộ" (docs #11), các dòng còn lại (Drive,
 * import/export...) chưa nối logic. */
@HiltViewModel
class BackupRestoreViewModel @Inject constructor(
    private val repo: MoneyRepository,
) : ViewModel() {

    fun resetAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.resetAllData()
            onDone()
        }
    }
}
