package com.camera.qrscanner.barcode.ui.more

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.common.ManualCheckForAppUpdate
import com.camera.qrscanner.barcode.ui.common.SettingsMenuRow
import com.google.android.play.core.review.ReviewManagerFactory

/** "Thông tin phản hồi" (docs COMMON_ACTIONS.md) — 4 hành động: Email, Kiểm tra cập nhật (thủ công,
 * khác với auto-check ở Home), Chia sẻ, Đánh giá. Mở từ AboutInfoScreen. */
@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    // 0 = chưa bấm lần nào (không tự check khi vào màn) — mỗi lần bấm "Kiểm tra cập nhật" tăng số này
    // lên để kích hoạt lại LaunchedEffect trong ManualCheckForAppUpdate (tách biệt Home auto-check).
    var updateCheckTrigger by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.mm_ai_feedback), onBack = onBack)

        SettingsMenuRow(title = "Email", onClick = { sendFeedbackEmail(context) })
        SettingsMenuRow(
            title = stringResource(R.string.mm_ai_check_update),
            onClick = { updateCheckTrigger++ },
        )
        SettingsMenuRow(title = "Chia sẻ", onClick = { shareApp(context) })
        SettingsMenuRow(title = "Đánh giá", onClick = { rateApp(context) })
    }

    ManualCheckForAppUpdate(
        checkTrigger = updateCheckTrigger,
        onNoUpdateAvailable = {
            Toast.makeText(context, "Bạn đang dùng phiên bản mới nhất", Toast.LENGTH_SHORT).show()
        },
    )
}

/** COMMON_ACTIONS.md mục 5 — chia sẻ app: tên app + lời mời ngắn (reuse R.string.share_message có
 * sẵn) + link Play Store, wrap trong Intent.createChooser. */
private fun shareApp(context: android.content.Context) {
    val message = "${context.getString(R.string.app_name)}\n" +
        "${context.getString(R.string.share_message)}\n" +
        "https://play.google.com/store/apps/details?id=${context.packageName}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}

/** COMMON_ACTIONS.md mục 4 — In-App Review: thành công thì launchReviewFlow ngay tại Activity hiện
 * tại; thất bại (không có Activity, hoặc GMS lỗi) thì fallback mở trang app trên Play Store. */
private fun rateApp(context: android.content.Context) {
    val reviewManager = ReviewManagerFactory.create(context)
    val activity = context as? Activity
    reviewManager.requestReviewFlow().addOnCompleteListener { task ->
        if (task.isSuccessful && activity != null) {
            reviewManager.launchReviewFlow(activity, task.result)
        } else {
            openPlayStoreForRating(context)
        }
    }
}

private fun openPlayStoreForRating(context: android.content.Context) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")))
    }.onFailure {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")),
        )
    }
}
