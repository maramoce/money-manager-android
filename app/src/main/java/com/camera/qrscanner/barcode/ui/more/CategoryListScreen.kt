package com.camera.qrscanner.barcode.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.data.repository.SettingsRepository
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryListUiState(
    val type: TxType = TxType.EXPENSE,
    val parent: Category? = null,
    val subcategoryEnabled: Boolean = false,
    /** Danh sách hiển thị: thể loại cha (parent == null) hoặc tiểu thể loại của [parent] (parent != null). */
    val rows: List<Category> = emptyList(),
    /** parentId -> tiểu thể loại của nó — chỉ dùng khi [parent] == null để hiện số lượng + preview tên. */
    val childrenByParent: Map<Int, List<Category>> = emptyMap(),
)

/** Hậu thuẫn [CategoryListScreen] — vừa là màn "Thể loại Thu/Chi" (parentId null) vừa là màn tiểu thể loại
 * của 1 category (parentId != null), tham số hoá theo [TxType] (docs/screenshot: category_list_main.jpg,
 * category_list_with_sub.jpg, category_sub_list.jpg). */
@HiltViewModel
class CategoryListViewModel @Inject constructor(
    private val repo: MoneyRepository,
    private val settingsRepo: SettingsRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val type: TxType = TxType.valueOf(savedStateHandle.get<String>("type") ?: TxType.EXPENSE.name)
    private val parentId: Int? = savedStateHandle.get<Int>("parentId")?.takeIf { it != -1 }

    val uiState: StateFlow<CategoryListUiState> = combine(
        repo.selectableCategories(type),
        settingsRepo.generalSettings,
    ) { all, settings ->
        val parent = parentId?.let { pid -> all.firstOrNull { it.id == pid } }
        val rows = if (parent == null) all.filter { it.parentId == null } else all.filter { it.parentId == parent.id }
        val childrenByParent = all.filter { it.parentId != null }.groupBy { it.parentId!! }
        CategoryListUiState(
            type = type,
            parent = parent,
            subcategoryEnabled = settings.subcategoryEnabled,
            rows = rows,
            childrenByParent = childrenByParent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoryListUiState(type = type),
    )

    fun setSubcategoryEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSubcategoryEnabled(enabled) }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch { repo.softDeleteCategory(id) }
    }
}

@Composable
fun CategoryListScreen(
    onBack: () -> Unit,
    onAddCategory: (type: TxType, parentId: Int?) -> Unit,
    onEditCategory: (id: Int) -> Unit,
    onOpenSubCategories: (type: TxType, parentId: Int) -> Unit,
    viewModel: CategoryListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var deleteTarget by remember { mutableStateOf<Category?>(null) }

    val title = state.parent?.name ?: typeLabel(state.type)
    val isSubList = state.parent != null

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = title,
            onBack = onBack,
            actions = {
                if (isSubList) {
                    IconButton(onClick = { onEditCategory(state.parent!!.id) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Sửa")
                    }
                }
                IconButton(onClick = { onAddCategory(state.type, state.parent?.id) }) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm")
                }
            },
        )

        if (!isSubList) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tiểu thể loại", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = state.subcategoryEnabled, onCheckedChange = { viewModel.setSubcategoryEnabled(it) })
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(state.rows, key = { it.id }) { category ->
                val children = state.childrenByParent[category.id].orEmpty()
                val showChildrenPreview = !isSubList && state.subcategoryEnabled && children.isNotEmpty()
                CategoryRow(
                    category = category,
                    showIcon = !isSubList,
                    subtitle = if (showChildrenPreview) {
                        "(${children.size}) " + children.joinToString(", ") { it.name }
                    } else null,
                    onRowClick = {
                        if (!isSubList && state.subcategoryEnabled) onOpenSubCategories(state.type, category.id)
                    },
                    onEdit = { onEditCategory(category.id) },
                    onDelete = { deleteTarget = category },
                )
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xoá thể loại") },
            text = { Text("Xoá \"${target.name}\"? Các giao dịch đã lưu vẫn giữ nguyên.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(target.id)
                    deleteTarget = null
                }) { Text("Xoá", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    showIcon: Boolean,
    subtitle: String?,
    onRowClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.RemoveCircle, contentDescription = "Xoá", tint = ExpenseRed)
        }
        androidx.compose.foundation.layout.Spacer(Modifier.padding(horizontal = 8.dp))
        if (showIcon) {
            Icon(category.icon, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(22.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.padding(horizontal = 4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(category.name, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Sửa")
        }
        Icon(Icons.Default.List, contentDescription = null, tint = TextSecondary)
    }
}

private fun typeLabel(type: TxType): String = if (type == TxType.INCOME) "Thể loại Thu" else "Thể loại Chi"
