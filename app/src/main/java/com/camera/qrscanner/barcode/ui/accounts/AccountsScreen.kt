package com.camera.qrscanner.barcode.ui.accounts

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.AccountGroup
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.ui.common.PlainAmountText
import com.camera.qrscanner.barcode.ui.theme.BalanceBlue
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.PrimaryAccent
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** Tab Tài khoản (docs #5) — tổng Tài sản/Khoản nợ/Cộng + danh sách nhóm ví, dữ liệu thật qua Room. */
@Composable
fun AccountsScreen(
    onOpenAccountConfig: () -> Unit = {},
    onAddAccount: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenAccountDetail: (Int) -> Unit = {},
    vm: AccountsViewModel = hiltViewModel(),
) {
    val accountsList by vm.accounts.collectAsStateWithLifecycle()
    val groups = accountsList.groupBy { it.group }
    val totalAssets = accountsList.filter { it.group != AccountGroup.DEBT }.sumOf { it.balance }
    val totalDebt = accountsList.filter { it.group == AccountGroup.DEBT }.sumOf { it.balance }

    var showMenu by remember { mutableStateOf(false) }
    var collapsedGroups by remember { mutableStateOf(setOf<AccountGroup>()) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.mm_tab_accounts),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenStats) {
                Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Thêm") }, onClick = { showMenu = false; onAddAccount() })
                    DropdownMenuItem(text = { Text("Hiện/Ẩn") }, onClick = { showMenu = false })
                    DropdownMenuItem(text = { Text("Xóa") }, onClick = { showMenu = false })
                    DropdownMenuItem(text = { Text("Sửa đổi đơn đặt hàng") }, onClick = { showMenu = false })
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            SummaryStat(stringResource(R.string.mm_accounts_total_asset), totalAssets, BalanceBlue, Modifier.weight(1f))
            SummaryStat(stringResource(R.string.mm_accounts_total_debt), totalDebt, ExpenseRed, Modifier.weight(1f))
            SummaryStat(stringResource(R.string.mm_accounts_total), totalAssets - totalDebt, MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
        }

        LazyColumn(Modifier.fillMaxSize()) {
            AccountGroup.entries.forEach { group ->
                val accounts = groups[group].orEmpty()
                if (accounts.isNotEmpty()) {
                    val collapsed = group in collapsedGroups
                    val groupTotal = accounts.sumOf { it.balance }
                    item(key = "group_$group") {
                        GroupHeader(
                            label = groupLabel(group),
                            group = group,
                            total = groupTotal,
                            collapsed = collapsed,
                            onToggle = {
                                collapsedGroups = if (collapsed) collapsedGroups - group else collapsedGroups + group
                            },
                        )
                    }
                    if (!collapsed) {
                        items(accounts, key = { it.id }) { acc -> AccountRow(acc, onClick = { onOpenAccountDetail(acc.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, amount: Long, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PlainAmountText(amount, color = color, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun groupLabel(group: AccountGroup): String = when (group) {
    AccountGroup.ASSET -> stringResource(R.string.mm_accounts_group_asset)
    AccountGroup.DEBT -> stringResource(R.string.mm_accounts_group_debt)
    AccountGroup.INVESTMENT -> stringResource(R.string.mm_accounts_group_investment)
}

@Composable
private fun GroupHeader(
    label: String,
    group: AccountGroup,
    total: Long,
    collapsed: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (group == AccountGroup.DEBT) {
            Row(Modifier.fillMaxWidth()) {
                Text("", modifier = Modifier.weight(1f))
                Text(
                    "Tháng hiện tại",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                )
                Text(
                    "Tháng tiếp theo",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                PlainAmountText(total, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End), modifier = Modifier.weight(1f))
                PlainAmountText(total, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End), modifier = Modifier.weight(1f))
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                if (collapsed) {
                    PlainAmountText(total, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge)
                }
                Icon(
                    imageVector = if (collapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }
        }
    }
}

private fun iconFor(account: Account): ImageVector = when (account.group) {
    AccountGroup.ASSET -> if (account.name.contains("mặt", ignoreCase = true)) Icons.Filled.Payments else Icons.Filled.AccountBalance
    AccountGroup.DEBT -> Icons.Filled.CreditCard
    AccountGroup.INVESTMENT -> Icons.AutoMirrored.Filled.TrendingUp
}

@Composable
private fun AccountRow(account: Account, onClick: () -> Unit = {}) {
    val negative = account.balance < 0
    val amountColor = if (negative) ExpenseRed else MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            iconFor(account),
            contentDescription = null,
            tint = amountColor,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(account.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (account.group == AccountGroup.DEBT) {
            PlainAmountText(account.balance, color = amountColor, style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End), modifier = Modifier.weight(1f))
            PlainAmountText(account.balance, color = amountColor, style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End), modifier = Modifier.weight(1f))
        } else {
            PlainAmountText(account.balance, color = amountColor, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

// ------------------- THÊM TÀI KHOẢN -------------------

/** Nhãn hiển thị ở dialog "Loại Tài khoản" → ánh xạ về đúng 3 giá trị [AccountGroup] có sẵn
 * (docs: không thêm field "type" mới cho [Account], các nhãn chỉ là hiển thị). */
private val ACCOUNT_TYPE_LABELS: List<Pair<String, AccountGroup>> = listOf(
    "Tiền mặt" to AccountGroup.ASSET,
    "Tài khoản ngân hàng" to AccountGroup.ASSET,
    "Thẻ tín dụng" to AccountGroup.DEBT,
    "Thẻ ghi nợ" to AccountGroup.ASSET,
    "Băng đĩa" to AccountGroup.INVESTMENT,
    "Đầu tư" to AccountGroup.INVESTMENT,
    "Hạn mức tín dụng" to AccountGroup.DEBT,
    "Cho vay" to AccountGroup.ASSET,
    "Bảo hiểm" to AccountGroup.INVESTMENT,
    "Khác" to AccountGroup.ASSET,
)

@Composable
fun AddAccountScreen(onDone: () -> Unit, vm: AccountsViewModel = hiltViewModel()) {
    var typeLabel by remember { mutableStateOf(ACCOUNT_TYPE_LABELS.first().first) }
    var selectedGroup by remember { mutableStateOf(ACCOUNT_TYPE_LABELS.first().second) }
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }
    var showTypePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDone) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
                Text(
                    "Thêm tài khoản",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()),
        ) {
            AccountFormRow(label = "Nhóm", onClick = { showTypePicker = true }) {
                Text(typeLabel, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            AccountFormRow(label = "Tên") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent),
                )
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            AccountFormRow(label = "Số tiền") {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { it.isDigit() }.ifEmpty { "0" } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    suffix = { Text("đ") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryAccent, unfocusedBorderColor = PrimaryAccent),
                )
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            AccountFormRow(label = "Ghi nhớ") {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent),
                )
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    vm.addAccount(name.ifBlank { typeLabel }, selectedGroup, amountText.toLongOrNull() ?: 0L)
                    onDone()
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
            ) {
                Text("Lưu", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showTypePicker) {
        AccountGroupPickerDialog(
            selectedLabel = typeLabel,
            onDismiss = { showTypePicker = false },
            onSelect = { label, group ->
                typeLabel = label
                selectedGroup = group
                showTypePicker = false
            },
        )
    }
}

@Composable
private fun AccountFormRow(label: String, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary, modifier = Modifier.width(90.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun AccountGroupPickerDialog(
    selectedLabel: String,
    onDismiss: () -> Unit,
    onSelect: (String, AccountGroup) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(
                    "Loại Tài khoản",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                ACCOUNT_TYPE_LABELS.forEach { (label, group) ->
                    val selected = label == selectedLabel
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(label, group) }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) PrimaryAccent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryAccent)
                        }
                    }
                }
            }
        }
    }
}

// ------------------- THỐNG KÊ TỔNG SỐ -------------------

@Composable
fun AccountTotalStatScreen(onBack: () -> Unit, vm: AccountsViewModel = hiltViewModel()) {
    val accountsList by vm.accounts.collectAsStateWithLifecycle()
    val txs by vm.transactions.collectAsStateWithLifecycle()
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }

    val netTotal = accountsList.filter { it.group != AccountGroup.DEBT }.sumOf { it.balance } -
        accountsList.filter { it.group == AccountGroup.DEBT }.sumOf { it.balance }

    // 6 tháng gần nhất tính đến tháng đang chọn.
    val months = remember(selectedMonth) { (5 downTo 0).map { selectedMonth.minusMonths(it.toLong()) } }
    // Không lưu lịch sử số dư theo tháng trong data model hiện có → hiển thị mức hiện tại cho mọi
    // điểm (giới hạn dữ liệu, không phải nghiệp vụ mới).
    val cumulativeSeries = months.map { netTotal }
    val incomeSeries = months.map { m -> txs.filter { YearMonth.from(it.date) == m && it.type == TxType.INCOME }.sumOf { it.amount } }
    val expenseSeries = months.map { m -> txs.filter { YearMonth.from(it.date) == m && it.type == TxType.EXPENSE }.sumOf { it.amount } }
    val monthLabels = months.map { "Th${it.monthValue}" }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
            }
            Text(
                "Thống kê tổng số",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { selectedMonth = selectedMonth.minusMonths(1) }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Tháng trước")
            }
            Text(
                "${monthLabels.last()} ${selectedMonth.year}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            IconButton(onClick = { selectedMonth = selectedMonth.plusMonths(1) }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Tháng sau")
            }
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Số dư tích lũy", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            PlainAmountText(netTotal, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineMedium)

            Spacer(Modifier.height(12.dp))
            LineChart(series = listOf(cumulativeSeries.map { it.toFloat() } to ExpenseRed), modifier = Modifier.fillMaxWidth().height(220.dp))
            MonthLabelsRow(monthLabels, listOf(cumulativeSeries))

            Spacer(Modifier.height(24.dp))
            LineChart(
                series = listOf(
                    incomeSeries.map { it.toFloat() } to BalanceBlue,
                    expenseSeries.map { it.toFloat() } to ExpenseRed,
                ),
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
            MonthLabelsRow(monthLabels, listOf(incomeSeries, expenseSeries), listOf(BalanceBlue, ExpenseRed))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MonthLabelsRow(labels: List<String>, valueSeries: List<List<Long>>, colors: List<Color> = emptyList()) {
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

/** Biểu đồ đường vẽ bằng Canvas thuần (không thêm thư viện chart), cho 1 hoặc nhiều chuỗi số liệu. */
@Composable
private fun LineChart(series: List<Pair<List<Float>, Color>>, modifier: Modifier = Modifier) {
    val gridColor = TextSecondary.copy(alpha = 0.3f)
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
        Canvas(Modifier.fillMaxSize().padding(vertical = 16.dp, horizontal = 8.dp)) {
            drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width, size.height / 2f))

            val allValues = series.flatMap { it.first }
            val maxAbs = (allValues.maxOfOrNull { kotlin.math.abs(it) } ?: 0f).coerceAtLeast(1f)

            series.forEach { (values, color) ->
                if (values.size < 2) return@forEach
                val stepX = size.width / (values.size - 1)
                val points = values.mapIndexed { i, v ->
                    androidx.compose.ui.geometry.Offset(i * stepX, size.height / 2f - (v / maxAbs) * (size.height / 2f))
                }
                for (i in 0 until points.size - 1) {
                    drawLine(color, points[i], points[i + 1], strokeWidth = 4f)
                }
                points.forEach { p -> drawCircle(color, radius = 6f, center = p) }
            }
        }
    }
}
