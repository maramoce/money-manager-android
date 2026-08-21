package com.camera.qrscanner.barcode.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.ui.accounts.AccountsViewModel
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.common.SettingsMenuRow

/** Cài đặt tài khoản (docs #8) — quản lý loại tài khoản, tài khoản/tài sản đã xoá, quy tắc chuyển khoản. */
@Composable
fun AccountConfigScreen(
    onBack: () -> Unit,
    onOpenAccountTypes: () -> Unit = {},
    onOpenDeletedAccountTypes: () -> Unit = {},
    accountsViewModel: AccountsViewModel = hiltViewModel(),
) {
    var transferAsExpense by remember { mutableStateOf(false) }
    var showDeletedAssetsDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.mm_ac_title), onBack = onBack)
        SettingsMenuRow(title = stringResource(R.string.mm_ac_account_type), onClick = onOpenAccountTypes)
        SettingsMenuRow(title = stringResource(R.string.mm_ac_account_settings))
        SettingsMenuRow(
            title = stringResource(R.string.mm_ac_deleted_type),
            onClick = onOpenDeletedAccountTypes,
        )
        SettingsMenuRow(
            title = stringResource(R.string.mm_ac_deleted_assets),
            onClick = { showDeletedAssetsDialog = true },
        )
        SettingsMenuRow(
            title = stringResource(R.string.mm_ac_transfer_as_expense),
            trailing = { Switch(checked = transferAsExpense, onCheckedChange = { transferAsExpense = it }) },
        )
        SettingsMenuRow(title = stringResource(R.string.mm_ac_card_display))
    }

    if (showDeletedAssetsDialog) {
        val deletedAccounts by accountsViewModel.deletedAccounts.collectAsState()
        AlertDialog(
            onDismissRequest = { showDeletedAssetsDialog = false },
            confirmButton = { TextButton(onClick = { showDeletedAssetsDialog = false }) { Text(stringResource(R.string.mm_tx_cancel)) } },
            title = { Text(stringResource(R.string.mm_ac_deleted_assets)) },
            text = {
                if (deletedAccounts.isEmpty()) {
                    Text(stringResource(R.string.mm_ac_empty_list))
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(deletedAccounts, key = { it.id }) { account ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(account.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                TextButton(onClick = { accountsViewModel.restoreAccount(account.id) }) {
                                    Text("Khôi phục")
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}
