package com.camera.qrscanner.barcode.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Kết quả LEFT JOIN accounts <-> account_types — account chưa gán loại (accountTypeId null) hoặc
 * loại đã bị soft-disable vẫn trả về đủ [AccountEntity], chỉ 2 field loại là null. */
data class AccountWithTypeRow(
    @Embedded val account: AccountEntity,
    val accountTypeName: String?,
    val accountTypeIconKey: String?,
)

@Dao
interface CategoryDao {
    /** Không lọc isDeleted — dùng để tra tên/icon theo id cho giao dịch CŨ (Daily/Stats/Account Detail),
     * kể cả khi category đã bị soft-delete. KHÔNG lọc thêm ở đây. */
    @Query("SELECT * FROM categories")
    fun observeAll(): Flow<List<CategoryEntity>>

    /** Chỉ category còn hiển thị (chưa xoá) của 1 loại — dùng cho picker chọn thể loại khi thêm/sửa
     * giao dịch và các màn quản lý thể loại (docs/screenshot: category_list_main.jpg). */
    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND type = :type")
    fun observeSelectable(type: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Int): CategoryEntity?

    /** Id các tiểu thể loại (còn sống) của 1 thể loại cha — dùng để cascade soft-delete. */
    @Query("SELECT id FROM categories WHERE parentId = :parentId AND isDeleted = 0")
    suspend fun subCategoryIds(parentId: Int): List<Int>

    @Insert
    suspend fun insertAll(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CategoryEntity>)

    @Insert
    suspend fun insert(item: CategoryEntity)

    @Update
    suspend fun update(item: CategoryEntity)

    /** Soft-delete: chỉ UPDATE isDeleted = 1, KHÔNG DELETE — observeAll() vẫn phải trả về category này
     * để giao dịch cũ tra id vẫn ra đúng tên/icon (docs: category_list_main.jpg nút "-"). */
    @Query("UPDATE categories SET isDeleted = 1 WHERE id = :id")
    suspend fun softDelete(id: Int)

    /** Dùng để tự cấp id mới khi người dùng tự tạo danh mục riêng (docs: nút "+" cuối list chọn). */
    @Query("SELECT MAX(id) FROM categories")
    suspend fun maxId(): Int?

    /** Docs Phần 2: category mặc định để tự tạo giao dịch "Thu nợ" khi khớp thông báo ngân hàng. */
    @Query("SELECT * FROM categories WHERE type = :type LIMIT 1")
    suspend fun firstByType(type: String): CategoryEntity?

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface AccountDao {
    /** Không lọc isDeleted — dùng để tra tên tài khoản theo id cho giao dịch CŨ (Daily/Stats/Account
     * Detail), kể cả khi account đã bị soft-delete. KHÔNG lọc thêm ở đây. */
    @Query("SELECT * FROM accounts")
    fun observeAll(): Flow<List<AccountEntity>>

    /** [AccountDao.observeAll] + tên/icon "Loại Tài khoản" qua LEFT JOIN — account chưa gán
     * accountTypeId (null) hoặc loại đã tắt vẫn trả về, chỉ 2 field loại là null (dùng icon fallback ở UI). */
    @Query(
        """
        SELECT accounts.*, account_types.name AS accountTypeName, account_types.iconKey AS accountTypeIconKey
        FROM accounts
        LEFT JOIN account_types ON accounts.accountTypeId = account_types.id
        """,
    )
    fun observeAllWithType(): Flow<List<AccountWithTypeRow>>

    /** Đếm account đang tham chiếu 1 loại — dùng để chặn hard-delete loại còn account dùng
     * (màn "Loại tài khoản đã xoá" > "Xóa vĩnh viễn"). */
    @Query("SELECT COUNT(*) FROM accounts WHERE accountTypeId = :typeId")
    suspend fun countAccountsUsingType(typeId: Int): Int

    /** Chỉ account chưa xoá — dùng cho danh sách Tài khoản chính + picker chọn tài khoản khi thêm/sửa
     * giao dịch. */
    @Query("SELECT * FROM accounts WHERE isDeleted = 0")
    fun observeSelectable(): Flow<List<AccountEntity>>

    /** Account đã soft-delete — dùng cho màn "Tài khoản/tài sản đã xoá" (AccountConfigScreen). */
    @Query("SELECT * FROM accounts WHERE isDeleted = 1")
    fun observeDeleted(): Flow<List<AccountEntity>>

    @Insert
    suspend fun insertAll(items: List<AccountEntity>)

    @Query("UPDATE accounts SET name = :name, `group` = :group WHERE id = :id")
    suspend fun updateNameAndGroup(id: Int, name: String, group: String)

    /** Dùng để tự cấp id mới khi người dùng tự thêm tài khoản (tab Tài khoản, nút "Thêm"). */
    @Query("SELECT MAX(id) FROM accounts")
    suspend fun maxId(): Int?

    /** Cộng/trừ số dư ví — dùng khi thêm/sửa/xoá giao dịch để đồng bộ với tab Tài khoản. */
    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId")
    suspend fun adjustBalance(accountId: Int, delta: Long)

    /** Soft-delete: chỉ UPDATE isDeleted = 1, KHÔNG DELETE — observeAll() vẫn phải trả về account này
     * để giao dịch cũ tra id vẫn ra đúng tên (docs: nút Xoá ở Thông tin Tài khoản). */
    @Query("UPDATE accounts SET isDeleted = 1 WHERE id = :id")
    suspend fun softDelete(id: Int)

    /** Khôi phục — account hiện lại ở danh sách chính + picker (docs: màn "Tài khoản/tài sản đã xoá"). */
    @Query("UPDATE accounts SET isDeleted = 0 WHERE id = :id")
    suspend fun restore(id: Int)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY id DESC")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE transactionId = :transactionId")
    suspend fun getByTransaction(transactionId: Int): List<DebtEntity>

    @Insert
    suspend fun insertAll(items: List<DebtEntity>)

    /** Sửa/xoá note gốc → xoá sạch debt cũ của transaction này rồi parse lại từ đầu, không update từng dòng. */
    @Query("DELETE FROM debts WHERE transactionId = :transactionId")
    suspend fun deleteByTransaction(transactionId: Int)

    /** Docs Phần 2: ứng viên khớp thông báo ngân hàng — cho phép lệch ≤ [toleranceVnd] (phí GD/làm tròn),
     * ORDER BY id ASC để ưu tiên khoản tạo trước (FIFO) khi nhiều khoản cùng tên trùng số tiền. */
    @Query("SELECT * FROM debts WHERE isPaid = 0 AND ABS(amount - :amount) <= :toleranceVnd ORDER BY id ASC")
    suspend fun findUnpaidCandidates(amount: Long, toleranceVnd: Long = 1000): List<DebtEntity>

    /** Dùng ở Phần 2 (khớp thông báo ngân hàng) — chưa gọi ở Phần 1. */
    @Query("UPDATE debts SET isPaid = 1, paidAt = :paidAt WHERE id = :id")
    suspend fun markPaid(id: Int, paidAt: Long)

    @Query("DELETE FROM debts")
    suspend fun deleteAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Int): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    /** Gợi ý autocomplete cho ô Ghi chú — nguồn là chính note của các giao dịch đã lưu (không có
     * bảng lịch sử riêng), khớp chứa :query (không phân biệt hoa/thường), mới dùng gần nhất (id lớn
     * nhất) đứng trước (docs/screenshot: autocomplete.jpg). */
    @Query(
        """
        SELECT note FROM transactions
        WHERE note != '' AND note LIKE '%' || :query || '%'
        GROUP BY note
        ORDER BY MAX(id) DESC
        LIMIT :limit
        """,
    )
    suspend fun suggestNotes(query: String, limit: Int): List<String>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Int): TransactionEntity?

    @Insert
    suspend fun insert(tx: TransactionEntity): Long

    @Insert
    suspend fun insertAll(items: List<TransactionEntity>)

    @Update
    suspend fun update(tx: TransactionEntity)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface AccountTypeDao {
    /** Chỉ loại còn active, đúng sortOrder — dùng cho màn "Loại Tài khoản" chính. Loại đã tắt (isActive=0)
     * KHÔNG hiện ở đây nữa, chỉ hiện ở [observeDeletedAccountTypes]. */
    @Query("SELECT * FROM account_types WHERE isActive = 1 ORDER BY sortOrder ASC")
    fun observeActiveAccountTypes(): Flow<List<AccountTypeEntity>>

    /** Loại đã tắt (isActive=0) — dùng cho màn "Loại tài khoản đã xoá" (khôi phục hoặc xoá vĩnh viễn). */
    @Query("SELECT * FROM account_types WHERE isActive = 0 ORDER BY sortOrder ASC")
    fun observeDeletedAccountTypes(): Flow<List<AccountTypeEntity>>

    @Insert
    suspend fun insert(item: AccountTypeEntity): Long

    @Insert
    suspend fun insertAll(items: List<AccountTypeEntity>)

    @Update
    suspend fun update(item: AccountTypeEntity)

    /** Kéo-thả sắp xếp lại (docs #12, ReorderableLazyColumn) — gọi từng dòng trong 1 @Transaction ở repository. */
    @Query("UPDATE account_types SET sortOrder = :newSortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Int, newSortOrder: Int)

    /** Soft-disable ("-" button) / khôi phục — KHÔNG DELETE, account có thể tham chiếu type này. */
    @Query("UPDATE account_types SET isActive = :isActive WHERE id = :id")
    suspend fun setActive(id: Int, isActive: Boolean)

    /** Xoá vĩnh viễn thật (DELETE) — chỉ gọi từ repository SAU KHI đã xác nhận không còn account nào
     * tham chiếu (xem [AccountDao.countAccountsUsingType]), tránh account cũ mất tên/icon loại. */
    @Query("DELETE FROM account_types WHERE id = :id")
    suspend fun hardDelete(id: Int)

    @Query("SELECT MAX(sortOrder) FROM account_types")
    suspend fun maxSortOrder(): Int?
}