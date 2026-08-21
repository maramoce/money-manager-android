package com.camera.qrscanner.barcode.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.IconRegistry
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** docs/screenshot/category_add_main.jpg (thêm thể loại cha) + category_sub_add.jpg (thêm tiểu thể loại)
 * — cùng 1 màn, khác nhau bởi [parentId] != null hay không. */
@HiltViewModel
class CategoryAddViewModel @Inject constructor(
    private val repo: MoneyRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val type: TxType = TxType.valueOf(savedStateHandle.get<String>("type") ?: TxType.EXPENSE.name)
    val parentId: Int? = savedStateHandle.get<Int>("parentId")?.takeIf { it != -1 }

    private val _parentName = kotlinx.coroutines.flow.MutableStateFlow("")
    val parentName: kotlinx.coroutines.flow.StateFlow<String> = _parentName
    private val _parentIconKey = kotlinx.coroutines.flow.MutableStateFlow("receipt")
    val parentIconKey: kotlinx.coroutines.flow.StateFlow<String> = _parentIconKey

    init {
        if (parentId != null) {
            viewModelScope.launch {
                repo.categories.collect { list ->
                    val parent = list.firstOrNull { it.id == parentId } ?: return@collect
                    _parentName.value = parent.name
                    _parentIconKey.value = IconRegistry.allKeys.firstOrNull { key -> IconRegistry.iconOf(key) == parent.icon } ?: "receipt"
                }
            }
        }
    }

    fun save(name: String, iconKey: String?, onDone: () -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.addCategory(name = name.trim(), type = type, parentId = parentId, iconKey = iconKey)
            onDone()
        }
    }
}

@Composable
fun CategoryAddScreen(
    onDone: () -> Unit,
    viewModel: CategoryAddViewModel = hiltViewModel(),
) {
    var name by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf<String?>(null) }
    var showIconPicker by remember { mutableStateOf(false) }
    val isSubCategory = viewModel.parentId != null
    val parentName by viewModel.parentName.collectAsState()
    val parentIconKey by viewModel.parentIconKey.collectAsState()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = if (isSubCategory) "Thể loại" else typeLabelFor(viewModel.type),
            onBack = onDone,
            actions = {
                if (!isSubCategory) {
                    TextButton(onClick = { showIconPicker = true }) { Text("Đổi") }
                }
            },
        )

        Column(Modifier.fillMaxSize().padding(16.dp)) {
            if (isSubCategory) {
                Text("Thể loại", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(IconRegistry.iconOf(parentIconKey), contentDescription = null, tint = PrimaryOrange)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(parentName, style = MaterialTheme.typography.bodyLarge)
                }
                androidx.compose.material3.Divider()
                Text("Thể loại", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.padding(top = 12.dp))
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))

            Button(
                onClick = { viewModel.save(name, iconKey, onDone) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Lưu") }
        }
    }

    if (showIconPicker) {
        IconPickerDialog(
            selectedKey = iconKey,
            onSelect = { iconKey = it; showIconPicker = false },
            onDismiss = { showIconPicker = false },
        )
    }
}

/** docs/screenshot/category_edit_main.jpg — chỉ sửa tên (icon giữ nguyên, không có nút "Đổi" như màn Thêm). */
@HiltViewModel
class CategoryEditViewModel @Inject constructor(
    private val repo: MoneyRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val categoryId: Int = savedStateHandle.get<Int>("id") ?: -1
    private val _name = kotlinx.coroutines.flow.MutableStateFlow("")
    private val _iconKey = kotlinx.coroutines.flow.MutableStateFlow("receipt")
    private val _hasIcon = kotlinx.coroutines.flow.MutableStateFlow(true)
    val name: kotlinx.coroutines.flow.StateFlow<String> = _name
    val iconKey: kotlinx.coroutines.flow.StateFlow<String> = _iconKey
    val hasIcon: kotlinx.coroutines.flow.StateFlow<Boolean> = _hasIcon

    init {
        viewModelScope.launch {
            repo.categories.collect { list ->
                val cat = list.firstOrNull { it.id == categoryId } ?: return@collect
                _name.value = cat.name
                _hasIcon.value = cat.parentId == null
            }
        }
    }

    fun onNameChange(value: String) {
        _name.value = value
    }

    fun save(onDone: () -> Unit) {
        val newName = _name.value.trim()
        if (newName.isBlank() || categoryId == -1) return
        viewModelScope.launch {
            val current = repo.categories.first()
            val iconKeyToKeep = current.firstOrNull { it.id == categoryId }?.let { cat ->
                // Giữ nguyên iconKey hiện có — updateCategory cần truyền iconKey nên đọc lại từ Entity qua icon domain không đủ,
                // nên tra iconKey gốc bằng tên icon hiện có (IconRegistry ánh xạ 1-1 icon<->key trong danh sách allKeys).
                IconRegistry.allKeys.firstOrNull { key -> IconRegistry.iconOf(key) == cat.icon } ?: "receipt"
            } ?: "receipt"
            repo.updateCategory(id = categoryId, name = newName, iconKey = iconKeyToKeep)
            onDone()
        }
    }
}

@Composable
fun CategoryEditScreen(
    onDone: () -> Unit,
    viewModel: CategoryEditViewModel = hiltViewModel(),
) {
    val name by viewModel.name.collectAsState()
    val iconKey by viewModel.iconKey.collectAsState()
    val hasIcon by viewModel.hasIcon.collectAsState()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Sửa thể loại", onBack = onDone)

        Column(Modifier.fillMaxSize().padding(16.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = viewModel::onNameChange,
                singleLine = true,
                leadingIcon = if (hasIcon) {
                    { Icon(IconRegistry.iconOf(iconKey), contentDescription = null, tint = PrimaryOrange) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))

            Button(
                onClick = { viewModel.save(onDone) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Lưu") }
        }
    }
}

@Composable
private fun IconPickerDialog(
    selectedKey: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.padding(12.dp).height(280.dp),
            ) {
                items(IconRegistry.allKeys) { key ->
                    val isSelected = key == selectedKey
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) PrimaryOrange.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable { onSelect(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(IconRegistry.iconOf(key), contentDescription = key, tint = PrimaryOrange)
                    }
                }
            }
        }
    }
}

private fun typeLabelFor(type: TxType): String = if (type == TxType.INCOME) "Thể loại Thu" else "Thể loại Chi"
