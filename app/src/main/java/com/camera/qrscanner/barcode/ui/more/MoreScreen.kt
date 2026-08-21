package com.camera.qrscanner.barcode.ui.more

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.camera.qrscanner.barcode.BuildConfig
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.IconGray
import com.camera.qrscanner.barcode.ui.theme.PremiumGold

private data class GridTile(val labelRes: Int, val icon: ImageVector, val onClick: () -> Unit)

/** Tab Hơn / Cài đặt — hub 3x3 (docs #6) dẫn tới các màn con cài đặt/bảo mật/đồng bộ/sao lưu. */
@Composable
fun MoreScreen(
    onOpenGeneralSettings: () -> Unit,
    onOpenAccountConfig: () -> Unit,
    onOpenPasscode: () -> Unit,
    onOpenWebSync: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAboutInfo: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onOpenReferral: () -> Unit,
) {
    val context = LocalContext.current

    val tiles = listOf(
        GridTile(R.string.mm_more_grid_settings, Icons.Filled.Settings, onOpenGeneralSettings),
        GridTile(R.string.mm_more_grid_account, Icons.Filled.AccountBalanceWallet, onOpenAccountConfig),
        GridTile(R.string.mm_more_grid_password, Icons.Filled.Lock, onOpenPasscode),
        GridTile(R.string.mm_more_grid_calcbox, Icons.Filled.Calculate, { openCalcBoxOnPlayStore(context) }),
        GridTile(R.string.mm_more_grid_websync, Icons.Filled.Monitor, onOpenWebSync),
        GridTile(R.string.mm_more_grid_backup, Icons.Filled.CloudUpload, onOpenBackupRestore),
        GridTile(R.string.mm_more_grid_feedback, Icons.Filled.Feedback, { sendFeedbackEmail(context) }),
        GridTile(R.string.mm_more_grid_help, Icons.AutoMirrored.Filled.HelpOutline, onOpenHelpCenter),
        GridTile(R.string.mm_more_grid_about, Icons.Filled.Info, onOpenAboutInfo),
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = stringResource(R.string.mm_more_title),
            actions = {
                Text(
                    "${BuildConfig.VERSION_NAME} AD",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 16.dp),
                )
            },
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(onClick = onOpenReferral),
        ) {
            Text(
                stringResource(R.string.mm_more_referral_banner),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(16.dp),
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        ) {
            items(tiles) { tile ->
                Column(
                    Modifier
                        .clickable(onClick = tile.onClick)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(tile.icon, contentDescription = null, tint = IconGray, modifier = Modifier.size(28.dp))
                    Text(
                        stringResource(tile.labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    com.brian.base_iap.utils.NativeCodecSnowFlakeCortexAI.nativeAiStartIapActivity(context)
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = PremiumGold)
            Text(
                stringResource(R.string.mm_more_remove_ads),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

private fun openCalcBoxOnPlayStore(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.realbyte.calcbox")),
        )
    }
}

internal fun sendFeedbackEmail(context: android.content.Context) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(context.getString(R.string.mm_ai_email)))
        putExtra(Intent.EXTRA_SUBJECT, "${context.getString(R.string.app_name)} feedback")
    }
    runCatching { context.startActivity(intent) }
}
