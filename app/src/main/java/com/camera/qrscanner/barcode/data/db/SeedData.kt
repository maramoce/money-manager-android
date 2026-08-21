package com.camera.qrscanner.barcode.data.db

/** Dữ liệu chèn 1 lần duy nhất khi tạo DB mới (fresh install) — chỉ taxonomy tối thiểu, không có
 * lịch sử giao dịch/số dư mẫu. */
object SeedData {
    val categories = listOf(
        CategoryEntity(1, "Ăn uống", "fastfood", "EXPENSE"),
        CategoryEntity(2, "Di chuyển", "directions_car", "EXPENSE"),
        CategoryEntity(3, "Mua sắm", "shopping_bag", "EXPENSE"),
        CategoryEntity(4, "Hoá đơn & Tiện ích", "receipt", "EXPENSE"),
        CategoryEntity(5, "Sức khoẻ", "local_hospital", "EXPENSE"),
        CategoryEntity(6, "Giải trí", "movie", "EXPENSE"),
        CategoryEntity(7, "Lương", "work", "INCOME"),
        CategoryEntity(8, "Thưởng", "card_giftcard", "INCOME"),
        CategoryEntity(9, "Đầu tư", "trending_up", "INCOME"),
        CategoryEntity(10, "Chuyển khoản", "swap_horiz", "TRANSFER"),
        CategoryEntity(11, "Tiết kiệm", "savings", "TRANSFER"),
    )

    // Chỉ giữ khung tài khoản tối thiểu để có nơi gán giao dịch đầu tiên — số dư bắt đầu từ 0,
    // không bịa số liệu/lịch sử giao dịch mẫu (người dùng tự nhập dữ liệu thật của họ).
    val accounts = listOf(
        AccountEntity(1, "Tiền mặt", 0, "ASSET"),
        AccountEntity(2, "Ngân hàng", 0, "ASSET"),
    )

    // Id CỐ ĐỊNH (không autoGenerate ở đây) — migration seed lại đúng các id này bằng raw SQL nên
    // fresh install (qua onCreate) và upgrade (qua Migration) phải cho ra data giống hệt nhau.
    val accountTypes = listOf(
        AccountTypeEntity(1, "Tiền mặt", "savings", 0),
        AccountTypeEntity(2, "Tài khoản ngân hàng", "receipt", 1),
        AccountTypeEntity(3, "Thẻ tín dụng", "shopping_bag", 2),
        AccountTypeEntity(4, "Đầu tư", "trending_up", 3),
        AccountTypeEntity(5, "Bảo hiểm", "local_hospital", 4),
    )

    fun transactions(): List<TransactionEntity> = emptyList()
}
