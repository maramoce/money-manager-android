package com.camera.qrscanner.barcode.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.common.SettingsMenuRow
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed

/** Sao lưu  (docs #11) — Google Drive, xuất/nhập file, khu vực Khởi tạo 2 bước xác nhận.
 * [onResetAllDone] gọi sau khi "Đặt lại toàn bộ" xoá+seed xong — để AppNav pop về Daily làm root
 * (dữ liệu vừa đổi hết, không thể ở lại màn cài đặt cũ). */
@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit,
    onResetAllDone: () -> Unit = {},
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    var driveEnabled by remember { mutableStateOf(false) }
    // 0 = ẩn, 1 = bước xác nhận 1, 2 = bước xác nhận 2 (docs §11.4 — dialog cấp 2 chống mất dữ liệu).
    var resetStep by remember { mutableIntStateOf(0) }
    var isResetting by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.mm_br_title), onBack = onBack)

// --- Nhóm 1 ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF2C2C2E) // Đổi sang xám rõ hơn để tạo tương phản mạnh với nền đen
        ) {
            Column {
                SettingsMenuRow(
                    title = stringResource(R.string.mm_br_drive_backup),
                    sub = if (driveEnabled) stringResource(R.string.mm_br_drive_on) else stringResource(R.string.mm_br_drive_off),
                    trailing = { Switch(checked = driveEnabled, onCheckedChange = { driveEnabled = it }) },
                )

                SettingsMenuRow(title = stringResource(R.string.mm_br_device))
                SettingsMenuRow(title = stringResource(R.string.mm_br_export_backup_email))
                SettingsMenuRow(title = stringResource(R.string.mm_br_export_excel_email))
                SettingsMenuRow(title = stringResource(R.string.mm_br_import_excel))
                SettingsMenuRow(title = stringResource(R.string.mm_br_export_image))
                SettingsMenuRow(title = stringResource(R.string.mm_br_import_image))
            }
        }

// Giữ nguyên SectionLabel sẵn có của bạn
        SectionLabel(stringResource(R.string.mm_br_reset_setup))

// --- Nhóm 2 ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF2C2C2E)
        ) {
            Column {
                SettingsMenuRow(title = stringResource(R.string.mm_br_reset_all), onClick = { resetStep = 1 })
                SettingsMenuRow(title = stringResource(R.string.mm_br_reset_cycle))
            }
        }
    }

    if (resetStep in 1..2) {
        AlertDialog(
            onDismissRequest = { if (!isResetting) resetStep = 0 },
            title = { Text(stringResource(R.string.mm_br_confirm_title)) },
            text = {
                if (isResetting) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        if (resetStep == 1) stringResource(R.string.mm_br_confirm_msg) else stringResource(R.string.mm_br_confirm_msg2),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isResetting,
                    onClick = {
                        if (resetStep == 1) {
                            resetStep = 2
                        } else {
                            isResetting = true
                            viewModel.resetAllData {
                                isResetting = false
                                resetStep = 0
                                onResetAllDone()
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.mm_br_reset_all), color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(enabled = !isResetting, onClick = { resetStep = 0 }) { Text(stringResource(R.string.mm_tx_cancel)) }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}