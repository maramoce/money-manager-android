package com.camera.qrscanner.barcode.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

enum class TxType { EXPENSE, INCOME, TRANSFER }

enum class AccountGroup { ASSET, DEBT, INVESTMENT }

/** Domain models dùng ở tầng UI — tách khỏi Room Entity (Entity không lưu được ImageVector). */
data class Category(
    val id: Int,
    val name: String,
    val icon: ImageVector,
    val type: TxType,
    val parentId: Int? = null,
    val isDeleted: Boolean = false,
)

data class Account(
    val id: Int,
    val name: String,
    val balance: Long,
    val group: AccountGroup,
    val isDeleted: Boolean = false,
    val accountTypeId: Int? = null,
    val accountTypeName: String? = null,
    val accountTypeIconKey: String? = null,
)

data class Transaction(
    val id: Int,
    val categoryId: Int,
    val accountId: Int,
    val toAccountId: Int? = null,
    val amount: Long,
    val note: String,
    val date: java.time.LocalDate,
    val type: TxType,
)

/** 1 khoản nợ parse từ note "nợ: ..." của 1 [Transaction] — isPaid mặc định false ở Phần 1 (docs: Phần 2 mới có khớp tự động qua thông báo ngân hàng). */
data class Debt(
    val id: Int,
    val transactionId: Int,
    val debtorName: String,
    val amount: Long,
    val isPaid: Boolean,
    val paidAt: Long?,
)

/** Màn "Loại Tài khoản" — khái niệm MỚI tách biệt với [AccountGroup] (ASSET/DEBT/INVESTMENT), KHÔNG thay thế nó. */
data class AccountType(
    val id: Int,
    val name: String,
    val icon: ImageVector,
    val sortOrder: Int,
    val isActive: Boolean = true,
)

/** Map `iconKey` (lưu trong Room) <-> ImageVector thật — danh mục là dữ liệu tham chiếu cố định. */
object IconRegistry {
    private val byKey = mapOf(
        "fastfood" to Icons.Filled.Fastfood,
        "directions_car" to Icons.Filled.DirectionsCar,
        "shopping_bag" to Icons.Filled.ShoppingBag,
        "receipt" to Icons.Filled.Receipt,
        "local_hospital" to Icons.Filled.LocalHospital,
        "movie" to Icons.Filled.Movie,
        "work" to Icons.Filled.Work,
        "card_giftcard" to Icons.Filled.CardGiftcard,
        "trending_up" to Icons.AutoMirrored.Filled.TrendingUp,
        "swap_horiz" to Icons.Filled.SwapHoriz,
        "savings" to Icons.Filled.Savings,
    )

    fun iconOf(key: String): ImageVector = byKey[key] ?: Icons.Filled.Receipt

    /** Danh sách key hợp lệ — dùng cho lưới chọn icon ở màn Thêm thể loại (docs/screenshot/category_add_main.jpg). */
    val allKeys: List<String> = byKey.keys.toList()
}