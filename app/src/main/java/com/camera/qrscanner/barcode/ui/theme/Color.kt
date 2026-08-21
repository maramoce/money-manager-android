    package com.camera.qrscanner.barcode.ui.theme

    import androidx.compose.ui.graphics.Color

    // Bảng màu port từ docs/03_STYLE_APP.md §2 (Money Manager — Fixed Dark Mode).

    // §2.1 Nền & bề mặt
    val PrimaryOrange = Color(0xFFFF9800)
    val AppBackground = Color(0xFF18191D)
    val Surface = Color(0xFF24262C)
    val SurfaceVariant = Color(0xFF2D3038)
    val TopBarSurface = Color(0xFF121316)
    val DividerColor = Color(0xFF343742)

    // §2.2 Màu nhấn chính
    val PrimaryAccent = Color(0xFFFF5722)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = PrimaryAccent.copy(alpha = 0.18f)

    // §2.4 Màu chữ & biểu tượng
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9E9E9E)
    val TextDisabled = Color(0xFF5F606A)
    val IconGray = Color(0xFFB0B3C0)

    // §2.3 Màu nhận diện tài chính — không có slot Material3 tương ứng, khai tên riêng để vẫn sửa
    // được đúng 1 chỗ khi cần đổi (dùng ở AmountText, badge danh mục, biểu đồ...).
    val ExpenseRed = Color(0xFFFF5252)
    val IncomeGreen = Color(0xFF4CAF50)
    val TransferOrange = Color(0xFFFFA726)
    val BalanceBlue = Color(0xFF42A5F5)

    // §7.1 Nền tròn mờ (alpha 15%) cho badge icon danh mục
    val ExpenseContainer = ExpenseRed.copy(alpha = 0.15f)
    val IncomeContainer = IncomeGreen.copy(alpha = 0.15f)
    val TransferContainer = TransferOrange.copy(alpha = 0.15f)

    // Accent riêng khác (giữ từ khung sườn — vẫn dùng cho icon Premium ở màn Hơn/Referral)
    val PremiumGold = Color(0xFFF9CB16)

    // Màu bổ sung cho biểu đồ Stats khi >4 danh mục (ngoài 4 màu ngữ nghĩa Expense/Income/Transfer/Balance
    // ở trên) — không có trong style guide, khai riêng để không hardcode Color(0x...) tại StatsScreen.
    val ChartPurple = Color(0xFFAB47BC)
    val ChartTeal = Color(0xFF26A69A)
