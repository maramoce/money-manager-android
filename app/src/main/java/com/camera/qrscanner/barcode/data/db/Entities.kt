package com.camera.qrscanner.barcode.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val iconKey: String,
    val type: String, // TxType.name
    val parentId: Int? = null, // null = thể loại cha; != null = tiểu thể loại của category đó (chỉ 1 cấp)
    val isDeleted: Boolean = false, // soft-delete: xoá thì UPDATE, không DELETE — để giao dịch cũ vẫn tra được tên/icon
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val balance: Long,
    val group: String, // AccountGroup.name
    val isDeleted: Boolean = false, // soft-delete: xoá thì UPDATE, không DELETE — để giao dịch cũ vẫn tra được tên tài khoản
    val accountTypeId: Int? = null, // FK -> account_types.id, nullable: account cũ chưa gán loại nào không bị ép default
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryId: Int,
    val accountId: Int,
    val toAccountId: Int? = null,
    val amount: Long,
    val note: String,
    val epochDay: Long, // LocalDate.toEpochDay()
    val type: String, // TxType.name
)

/**
 * 1 khoản nợ được parse từ note dạng "nợ: Tên, Số tiền; ..." (docs: tính năng theo dõi nợ).
 * Luôn gắn với đúng 1 [TransactionEntity] gốc — sửa/xoá note gốc sẽ xoá hết debt cũ của
 * transactionId đó rồi parse lại từ đầu (không update từng dòng).
 */
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: Int,
    val debtorName: String, // tên gốc người dùng gõ, dùng để hiển thị
    val debtorNameNormalized: String, // không dấu, viết hoa — dùng để so khớp (kể cả với tên trong thông báo ngân hàng sau này)
    val amount: Long,
    val isPaid: Boolean = false,
    val paidAt: Long? = null, // epoch millis lúc mark đã trả
)

/** Ghi chú độc lập ở tab "Ghi chú" (Hàng ngày) — không gắn với giao dịch nào (docs/screenshot/note_create_screen.jpg). */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val createdAt: Long, // epoch millis
)

/** Màn "Loại Tài khoản" — khái niệm MỚI, tách biệt hoàn toàn với [AccountGroup] hiện có
 * (ASSET/DEBT/INVESTMENT); AccountEntity.group KHÔNG đụng tới ở đây. Sẽ được AccountEntity
 * tham chiếu qua accountTypeId ở task tiếp theo (AccountSettingsScreen). */
@Entity(tableName = "account_types")
data class AccountTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val iconKey: String,
    val sortOrder: Int,
    val isActive: Boolean = true, // soft-disable: UPDATE, không DELETE — account có thể tham chiếu type này sau này
)