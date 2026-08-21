package com.camera.qrscanner.barcode.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camera.qrscanner.barcode.ui.more.PasscodeMode
import com.camera.qrscanner.barcode.ui.more.PasscodeScreen
import com.camera.qrscanner.barcode.ui.nav.AppNav
import com.camera.qrscanner.barcode.ui.nav.Dest

/**
 * Điểm vào UI: chọn Intro (onboarding) hay Home theo chính sách số-lần-mở + nguồn cài
 * (xem [AppViewModel]). SDK lo Splash→Language→IAP trước khi mở Activity này.
 *
 * Gate PIN (docs #9 Passcode Lock): nếu đang BẬT khoá mật khẩu, bắt buộc nhập đúng PIN trước khi
 * mount [AppNav] — `pinVerified` chỉ tồn tại trong composition hiện tại nên mỗi cold-start (process
 * mới) đều bị hỏi lại, đúng quy tắc "không giữ back-stack Passcode Auth" ở docs luồng mục 3.1.
 */
@Composable
fun AppRoot() {
    val vm: AppViewModel = hiltViewModel()
    val startDestination by vm.startDestination.collectAsStateWithLifecycle()
    val pinEnabled by vm.pinEnabled.collectAsStateWithLifecycle()
    var pinVerified by remember { mutableStateOf(false) }

    when {
        startDestination == null || pinEnabled == null ->
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) // đang tính gate
        pinEnabled == true && !pinVerified ->
            PasscodeScreen(mode = PasscodeMode.AUTH, onDone = { pinVerified = true })
        else -> AppNav(startDestination = startDestination?: Dest.DAILY)
    }
}
