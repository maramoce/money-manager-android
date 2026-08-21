package com.camera.qrscanner.barcode.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.camera.qrscanner.barcode.BuildConfig
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.common.SettingsMenuRow

/** Thông tin ứng dụng (docs #12) — thông tin nhà phát triển, bản quyền, liên kết pháp lý. */
@Composable
fun AboutInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.mm_ai_title), onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(stringResource(R.string.mm_ai_developer), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.mm_ai_email),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.mm_ai_website),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsMenuRow(title = stringResource(R.string.mm_ai_feedback), onClick = { sendFeedbackEmail(context) })
            SettingsMenuRow(title = stringResource(R.string.mm_ai_check_update))
            SettingsMenuRow(title = stringResource(R.string.mm_ai_stock))
            SettingsMenuRow(title = stringResource(R.string.mm_ai_wrong_translation))
            SettingsMenuRow(title = stringResource(R.string.mm_ai_rate_review))
            SettingsMenuRow(title = stringResource(R.string.mm_ai_privacy))
            SettingsMenuRow(title = stringResource(R.string.mm_ai_oss_license))

            Text(
                "${stringResource(R.string.mm_ai_thanks_title)}\nVietnamese: Money Manager community",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(24.dp),
            )
            Text(
                "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            )
        }
    }
}
