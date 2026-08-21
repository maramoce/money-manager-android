package com.camera.qrscanner.barcode.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Popup danh sách chọn 1 giá trị (Single-choice List Dialog) — dùng cho Tiền tệ/Start Screen/Ngày
 * bắt đầu tuần... ở Cài đặt chung (docs §4 mục "Popup Chọn danh sách cấu hình"). */
@Composable
fun SingleChoiceDialog(
    title: String,
    options: List<String>,
    cancelLabel: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(cancelLabel) } },
        text = {
            LazyColumn(Modifier.height((options.size * 48).coerceAtMost(320).dp)) {
                items(options, key = { it }) { option ->
                    Text(
                        option,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(option) }.padding(vertical = 12.dp),
                    )
                }
            }
        },
    )
}
