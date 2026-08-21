package com.camera.qrscanner.barcode.ui.common

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.ui.theme.ExpenseRed
import com.camera.qrscanner.barcode.ui.theme.IncomeGreen
import com.camera.qrscanner.barcode.ui.theme.TransferOrange
import java.text.NumberFormat
import java.util.Locale

private val vndFormat: NumberFormat = NumberFormat.getInstance(Locale("vi", "VN"))

/** Format theo docs §7.2: chèn dấu phân cách hàng nghìn, kèm ký hiệu tiền tệ `đ`. */
fun formatVnd(amount: Long): String = "${vndFormat.format(kotlin.math.abs(amount))} đ"

/**
 * Số tiền giao dịch — màu/quy tắc dấu theo docs §7.2: Chi tiêu luôn đỏ kèm `-`, Thu nhập luôn xanh
 * kèm `+`, Chuyển khoản màu cam trung tính (không có dấu).
 */
@Composable
fun AmountText(
    amount: Long,
    type: TxType,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val (sign, color) = when (type) {
        TxType.EXPENSE -> "-" to ExpenseRed
        TxType.INCOME -> "+" to IncomeGreen
        TxType.TRANSFER -> "" to TransferOrange
    }
    Text(text = "$sign${formatVnd(amount)}", color = color, style = style, modifier = modifier)
}

@Composable
fun PlainAmountText(
    amount: Long,
    color: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val formatted = vndFormat.format(amount) + " đ"
    Text(
        text = formatted,
        color = color,
        style = style,
        modifier = modifier,
    )
}
