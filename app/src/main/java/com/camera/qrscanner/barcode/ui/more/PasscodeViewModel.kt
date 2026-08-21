package com.camera.qrscanner.barcode.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Hậu thuẫn [PasscodeScreen] — đọc/ghi PIN thật qua DataStore (docs #9 Passcode Lock). */
@HiltViewModel
class PasscodeViewModel @Inject constructor(
    private val repo: SettingsRepository,
) : ViewModel() {

    fun verify(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(repo.currentPin() == pin) }
    }

    fun save(pin: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            repo.setPin(pin)
            onSaved()
        }
    }
}
