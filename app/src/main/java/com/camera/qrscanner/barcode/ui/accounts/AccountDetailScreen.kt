package com.camera.qrscanner.barcode.ui.accounts

import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.AccountGroup
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.ui.common.AmountText
import com.camera.qrscanner.barcode.ui.common.PlainAmountText
import com.camera.qrscanner.barcode.ui.theme.BalanceBlue
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.PrimaryAccent
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// ------------------- VIEWMODEL -------------------

@HiltViewModel
class AccountDetailViewModel @Inject constructor(
    private val repo: MoneyRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val accountId: Int = checkNotNull(savedStateHandle["accountId"])

    val account: StateFlow<Account?> = repo.accounts
        .map { list -> list.find { it.id == accountId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Giao dịch liên quan tới ví này — cả khi là ví nguồn lẫn ví đích (chuyển khoản). */
    val accountTransactions: StateFlow<List<Transaction>> = repo.transactions
        .map { list -> list.filter { it.accountId == accountId || it.toAccountId == accountId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateAccount(name: String, group: AccountGroup, newBalance: Long) {
        val current = account.value ?: return
        viewModelScope.launch { repo.updateAccount(current.id, name, group, current.balance, newBalance) }
    }

    /** Soft-delete tài khoản đang xem (docs: nút Xoá ở "Thông tin Tài khoản") — [onDeleted] chỉ được gọi
     * khi xoá thành công; nếu đây là account chưa-xoá cuối cùng, gọi [onRejected] thay vào đó. */
    fun deleteAccount(onDeleted: () -> Unit, onRejected: () -> Unit) {
        val current = account.value ?: return
        viewModelScope.launch {
            if (repo.softDeleteAccount(current.id)) onDeleted() else onRejected()
        }
    }
}

private enum class DetailTab(val label: String) {
    DAILY("Hàng ngày"),
    MONTHLY("Tháng"),
    YEARLY("Hàng năm"),
}

private enum class ViewMode { LIST, CHART }

// ------------------- SCREEN -------------------

/** Chi tiết 1 tài khoản (mở từ [AccountsScreen], chạm 1 dòng ví) — 1 màn dùng chung cho mọi
 * [AccountGroup] (docs: không tách 3 màn riêng cho tiền mặt/ngân hàng/thẻ tín dụng). */
@Composable
fun AccountDetailScreen(onBack: () -> Unit, vm: AccountDetailViewModel = hiltViewModel()) {
    val account by vm.account.collectAsStateWithLifecycle()
    val txs by vm.accountTransactions.collectAsStateWithLifecycle()

    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    var tab by remember { mutableStateOf(DetailTab.DAILY) }
    var viewMode by remember { mutableStateOf(ViewMode.LIST) }
    var editing by remember { mutableStateOf(false) }

    val acc = account ?: return

    if (editing) {
        val context = LocalContext.current
        AccountEditInfoScreen(
            account = acc,
            onBack = { editing = false },
            onSave = { name, group, balance ->
                vm.updateAccount(name, group, balance)
                editing = false
            },
            onDelete = {
                vm.deleteAccount(
                    onDeleted = onBack,
                    onRejected = {
                        Toast.makeText(context, "Không thể xoá tài khoản cuối cùng", Toast.LENGTH_SHORT).show()
                    },
                )
            },
        )
        return
    }

    val monthTxs = remember(txs, selectedMonth) { txs.filter { YearMonth.from(it.date) == selectedMonth } }
    val gui = monthTxs.filter { (it.accountId == acc.id && it.type == TxType.INCOME) || (it.toAccountId == acc.id && it.type == TxType.TRANSFER) }.sumOf { it.amount }
    val rut = monthTxs.filter { (it.accountId == acc.id) && (it.type == TxType.EXPENSE || it.type == TxType.TRANSFER) }.sumOf { it.amount }
    val cong = gui - rut

    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        acc.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { selectedMonth = selectedMonth.minusMonths(1) }) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Tháng trước", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        "Th${selectedMonth.monthValue} ${selectedMonth.year}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IconButton(onClick = { selectedMonth = selectedMonth.plusMonths(1) }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Tháng sau", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }

                Row(Modifier.fillMaxWidth()) {
                    DetailTab.entries.forEach { t ->
                        val selected = tab == t
                        Column(
                            Modifier.weight(1f).clickable { tab = t }.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                t.label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal),
                                color = if (selected) MaterialTheme.colorScheme.onBackground else TextSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.width(if (selected) 48.dp else 0.dp).height(2.dp).background(if (selected) PrimaryAccent else Color.Transparent))
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (acc.group == AccountGroup.DEBT) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(end = 12.dp).clickable { },
                    ) {
                        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            Text("Trả", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                FloatingActionButton(onClick = { }, containerColor = PrimaryAccent, shape = CircleShape) {
                    Icon(Icons.Filled.Add, contentDescription = "Thêm", tint = Color.White)
                }
            }
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("kỳ thanh toán", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        "${selectedMonth.atDay(1).format(DateTimeFormatter.ofPattern("d.M.yy"))}  ~  ${selectedMonth.atEndOfMonth().format(DateTimeFormatter.ofPattern("d.M.yy"))}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = { viewMode = if (viewMode == ViewMode.LIST) ViewMode.CHART else ViewMode.LIST }) {
                    Icon(
                        if (viewMode == ViewMode.LIST) Icons.Filled.BarChart else Icons.AutoMirrored.Filled.List,
                        contentDescription = "Chuyển chế độ xem",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = { editing = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Sửa thông tin", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
            Divider()

            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                DetailStat("Gửi", gui, BalanceBlue, Modifier.weight(1f))
                DetailStat("Rút tiền", rut, ExpenseRed, Modifier.weight(1f))
                DetailStat("Cộng", cong, MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
                DetailStat("Số dư tích lũy", acc.balance, BalanceBlue, Modifier.weight(1f))
            }
            Divider()

            when (viewMode) {
                ViewMode.LIST -> {
                    if (monthTxs.isEmpty()) {
                        EmptyAccountState(acc.group, Modifier.weight(1f))
                    } else {
                        LazyColumn(Modifier.weight(1f)) {
                            items(monthTxs.sortedByDescending { it.date }, key = { it.id }) { tx ->
                                DetailTransactionRow(tx)
                            }
                        }
                    }
                }
                ViewMode.CHART -> {
                    Box(Modifier.weight(1f)) {
                        AccountChartSection(selectedMonth, txs, acc)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStat(label: String, amount: Long, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
        PlainAmountText(amount, color = color, style = MaterialTheme.typography.titleMedium)
    }
}

private fun emptyStateIcon(account: Account): ImageVector = when (account.group) {
    AccountGroup.ASSET -> if (account.name.contains("mặt", ignoreCase = true)) Icons.Filled.Payments else Icons.Filled.AccountBalance
    AccountGroup.DEBT -> Icons.Filled.CreditCard
    AccountGroup.INVESTMENT -> Icons.AutoMirrored.Filled.TrendingUp
}

@Composable
private fun EmptyAccountState(group: AccountGroup, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Icon(
                    imageVector = when (group) {
                        AccountGroup.ASSET -> Icons.Filled.Payments
                        AccountGroup.DEBT -> Icons.Filled.CreditCard
                        AccountGroup.INVESTMENT -> Icons.Filled.AccountBalance
                    },
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = TextSecondary,
                )
                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(20.dp).padding(bottom = 6.dp), tint = TextSecondary)
            }
            Spacer(Modifier.height(12.dp))
            Text("Không có dữ liệu.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        }
    }
}

@Composable
private fun DetailTransactionRow(tx: Transaction) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            tx.date.format(DateTimeFormatter.ofPattern("dd/MM")),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.width(56.dp),
        )
        Text(
            tx.note.ifBlank { "Không có ghi chú" },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        AmountText(amount = tx.amount, type = tx.type, style = MaterialTheme.typography.bodyLarge)
    }
    Divider()
}

// ------------------- CHART -------------------

@Composable
private fun AccountChartSection(selectedMonth: YearMonth, txs: List<Transaction>, account: Account) {
    val months = remember(selectedMonth) { (5 downTo 0).map { selectedMonth.minusMonths(it.toLong()) } }
    val monthLabels = months.map { "Th${it.monthValue}" }
    val guiSeries = months.map { m ->
        txs.filter { YearMonth.from(it.date) == m && ((it.accountId == account.id && it.type == TxType.INCOME) || (it.toAccountId == account.id && it.type == TxType.TRANSFER)) }.sumOf { it.amount }
    }
    val rutSeries = months.map { m ->
        txs.filter { YearMonth.from(it.date) == m && it.accountId == account.id && (it.type == TxType.EXPENSE || it.type == TxType.TRANSFER) }.sumOf { it.amount }
    }
    // Không lưu lịch sử số dư theo tháng trong data model hiện có → hiển thị số dư hiện tại cho
    // mọi điểm (giới hạn dữ liệu, không phải nghiệp vụ mới).
    val cumulativeSeries = months.map { account.balance }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        Spacer(Modifier.height(8.dp))
        DetailLineChart(series = listOf(cumulativeSeries.map { it.toFloat() } to ExpenseRed), modifier = Modifier.fillMaxWidth().height(200.dp))
        DetailMonthLabelsRow(monthLabels, listOf(cumulativeSeries))

        Spacer(Modifier.height(16.dp))
        DetailLineChart(
            series = listOf(guiSeries.map { it.toFloat() } to BalanceBlue, rutSeries.map { it.toFloat() } to ExpenseRed),
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        DetailMonthLabelsRow(monthLabels, listOf(guiSeries, rutSeries), listOf(BalanceBlue, ExpenseRed))
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DetailMonthLabelsRow(labels: List<String>, valueSeries: List<List<Long>>, colors: List<Color> = emptyList()) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        labels.forEachIndexed { i, label ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                valueSeries.forEachIndexed { seriesIdx, values ->
                    Text(
                        values[i].toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.getOrNull(seriesIdx) ?: MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

/** Biểu đồ đường vẽ bằng Canvas thuần — bản dùng riêng cho màn chi tiết ví (docs: LineChart ở
 * AccountsScreen.kt là private, không import chéo file được nên tự vẽ lại tương tự). */
@Composable
private fun DetailLineChart(series: List<Pair<List<Float>, Color>>, modifier: Modifier = Modifier) {
    val gridColor = TextSecondary.copy(alpha = 0.3f)
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
        Canvas(Modifier.fillMaxSize().padding(vertical = 16.dp, horizontal = 8.dp)) {
            drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f))

            val allValues = series.flatMap { it.first }
            val maxAbs = (allValues.maxOfOrNull { kotlin.math.abs(it) } ?: 0f).coerceAtLeast(1f)

            series.forEach { (values, color) ->
                if (values.size < 2) return@forEach
                val stepX = size.width / (values.size - 1)
                val points = values.mapIndexed { i, v -> Offset(i * stepX, size.height / 2f - (v / maxAbs) * (size.height / 2f)) }
                for (i in 0 until points.size - 1) drawLine(color, points[i], points[i + 1], strokeWidth = 4f)
                points.forEach { p -> drawCircle(color, radius = 6f, center = p) }
            }
        }
    }
}

// ------------------- EDIT INFO -------------------

private val DETAIL_GROUP_LABELS: List<Pair<String, AccountGroup>> = listOf(
    "Tiền mặt / Tài khoản ngân hàng" to AccountGroup.ASSET,
    "Thẻ tín dụng" to AccountGroup.DEBT,
    "Đầu tư" to AccountGroup.INVESTMENT,
)

@Composable
private fun AccountEditInfoScreen(
    account: Account,
    onBack: () -> Unit,
    onSave: (String, AccountGroup, Long) -> Unit,
    onDelete: () -> Unit,
) {
    var group by remember { mutableStateOf(account.group) }
    var name by remember { mutableStateOf(account.name) }
    var balanceText by remember { mutableStateOf(account.balance.toString()) }
    var note by remember { mutableStateOf("") }
    var included by remember { mutableStateOf(true) }
    var showGroupPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
                Text(
                    "Thông tin Tài khoản",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Xóa")
                }
            }
        },
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()),
        ) {
            DetailFormRow(label = "Nhóm", onClick = { showGroupPicker = true }) {
                Text(
                    DETAIL_GROUP_LABELS.first { it.second == group }.first,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            DetailFormRow(label = "Tên") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent),
                )
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            DetailFormRow(label = "Số tiền") {
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { v -> balanceText = v.filter { it.isDigit() || it == '-' } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    suffix = { Text("đ") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryAccent, unfocusedBorderColor = PrimaryAccent),
                )
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            DetailFormRow(label = "Ghi nhớ") {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent),
                )
            }

            Spacer(Modifier.height(16.dp))
            Divider()

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Cài đặt tài khoản được tính", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                Switch(checked = included, onCheckedChange = { included = it }, colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = PrimaryAccent))
            }
            Divider()

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Hiện/Ẩn", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = TextSecondary)
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = { onSave(name, group, balanceText.toLongOrNull() ?: account.balance) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
            ) {
                Text("Lưu", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showGroupPicker) {
        Dialog(onDismissRequest = { showGroupPicker = false }) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text(
                        "Nhóm Tài khoản",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                    DETAIL_GROUP_LABELS.forEach { (label, g) ->
                        val selected = g == group
                        Row(
                            Modifier.fillMaxWidth().clickable { group = g; showGroupPicker = false }.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) PrimaryAccent else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryAccent)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Xoá tài khoản") },
            text = { Text("Xoá \"${account.name}\"? Các giao dịch đã lưu vẫn giữ nguyên.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Xoá", color = ExpenseRed) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteConfirm = false }) { Text("Huỷ") }
            },
        )
    }
}

@Composable
private fun DetailFormRow(label: String, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary, modifier = Modifier.width(90.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}
