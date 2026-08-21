package com.camera.qrscanner.barcode.ui.more

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.data.model.AccountType
import com.camera.qrscanner.barcode.data.model.IconRegistry
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Màn "Loại Tài khoản" — list + thêm/sửa + soft-disable ("-") + kéo-thả sắp xếp. Khái niệm MỚI,
 * tách biệt hoàn toàn AccountGroup (ASSET/DEBT/INVESTMENT) hiện có — chưa liên kết với AccountEntity
 * (việc đó thuộc task AccountSettingsScreen kế tiếp). */
@Composable
fun AccountTypesScreen(
    onBack: () -> Unit,
    viewModel: AccountTypesViewModel = hiltViewModel(),
) {
    val accountTypes by viewModel.accountTypes.collectAsState()
    var localList by remember { mutableStateOf(accountTypes) }
    LaunchedEffect(accountTypes) { localList = accountTypes }

    var revealedId by remember { mutableStateOf<Int?>(null) }
    var editTarget by remember { mutableStateOf<AccountType?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        localList = localList.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "Loại Tài khoản",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm")
                }
            },
        )

        LazyColumn(state = lazyListState, modifier = Modifier.fillMaxSize()) {
            items(localList, key = { it.id }) { accountType ->
                ReorderableItem(reorderableState, key = accountType.id) { _ ->
                    AccountTypeRow(
                        accountType = accountType,
                        isRevealed = revealedId == accountType.id,
                        onToggleReveal = {
                            revealedId = if (revealedId == accountType.id) null else accountType.id
                        },
                        onConfirmToggleActive = {
                            viewModel.toggleActive(accountType.id, false)
                            revealedId = null
                        },
                        onEdit = { editTarget = accountType },
                        dragHandleModifier = Modifier.draggableHandle(
                            onDragStopped = { viewModel.reorder(localList.map { it.id }) },
                        ),
                    )
                }
            }
        }
    }

    if (showAdd) {
        AccountTypeFormDialog(
            title = "Thêm loại tài khoản",
            initialName = "",
            initialIconKey = "receipt",
            onDismiss = { showAdd = false },
            onSave = { name, iconKey ->
                viewModel.addAccountType(name, iconKey)
                showAdd = false
            },
        )
    }

    editTarget?.let { target ->
        val currentIconKey = IconRegistry.allKeys.firstOrNull { IconRegistry.iconOf(it) == target.icon } ?: "receipt"
        AccountTypeFormDialog(
            title = "Sửa loại tài khoản",
            initialName = target.name,
            initialIconKey = currentIconKey,
            onDismiss = { editTarget = null },
            onSave = { name, iconKey ->
                viewModel.updateAccountType(target.id, name, iconKey)
                editTarget = null
            },
        )
    }
}

@Composable
private fun AccountTypeRow(
    accountType: AccountType,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onConfirmToggleActive: () -> Unit,
    onEdit: () -> Unit,
    dragHandleModifier: Modifier,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Leading: icon thể loại — luôn active vì màn này chỉ còn hiện loại active (đã tắt thì rơi khỏi
        // list ngay, xem AccountTypesDeletedScreen). Tap để mở/đóng khu vực xoá-xác nhận.
        IconButton(onClick = onToggleReveal, modifier = Modifier.size(28.dp)) {
            Icon(accountType.icon, contentDescription = null, tint = PrimaryOrange)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(accountType.name, style = MaterialTheme.typography.bodyLarge)
        }

        // Trailing: pencil-edit, bị trash/toggle-confirm trượt vào che khi isRevealed; drag handle ở cuối.
        Box(Modifier.width(40.dp).height(40.dp)) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.align(Alignment.Center).alpha(if (isRevealed) 0f else 1f),
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Sửa")
            }
            val slideOffset by animateDpAsState(targetValue = if (isRevealed) 0.dp else 24.dp, label = "trashSlide")
            if (isRevealed) {
                IconButton(
                    onClick = onConfirmToggleActive,
                    modifier = Modifier.align(Alignment.Center).padding(start = slideOffset),
                ) {
                    Icon(Icons.Default.RemoveCircle, contentDescription = "Tắt", tint = ExpenseRed)
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = {}, modifier = dragHandleModifier.size(28.dp)) {
            Icon(Icons.Default.DragHandle, contentDescription = "Kéo để sắp xếp", tint = TextSecondary)
        }
    }
}

@Composable
private fun AccountTypeFormDialog(
    title: String,
    initialName: String,
    initialIconKey: String,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var iconKey by remember { mutableStateOf(initialIconKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Tên") },
                    colors = OutlinedTextFieldDefaults.colors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("Icon", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier.padding(8.dp).height(160.dp),
                    ) {
                        gridItems(IconRegistry.allKeys) { key ->
                            val isSelected = key == iconKey
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) PrimaryOrange.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { iconKey = key },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(IconRegistry.iconOf(key), contentDescription = key, tint = PrimaryOrange)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, iconKey) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        },
    )
}
