package com.camera.qrscanner.barcode.ui.common

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/**
 * Text tự co cỡ chữ khi bị tràn ngang — KHÔNG bao giờ cắt "…", số phải luôn hiển thị đầy đủ,
 * chỉ co nhỏ chữ lại cho vừa (dùng cho Thu/Chi/Chênh lệch ở Daily tab §3.2 khi số quá lớn).
 */
@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    minFontSize: Float = 6f,
) {
    val startSize = style.fontSize.value
    var fontSizeSp by remember(text, startSize) { mutableFloatStateOf(startSize) }

    Text(
        text = text,
        color = color,
        maxLines = 1,
        softWrap = false,
        style = style.copy(fontSize = fontSizeSp.sp),
        modifier = modifier,
        onTextLayout = { result ->
            if (result.didOverflowWidth && fontSizeSp > minFontSize) {
                fontSizeSp = (fontSizeSp - 0.5f).coerceAtLeast(minFontSize)
            }
        },
    )
}
