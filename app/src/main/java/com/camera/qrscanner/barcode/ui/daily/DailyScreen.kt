package com.camera.qrscanner.barcode.ui.daily

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.camera.qrscanner.barcode.data.db.NoteEntity
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.AccountGroup
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.Debt
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.ui.common.AmountText
import com.camera.qrscanner.barcode.ui.common.CheckForAppUpdateWithDialog
import com.camera.qrscanner.barcode.ui.theme.BalanceBlue
import com.camera.qrscanner.barcode.ui.theme.DividerColor
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.IncomeGreen
import com.camera.qrscanner.barcode.ui.theme.PrimaryAccent
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TextPrimary
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import com.camera.qrscanner.barcode.ui.theme.TopBarSurface
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScreen(
    viewModel: DailyViewModel,
    onAddClick: () -> Unit,
    onEditTx: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onAddNoteClick: () -> Unit = {},
    onNoteClick: (Int) -> Unit = {},
    onQuickNoteClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Home (docs COMMON_ACTIONS.md mục 1) — check bản cập nhật Play tự động, 1 lần khi vào tab này.
    CheckForAppUpdateWithDialog()

    // "Trích xuất Excel" — file .xlsx được ghi ở cacheDir (ExcelExporter/exportToExcel), sự kiện này chỉ
    // để mở share sheet với Uri (content://) đó, không lưu/quảng bá đường dẫn file cho người dùng thấy.
    LaunchedEffect(Unit) {
        viewModel.exportEvent.collect { uri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ file Excel"))
        }
    }

    val summaryTxs = remember(uiState.filteredTransactions, uiState.selectedYearMonth) {
        uiState.filteredTransactions.filter { YearMonth.from(it.date) == uiState.selectedYearMonth }
    }
    val summaryIncome = summaryTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val summaryExpense = summaryTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val summaryBalance = summaryIncome - summaryExpense

    val headerTitle = when (uiState.selectedSubTab) {
        DailySubTab.MONTHLY -> uiState.selectedYearMonth.year.toString()
        else -> "Th${uiState.selectedYearMonth.monthValue} ${uiState.selectedYearMonth.year}"
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TopBarSurface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.onPreviousMonth() }) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Trước",
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { viewModel.setShowMonthPickerModal(true) }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        IconButton(onClick = { viewModel.onNextMonth() }) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Sau",
                                tint = TextPrimary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.setShowExportExcelModal(true) }) {
                            Icon(
                                imageVector = Icons.Default.StarBorder,
                                contentDescription = "Đánh dấu",
                                tint = TextPrimary
                            )
                        }
                        IconButton(onClick = onSearchClick) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Tìm kiếm",
                                tint = TextPrimary
                            )
                        }
                        IconButton(onClick = { viewModel.setShowFilterDialog(true) }) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Lọc",
                                tint = if (uiState.filterState.isActive) PrimaryAccent else TextPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    DailySubTab.values().forEach { tab ->
                        val selected = uiState.selectedSubTab == tab

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.onSubTabSelected(tab) }
                                .padding(top = 8.dp, bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) TextPrimary else TextSecondary
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .width(if (selected) 24.dp else 0.dp)
                                    .height(2.dp)
                                    .background(
                                        if (selected) PrimaryAccent
                                        else Color.Transparent
                                    )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DailySummaryColumn(
                        label = "Thu",
                        amount = summaryIncome,
                        amountColor = BalanceBlue,
                        alignment = Alignment.Start
                    )
                    DailySummaryColumn(
                        label = "Chi",
                        amount = summaryExpense,
                        amountColor = ExpenseRed,
                        alignment = Alignment.CenterHorizontally
                    )
                    DailySummaryColumn(
                        label = "Cộng",
                        amount = summaryBalance,
                        amountColor = TextPrimary,
                        alignment = Alignment.End
                    )
                }
            }
        },
        floatingActionButton = {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Cài đặt chung > "Cài đặt nút ghi nhớ" (gs_memo_button_enabled) — phím tắt mở màn tạo
                // ghi chú (note_create), chỉ hiện khi bật và không phải đang ở tab Ghi chú (FAB chính ở
                // đó đã làm việc này rồi) (docs: memo_button.jpg).
                if (uiState.memoButtonEnabled && uiState.selectedSubTab != DailySubTab.NOTE) {
                    FloatingActionButton(
                        onClick = onQuickNoteClick,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PostAdd,
                            contentDescription = "Ghi chú nhanh",
                        )
                    }
                }
                FloatingActionButton(
                    onClick = {
                        if (uiState.selectedSubTab == DailySubTab.NOTE) {
                            onAddNoteClick()
                        } else {
                            onAddClick()
                        }
                    },
                    containerColor = PrimaryAccent,
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (uiState.selectedSubTab == DailySubTab.NOTE) Icons.Default.PostAdd else Icons.Default.Add,
                        contentDescription = "Thêm",
                        tint = Color.White
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedSubTab) {
                DailySubTab.DAILY -> DailySubTabContent(uiState = uiState, viewModel = viewModel, onEditTx = onEditTx)
                DailySubTab.DAY -> DaySubTabContent(uiState = uiState, viewModel = viewModel, onEditTx = onEditTx)
                DailySubTab.MONTHLY -> MonthlySubTabContent(uiState = uiState)
                DailySubTab.SUMMARY -> SummarySubTabContent(uiState = uiState, onExportClick = { viewModel.setShowExportExcelModal(true) })
                DailySubTab.NOTE -> NoteSubTabContent(notes = uiState.notes, onNoteClick = onNoteClick)
            }
        }
    }

    if (uiState.showFilterDialog) {
        DailyFilterDialog(
            filterState = uiState.filterState,
            categories = uiState.categoriesById.values.toList(),
            accounts = uiState.accountsById.values.toList(),
            onDismiss = { viewModel.setShowFilterDialog(false) },
            onApply = { viewModel.setFilterState(it) },
            onReset = { viewModel.resetFilter() }
        )
    }

    if (uiState.showMonthPickerModal) {
        MonthPickerDialog(
            currentYearMonth = uiState.selectedYearMonth,
            onDismiss = { viewModel.setShowMonthPickerModal(false) },
            onMonthSelected = { viewModel.onYearMonthSelected(it) }
        )
    }

    if (uiState.showExportExcelModal) {
        ExportExcelModal(
            selectedYearMonth = uiState.selectedYearMonth,
            onExport = { period -> viewModel.exportToExcel(period) },
            onDismiss = { viewModel.setShowExportExcelModal(false) }
        )
    }
}

// ------------------- HEADER SUMMARY -------------------

@Composable
private fun DailySummaryColumn(
    label: String,
    amount: Long,
    amountColor: Color,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            text = formatSummaryAmount(amount),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = amountColor
        )
    }
}

// ------------------- SUBTAB 1: HÀNG NGÀY (DAILY) -------------------
@Composable
fun DailySubTabContent(
    uiState: DailyUiState,
    viewModel: DailyViewModel,
    onEditTx: (Int) -> Unit
) {
    val monthTxs = remember(uiState.filteredTransactions, uiState.selectedYearMonth) {
        uiState.filteredTransactions.filter {
            YearMonth.from(it.date) == uiState.selectedYearMonth
        }
    }

    val groupedTxs = remember(monthTxs) {
        monthTxs.groupBy { it.date }.toSortedMap(compareByDescending { it })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (groupedTxs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = TextSecondary
                        )
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).padding(bottom = 6.dp, start = 4.dp),
                            tint = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Không có dữ liệu.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                groupedTxs.forEach { (date, list) ->
                    val dayIncome = list.filter { it.type == TxType.INCOME }.sumOf { it.amount }
                    val dayExpense = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

                    item(key = date.toString()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Column {
                                    Text(
                                        text = getDayOfWeekName(date),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = date.format(DateTimeFormatter.ofPattern("MM/yyyy")),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                if (dayIncome > 0) {
                                    Text(
                                        text = "+${formatVnd(dayIncome)} ",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = IncomeGreen)
                                    )
                                }
                                if (dayExpense > 0) {
                                    Text(
                                        text = "-${formatVnd(dayExpense)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = ExpenseRed)
                                    )
                                }
                            }
                        }
                    }

                    items(list, key = { it.id }) { tx ->
                        TransactionRow(
                            tx = tx,
                            category = uiState.categoriesById[tx.categoryId],
                            account = uiState.accountsById[tx.accountId],
                            unpaidDebts = uiState.unpaidDebtsByTransactionId[tx.id] ?: emptyList(),
                            showMemo = uiState.memoDisplayEnabled,
                            onClick = { onEditTx(tx.id) },
                            onDelete = { viewModel.deleteTransaction(tx) }
                        )
                    }
                }
            }
        }
    }
}

// ------------------- SUBTAB 2: NGÀY (DAY / CALENDAR) -------------------
@Composable
fun DaySubTabContent(
    uiState: DailyUiState,
    viewModel: DailyViewModel,
    onEditTx: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CalendarMonthView(
            selectedYearMonth = uiState.selectedYearMonth,
            selectedDate = uiState.selectedDate,
            transactions = uiState.filteredTransactions,
            onDateSelected = { viewModel.onDateSelected(it) },
            modifier = Modifier.weight(1f)
        )
    }
}

// ------------------- SUBTAB 3: THÁNG (MONTHLY) -------------------
@Composable
fun MonthlySubTabContent(uiState: DailyUiState) {
    val selectedYearMonth = uiState.selectedYearMonth
    val currentYear = selectedYearMonth.year
    val today = LocalDate.now()

    val monthStart = selectedYearMonth.atDay(1)
    val monthEnd = selectedYearMonth.atEndOfMonth()
    val firstWeekStart = weekStartOf(monthStart)
    val lastWeekStart = weekStartOf(monthEnd)

    val weekRanges = remember(selectedYearMonth) {
        generateSequence(firstWeekStart) { it.plusDays(7) }
            .takeWhile { !it.isAfter(lastWeekStart) }
            .map { start -> start to start.plusDays(6) }
            .toList()
            .reversed()
    }

    val pastMonths = remember(selectedYearMonth) {
        (1 until selectedYearMonth.monthValue).reversed().toList()
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item(key = "current_month_header") {
            val income = uiState.filteredTransactions.filter { YearMonth.from(it.date) == selectedYearMonth && it.type == TxType.INCOME }.sumOf { it.amount }
            val expense = uiState.filteredTransactions.filter { YearMonth.from(it.date) == selectedYearMonth && it.type == TxType.EXPENSE }.sumOf { it.amount }
            MonthRow(
                title = "Th${selectedYearMonth.monthValue}",
                subtitle = "${monthStart.format(DateTimeFormatter.ofPattern("dd.MM"))}  ~  ${monthEnd.format(DateTimeFormatter.ofPattern("dd.MM"))}",
                income = income,
                expense = expense,
                bold = true,
                highlighted = false,
                showCongPrefix = false
            )
        }

        items(weekRanges, key = { it.first.toString() }) { (start, end) ->
            val weekTxs = uiState.filteredTransactions.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
            val income = weekTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
            val expense = weekTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
            val isCurrentWeek = !today.isBefore(start) && !today.isAfter(end)

            MonthRow(
                title = "${start.format(DateTimeFormatter.ofPattern("dd.MM"))}  ~  ${end.format(DateTimeFormatter.ofPattern("dd.MM"))}",
                subtitle = null,
                income = income,
                expense = expense,
                bold = false,
                highlighted = isCurrentWeek,
                showCongPrefix = isCurrentWeek
            )
        }

        items(pastMonths, key = { "month_$it" }) { month ->
            val ym = YearMonth.of(currentYear, month)
            val income = uiState.filteredTransactions.filter { YearMonth.from(it.date) == ym && it.type == TxType.INCOME }.sumOf { it.amount }
            val expense = uiState.filteredTransactions.filter { YearMonth.from(it.date) == ym && it.type == TxType.EXPENSE }.sumOf { it.amount }

            MonthRow(
                title = "Th$month",
                subtitle = null,
                income = income,
                expense = expense,
                bold = true,
                highlighted = false,
                showCongPrefix = false
            )
        }
    }
}

@Composable
private fun MonthRow(
    title: String,
    subtitle: String?,
    income: Long,
    expense: Long,
    bold: Boolean,
    highlighted: Boolean,
    showCongPrefix: Boolean
) {
    val net = income - expense
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (highlighted) ExpenseRed.copy(alpha = 0.25f) else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
                    color = TextPrimary
                )
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            Text(
                "${formatSummaryAmount(income)}đ",
                style = MaterialTheme.typography.bodyLarge,
                color = BalanceBlue,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("${formatSummaryAmount(expense)}đ", style = MaterialTheme.typography.bodyLarge, color = ExpenseRed)
                val netText = if (showCongPrefix) "Cộng ${formatSummaryAmount(net)}đ" else "${formatSummaryAmount(net)}đ"
                Text(netText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        Divider(color = DividerColor.copy(alpha = 0.4f))
    }
}

// ------------------- SUBTAB 4: TỔNG (SUMMARY) -------------------
@Composable
fun SummarySubTabContent(uiState: DailyUiState, onExportClick: () -> Unit = {}) {
    val selectedYearMonth = uiState.selectedYearMonth
    val monthTxs = uiState.filteredTransactions.filter { YearMonth.from(it.date) == selectedYearMonth }
    val prevMonthExpense = uiState.filteredTransactions
        .filter { YearMonth.from(it.date) == selectedYearMonth.minusMonths(1) && it.type == TxType.EXPENSE }
        .sumOf { it.amount }
    val currentExpense = monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val comparePercent = if (prevMonthExpense == 0L) 100L else (currentExpense * 100L) / prevMonthExpense

    val expenseNonDebt = monthTxs.filter {
        it.type == TxType.EXPENSE && uiState.accountsById[it.accountId]?.group != AccountGroup.DEBT
    }.sumOf { it.amount }
    val expenseDebt = monthTxs.filter {
        it.type == TxType.EXPENSE && uiState.accountsById[it.accountId]?.group == AccountGroup.DEBT
    }.sumOf { it.amount }
    val transferNonDebt = monthTxs.filter {
        it.type == TxType.TRANSFER && uiState.accountsById[it.accountId]?.group != AccountGroup.DEBT
    }.sumOf { it.amount }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Savings, contentDescription = null, tint = TextPrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Ngân sách", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text("Cài đặt Ngân quỹ  >", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Divider(color = DividerColor)

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = TextPrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Tài khoản", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(
                "${selectedYearMonth.atDay(1).format(DateTimeFormatter.ofPattern("d.M.yy"))}  ~  ${selectedYearMonth.atEndOfMonth().format(DateTimeFormatter.ofPattern("d.M.yy"))}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .border(width = 1.dp, color = DividerColor, shape = RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp)
        ) {
            SummaryStatRow("So sánh chi phí (tháng trước)", "$comparePercent%")
            SummaryStatRow("Chi (Tiền mặt, Tài khoản ngân hàng)", "${formatSummaryAmount(expenseNonDebt)}đ")
            SummaryStatRow("Chi (Thẻ tín dụng)", "${formatSummaryAmount(expenseDebt)}đ")
            SummaryStatRow("Chuyển khoản  (Tiền mặt, Tài khoản ngân hàng→ )", "${formatSummaryAmount(transferNonDebt)}đ", isLast = true)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .border(width = 1.dp, color = DividerColor, shape = RoundedCornerShape(8.dp))
                .clickable(onClick = onExportClick)
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.TableChart, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Trích xuất Excel(.xlsx) qua e-mail", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun SummaryStatRow(label: String, value: String, isLast: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
    }
    if (!isLast) Divider(color = DividerColor.copy(alpha = 0.3f))
}

// ------------------- SUBTAB 5: GHI CHÚ (NOTE) -------------------
@Composable
fun NoteSubTabContent(
    notes: List<NoteEntity> = emptyList(),
    onNoteClick: (Int) -> Unit = {}
) {
    if (notes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Icon(
                        imageVector = Icons.Default.Pets,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = TextSecondary
                    )
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).padding(bottom = 6.dp, start = 4.dp),
                        tint = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Không có dữ liệu.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(notes, key = { it.id }) { note ->
                NoteRow(note = note, onClick = { onNoteClick(note.id) })
            }
        }
    }
}

@Composable
private fun NoteRow(note: NoteEntity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = formatNoteDate(note.createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = note.title.ifBlank { "Chức vụ" },
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        if (note.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2
            )
        }
    }
    Divider(color = DividerColor.copy(alpha = 0.4f))
}

private fun formatNoteDate(epochMillis: Long): String {
    val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    return "${date.dayOfMonth}.${date.monthValue} (${getDayOfWeekShortName(date)})"
}

private fun getDayOfWeekShortName(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "T.2"
    2 -> "T.3"
    3 -> "T.4"
    4 -> "T.5"
    5 -> "T.6"
    6 -> "T.7"
    else -> "CN"
}

// ------------------- TRANSACTION ROW COMPONENT (CHUẨN THAM SỐ) -------------------
@Composable
fun TransactionRow(
    tx: Transaction,
    category: Category?,
    account: Account?,
    unpaidDebts: List<Debt> = emptyList(),
    showMemo: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDebtWarning by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category?.icon ?: Icons.Default.Receipt,
                    contentDescription = null,
                    tint = PrimaryOrange,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category?.name ?: "Khác",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = account?.name ?: "Tài khoản",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Cài đặt chung > "Giao dịch > Hiển thị ghi nhớ" (gs_memo_display_enabled) — chỉ hiện
                // khi bật VÀ note không rỗng, 1 dòng, cắt bớt bằng "..." nếu dài (docs: transaction_memo.jpg).
                if (showMemo && tx.note.isNotBlank()) {
                    Text(
                        text = tx.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AmountText(amount = tx.amount, type = tx.type, style = MaterialTheme.typography.bodyLarge)
        }
    }

    if (showDeleteDebtWarning) {
        val unpaidText = unpaidDebts.joinToString(", ") { "${it.debtorName} (${formatVnd(it.amount)})" }
        AlertDialog(
            onDismissRequest = { showDeleteDebtWarning = false },
            title = { Text("Giao dịch có khoản nợ chưa trả") },
            text = { Text("Đang theo dõi nợ chưa trả: $unpaidText. Xoá giao dịch sẽ xoá luôn các khoản nợ này. Vẫn xoá?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDebtWarning = false
                    onDelete()
                }) { Text("Xoá", color = ExpenseRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDebtWarning = false }) { Text("Huỷ") }
            }
        )
    }
}

// ------------------- COMPONENTS & DIALOGS -------------------

@Composable
fun MonthSelectorHeader(
    selectedYearMonth: YearMonth,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevMonth) {
            Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Tháng trước")
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onMonthClick() }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Tháng ${selectedYearMonth.format(DateTimeFormatter.ofPattern("MM/yyyy"))}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        IconButton(onClick = onNextMonth) {
            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Tháng sau")
        }
    }
}

@Composable
fun CalendarMonthView(
    selectedYearMonth: YearMonth,
    selectedDate: LocalDate,
    transactions: List<Transaction>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysHeader = listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
    val today = LocalDate.now()
    val todayCol = today.dayOfWeek.value % 7

    val firstOfMonth = selectedYearMonth.atDay(1)
    val lastOfMonth = selectedYearMonth.atEndOfMonth()
    val firstCellDate = weekStartOf(firstOfMonth)
    val lastCellDate = lastOfMonth.plusDays((6 - lastOfMonth.dayOfWeek.value % 7).toLong())
    val weeks = (java.time.temporal.ChronoUnit.DAYS.between(firstCellDate, lastCellDate).toInt() + 1) / 7

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            daysHeader.forEachIndexed { index, day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (index == todayCol) BalanceBlue else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            for (week in 0 until weeks) {
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    for (col in 0 until 7) {
                        val date = firstCellDate.plusDays((week * 7 + col).toLong())
                        val inCurrentMonth = YearMonth.from(date) == selectedYearMonth
                        val isSelected = date == selectedDate
                        val dayIncome = transactions.filter { it.date == date && it.type == TxType.INCOME }.sumOf { it.amount }
                        val dayExpense = transactions.filter { it.date == date && it.type == TxType.EXPENSE }.sumOf { it.amount }

                        val dayNumberColor = when {
                            isSelected -> Color.Black
                            col == 0 -> ExpenseRed
                            !inCurrentMonth -> TextSecondary
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(width = 0.5.dp, color = DividerColor)
                                .background(if (isSelected) Color.White else Color.Transparent)
                                .clickable { onDateSelected(date) }
                                .padding(4.dp)
                        ) {
                            Text(
                                text = if (date.dayOfMonth == 1) "${date.dayOfMonth}.${date.monthValue}" else "${date.dayOfMonth}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = dayNumberColor
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (dayExpense > 0) {
                                Text(
                                    text = formatSummaryAmount(dayExpense),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExpenseRed,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (dayIncome > 0) {
                                Text(
                                    text = formatSummaryAmount(dayIncome),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BalanceBlue,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- DIALOG FILTER -------------------
private enum class FilterTab { TYPE, ACCOUNT, CATEGORY }

@Composable
fun DailyFilterDialog(
    filterState: DailyFilterState,
    categories: List<Category>,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onApply: (DailyFilterState) -> Unit,
    onReset: () -> Unit
) {
    var selectedAccId by remember { mutableStateOf(filterState.accountId) }
    var selectedCatId by remember { mutableStateOf(filterState.categoryId) }
    var selectedType by remember { mutableStateOf(filterState.txType) }
    var minAmountText by remember { mutableStateOf(filterState.minAmount?.toString() ?: "") }
    var maxAmountText by remember { mutableStateOf(filterState.maxAmount?.toString() ?: "") }
    var tab by remember { mutableStateOf(FilterTab.TYPE) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryAccent.copy(alpha = 0.25f))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Chọn các mục mà bạn muốn lọc",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng", tint = TextPrimary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(
                        FilterTab.TYPE to "LOẠI",
                        FilterTab.CATEGORY to "THỂ LOẠI",
                        FilterTab.ACCOUNT to "TÀI KHOẢN"
                    ).forEach { (t, label) ->
                        val selected = tab == t
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tab = t }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) TextPrimary else TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 32.dp else 0.dp)
                                    .height(2.dp)
                                    .background(if (selected) PrimaryAccent else Color.Transparent)
                            )
                        }
                    }
                }
                Divider(color = DividerColor)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    when (tab) {
                        FilterTab.TYPE -> {
                            FilterCheckRow("Tất cả", selectedType == null) { selectedType = null }
                            FilterCheckRow("Chi tiêu", selectedType == TxType.EXPENSE) { selectedType = TxType.EXPENSE }
                            FilterCheckRow("Thu nhập", selectedType == TxType.INCOME) { selectedType = TxType.INCOME }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Số tiền", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = minAmountText,
                                    onValueChange = { minAmountText = it.filter { c -> c.isDigit() } },
                                    placeholder = { Text("Tối thiểu") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = maxAmountText,
                                    onValueChange = { maxAmountText = it.filter { c -> c.isDigit() } },
                                    placeholder = { Text("Tối đa") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                        FilterTab.CATEGORY -> {
                            FilterCheckRow("Tất cả", selectedCatId == null) { selectedCatId = null }
                            categories.forEach { cat ->
                                FilterCheckRow(cat.name, selectedCatId == cat.id, icon = cat.icon) { selectedCatId = cat.id }
                            }
                        }
                        FilterTab.ACCOUNT -> {
                            FilterCheckRow("Tất cả", selectedAccId == null) { selectedAccId = null }
                            accounts.forEach { acc ->
                                FilterCheckRow(acc.name, selectedAccId == acc.id) { selectedAccId = acc.id }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onReset) { Text("Thiết lập lại") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        onApply(
                            filterState.copy(
                                accountId = selectedAccId,
                                categoryId = selectedCatId,
                                txType = selectedType,
                                minAmount = minAmountText.toLongOrNull(),
                                maxAmount = maxAmountText.toLongOrNull()
                            )
                        )
                    }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)) {
                        Text("Áp dụng")
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterCheckRow(
    label: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onClick() }, colors = CheckboxDefaults.colors(checkedColor = PrimaryAccent))
        Spacer(modifier = Modifier.width(4.dp))
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
    }
}

// ------------------- MONTH PICKER DIALOG -------------------
@Composable
fun MonthPickerDialog(
    currentYearMonth: YearMonth,
    onDismiss: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit
) {
    var selectedYear by remember { mutableStateOf(currentYearMonth.year) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TopBarSurface)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ngày", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Text(
                        "THÁNG HIỆN TẠI",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng", tint = TextPrimary)
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedYear-- }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Năm trước", tint = TextPrimary)
                        }
                        Text(
                            "$selectedYear",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        IconButton(onClick = { selectedYear++ }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Năm sau", tint = TextPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.height(220.dp)) {
                        items((1..12).toList()) { month ->
                            val ym = YearMonth.of(selectedYear, month)
                            val isSelected = ym == currentYearMonth
                            Box(
                                modifier = Modifier
                                    .clickable { onMonthSelected(ym) }
                                    .padding(vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "TH$month",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) PrimaryAccent else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- EXPORT EXCEL MODAL -------------------
@Composable
fun ExportExcelModal(
    selectedYearMonth: YearMonth,
    onExport: (ExportPeriod) -> Unit,
    onDismiss: () -> Unit
) {
    val df = DateTimeFormatter.ofPattern("d.M.yy")

    val thisMonthStart = selectedYearMonth.atDay(1)
    val thisMonthEnd = selectedYearMonth.atEndOfMonth()
    val prevMonth = selectedYearMonth.minusMonths(1)
    val thisYearStart = LocalDate.of(selectedYearMonth.year, 1, 1)
    val thisYearEnd = LocalDate.of(selectedYearMonth.year, 12, 31)
    val lastYearStart = LocalDate.of(selectedYearMonth.year - 1, 1, 1)
    val lastYearEnd = LocalDate.of(selectedYearMonth.year - 1, 12, 31)

    fun export(period: ExportPeriod) {
        onExport(period)
        onDismiss()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ví điện tử - Excel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng", tint = TextPrimary)
                    }
                }
                Divider(color = DividerColor)

                ExportPeriodRow("Hàng tháng (${thisMonthStart.format(df)}  ~  ${thisMonthEnd.format(df)})") { export(ExportPeriod.THIS_MONTH) }
                ExportPeriodRow("Tháng trước (${prevMonth.atDay(1).format(df)}  ~  ${prevMonth.atEndOfMonth().format(df)})") { export(ExportPeriod.PREV_MONTH) }
                ExportPeriodRow("Hàng năm (${thisYearStart.format(df)}  ~  ${thisYearEnd.format(df)})") { export(ExportPeriod.THIS_YEAR) }
                ExportPeriodRow("Năm ngoái (${lastYearStart.format(df)}  ~  ${lastYearEnd.format(df)})") { export(ExportPeriod.LAST_YEAR) }
                ExportPeriodRow("Tất cả các") { export(ExportPeriod.ALL) }
            }
        }
    }
}

@Composable
private fun ExportPeriodRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = TextPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    )
    Divider(color = DividerColor.copy(alpha = 0.4f))
}

// ------------------- HELPER FUNCTIONS -------------------
private fun formatSummaryAmount(amount: Long): String {
    val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
    return if (amount < 0) "-${formatter.format(-amount)}" else formatter.format(amount)
}

private fun formatVnd(amount: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
    return formatter.format(amount)
}

/** Đầu tuần (Chủ nhật) chứa [date] — cùng quy ước Chủ nhật=0 như [CalendarMonthView]. */
private fun weekStartOf(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value % 7).toLong())

private fun getDayOfWeekName(date: LocalDate): String {
    return when (date.dayOfWeek.value) {
        1 -> "Thứ 2"
        2 -> "Thứ 3"
        3 -> "Thứ 4"
        4 -> "Thứ 5"
        5 -> "Thứ 6"
        6 -> "Thứ 7"
        else -> "Chủ nhật"
    }
}