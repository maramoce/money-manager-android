package com.camera.qrscanner.barcode.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.MainActivity
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.repository.GeneralSettings
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.common.SettingsMenuRow
import com.camera.qrscanner.barcode.ui.common.SingleChoiceDialog

private val START_SCREENS = listOf("Hàng ngày", "Ngày")
private val WEEK_STARTS = listOf("Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy")
private val ON_OFF = listOf("OFF", "ON")
private val COLOR_THEME_SETS = listOf("Set. A", "Set. B")
private val INPUT_TIME_ORDERS = listOf(
    "Không ai, Giảm dần",
    "Không ai Tăng dần",
    "Hiển thị trên danh sách, G",
    "Hiển thị trên danh sách, T",
    "Chỉ đầu vào, Giảm dần",
    "Chỉ đầu vào, Tăng dần",
)
private val INPUT_ORDERS = listOf("từ số tiền", "Từ tài khoản")
private val SWIPE_GESTURES = listOf("Tab Thay đổi", "Thay đổi ngày", "Không có")
private val APP_STYLES = listOf("Chế độ hệ thống", "Chế độ tối", "Chế độ sáng")
private val MONTH_CYCLE_WEEKEND_RULES = listOf("Không thay đổi", "Thứ sáu tuần trước", "Thứ Hai")
private val CURRENCY_UNIT_POSITIONS = listOf("Đằng trước", "Trở lại")
private val CURRENCY_DECIMAL_SEPARATORS = listOf("không ai", ".", ",")

/** "MÃ" -> "MÃ - Tên nước (Ký hiệu)" — docs/screenshot/currency_list1.jpg..currency_list10.jpg (danh sách đủ ISO). */
private val CURRENCIES: List<Pair<String, String>> = listOf(
    "AED" to "AED - U.A.E (DH)",
    "AFN" to "AFN - Afghanistan Afghani (Afs)",
    "ALL" to "ALL - Albania (Lek)",
    "AMD" to "AMD - Armenia (AMD)",
    "AOA" to "AOA - Angola (Kz)",
    "ARS" to "ARS - Argentina (ARS)",
    "AUD" to "AUD - Australia (AU$)",
    "AWG" to "AWG - Aruba (Afl.)",
    "AZN" to "AZN - Azerbaijan (AZN)",
    "BAM" to "BAM - Bosnia and Herzegovina (KM)",
    "BBD" to "BBD - Barbados (Bds$)",
    "BDT" to "BDT - Bangladesh (৳)",
    "BGN" to "BGN - Bulgaria (LV)",
    "BHD" to "BHD - Bahrain (BD)",
    "BND" to "BND - Brunei (B$)",
    "BOB" to "BOB - Bolivia (Bs)",
    "BRL" to "BRL - Brazil (R$)",
    "BWP" to "BWP - Botswana (P)",
    "BYN" to "BYN - Belaru (Br)",
    "BZD" to "BZD - Belize (BZ$)",
    "CAD" to "CAD - Canada (CA$)",
    "CDF" to "CDF - Congo (FC)",
    "CHF" to "CHF - Switzerland (CHF)",
    "CLP" to "CLP - Chile (CLP$)",
    "CNY" to "CNY - China (CN¥)",
    "COP" to "COP - Colombia (COL$)",
    "CRC" to "CRC - Costa Rica (₡)",
    "CUC" to "CUC - Cuba (CUC)",
    "CUP" to "CUP - Cuba (\$MN)",
    "CZK" to "CZK - Czech (Kč)",
    "DKK" to "DKK - Denmark (DK)",
    "DOP" to "DOP - Dominican Republic (RD$)",
    "DZD" to "DZD - Algeria (دج)",
    "EGP" to "EGP - Egypt (E£)",
    "ETB" to "ETB - Ethiopia (Br)",
    "EUR" to "EUR - Europe (€)",
    "FJD" to "FJD - Fiji (FJ$)",
    "GBP" to "GBP - The United Kingdom (£)",
    "GEL" to "GEL - Georgia (₾)",
    "GHS" to "GHS - Ghana (₵)",
    "GTQ" to "GTQ - Guatemala (Q)",
    "HKD" to "HKD - Hong Kong (HK$)",
    "HNL" to "HNL - Honduras (L)",
    "HRK" to "HRK - Croatia (kn)",
    "HUF" to "HUF - Hungary (Ft)",
    "IDR" to "IDR - Indonesia (Rp)",
    "ILS" to "ILS - Israel (₪)",
    "INR" to "INR - India (₹)",
    "IQD" to "IQD - Iraq (ع.د)",
    "IRR" to "IRR - Iranian (IRR)",
    "ISK" to "ISK - Iceland (Íkr)",
    "JMD" to "JMD - Jamaica (J$)",
    "JPY" to "JPY - JAPAN (JP¥)",
    "JOD" to "JOD - JORDAN (JD)",
    "KES" to "KES - Kenya (KSh)",
    "KGS" to "KGS - Kyrgyzstan (som)",
    "KHR" to "KHR - Cambodia (៛)",
    "KRW" to "KRW - Korea (원)",
    "KWD" to "KWD - Kuwait (ك.د)",
    "KYD" to "KYD - Cayman Islands (KYD)",
    "KZT" to "KZT - Kazakhstan (₸)",
    "LAK" to "LAK - Laos (₭)",
    "LBP" to "LBP - Lebanon (ل.ل)",
    "LKR" to "LKR - Sri Lanka (Rs.)",
    "LYD" to "LYD - Libyan (LD)",
    "MAD" to "MAD - Morocco (MAD)",
    "MDL" to "MDL - Moldova (MDL)",
    "MKD" to "MKD - Macedonia (ден)",
    "MMK" to "MMK - Myanmar (K)",
    "MNT" to "MNT - Mongol (₮)",
    "MOP" to "MOP - Macau (MOP$)",
    "MUR" to "MUR - Mauritius (MUR)",
    "MVR" to "MVR - Maldives (Rf)",
    "MXN" to "MXN - Mexico (Mex$)",
    "MYR" to "MYR - Malaysia (RM)",
    "MZN" to "MZN - Mozambique (MT)",
    "NAD" to "NAD - Namibia (N$)",
    "NGN" to "NGN - Nigeria (₦)",
    "NIO" to "NIO - Nicaragua (C$)",
    "NOK" to "NOK - Norway (KR)",
    "NPR" to "NPR - Nepal (Rs)",
    "NTD" to "NTD - Taiwan (NT$)",
    "NZD" to "NZD - NewZealand (NZ$)",
    "OMR" to "OMR - Oman (ع.ر.)",
    "PEN" to "PEN - Perú (S/.)",
    "PGK" to "PGK - Papua New Guinea (PGK)",
    "PHP" to "PHP - Pilipinas (₱)",
    "PKR" to "PKR - Pakistan (Rs)",
    "PLN" to "PLN - Poland (zł)",
    "PYG" to "PYG - Paraguay (₲)",
    "QAR" to "QAR - Qatar (QR)",
    "RSD" to "RSD - Serbia (РСД)",
    "RON" to "RON - Romania (Lei)",
    "RUB" to "RUB - Russia (руб)",
    "RWF" to "RWF - Rwanda (Rwf)",
    "SAR" to "SAR - Saudi Arabia (ر.س)",
    "SEK" to "SEK - Sweden (kr)",
    "SDG" to "SDG - Sudan (SD)",
    "SGD" to "SGD - Singapore (S$)",
    "SRD" to "SRD - Suriname (Sr$)",
    "SYP" to "SYP - Syria (LS)",
    "TJS" to "TJS - Tajikistan (SM)",
    "THB" to "THB - Thailand (฿)",
    "TND" to "TND - Tunisia (د.ت)",
    "TRY" to "TRY - Turkey (₺)",
    "TTD" to "TTD - Trinidad and Tobago (TT$)",
    "TWD" to "TWD - Taiwan (TW$)",
    "TZS" to "TZS - Tanzania (/=)",
    "UAH" to "UAH - Ukraine (₴)",
    "UGX" to "UGX - Uganda (USh)",
    "USD" to "USD - USA (US$)",
    "UYU" to "UYU - Uruguay (U$)",
    "UZS" to "UZS - Uzbekistan (UZS)",
    "VED" to "VED - Venezuela (Bs.D)",
    "VES" to "VES - Venezuela (Bs.S)",
    "VND" to "VND - Vietnam (đ)",
    "XAF" to "XAF - Central Africa (FCFA)",
    "XCD" to "XCD - Eastern Caribbean (XCD)",
    "XOF" to "XOF - West Africa (CFA)",
    "XPF" to "XPF - CFP franc (F)",
    "YER" to "YER - Yemen (﷼)",
    "ZAR" to "ZAR - South Africa (R)",
    "ZMW" to "ZMW - Zambia (K)",
)

/** Nhãn hiển thị của [CURRENCIES] — tính 1 lần ở top-level thay vì .map lại mỗi lần GeneralSettingsScreen
 * recompose (dialog "currency_list" có ~115 item, .map lại mỗi recomposition từng gây giật khi cuộn). */
private val CURRENCY_LABELS: List<String> = CURRENCIES.map { it.second }

private fun currencyLabel(code: String): String = CURRENCIES.firstOrNull { it.first == code }?.second ?: code

private fun onOffLabel(on: Boolean) = if (on) "ON" else "OFF"

/** Cài đặt chung (docs #7) — nhóm Thể loại/Lặp lại, Cài đặt, Nhập liệu & Giao diện, Khác.
 * Toàn bộ giá trị dưới đây đọc/ghi qua [GeneralSettingsViewModel] -> [com.camera.qrscanner.barcode.data.repository.SettingsRepository]
 * (DataStore), sống sót qua restart app — không còn remember-only state (docs/screenshot: setting_screen.jpg + popup con). */
@Composable
fun GeneralSettingsScreen(
    onBack: () -> Unit,
    onOpenPasscode: () -> Unit = {},
    onOpenCategoryList: (TxType) -> Unit = {},
    viewModel: GeneralSettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var dialogFor by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.mm_gs_title), onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SectionLabel(stringResource(R.string.mm_gs_group_category))
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_income_category),
                onClick = { onOpenCategoryList(TxType.INCOME) },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_expense_category),
                onClick = { onOpenCategoryList(TxType.EXPENSE) },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_subcategory),
                sub = onOffLabel(state.subcategoryEnabled),
                onClick = { dialogFor = "subcategory" },
            )
            SettingsMenuRow(title = stringResource(R.string.mm_gs_budget))
            SettingsMenuRow(title = stringResource(R.string.mm_gs_repeat))

            SectionLabel(stringResource(R.string.mm_gs_group_general))
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_currency),
                sub = currencyLabel(state.currencyCode),
                onClick = { dialogFor = "currency_detail" },
            )
            SettingsMenuRow(title = stringResource(R.string.mm_gs_exchange_rate))
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_start_screen),
                sub = state.startScreen,
                onClick = { dialogFor = "start_screen" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_month_cycle),
                sub = "${state.monthCycleStartDay}",
                onClick = { dialogFor = "month_cycle" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_week_start),
                sub = state.weekStart,
                onClick = { dialogFor = "week_start" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_scroll),
                sub = onOffLabel(state.rolloverEnabled),
                onClick = { dialogFor = "rollover" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_gesture),
                sub = state.swipeGesture,
                onClick = { dialogFor = "swipe_gesture" },
            )

            SectionLabel(stringResource(R.string.mm_gs_group_input))
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_color),
                sub = state.colorThemeSet,
                onClick = { dialogFor = "color" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_input_time),
                sub = state.inputTimeOrder,
                onClick = { dialogFor = "input_time" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_memo_display),
                sub = onOffLabel(state.memoDisplayEnabled),
                onClick = { dialogFor = "memo_display" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_autocomplete),
                sub = onOffLabel(state.autocompleteEnabled),
                onClick = { dialogFor = "autocomplete" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_input_order),
                sub = state.inputOrder,
                onClick = { dialogFor = "input_order" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_memo_button),
                sub = onOffLabel(state.memoButtonEnabled),
                onClick = { dialogFor = "memo_button" },
            )

            SectionLabel(stringResource(R.string.mm_gs_group_other))
            SettingsMenuRow(title = stringResource(R.string.mm_gs_password), onClick = onOpenPasscode)
            SettingsMenuRow(title = stringResource(R.string.mm_gs_alarm))
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_quick_add),
                sub = onOffLabel(state.quickAddEnabled),
                onClick = { dialogFor = "quick_add" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_style),
                sub = state.appStyle,
                onClick = { dialogFor = "style" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_widget),
                onClick = { dialogFor = "widget" },
            )
            SettingsMenuRow(
                title = stringResource(R.string.mm_gs_language),
                onClick = {
                    (context as? androidx.fragment.app.FragmentActivity)?.let {
                        com.brian.base_application.language.LanguageActivity.start(it, MainActivity::class.java)
                    }
                },
            )
        }
    }

    when (dialogFor) {
        "subcategory" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_subcategory),
            options = ON_OFF,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setSubcategoryEnabled(it == "ON"); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "start_screen" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_start_screen),
            options = START_SCREENS,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setStartScreen(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "week_start" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_week_start),
            options = WEEK_STARTS,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setWeekStart(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "rollover" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_scroll),
            options = ON_OFF,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setRolloverEnabled(it == "ON"); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "swipe_gesture" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_gesture),
            options = SWIPE_GESTURES,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setSwipeGesture(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "color" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_color),
            options = COLOR_THEME_SETS,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setColorThemeSet(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "input_time" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_input_time),
            options = INPUT_TIME_ORDERS,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setInputTimeOrder(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "memo_display" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_memo_display),
            options = ON_OFF,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setMemoDisplayEnabled(it == "ON"); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "autocomplete" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_autocomplete),
            options = ON_OFF,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setAutocompleteEnabled(it == "ON"); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "input_order" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_input_order),
            options = INPUT_ORDERS,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setInputOrder(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "memo_button" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_memo_button),
            options = ON_OFF,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setMemoButtonEnabled(it == "ON"); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "quick_add" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_quick_add),
            options = ON_OFF,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setQuickAddEnabled(it == "ON"); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "style" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_style),
            options = APP_STYLES,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { viewModel.setAppStyle(it); dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "currency_list" -> SingleChoiceDialog(
            title = stringResource(R.string.mm_gs_currency),
            options = CURRENCY_LABELS,
            cancelLabel = stringResource(R.string.mm_tx_cancel),
            onSelect = { label ->
                val code = CURRENCIES.firstOrNull { it.second == label }?.first ?: state.currencyCode
                viewModel.setCurrencyCode(code)
                dialogFor = "currency_detail"
            },
            onDismiss = { dialogFor = "currency_detail" },
        )
        "currency_detail" -> CurrencyDetailDialog(
            state = state,
            onChangeCurrency = { dialogFor = "currency_list" },
            onCycleUnitPosition = {
                val next = CURRENCY_UNIT_POSITIONS[(CURRENCY_UNIT_POSITIONS.indexOf(state.currencyUnitPosition) + 1) % CURRENCY_UNIT_POSITIONS.size]
                viewModel.setCurrencyUnitPosition(next)
            },
            onCycleDecimalSeparator = {
                val next = CURRENCY_DECIMAL_SEPARATORS[(CURRENCY_DECIMAL_SEPARATORS.indexOf(state.currencyDecimalSeparator) + 1) % CURRENCY_DECIMAL_SEPARATORS.size]
                viewModel.setCurrencyDecimalSeparator(next)
            },
            onSave = { dialogFor = null },
            onDismiss = { dialogFor = null },
        )
        "month_cycle" -> MonthCycleDialog(
            state = state,
            onSave = { day, weekendRule ->
                viewModel.setMonthCycleStartDay(day)
                viewModel.setMonthCycleWeekendRule(weekendRule)
                dialogFor = null
            },
            onDismiss = { dialogFor = null },
        )
        "widget" -> WidgetSettingsDialog(
            state = state,
            onThemeSelected = { viewModel.setWidgetBgTheme(it) },
            onOpacityChanged = { viewModel.setWidgetBgOpacityPercent(it) },
            onDismiss = { dialogFor = null },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** docs/screenshot/currency_detail.jpg — tên tiền tệ hiện tại + Vị trí đơn vị/Dấu thập phân (tap để đổi) + Lưu. */
@Composable
private fun CurrencyDetailDialog(
    state: GeneralSettings,
    onChangeCurrency: () -> Unit,
    onCycleUnitPosition: () -> Unit,
    onCycleDecimalSeparator: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.mm_gs_currency))
                TextButton(onClick = onChangeCurrency) { Text("Thay đổi") }
            }
        },
        text = {
            Column {
                Text(currencyLabel(state.currencyCode), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                SettingsMenuRow(
                    title = "Vị trí đơn vị",
                    sub = state.currencyUnitPosition,
                    onClick = onCycleUnitPosition,
                )
                SettingsMenuRow(
                    title = "Dấu thập phân",
                    sub = state.currencyDecimalSeparator,
                    onClick = onCycleDecimalSeparator,
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.mm_tx_cancel)) } },
    )
}

/** docs/screenshot/monthly_cycle.jpg — "Thiết lập chu kỳ tháng": Ngày bắt đầu (1-28) + quy tắc cuối tuần + Lưu. */
@Composable
private fun MonthCycleDialog(
    state: GeneralSettings,
    onSave: (day: Int, weekendRule: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var dayText by remember { mutableStateOf(state.monthCycleStartDay.toString()) }
    var weekendRule by remember { mutableStateOf(state.monthCycleWeekendRule) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mm_gs_month_cycle)) },
        text = {
            Column {
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { input -> dayText = input.filter { it.isDigit() }.take(2) },
                    label = { Text("Ngày bắt đầu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Nếu ngày bắt đầu hàng tháng là cuối tuần,",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MONTH_CYCLE_WEEKEND_RULES.forEach { rule ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = weekendRule == rule, onClick = { weekendRule = rule })
                        Text(rule, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val day = dayText.toIntOrNull()?.coerceIn(1, 28) ?: 1
                onSave(day, weekendRule)
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.mm_tx_cancel)) } },
    )
}

/** docs/screenshot/widget_settings.jpg — chỉ persist Màu nền + Độ mờ nền, không render widget thật. */
@Composable
private fun WidgetSettingsDialog(
    state: GeneralSettings,
    onThemeSelected: (String) -> Unit,
    onOpacityChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mm_gs_widget)) },
        text = {
            Column {
                Text("Màu nền", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                APP_STYLES.forEach { theme ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = state.widgetBgTheme == theme, onClick = { onThemeSelected(theme) })
                        Text(theme, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Độ mờ nền", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${state.widgetBgOpacityPercent}%", modifier = Modifier.width(48.dp))
                    Slider(
                        value = state.widgetBgOpacityPercent.toFloat(),
                        onValueChange = { onOpacityChanged(it.toInt()) },
                        valueRange = 0f..100f,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Xong") } },
    )
}
