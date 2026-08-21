package com.camera.qrscanner.barcode.data.model

import java.text.Normalizer

/**
 * Parse cú pháp theo dõi nợ trong ô note: "nợ: Tên, Số tiền; Tên, Số tiền; ...".
 *
 * Chỉ trigger khi note (sau khi trim + chuẩn hoá Unicode NFC) BẮT ĐẦU đúng bằng "nợ:" —
 * cố tình dùng startsWith thay vì contains để không hiện gợi ý/parse nhầm khi note chỉ tình cờ
 * chứa chữ "nợ" ở giữa câu (vd "hôm nay nợ tiền ăn trưa").
 */
object DebtParser {
    private const val PREFIX = "nợ:"

    data class ParsedDebt(val name: String, val amount: Long)

    /** true nếu note đúng cú pháp bắt đầu bằng "nợ:" — dùng để quyết định có hiện gợi ý format hay không. */
    fun isDebtNote(note: String): Boolean =
        Normalizer.normalize(note.trim(), Normalizer.Form.NFC).startsWith(PREFIX, ignoreCase = true)

    /**
     * Bỏ dấu tiếng Việt + viết hoa toàn bộ — dùng để so khớp tên nợ, kể cả sau này với tên
     * (thường không dấu) trong thông báo ngân hàng ở Phần 2.
     */
    fun normalizeName(name: String): String {
        val nfd = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{Mn}+"), "").uppercase()
    }

    /** Trả về danh sách rỗng nếu note không đúng cú pháp "nợ:" hoặc không có mục nào hợp lệ. */
    fun parse(note: String): List<ParsedDebt> {
        if (!isDebtNote(note)) return emptyList()
        val normalized = Normalizer.normalize(note.trim(), Normalizer.Form.NFC)
        val body = normalized.substring(PREFIX.length)
        return body.split(";").mapNotNull { parseEntry(it) }
    }

    private fun parseEntry(entry: String): ParsedDebt? {
        val trimmed = entry.trim()
        if (trimmed.isEmpty()) return null
        // Tách theo dấu phẩy CUỐI CÙNG — phòng trường hợp tên lỡ chứa dấu phẩy.
        val lastComma = trimmed.lastIndexOf(',')
        if (lastComma < 0) return null
        val name = trimmed.substring(0, lastComma).trim()
        val amount = parseAmount(trimmed.substring(lastComma + 1).trim())
        if (name.isEmpty() || amount == null || amount <= 0) return null
        return ParsedDebt(name, amount)
    }

    /** Chấp nhận "30k"/"30K"/"30000"/"30.000" — chuẩn hoá về số nguyên đồng. */
    private fun parseAmount(raw: String): Long? {
        val lower = raw.lowercase().trim()
        return if (lower.endsWith("k")) {
            lower.dropLast(1).replace(".", "").replace(",", "")
                .toDoubleOrNull()?.let { (it * 1000).toLong() }
        } else {
            lower.replace(".", "").replace(",", "").toLongOrNull()
        }
    }
}