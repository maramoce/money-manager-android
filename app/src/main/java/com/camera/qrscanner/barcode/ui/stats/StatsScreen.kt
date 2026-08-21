    package com.camera.qrscanner.barcode.ui.stats

    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.Arrangement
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
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.ChevronLeft
    import androidx.compose.material.icons.filled.ChevronRight
    import androidx.compose.material.icons.filled.KeyboardArrowDown
    import androidx.compose.material3.DropdownMenu
    import androidx.compose.material3.DropdownMenuItem
    import androidx.compose.material3.Icon
    import androidx.compose.material3.IconButton
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.unit.dp
    import androidx.hilt.navigation.compose.hiltViewModel
    import androidx.lifecycle.compose.collectAsStateWithLifecycle
    import androidx.compose.ui.res.stringResource
    import com.camera.qrscanner.barcode.R
    import com.camera.qrscanner.barcode.data.model.Category
    import com.camera.qrscanner.barcode.data.model.Transaction
    import com.camera.qrscanner.barcode.data.model.TxType
    import com.camera.qrscanner.barcode.ui.common.DonutChart
    import com.camera.qrscanner.barcode.ui.common.PlainAmountText
    import com.camera.qrscanner.barcode.ui.theme.BalanceBlue
    import com.camera.qrscanner.barcode.ui.theme.ChartPurple
    import com.camera.qrscanner.barcode.ui.theme.ChartTeal
    import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
    import com.camera.qrscanner.barcode.ui.theme.IncomeGreen
    import com.camera.qrscanner.barcode.ui.theme.TransferOrange
    import java.time.LocalDate
    import java.time.format.TextStyle
    import java.util.Locale

    private enum class StatsPeriod { MONTH, YEAR }

    /** Tab Thống kê (docs #4) — điều hướng theo tháng/năm + tab Thu/Chi gạch chân + donut chart. */
    @Composable
    fun StatsScreen(vm: StatsViewModel = hiltViewModel()) {
        var showExpense by remember { mutableStateOf(true) }
        var period by remember { mutableStateOf(StatsPeriod.MONTH) }
        var periodMenuOpen by remember { mutableStateOf(false) }
        var anchorDate by remember { mutableStateOf(LocalDate.now()) }
        val state by vm.uiState.collectAsStateWithLifecycle()

        val inPeriod = remember(state.transactions, period, anchorDate) {
            state.transactions.filter {
                when (period) {
                    StatsPeriod.MONTH -> it.date.monthValue == anchorDate.monthValue && it.date.year == anchorDate.year
                    StatsPeriod.YEAR -> it.date.year == anchorDate.year
                }
            }
        }
        val breakdown = breakdownFor(
            type = if (showExpense) TxType.EXPENSE else TxType.INCOME,
            transactions = inPeriod,
            categoriesById = state.categoriesById,
        )
        val total = breakdown.sumOf { it.second }
        val palette = listOf(ExpenseRed, IncomeGreen, TransferOrange, BalanceBlue, ChartPurple, ChartTeal)

        val periodLabel = when (period) {
            StatsPeriod.MONTH -> "Th${anchorDate.monthValue} ${anchorDate.year}"
            StatsPeriod.YEAR -> "${anchorDate.year}"
        }

        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = {
                        anchorDate = if (period == StatsPeriod.MONTH) anchorDate.minusMonths(1) else anchorDate.minusYears(1)
                    }) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "kỳ trước", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(periodLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    IconButton(onClick = {
                        anchorDate = if (period == StatsPeriod.MONTH) anchorDate.plusMonths(1) else anchorDate.plusYears(1)
                    }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "kỳ sau", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
                Box {
                    Row(
                        Modifier
                            .clickable { periodMenuOpen = true }
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (period == StatsPeriod.MONTH) "Hàng tháng" else "Hàng năm",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                    }
                    DropdownMenu(expanded = periodMenuOpen, onDismissRequest = { periodMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("Hàng tháng") }, onClick = { period = StatsPeriod.MONTH; periodMenuOpen = false })
                        DropdownMenuItem(text = { Text("Hàng năm") }, onClick = { period = StatsPeriod.YEAR; periodMenuOpen = false })
                    }
                }
            }

            UnderlineTabs(
                leftLabel = "Thu",
                rightLabel = "Chi",
                isRightSelected = showExpense,
                onSelectLeft = { showExpense = false },
                onSelectRight = { showExpense = true },
            )

            if (breakdown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.mm_stats_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.mm_stats_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    DonutChart(slices = breakdown.mapIndexed { i, (_, amount) -> amount.toFloat() to palette[i % palette.size] }) {
                        PlainAmountText(
                            total,
                            color = if (showExpense) ExpenseRed else IncomeGreen,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                LazyColumn(Modifier.fillMaxSize()) {
                    items(breakdown) { (category, amount) ->
                        val index = breakdown.indexOfFirst { it.first.id == category.id }
                        CategoryStatRow(category, amount, total, palette[index % palette.size])
                    }
                }
            }
        }
    }

    /** Tab Thu/Chi kiểu gạch chân dưới, full-width — khớp giao diện thật (docs/screenshot/statistics_reports.jpg). */
    @Composable
    private fun UnderlineTabs(
        leftLabel: String,
        rightLabel: String,
        isRightSelected: Boolean,
        onSelectLeft: () -> Unit,
        onSelectRight: () -> Unit,
    ) {
        Row(Modifier.fillMaxWidth()) {
            UnderlineTab(leftLabel, !isRightSelected, Modifier.weight(1f), onSelectLeft)
            UnderlineTab(rightLabel, isRightSelected, Modifier.weight(1f), onSelectRight)
        }
    }

    @Composable
    private fun UnderlineTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
        Column(
            modifier.clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(if (selected) ExpenseRed else Color.Transparent),
            )
        }
    }

    /** Gộp giao dịch theo danh mục cho 1 loại (Thu/Chi), giảm dần theo số tiền — dùng cho donut + list. */
    private fun breakdownFor(
        type: TxType,
        transactions: List<Transaction>,
        categoriesById: Map<Int, Category>,
    ): List<Pair<Category, Long>> =
        transactions.filter { it.type == type }
            .groupBy { it.categoryId }
            .mapNotNull { (catId, txs) -> categoriesById[catId]?.let { it to txs.sumOf { tx -> tx.amount } } }
            .sortedByDescending { it.second }

    @Composable
    private fun CategoryStatRow(category: Category, amount: Long, total: Long, color: Color) {
        val percent = if (total == 0L) 0 else (amount * 100 / total).toInt()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).background(color, CircleShape))
            Spacer(Modifier.size(10.dp))
            Text(category.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            PlainAmountText(amount, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge)
            Text(
                " ($percent%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
