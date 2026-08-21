package com.camera.qrscanner.barcode.ui.daily

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import kotlin.math.roundToInt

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

    // Ô "Số tiền" — khai báo amountFocused Ở ĐÂY (ngoài Scaffold) vì cả nội dung form (content lambda)
    // lẫn bottomBar (lambda riêng, khai báo TRƯỚC content) đều cần đọc được state này.
    var amountFocused by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var isCalcExpanded by remember { mutableStateOf(false) }
    // Cộng/trừ/nhân/chia tính ngay ở Screen bằng Long accumulator riêng — KHÔNG đụng
    // AddEditTransactionViewModel.parseAmount() (chỉ toLongOrNull 1 số thuần, không parse biểu thức).
    // Mỗi lần bấm phép tính, evaluate ngay rồi push kết quả (chuỗi số thuần) qua onAmountChange(...),
    // nên amountExpression/calculatedAmount trong ViewModel không bao giờ thấy 1 biểu thức có toán tử.
    var calcAccumulator by remember { mutableStateOf<Long?>(null) }
    var pendingOp by remember { mutableStateOf<Char?>(null) }
    // "," chỉ đổi cách HIỂN THỊ (chèn dấu phân cách hàng nghìn) — không đụng tới amountExpression thật.
    var showThousandsSeparator by remember { mutableStateOf(false) }

    LaunchedEffect(amountFocused) {
        if (amountFocused) keyboardController?.hide()
    }

    fun onDigitPress(digit: String) {
        val current = uiState.amountExpression
        val next = if (current == "0") {
            if (digit == "00") "0" else digit
        } else {
            current + digit
        }
        viewModel.onAmountChange(next)
    }

    fun onBackspacePress() {
        val current = uiState.amountExpression
        viewModel.onAmountChange(if (current.length <= 1) "0" else current.dropLast(1))
    }

    fun computeOp(a: Long, op: Char, b: Long): Long = when (op) {
        '+' -> a + b
        '-' -> a - b
        '*' -> a * b
        '/' -> if (b != 0L) a / b else a
        else -> b
    }

    fun onOperatorPress(op: Char) {
        val currentValue = uiState.amountExpression.toLongOrNull() ?: 0L
        calcAccumulator = if (pendingOp == null || calcAccumulator == null) {
            currentValue
        } else {
            computeOp(calcAccumulator!!, pendingOp!!, currentValue)
        }
        pendingOp = op
        viewModel.onAmountChange("0")
    }

    fun onEqualsPress() {
        val currentValue = uiState.amountExpression.toLongOrNull() ?: 0L
        val result = if (pendingOp != null && calcAccumulator != null) {
            computeOp(calcAccumulator!!, pendingOp!!, currentValue)
        } else {
            currentValue
        }
        calcAccumulator = null
        pendingOp = null
        viewModel.onAmountChange(result.toString())
    }

    fun onAllClearPress() {
        calcAccumulator = null
        pendingOp = null
        viewModel.onAmountChange("0")
    }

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
            // Ô "Số tiền" đang focus (đã tắt bàn phím hệ thống) — thay thanh nút Lưu/Xoá bằng bàn
            // phím số riêng, giống cách 1 software keyboard docked ở đáy màn hình sẽ che thanh đó.
            if (amountFocused) {
                AmountKeypad(
                    isExpanded = isCalcExpanded,
                    onToggleExpand = { isCalcExpanded = !isCalcExpanded },
                    onDigit = ::onDigitPress,
                    onBackspace = ::onBackspacePress,
                    onOperator = ::onOperatorPress,
                    onEquals = ::onEqualsPress,
                    onAllClear = ::onAllClearPress,
                    onThousandsToggle = { showThousandsSeparator = !showThousandsSeparator },
                    onDone = { focusManager.clearFocus() }
                )
            } else {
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
        }
    ) { innerPadding ->

        var showTimePicker by remember { mutableStateOf(false) }
        var showDatePicker by remember { mutableStateOf(false) }

        // Hoist ra ngoài (thay vì rememberScrollState() inline trong modifier) vì ô Ghi chú cần gọi
        // scrollState.animateScrollTo(...) khi focus — xem "5. Ghi chú" phía dưới.
        val scrollState = rememberScrollState()
        var formColumnCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState)
                .imePadding()
                .onGloballyPositioned { formColumnCoordinates = it }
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

            // 2. Số tiền — readOnly + hide bàn phím hệ thống khi focus (xem LaunchedEffect(amountFocused)
            // phía trên), chỉ nhận input từ AmountKeypad ở bottomBar.
            FormRowItem(label = "Số tiền") {

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    OutlinedTextField(
                        value = if (showThousandsSeparator) {
                            groupThousands(uiState.amountExpression)
                        } else {
                            uiState.amountExpression
                        },
                        onValueChange = {},
                        readOnly = true,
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

            var noteColumnCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
            val noteScope = rememberCoroutineScope()
            var scrollOffsetBeforeNoteFocus by remember { mutableStateOf<Int?>(null) }

            // Target cuộn-lên-đỉnh được tính CHỈ 1 LẦN (không tính lại mỗi lần focus) — key theo
            // uiState.type vì Chuyển khoản có thêm dòng "Đến tài khoản" phía trên Ghi chú, đổi vị trí
            // của nó, nên cache phải tự huỷ + tính lại khi type đổi (xem onGloballyPositioned dưới).
            var ghiChuScrollTarget by remember(uiState.type) { mutableStateOf<Int?>(null) }

            FormRowItem(label = "Ghi chú") {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            noteColumnCoordinates = coordinates
                            // Chỉ tính khi: đã có đủ toạ độ, cache đang null (chưa tính hoặc vừa bị huỷ do
                            // đổi type), và Ghi chú KHÔNG đang focus (tránh chụp đúng lúc layout còn đang
                            // co giãn giữa chừng animation IME — đảm bảo tính ở thời điểm layout đã ổn định).
                            val viewportTop = formColumnCoordinates?.positionInWindow()?.y
                            val noteTop = coordinates.positionInWindow().y
                            if (viewportTop != null && ghiChuScrollTarget == null && !noteFocused) {
                                ghiChuScrollTarget = (scrollState.value + (noteTop - viewportTop))
                                    .roundToInt()
                                    .coerceAtLeast(0)
                            }
                        }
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
                                    // Lưu lại vị trí cuộn TRƯỚC khi cuộn lên đỉnh — chỉ lưu nếu đang null để
                                    // không bị ghi đè bởi các lần onFocusChanged khác trên cùng 1 lần focus.
                                    if (scrollOffsetBeforeNoteFocus == null) {
                                        scrollOffsetBeforeNoteFocus = scrollState.value
                                    }
                                    // Dùng target đã CACHE SẴN (tính 1 lần lúc layout ổn định ở
                                    // onGloballyPositioned) — không tính lại toạ độ ngay lúc focus nữa.
                                    // Nếu cache vẫn null (edge case, layout chưa kịp đo) thì KHÔNG cuộn,
                                    // tránh tính live rủi ro như trước.
                                    noteScope.launch {
                                        scrollState.animateScrollTo(ghiChuScrollTarget ?: scrollState.value)
                                    }
                                } else {
                                    // Mất focus — cuộn trả lại đúng vị trí trước khi Ghi chú được focus.
                                    scrollOffsetBeforeNoteFocus?.let { savedOffset ->
                                        noteScope.launch {
                                            scrollState.animateScrollTo(savedOffset)
                                        }
                                        scrollOffsetBeforeNoteFocus = null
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
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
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

            // Đệm cuối trang — KHÔNG hiển thị nội dung gì, chỉ tạo thêm "khoảng trống có thể cuộn" bên
            // dưới "Ghi nhớ" để verticalScroll có đủ slack cho scrollState.animateScrollTo(...) ở ô Ghi
            // chú (và bất kỳ field nào sau này) cuộn được LÊN TỚI đỉnh viewport — trước đây maxValue bị
            // chặn sớm vì "Ghi nhớ" là field cuối cùng, không còn nội dung nào bên dưới để cuộn qua.
            Spacer(
                modifier = Modifier.height(LocalConfiguration.current.screenHeightDp.dp)
            )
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

/** Chèn dấu phẩy phân cách hàng nghìn CHỈ để hiển thị (nút "," ở AmountKeypad) — không đụng tới
 * amountExpression thật gửi cho ViewModel, nên parseAmount() không cần đổi gì. */
private fun groupThousands(raw: String): String {
    val negative = raw.startsWith("-")
    val digits = raw.removePrefix("-")
    if (digits.length <= 3) return raw
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return if (negative) "-$grouped" else grouped
}

private sealed class KeypadKey {
    data class Digit(val value: String) : KeypadKey()
    object Backspace : KeypadKey()
    object Plus : KeypadKey()
    object Minus : KeypadKey()
    object Multiply : KeypadKey()
    object Divide : KeypadKey()
    object Equals : KeypadKey()
    object AllClear : KeypadKey()
    object CalcToggle : KeypadKey()
    object ThousandsSeparator : KeypadKey()
    object Done : KeypadKey()
    object Blank : KeypadKey()
}

// 4 cột x 4 hàng — hàng cuối: [blank, 0, blank, Xong] (Xong luôn ở góc dưới-phải).
private val BASIC_KEYPAD_KEYS = listOf(
    KeypadKey.Digit("7"), KeypadKey.Digit("8"), KeypadKey.Digit("9"), KeypadKey.Backspace,
    KeypadKey.Digit("4"), KeypadKey.Digit("5"), KeypadKey.Digit("6"), KeypadKey.Plus,
    KeypadKey.Digit("1"), KeypadKey.Digit("2"), KeypadKey.Digit("3"), KeypadKey.CalcToggle,
    KeypadKey.Blank, KeypadKey.Digit("0"), KeypadKey.Blank, KeypadKey.Done,
)

// 5 cột x 5 hàng — 0 giữ nguyên vị trí, "00" thêm bên trái, "," thêm bên phải; Xong vẫn ở góc
// dưới-phải như basic mode.
private val EXPANDED_KEYPAD_KEYS = listOf(
    KeypadKey.AllClear, KeypadKey.Digit("7"), KeypadKey.Digit("8"), KeypadKey.Digit("9"), KeypadKey.Divide,
    KeypadKey.CalcToggle, KeypadKey.Digit("4"), KeypadKey.Digit("5"), KeypadKey.Digit("6"), KeypadKey.Multiply,
    KeypadKey.Backspace, KeypadKey.Digit("1"), KeypadKey.Digit("2"), KeypadKey.Digit("3"), KeypadKey.Minus,
    KeypadKey.Blank, KeypadKey.Digit("00"), KeypadKey.Digit("0"), KeypadKey.ThousandsSeparator, KeypadKey.Plus,
    KeypadKey.Blank, KeypadKey.Blank, KeypadKey.Blank, KeypadKey.Equals, KeypadKey.Done,
)

/** Bàn phím số riêng docked ở bottomBar khi ô "Số tiền" đang focus — thay bàn phím hệ thống. Chế độ
 * basic (4 cột) chỉ có nút cộng; bấm [CalcToggle] mở rộng sang chế độ máy tính (5 cột, thêm AC, trừ,
 * nhân, chia, bằng). */
@Composable
private fun AmountKeypad(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onOperator: (Char) -> Unit,
    onEquals: () -> Unit,
    onAllClear: () -> Unit,
    onThousandsToggle: () -> Unit,
    onDone: () -> Unit,
) {
    val keys = if (isExpanded) EXPANDED_KEYPAD_KEYS else BASIC_KEYPAD_KEYS
    val columns = if (isExpanded) 5 else 4
    Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surfaceVariant) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(if (isExpanded) 320.dp else 260.dp)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(keys) { key ->
                KeypadKeyButton(
                    key = key,
                    onDigit = onDigit,
                    onBackspace = onBackspace,
                    onOperator = onOperator,
                    onEquals = onEquals,
                    onAllClear = onAllClear,
                    onToggleExpand = onToggleExpand,
                    onThousandsToggle = onThousandsToggle,
                    onDone = onDone
                )
            }
        }
    }
}

@Composable
private fun KeypadKeyButton(
    key: KeypadKey,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onOperator: (Char) -> Unit,
    onEquals: () -> Unit,
    onAllClear: () -> Unit,
    onToggleExpand: () -> Unit,
    onThousandsToggle: () -> Unit,
    onDone: () -> Unit,
) {
    when (key) {
        is KeypadKey.Blank -> Spacer(modifier = Modifier.fillMaxWidth().height(48.dp))
        is KeypadKey.Digit -> KeypadButtonBox(onClick = { onDigit(key.value) }) {
            Text(key.value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
        KeypadKey.Backspace -> KeypadButtonBox(onClick = onBackspace) {
            Icon(Icons.Default.Backspace, contentDescription = "Xoá")
        }
        KeypadKey.Plus -> KeypadButtonBox(onClick = { onOperator('+') }) {
            Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
        KeypadKey.Minus -> KeypadButtonBox(onClick = { onOperator('-') }) {
            Text("−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
        KeypadKey.Multiply -> KeypadButtonBox(onClick = { onOperator('*') }) {
            Text("×", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
        KeypadKey.Divide -> KeypadButtonBox(onClick = { onOperator('/') }) {
            Text("÷", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
        KeypadKey.Equals -> KeypadButtonBox(onClick = onEquals, containerColor = PrimaryOrange) {
            Text("=", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        }
        KeypadKey.AllClear -> KeypadButtonBox(onClick = onAllClear) {
            Text("AC", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = ExpenseRed)
        }
        KeypadKey.CalcToggle -> KeypadButtonBox(onClick = onToggleExpand) {
            Icon(Icons.Default.Calculate, contentDescription = "Máy tính", tint = PrimaryOrange)
        }
        KeypadKey.ThousandsSeparator -> KeypadButtonBox(onClick = onThousandsToggle) {
            Text(",", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
        KeypadKey.Done -> KeypadButtonBox(onClick = onDone, containerColor = PrimaryOrange) {
            Text("Xong", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun KeypadButtonBox(
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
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