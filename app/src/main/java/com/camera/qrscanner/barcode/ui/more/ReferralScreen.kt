package com.camera.qrscanner.barcode.ui.more

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.ui.common.AppTopBar
import com.camera.qrscanner.barcode.ui.theme.PremiumGold

private const val REFERRAL_CODE = "54C0112BDF"

/** Giới thiệu bạn bè & Đổi điểm (docs #14) — điểm tích luỹ, mã giới thiệu, đổi điểm lấy tính năng. */
@Composable
fun ReferralScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var points by remember { mutableIntStateOf(0) }
    var showCodeDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = stringResource(R.string.mm_ref_title),
            onBack = onBack,
            actions = {
                TextButton(onClick = { showCodeDialog = true }) {
                    Text(stringResource(R.string.mm_ref_code_reg), color = MaterialTheme.colorScheme.primary)
                }
            },
        )

        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "$points ${stringResource(R.string.mm_ref_points_suffix)}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.mm_ref_code_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(REFERRAL_CODE, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { points += 1 }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(stringResource(R.string.mm_ref_add_info))
                }
                Button(
                    onClick = { shareReferralCode(context, REFERRAL_CODE) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text(stringResource(R.string.mm_ref_share), color = MaterialTheme.colorScheme.onPrimary)
                }
            }

            Text(
                stringResource(R.string.mm_ref_redeem_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            )
            RedeemRow(stringResource(R.string.mm_ref_redeem_websync), requiredPoints = 1, points = points, onRedeem = { points -= 1 })
            RedeemRow(stringResource(R.string.mm_ref_redeem_unlimited_accounts), requiredPoints = 1, points = points, onRedeem = { points -= 1 })
        }
    }

    if (showCodeDialog) {
        AlertDialog(
            onDismissRequest = { showCodeDialog = false },
            title = { Text(stringResource(R.string.mm_ref_enter_code_dialog_title)) },
            text = { Text(stringResource(R.string.mm_ref_enter_code_hint)) },
            confirmButton = { TextButton(onClick = { showCodeDialog = false }) { Text(stringResource(R.string.mm_tx_save)) } },
            dismissButton = { TextButton(onClick = { showCodeDialog = false }) { Text(stringResource(R.string.mm_tx_cancel)) } },
        )
    }
}

@Composable
private fun RedeemRow(label: String, requiredPoints: Int, points: Int, onRedeem: () -> Unit) {
    val unlocked = points >= requiredPoints
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (unlocked) {
            TextButton(onClick = onRedeem) { Text(stringResource(R.string.mm_tx_save), color = MaterialTheme.colorScheme.primary) }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = PremiumGold, modifier = Modifier.padding(end = 4.dp))
                Text(
                    stringResource(R.string.mm_ref_require_point, requiredPoints),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun shareReferralCode(context: android.content.Context, code: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "$code\nhttps://play.google.com/store/apps/details?id=${context.packageName}")
    }
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}
