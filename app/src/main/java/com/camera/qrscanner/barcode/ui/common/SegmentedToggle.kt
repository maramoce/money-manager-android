package com.camera.qrscanner.barcode.ui.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.camera.qrscanner.barcode.ui.theme.OnPrimary

/** Toggle 2 lựa chọn dạng viên thuốc — dùng cho Chi tiêu/Thu nhập ở Add/Edit tx và Stats tab. */
@Composable
fun SegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    leftColor: Color,
    rightColor: Color,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier) {
        ToggleSegment(leftLabel, isLeftSelected, leftColor, Modifier.weight(1f), onSelectLeft)
        Spacer(Modifier.width(12.dp))
        ToggleSegment(rightLabel, !isLeftSelected, rightColor, Modifier.weight(1f), onSelectRight)
    }
}

@Composable
private fun ToggleSegment(label: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) OnPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = modifier.height(44.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
