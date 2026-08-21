package com.camera.qrscanner.barcode.data.notification

import java.text.Normalizer

/**
 * Parse thông báo "biến động số dư" từ app MB Bank (docs: tính năng theo dõi nợ Phần 2).
 *

 *
 * Cố tình KHÔNG cố tách riêng "tên người chuyển" ra khỏi phần ND — nội dung ND thay đổi hình dạng
 * tuỳ kênh chuyển (qua MoMo, chuyển khoản thường, ATM...) nên tách cứng dễ vỡ. Thay vào đó trả về
 * toàn bộ ND đã chuẩn hoá, để bên gọi match kiểu "contains" tên nợ trong đó — bền hơn khi format đổi.
 */
object BankNotificationParser {

    const val MB_BANK_PACKAGE = "com.mbmobile"

    data class ParsedIncomingTransfer(val amount: Long, val contentNormalized: String)

    private val amountRegex = Regex("""GD:\s*([+-])\s*([\d.,]+)\s*VND""", RegexOption.IGNORE_CASE)
    private val contentRegex = Regex("""ND:\s*(.+)$""", RegexOption.IGNORE_CASE)

    /**
     * Trả về null nếu: không parse được số tiền, HOẶC là giao dịch tiền RA (dấu "-") —
     * chỉ quan tâm tiền vào, không xử lý biến động trừ tiền.
     */
    fun parse(notificationText: String): ParsedIncomingTransfer? {
        val amountMatch = amountRegex.find(notificationText) ?: return null
        if (amountMatch.groupValues[1] != "+") return null

        val amount = amountMatch.groupValues[2]
            .replace(".", "")
            .replace(",", "")
            .toLongOrNull() ?: return null

        val rawContent = contentRegex.find(notificationText)?.groupValues?.get(1) ?: notificationText
        return ParsedIncomingTransfer(amount = amount, contentNormalized = normalize(rawContent))
    }

    /** Bỏ dấu tiếng Việt + viết hoa — cùng chuẩn với [com.camera.qrscanner.barcode.data.model.DebtParser.normalizeName]. */
    private fun normalize(s: String): String {
        val nfd = Normalizer.normalize(s, Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{Mn}+"), "").uppercase()
    }
}