package com.camera.qrscanner.barcode.ui.daily

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.IconRegistry
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.IncomeGreen
import com.camera.qrscanner.barcode.ui.theme.PrimaryOrange
import com.camera.qrscanner.barcode.ui.theme.TransferOrange
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    onDone: () -> Unit,
    viewModel: AddEditTransactionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showCategorySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var selectingToAccount by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is AddEditEvent.SaveSuccess -> onDone()
                is AddEditEvent.DeleteSuccess -> {
                    Toast.makeText(
                        context,
                        "Đã xóa giao dịch",
                        Toast.LENGTH_SHORT
                    ).show()
                    onDone()
                }

                is AddEditEvent.ShowToast -> {
                    Toast.makeText(
                        context,
                        event.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }

                    Text(
                        text = when (uiState.type) {
                            TxType.EXPENSE -> "Chi"
                            TxType.INCOME -> "Thu"
                            TxType.TRANSFER -> "Chuyển khoản"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            Toast.makeText(
                                context,
                                "Đã đánh dấu giao dịch",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    ) {
                        Icon(
                            Icons.Default.StarBorder,
                            contentDescription = "Đánh dấu"
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    TxTypeTab(
                        title = "Chi",
                        isSelected = uiState.type == TxType.EXPENSE,
                        activeColor = ExpenseRed,
                        modifier = Modifier.weight(1f)
                    ) {
                        viewModel.onTypeSelected(TxType.EXPENSE)
                    }

                    TxTypeTab(
                        title = "Thu",
                        isSelected = uiState.type == TxType.INCOME,
                        activeColor = IncomeGreen,
                        modifier = Modifier.weight(1f)
                    ) {
                        viewModel.onTypeSelected(TxType.INCOME)
                    }

                    TxTypeTab(
                        title = "Chuyển khoản",
                        isSelected = uiState.type == TxType.TRANSFER,
                        activeColor = TransferOrange,
                        modifier = Modifier.weight(1f)
                    ) {
                        viewModel.onTypeSelected(TxType.TRANSFER)
                    }
                }

                Divider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )
            }
        },

        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                if (uiState.txId == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveTransaction(
                                    continueAdding = false
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange
                            )
                        ) {
                            Text(
                                "Lưu",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.saveTransaction(
                                    continueAdding = true
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = PrimaryOrange
                            )
                        ) {
                            Text(
                                "Tiếp tục",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        BottomActionButton(
                            icon = Icons.Default.Delete,
                            label = "Xóa",
                            tint = ExpenseRed
                        ) {
                            viewModel.deleteTransaction()
                        }

                        BottomActionButton(
                            icon = Icons.Default.ContentCopy,
                            label = "Bản sao"
                        ) {
                            viewModel.duplicateTransaction()
                        }

                        BottomActionButton(
                            icon = Icons.Default.BookmarkBorder,
                            label = "Đánh dấu"
                        ) {
                            Toast.makeText(
                                context,
                                "Đã đánh dấu giao dịch",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    ) { innerPadding ->

        var showTimePicker by remember { mutableStateOf(false) }
        var showDatePicker by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {

            // 1. Ngày / Giờ
            FormRowItem(
                label = "Ngày",
                isActive = showDatePicker || showTimePicker
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            text = formatTxDate(uiState.selectedDateTime),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showDatePicker = true
                                }
                                .padding(
                                    vertical = 2.dp,
                                    horizontal = 4.dp
                                )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = formatTxTime(uiState.selectedDateTime),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showTimePicker = true
                                }
                                .padding(
                                    vertical = 2.dp,
                                    horizontal = 4.dp
                                )
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                viewModel.onRepeatToggle(
                                    !uiState.isRepeat
                                )
                            }
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Lặp lại",
                            tint = if (uiState.isRepeat) {
                                PrimaryOrange
                            } else {
                                Color.Gray
                            },
                            modifier = Modifier.size(20.dp)
                        )

                        Text(
                            "Lặp lại",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isRepeat) {
                                PrimaryOrange
                            } else {
                                Color.Gray
                            }
                        )
                    }
                }
            }

            Divider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = 0.2f
                )
            )

            // 2. Số tiền
            var amountFocused by remember {
                mutableStateOf(false)
            }

            FormRowItem(label = "Số tiền") {

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    OutlinedTextField(
                        value = uiState.amountExpression,
                        onValueChange = {
                            viewModel.onAmountChange(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                amountFocused = it.isFocused
                            },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            textAlign = TextAlign.End,
                            fontWeight = FontWeight.Bold,
                            color = when (uiState.type) {
                                TxType.EXPENSE -> ExpenseRed
                                TxType.INCOME -> IncomeGreen
                                TxType.TRANSFER -> TransferOrange
                            }
                        ),
                        suffix = {
                            Text(
                                "đ",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )

                    BottomInputIndicator(
                        isActive = amountFocused
                    )
                }
            }

            Divider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = 0.2f
                )
            )

            // 3. Thể loại
            if (uiState.type != TxType.TRANSFER) {

                FormRowItem(
                    label = "Thể loại",
                    onClick = {
                        showCategorySheet = true
                    },
                    isActive = showCategorySheet
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = uiState.selectedCategory?.icon
                                ?: Icons.Default.Category,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = uiState.selectedCategory?.name
                                ?: "Chọn thể loại",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Divider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = 0.2f
                    )
                )
            }

            // 4. Tài khoản
            FormRowItem(
                label = if (uiState.type == TxType.TRANSFER) {
                    "Từ tài khoản"
                } else {
                    "Tài khoản"
                },
                onClick = {
                    selectingToAccount = false
                    showAccountSheet = true
                },
                isActive = showAccountSheet && !selectingToAccount
            ) {
                AccountPickerValue(
                    account = uiState.selectedAccount,
                    fallbackName = "Tài khoản ngân hàng"
                )
            }

            if (uiState.type == TxType.TRANSFER) {

                Divider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = 0.2f
                    )
                )

                FormRowItem(
                    label = "Đến tài khoản",
                    onClick = {
                        selectingToAccount = true
                        showAccountSheet = true
                    },
                    isActive = showAccountSheet && selectingToAccount
                ) {
                    AccountPickerValue(
                        account = uiState.selectedToAccount,
                        fallbackName = "Chọn tài khoản đến"
                    )
                }
            }

            Divider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = 0.2f
                )
            )

            // 5. Ghi chú
            var noteFocused by remember {
                mutableStateOf(false)
            }

            var noteSuggestions by remember {
                mutableStateOf<List<String>>(emptyList())
            }

            LaunchedEffect(
                uiState.note,
                uiState.autocompleteEnabled
            ) {
                noteSuggestions =
                    if (
                        uiState.autocompleteEnabled &&
                        uiState.note.isNotBlank()
                    ) {
                        viewModel.suggestNotes(uiState.note)
                    } else {
                        emptyList()
                    }
            }

            val noteBringIntoViewRequester = remember { BringIntoViewRequester() }
            val noteScope = rememberCoroutineScope()

            FormRowItem(label = "Ghi chú") {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(noteBringIntoViewRequester)
                ) {

                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = {
                            viewModel.onNoteChange(it)
                        },
                        placeholder = {
                            Text(
                                "Chưa nhập",
                                color = Color.Gray
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                noteFocused = it.isFocused
                                if (it.isFocused) {
                                    noteScope.launch {
                                        noteBringIntoViewRequester.bringIntoView()
                                    }
                                }
                            },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = ImeAction.Done
                        ),
                        singleLine = true
                    )

                    BottomInputIndicator(
                        isActive = noteFocused
                    )

                    // Gợi ý autocomplete hiện BÊN DƯỚI ô nhập (trước đây nằm trên) — bringIntoView ở
                    // trên đảm bảo cả ô nhập lẫn list gợi ý này vẫn thấy được phía trên bàn phím.
                    if (noteSuggestions.isNotEmpty()) {

                        Spacer(
                            modifier = Modifier.height(4.dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(4.dp)
                                )
                                .background(
                                    MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(4.dp)
                                )
                        ) {

                            noteSuggestions.forEach { suggestion ->

                                Text(
                                    text = highlightMatch(
                                        suggestion,
                                        uiState.note
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.onNoteChange(
                                                suggestion
                                            )
                                            noteSuggestions = emptyList()
                                        }
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = 10.dp
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Divider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = 0.2f
                )
            )

            // 6. Ghi nhớ — UI-only, KHÔNG lưu xuống ViewModel/DB (memoText reset khi màn bị tạo lại).
            var memoText by remember { mutableStateOf("") }
            var memoFocused by remember { mutableStateOf(false) }

            FormRowItem(label = "Ghi nhớ") {

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    OutlinedTextField(
                        value = memoText,
                        onValueChange = { memoText = it },
                        placeholder = {
                            Text(
                                "Chưa nhập",
                                color = Color.Gray
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                memoFocused = it.isFocused
                            },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true
                    )

                    BottomInputIndicator(
                        isActive = memoFocused
                    )
                }
            }
        }

        // Time Picker
        if (showTimePicker) {

            val timeState = rememberTimePickerState(
                initialHour = uiState.selectedDateTime.hour,
                initialMinute = uiState.selectedDateTime.minute
            )

            Dialog(
                onDismissRequest = {
                    showTimePicker = false
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        TimePicker(
                            state = timeState
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {

                            TextButton(
                                onClick = {
                                    showTimePicker = false
                                }
                            ) {
                                Text("HỦY")
                            }

                            TextButton(
                                onClick = {
                                    viewModel.onDateTimeSelect(
                                        uiState.selectedDateTime
                                            .withHour(timeState.hour)
                                            .withMinute(timeState.minute)
                                    )

                                    showTimePicker = false
                                }
                            ) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        // Date Picker
        if (showDatePicker) {

            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = uiState.selectedDateTime
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            )

            DatePickerDialog(
                onDismissRequest = {
                    showDatePicker = false
                },
                confirmButton = {

                    TextButton(
                        onClick = {

                            val selectedMillis =
                                datePickerState.selectedDateMillis

                            if (selectedMillis != null) {

                                val pickedDate =
                                    Instant.ofEpochMilli(selectedMillis)
                                        .atZone(ZoneId.of("UTC"))
                                        .toLocalDate()

                                viewModel.onDateTimeSelect(
                                    uiState.selectedDateTime
                                        .withYear(pickedDate.year)
                                        .withMonth(pickedDate.monthValue)
                                        .withDayOfMonth(pickedDate.dayOfMonth)
                                )
                            }

                            showDatePicker = false
                        }
                    ) {
                        Text("OK")
                    }
                },
                dismissButton = {

                    TextButton(
                        onClick = {
                            showDatePicker = false
                        }
                    ) {
                        Text("HỦY")
                    }
                }
            ) {
                DatePicker(
                    state = datePickerState
                )
            }
        }
    }

    // Modal chọn danh mục
    if (showCategorySheet) {

        ModalBottomSheet(
            onDismissRequest = {
                showCategorySheet = false
            }
        ) {
            CategorySheetContent(
                categories = uiState.categories.filter {
                    it.type == uiState.type && !it.isDeleted
                },
                selectedCategory = uiState.selectedCategory,
                onSelect = {
                    viewModel.onCategorySelect(it)
                    showCategorySheet = false
                }
            )
        }
    }

    // Modal chọn tài khoản
    if (showAccountSheet) {

        ModalBottomSheet(
            onDismissRequest = {
                showAccountSheet = false
            }
        ) {
            AccountSheetContent(
                accounts = uiState.accounts.filter {
                    !it.isDeleted
                },
                selectedAccount =
                    if (selectingToAccount) {
                        uiState.selectedToAccount
                    } else {
                        uiState.selectedAccount
                    },
                onSelect = {

                    if (selectingToAccount) {
                        viewModel.onToAccountSelect(it)
                    } else {
                        viewModel.onAccountSelect(it)
                    }

                    showAccountSheet = false
                }
            )
        }
    }
}

// ------------------- SUB COMPONENTS -------------------

@Composable
private fun TxTypeTab(
    title: String,
    isSelected: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isSelected) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = if (isSelected) {
                    activeColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .height(3.dp)
                .fillMaxWidth(0.6f)
                .background(
                    if (isSelected) {
                        activeColor
                    } else {
                        Color.Transparent
                    }
                )
        )
    }
}

@Composable
private fun FormRowItem(
    label: String,
    onClick: (() -> Unit)? = null,
    isActive: Boolean = false,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(
                horizontal = 16.dp,
                vertical = 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // LABEL
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.Gray,
            modifier = Modifier.width(90.dp)
        )

        // CONTENT / INPUT AREA
        Column(
            modifier = Modifier.weight(1f)
        ) {

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }

            // Bottom border CHỈ nằm dưới phần content,
            // không chạy dưới label.
            BottomInputIndicator(
                isActive = isActive
            )
        }
    }
}

@Composable
private fun BottomInputIndicator(
    isActive: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(
                if (isActive) {
                    2.dp
                } else {
                    1.dp
                }
            )
            .background(
                if (isActive) {
                    PrimaryOrange
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = 0.45f
                    )
                }
            )
    )
}

/**
 * Tô màu phần khớp với [query] trong 1 gợi ý autocomplete.
 */
private fun highlightMatch(
    suggestion: String,
    query: String
) = buildAnnotatedString {

    val idx =
        if (query.isBlank()) {
            -1
        } else {
            suggestion.indexOf(
                query,
                ignoreCase = true
            )
        }

    if (idx < 0) {
        append(suggestion)
    } else {

        append(
            suggestion.substring(
                0,
                idx
            )
        )

        withStyle(
            SpanStyle(
                color = PrimaryOrange
            )
        ) {
            append(
                suggestion.substring(
                    idx,
                    idx + query.length
                )
            )
        }

        append(
            suggestion.substring(
                idx + query.length
            )
        )
    }
}

private fun weekdayShortOf(
    dateTime: LocalDateTime
): String = when (dateTime.dayOfWeek.value) {
    7 -> "CN"
    else -> "T.${dateTime.dayOfWeek.value + 1}"
}

/**
 * Phần ngày + thứ.
 */
private fun formatTxDate(
    dateTime: LocalDateTime
): String {

    val datePart =
        dateTime.format(
            DateTimeFormatter.ofPattern("d/M/yy")
        )

    return "$datePart (${weekdayShortOf(dateTime)})"
}

/**
 * Phần giờ:phút.
 */
private fun formatTxTime(
    dateTime: LocalDateTime
): String =
    dateTime.format(
        DateTimeFormatter.ofPattern("HH:mm")
    )

@Composable
private fun BottomActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = 16.dp,
                vertical = 6.dp
            )
    ) {

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint
        )

        Spacer(
            modifier = Modifier.height(2.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
private fun CategorySheetContent(
    categories: List<Category>,
    selectedCategory: Category?,
    onSelect: (Category) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(
                    horizontal = 16.dp,
                    vertical = 14.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "Thể loại",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Icon(
                Icons.Default.Edit,
                contentDescription = "Sửa"
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.heightIn(
                max = 420.dp
            )
        ) {

            items(categories) { cat ->

                val isSelected =
                    cat.id == selectedCategory?.id

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(cat)
                        }
                        .padding(
                            horizontal = 8.dp,
                            vertical = 16.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = cat.icon,
                        contentDescription = null,
                        tint = if (isSelected) {
                            PrimaryOrange
                        } else {
                            Color.Gray
                        },
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(
                        modifier = Modifier.width(6.dp)
                    )

                    Text(
                        cat.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountPickerValue(
    account: Account?,
    fallbackName: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector =
                account?.accountTypeIconKey?.let {
                    IconRegistry.iconOf(it)
                } ?: Icons.Default.AccountBalanceWallet,
            contentDescription = null,
            tint = PrimaryOrange,
            modifier = Modifier.size(20.dp)
        )

        Spacer(
            modifier = Modifier.width(8.dp)
        )

        Column {

            Text(
                text = account?.name ?: fallbackName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            account?.accountTypeName?.let { typeName ->

                Text(
                    text = typeName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun AccountSheetContent(
    accounts: List<Account>,
    selectedAccount: Account?,
    onSelect: (Account) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(
                    horizontal = 16.dp,
                    vertical = 14.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "Tài khoản",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Icon(
                Icons.Default.Edit,
                contentDescription = "Sửa"
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.heightIn(
                max = 300.dp
            )
        ) {

            items(accounts) { acc ->

                val isSelected =
                    acc.id == selectedAccount?.id

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(acc)
                        }
                        .padding(
                            horizontal = 8.dp,
                            vertical = 20.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        imageVector =
                            acc.accountTypeIconKey?.let {
                                IconRegistry.iconOf(it)
                            } ?: Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (isSelected) {
                            PrimaryOrange
                        } else {
                            Color.Gray
                        },
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(
                        modifier = Modifier.height(4.dp)
                    )

                    Text(
                        acc.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        color = if (isSelected) {
                            PrimaryOrange
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}