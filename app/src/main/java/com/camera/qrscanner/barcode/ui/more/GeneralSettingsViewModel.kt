package com.camera.qrscanner.barcode.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.repository.GeneralSettings
import com.camera.qrscanner.barcode.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Hậu thuẫn [GeneralSettingsScreen] — đọc/ghi thật qua [SettingsRepository] (DataStore), sống sót qua restart. */
@HiltViewModel
class GeneralSettingsViewModel @Inject constructor(
    private val repo: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<GeneralSettings> = repo.generalSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GeneralSettings(),
    )

    fun setSubcategoryEnabled(value: Boolean) = launch { repo.setSubcategoryEnabled(value) }
    fun setAutocompleteEnabled(value: Boolean) = launch { repo.setAutocompleteEnabled(value) }
    fun setMemoDisplayEnabled(value: Boolean) = launch { repo.setMemoDisplayEnabled(value) }
    fun setMemoButtonEnabled(value: Boolean) = launch { repo.setMemoButtonEnabled(value) }
    fun setRolloverEnabled(value: Boolean) = launch { repo.setRolloverEnabled(value) }
    fun setQuickAddEnabled(value: Boolean) = launch { repo.setQuickAddEnabled(value) }
    fun setWidgetBgOpacityPercent(value: Int) = launch { repo.setWidgetBgOpacityPercent(value) }
    fun setMonthCycleStartDay(value: Int) = launch { repo.setMonthCycleStartDay(value) }
    fun setCurrencyCode(value: String) = launch { repo.setCurrencyCode(value) }
    fun setCurrencyUnitPosition(value: String) = launch { repo.setCurrencyUnitPosition(value) }
    fun setCurrencyDecimalSeparator(value: String) = launch { repo.setCurrencyDecimalSeparator(value) }
    fun setStartScreen(value: String) = launch { repo.setStartScreen(value) }
    fun setWeekStart(value: String) = launch { repo.setWeekStart(value) }
    fun setColorThemeSet(value: String) = launch { repo.setColorThemeSet(value) }
    fun setInputTimeOrder(value: String) = launch { repo.setInputTimeOrder(value) }
    fun setInputOrder(value: String) = launch { repo.setInputOrder(value) }
    fun setSwipeGesture(value: String) = launch { repo.setSwipeGesture(value) }
    fun setAppStyle(value: String) = launch { repo.setAppStyle(value) }
    fun setWidgetBgTheme(value: String) = launch { repo.setWidgetBgTheme(value) }
    fun setMonthCycleWeekendRule(value: String) = launch { repo.setMonthCycleWeekendRule(value) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
