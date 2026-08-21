package com.camera.qrscanner.barcode.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Chuẩn cỡ chữ dùng chung toàn app — SỬA Ở ĐÂY khi cần đổi cỡ/độ đậm chữ, KHÔNG set `fontSize`/
 * `fontWeight` tay tại từng màn hình. Mọi Composable chỉ gọi `MaterialTheme.typography.<role>`.
 * Map theo docs/03_STYLE_APP.md §3 (Money Manager).
 */
val AppTypography = Typography(
    // Header Big Amount — số tiền tổng thu/chi/dư ở đầu màn Daily/Stats
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp),
    // Screen Title (AppBar) — tiêu đề TopBar
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    // Section Header / Card Title — tiêu đề nhóm ngày, tên tài khoản chính
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    // Body Primary — tên danh mục giao dịch, tên mục cài đặt
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    // Body Secondary / Note — ghi chú giao dịch, mô tả phụ
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    // Label / Caption — ngày tháng nhỏ, % tỷ trọng thống kê, tag nhãn phụ
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp),
    // Button Text — chữ trên nút bấm chính (Lưu, Cập nhật, Tiếp tục)
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
)
