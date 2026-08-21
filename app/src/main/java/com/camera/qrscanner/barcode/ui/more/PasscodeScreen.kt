package com.camera.qrscanner.barcode.ui.more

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.R
import kotlinx.coroutines.delay

enum class PasscodeMode { SETUP, AUTH }

private enum class Stage { ENTER, CONFIRM }

/**
 * Khoá mật khẩu PIN 4 số (docs #9) — dùng chung 2 mục đích: Setup (từ Cài đặt chung/"Mật khẩu" ở Hơn)
 * và Auth (gate ở [com.camera.qrscanner.barcode.ui.AppRoot] khi PIN đang bật, mỗi cold-start).
 */
@Composable
fun PasscodeScreen(
    mode: PasscodeMode,
    onDone: () -> Unit,
    vm: PasscodeViewModel = hiltViewModel(),
) {
    var stage by remember { mutableStateOf(Stage.ENTER) }
    var firstPin by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val title = if (mode == PasscodeMode.AUTH) {
        stringResource(R.string.mm_pc_title_auth)
    } else {
        stringResource(R.string.mm_pc_title_setup)
    }
    val subtitle = when {
        mode == PasscodeMode.AUTH -> stringResource(R.string.mm_pc_enter)
        stage == Stage.ENTER -> stringResource(R.string.mm_pc_enter_new)
        else -> stringResource(R.string.mm_pc_enter_confirm)
    }

    LaunchedEffect(pin) {
        if (pin.length < 4) return@LaunchedEffect
        when (mode) {
            PasscodeMode.AUTH -> vm.verify(pin) { ok ->
                if (ok) {
                    onDone()
                } else {
                    error = "wrong"
                }
            }
            PasscodeMode.SETUP -> when (stage) {
                Stage.ENTER -> {
                    firstPin = pin
                    stage = Stage.CONFIRM
                    pin = ""
                }
                Stage.CONFIRM -> if (pin == firstPin) {
                    vm.save(pin, onDone)
                } else {
                    error = "mismatch"
                }
            }
        }
    }

    // Reset sau khi báo lỗi sai/không khớp — xoá PIN vừa nhập để người dùng nhập lại (docs §9.4).
    LaunchedEffect(pin.length, error) {
        if (error != null && pin.length == 4) {
            delay(500)
            pin = ""
            if (error == "mismatch") {
                stage = Stage.ENTER
                firstPin = ""
            }
            error = null
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(24.dp))
        Icon(
            Icons.Filled.Savings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            if (error == "wrong") stringResource(R.string.mm_pc_wrong)
            else if (error == "mismatch") stringResource(R.string.mm_pc_mismatch)
            else subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .size(16.dp)
                        .background(
                            if (i < pin.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            CircleShape,
                        ),
                )
            }
        }
        Spacer(Modifier.height(40.dp))

        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")
        Column(Modifier.fillMaxWidth().padding(horizontal = 48.dp)) {
            for (row in keys.chunked(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (key in row) {
                        Box(
                            Modifier
                                .size(64.dp)
                                .padding(8.dp)
                                .clickable(enabled = key.isNotEmpty()) {
                                    when (key) {
                                        "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        else -> if (pin.length < 4) pin += key
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                key == "⌫" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "xoá", tint = MaterialTheme.colorScheme.onBackground)
                                key.isNotEmpty() -> Text(key, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            }
        }
    }
}
