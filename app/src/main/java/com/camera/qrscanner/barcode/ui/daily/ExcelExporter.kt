package com.camera.qrscanner.barcode.ui.daily

import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import org.dhatim.fastexcel.Workbook
import java.io.OutputStream
import java.time.format.DateTimeFormatter

/** Sinh file .xlsx thật (fastexcel) cho "Trích xuất Excel" (tab Hàng ngày) — hàm thuần, không đụng
 * DB/Context, chỉ nhận sẵn danh sách giao dịch + lookup tên category/account. */
object ExcelExporter {

    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private val headers = listOf("Date", "Loại", "Danh mục", "Tài khoản", "Số tiền", "Ghi chú")

    fun export(
        outputStream: OutputStream,
        transactions: List<Transaction>,
        categoriesById: Map<Int, Category>,
        accountsById: Map<Int, Account>,
    ) {
        val workbook = Workbook(outputStream, "Money Manager", "1.0")
        val sheet = workbook.newWorksheet("GiaoDich")

        headers.forEachIndexed { col, header -> sheet.value(0, col, header) }

        transactions.forEachIndexed { index, tx ->
            val row = index + 1
            sheet.value(row, 0, tx.date.format(dateFormatter))
            sheet.value(row, 1, typeLabel(tx.type))
            sheet.value(row, 2, categoriesById[tx.categoryId]?.name ?: "")
            sheet.value(row, 3, accountsById[tx.accountId]?.name ?: "")
            sheet.value(row, 4, tx.amount.toDouble())
            sheet.value(row, 5, tx.note)
        }

        workbook.finish()
    }

    private fun typeLabel(type: TxType): String = when (type) {
        TxType.INCOME -> "Thu"
        TxType.EXPENSE -> "Chi"
        TxType.TRANSFER -> "Chuyển khoản"
    }
}
