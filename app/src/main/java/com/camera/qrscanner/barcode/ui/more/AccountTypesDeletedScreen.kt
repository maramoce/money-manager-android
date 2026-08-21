package com.camera.qrscanner.barcode.ui.more

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.AccountType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Hậu thuẫn màn "Loại tài khoản đã xoá" — loại đã soft-disable (isActive=0), có thể khôi phục
 * (isActive=1, rơi lại vào AccountTypesScreen theo đúng sortOrder cũ) hoặc xoá vĩnh viễn (DELETE thật,
 * bị chặn nếu còn account đang tham chiếu). */
@HiltViewModel
class AccountTypesDeletedViewModel @Inject constructor(
    private val repo: MoneyRepository,
) : ViewModel() {

    val deletedAccountTypes: StateFlow<List<AccountType>> = repo.deletedAccountTypes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun restore(id: Int) {
        viewModelScope.launch { repo.toggleAccountTypeActive(id, true) }
    }

    /** [onRejected] gọi nếu còn account đang dùng loại này — repo chặn hard-delete, không xoá âm thầm. */
    fun hardDelete(id: Int, onRejected: () -> Unit) {
        viewModelScope.launch {
            val deleted = repo.hardDeleteAccountType(id)
            if (!deleted) onRejected()
        }
    }
}

@Composable
fun AccountTypesDeletedScreen(
    onBack: () -> Unit,
    viewModel: AccountTypesDeletedViewModel = hiltViewModel(),
) {
    val deletedAccountTypes by viewModel.deletedAccountTypes.collectAsState()
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Loại tài khoản đã xoá", onBack = onBack)

        if (deletedAccountTypes.isEmpty()) {
            Text(
                "Không có loại tài khoản nào đã xoá",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(deletedAccountTypes, key = { it.id }) { accountType ->
                    DeletedAccountTypeRow(
                        accountType = accountType,
                        onRestore = { viewModel.restore(accountType.id) },
                        onHardDelete = {
                            viewModel.hardDelete(accountType.id) {
                                Toast.makeText(
                                    context,
                                    "Không thể xoá \"${accountType.name}\" vì vẫn còn tài khoản đang dùng loại này",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeletedAccountTypeRow(
    accountType: AccountType,
    onRestore: () -> Unit,
    onHardDelete: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(accountType.icon, contentDescription = null, tint = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(accountType.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = onRestore) { Text("Khôi phục", color = PrimaryOrange) }
        Spacer(Modifier.width(4.dp))
        TextButton(onClick = onHardDelete) { Text("Xóa vĩnh viễn", color = ExpenseRed) }
    }
}
