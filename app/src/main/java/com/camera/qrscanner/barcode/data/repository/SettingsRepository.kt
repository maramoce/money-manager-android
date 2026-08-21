package com.camera.qrscanner.barcode.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Toàn bộ giá trị đọc bằng [SettingsRepository.generalSettings] cho [ui.more.GeneralSettingsScreen]
 * (docs/screenshot: setting_screen.jpg + các popup con) — default khớp giá trị "đã chọn" trong ảnh mẫu. */
data class GeneralSettings(
    val subcategoryEnabled: Boolean = false,
    val autocompleteEnabled: Boolean = true,
    val memoDisplayEnabled: Boolean = false,
    val memoButtonEnabled: Boolean = false,
    val rolloverEnabled: Boolean = false,
    val quickAddEnabled: Boolean = false,
    val widgetBgOpacityPercent: Int = 100,
    val monthCycleStartDay: Int = 1,
    val currencyCode: String = "VND",
    val currencyUnitPosition: String = "Trở lại",
    val currencyDecimalSeparator: String = "không ai",
    val startScreen: String = "Hàng ngày",
    val weekStart: String = "Chủ nhật",
    val colorThemeSet: String = "Set. A",
    val inputTimeOrder: String = "Chỉ đầu vào, Giảm dần",
    val inputOrder: String = "từ số tiền",
    val swipeGesture: String = "Thay đổi ngày",
    val appStyle: String = "Chế độ hệ thống",
    val widgetBgTheme: String = "Chế độ hệ thống",
    val monthCycleWeekendRule: String = "Không thay đổi",
)

/**
 * Cấu hình core dùng chung (gate mở app Intro/Home) — lưu bằng DataStore. Toggle tính năng riêng của
 * app (vibrate/auto-copy/...) khai thêm ở đây khi build tính năng thật, không phải phần khung sườn.
 *
 * `PIN_ENABLED`/`PIN_CODE` là tính năng thật của Money Manager (docs #9 Passcode Lock), không phải
 * mock — được gate ở [com.camera.qrscanner.barcode.ui.AppRoot] trước khi vào [ui.nav.AppNav].
 */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val APP_OPEN_COUNT = intPreferencesKey("app_open_count")   // goToHomeNumber
        val ADS_CAMPAIGN = intPreferencesKey("ads_campaign")       // -1 chưa biết, 0 organic, 1 ads
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")

        // Cài đặt chung (docs/screenshot: setting_screen.jpg + các popup con) — GeneralSettingsScreen.
        val GS_SUBCATEGORY_ENABLED = booleanPreferencesKey("gs_subcategory_enabled")
        val GS_AUTOCOMPLETE_ENABLED = booleanPreferencesKey("gs_autocomplete_enabled")
        val GS_MEMO_DISPLAY_ENABLED = booleanPreferencesKey("gs_memo_display_enabled")
        val GS_MEMO_BUTTON_ENABLED = booleanPreferencesKey("gs_memo_button_enabled")
        val GS_ROLLOVER_ENABLED = booleanPreferencesKey("gs_rollover_enabled")
        val GS_QUICK_ADD_ENABLED = booleanPreferencesKey("gs_quick_add_enabled")
        val GS_WIDGET_BG_OPACITY = intPreferencesKey("gs_widget_bg_opacity")
        val GS_MONTH_CYCLE_START_DAY = intPreferencesKey("gs_month_cycle_start_day")
        val GS_CURRENCY_CODE = stringPreferencesKey("gs_currency_code")
        val GS_CURRENCY_UNIT_POSITION = stringPreferencesKey("gs_currency_unit_position")
        val GS_CURRENCY_DECIMAL_SEPARATOR = stringPreferencesKey("gs_currency_decimal_separator")
        val GS_START_SCREEN = stringPreferencesKey("gs_start_screen")
        val GS_WEEK_START = stringPreferencesKey("gs_week_start")
        val GS_COLOR_THEME_SET = stringPreferencesKey("gs_color_theme_set")
        val GS_INPUT_TIME_ORDER = stringPreferencesKey("gs_input_time_order")
        val GS_INPUT_ORDER = stringPreferencesKey("gs_input_order")
        val GS_SWIPE_GESTURE = stringPreferencesKey("gs_swipe_gesture")
        val GS_APP_STYLE = stringPreferencesKey("gs_app_style")
        val GS_WIDGET_BG_THEME = stringPreferencesKey("gs_widget_bg_theme")
        val GS_MONTH_CYCLE_WEEKEND_RULE = stringPreferencesKey("gs_month_cycle_weekend_rule")
    }

    private val defaults = GeneralSettings()

    /** Đọc phản ứng toàn bộ Cài đặt chung — dùng bởi [ui.more.GeneralSettingsViewModel]. */
    val generalSettings: Flow<GeneralSettings> = dataStore.data.map { p ->
        GeneralSettings(
            subcategoryEnabled = p[Keys.GS_SUBCATEGORY_ENABLED] ?: defaults.subcategoryEnabled,
            autocompleteEnabled = p[Keys.GS_AUTOCOMPLETE_ENABLED] ?: defaults.autocompleteEnabled,
            memoDisplayEnabled = p[Keys.GS_MEMO_DISPLAY_ENABLED] ?: defaults.memoDisplayEnabled,
            memoButtonEnabled = p[Keys.GS_MEMO_BUTTON_ENABLED] ?: defaults.memoButtonEnabled,
            rolloverEnabled = p[Keys.GS_ROLLOVER_ENABLED] ?: defaults.rolloverEnabled,
            quickAddEnabled = p[Keys.GS_QUICK_ADD_ENABLED] ?: defaults.quickAddEnabled,
            widgetBgOpacityPercent = p[Keys.GS_WIDGET_BG_OPACITY] ?: defaults.widgetBgOpacityPercent,
            monthCycleStartDay = p[Keys.GS_MONTH_CYCLE_START_DAY] ?: defaults.monthCycleStartDay,
            currencyCode = p[Keys.GS_CURRENCY_CODE] ?: defaults.currencyCode,
            currencyUnitPosition = p[Keys.GS_CURRENCY_UNIT_POSITION] ?: defaults.currencyUnitPosition,
            currencyDecimalSeparator = p[Keys.GS_CURRENCY_DECIMAL_SEPARATOR] ?: defaults.currencyDecimalSeparator,
            startScreen = p[Keys.GS_START_SCREEN] ?: defaults.startScreen,
            weekStart = p[Keys.GS_WEEK_START] ?: defaults.weekStart,
            colorThemeSet = p[Keys.GS_COLOR_THEME_SET] ?: defaults.colorThemeSet,
            inputTimeOrder = p[Keys.GS_INPUT_TIME_ORDER] ?: defaults.inputTimeOrder,
            inputOrder = p[Keys.GS_INPUT_ORDER] ?: defaults.inputOrder,
            swipeGesture = p[Keys.GS_SWIPE_GESTURE] ?: defaults.swipeGesture,
            appStyle = p[Keys.GS_APP_STYLE] ?: defaults.appStyle,
            widgetBgTheme = p[Keys.GS_WIDGET_BG_THEME] ?: defaults.widgetBgTheme,
            monthCycleWeekendRule = p[Keys.GS_MONTH_CYCLE_WEEKEND_RULE] ?: defaults.monthCycleWeekendRule,
        )
    }

    suspend fun setSubcategoryEnabled(value: Boolean) = edit { it[Keys.GS_SUBCATEGORY_ENABLED] = value }
    suspend fun setAutocompleteEnabled(value: Boolean) = edit { it[Keys.GS_AUTOCOMPLETE_ENABLED] = value }
    suspend fun setMemoDisplayEnabled(value: Boolean) = edit { it[Keys.GS_MEMO_DISPLAY_ENABLED] = value }
    suspend fun setMemoButtonEnabled(value: Boolean) = edit { it[Keys.GS_MEMO_BUTTON_ENABLED] = value }
    suspend fun setRolloverEnabled(value: Boolean) = edit { it[Keys.GS_ROLLOVER_ENABLED] = value }
    suspend fun setQuickAddEnabled(value: Boolean) = edit { it[Keys.GS_QUICK_ADD_ENABLED] = value }
    suspend fun setWidgetBgOpacityPercent(value: Int) = edit { it[Keys.GS_WIDGET_BG_OPACITY] = value }
    suspend fun setMonthCycleStartDay(value: Int) = edit { it[Keys.GS_MONTH_CYCLE_START_DAY] = value }
    suspend fun setCurrencyCode(value: String) = edit { it[Keys.GS_CURRENCY_CODE] = value }
    suspend fun setCurrencyUnitPosition(value: String) = edit { it[Keys.GS_CURRENCY_UNIT_POSITION] = value }
    suspend fun setCurrencyDecimalSeparator(value: String) = edit { it[Keys.GS_CURRENCY_DECIMAL_SEPARATOR] = value }
    suspend fun setStartScreen(value: String) = edit { it[Keys.GS_START_SCREEN] = value }
    suspend fun setWeekStart(value: String) = edit { it[Keys.GS_WEEK_START] = value }
    suspend fun setColorThemeSet(value: String) = edit { it[Keys.GS_COLOR_THEME_SET] = value }
    suspend fun setInputTimeOrder(value: String) = edit { it[Keys.GS_INPUT_TIME_ORDER] = value }
    suspend fun setInputOrder(value: String) = edit { it[Keys.GS_INPUT_ORDER] = value }
    suspend fun setSwipeGesture(value: String) = edit { it[Keys.GS_SWIPE_GESTURE] = value }
    suspend fun setAppStyle(value: String) = edit { it[Keys.GS_APP_STYLE] = value }
    suspend fun setWidgetBgTheme(value: String) = edit { it[Keys.GS_WIDGET_BG_THEME] = value }
    suspend fun setMonthCycleWeekendRule(value: String) = edit { it[Keys.GS_MONTH_CYCLE_WEEKEND_RULE] = value }

    /** Tăng số lần mở app (goToHomeNumber) và trả về giá trị mới. Bắt đầu từ 1 ở lần mở đầu. */
    suspend fun incrementAppOpen(): Int {
        var newVal = 1
        dataStore.edit { p ->
            newVal = (p[Keys.APP_OPEN_COUNT] ?: 0) + 1
            p[Keys.APP_OPEN_COUNT] = newVal
        }
        return newVal
    }

    /** Cache kết quả ads/organic (install referrer không đổi) — null nếu chưa xác định. */
    suspend fun cachedAdsCampaign(): Boolean? {
        val v = dataStore.data.first()[Keys.ADS_CAMPAIGN] ?: -1
        return if (v < 0) null else v == 1
    }

    suspend fun setAdsCampaign(value: Boolean) = edit { it[Keys.ADS_CAMPAIGN] = if (value) 1 else 0 }

    suspend fun isPinEnabled(): Boolean = dataStore.data.first()[Keys.PIN_ENABLED] ?: false

    suspend fun currentPin(): String? = dataStore.data.first()[Keys.PIN_CODE]

    suspend fun setPin(code: String) = edit {
        it[Keys.PIN_CODE] = code
        it[Keys.PIN_ENABLED] = true
    }

    suspend fun clearPin() = edit {
        it.remove(Keys.PIN_CODE)
        it[Keys.PIN_ENABLED] = false
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }
}
