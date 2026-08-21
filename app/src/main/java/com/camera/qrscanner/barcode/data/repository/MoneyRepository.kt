package com.camera.qrscanner.barcode.data.repository

import androidx.room.withTransaction
import com.camera.qrscanner.barcode.data.db.AccountDao
import com.camera.qrscanner.barcode.data.db.AccountEntity
import com.camera.qrscanner.barcode.data.db.AccountTypeDao
import com.camera.qrscanner.barcode.data.db.AccountTypeEntity
import com.camera.qrscanner.barcode.data.db.AccountWithTypeRow
import com.camera.qrscanner.barcode.data.db.AppDatabase
import com.camera.qrscanner.barcode.data.db.CategoryDao
import com.camera.qrscanner.barcode.data.db.CategoryEntity
import com.camera.qrscanner.barcode.data.db.DebtDao
import com.camera.qrscanner.barcode.data.db.DebtEntity
import com.camera.qrscanner.barcode.data.db.NoteDao
import com.camera.qrscanner.barcode.data.db.NoteEntity
import com.camera.qrscanner.barcode.data.db.SeedData
import com.camera.qrscanner.barcode.data.db.TransactionDao
import com.camera.qrscanner.barcode.data.db.TransactionEntity
import com.camera.qrscanner.barcode.data.model.Account
import com.camera.qrscanner.barcode.data.model.AccountGroup
import com.camera.qrscanner.barcode.data.model.AccountType
import com.camera.qrscanner.barcode.data.model.Category
import com.camera.qrscanner.barcode.data.model.Debt
import com.camera.qrscanner.barcode.data.model.DebtParser
import com.camera.qrscanner.barcode.data.model.IconRegistry
import com.camera.qrscanner.barcode.data.model.Transaction
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.data.notification.BankNotificationParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Cầu nối Room (Entity) <-> UI (domain model) — CRUD giao dịch thật (docs #3 Daily tab). */
@Singleton
class MoneyRepository @Inject constructor(
    private val db: AppDatabase,
    private val categoryDao: CategoryDao,
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val debtDao: DebtDao,
    private val noteDao: NoteDao,
    private val accountTypeDao: AccountTypeDao,
) {
    val categories: Flow<List<Category>> = categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Chỉ category chưa xoá của 1 loại — dùng cho picker chọn thể loại + màn quản lý thể loại
     * (docs/screenshot: category_list_main.jpg). [categories] ở trên giữ nguyên KHÔNG lọc, vẫn dùng để
     * tra tên/icon theo id cho giao dịch cũ dù category đó đã bị soft-delete. */
    fun selectableCategories(type: TxType): Flow<List<Category>> =
        categoryDao.observeSelectable(type.name).map { list -> list.map { it.toDomain() } }
    /** Đã enrich tên/icon "Loại Tài khoản" qua LEFT JOIN ([AccountDao.observeAllWithType]) — account chưa
     * gán loại hoặc loại đã tắt vẫn trả về, chỉ 3 field accountType* là null (UI tự fallback icon chung). */
    val accounts: Flow<List<Account>> = accountDao.observeAllWithType().map { list -> list.map { it.toDomain() } }

    /** Chỉ account chưa xoá — dùng cho danh sách Tài khoản chính + picker chọn tài khoản. [accounts] ở
     * trên giữ nguyên KHÔNG lọc, vẫn dùng để tra tên theo id cho giao dịch cũ dù account đó đã bị soft-delete. */
    val selectableAccounts: Flow<List<Account>> = accountDao.observeSelectable().map { list -> list.map { it.toDomain() } }

    /** Account đã soft-delete — dùng cho màn "Tài khoản/tài sản đã xoá" (AccountConfigScreen). */
    val deletedAccounts: Flow<List<Account>> = accountDao.observeDeleted().map { list -> list.map { it.toDomain() } }
    val transactions: Flow<List<Transaction>> = transactionDao.observeAll().map { list -> list.map { it.toDomain() } }
    val debts: Flow<List<Debt>> = debtDao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Ghi chú độc lập ở tab "Ghi chú" — không gắn với giao dịch nào, nên trả thẳng NoteEntity, không cần domain model riêng. */
    val notes: Flow<List<NoteEntity>> = noteDao.observeAll()

    /** Màn "Loại Tài khoản" — khái niệm mới, tách biệt hoàn toàn [AccountGroup] hiện có. Chỉ loại
     * còn active — loại đã tắt không hiện ở đây nữa, xem [deletedAccountTypes]. */
    val accountTypes: Flow<List<AccountType>> =
        accountTypeDao.observeActiveAccountTypes().map { list -> list.map { it.toDomain() } }

    /** Loại đã tắt (isActive=0) — dùng cho màn "Loại tài khoản đã xoá" (khôi phục / xoá vĩnh viễn). */
    val deletedAccountTypes: Flow<List<AccountType>> =
        accountTypeDao.observeDeletedAccountTypes().map { list -> list.map { it.toDomain() } }

    suspend fun getNote(id: Int): NoteEntity? = noteDao.getById(id)

    suspend fun addNote(title: String, content: String) {
        noteDao.insert(NoteEntity(title = title, content = content, createdAt = System.currentTimeMillis()))
    }

    suspend fun updateNote(id: Int, title: String, content: String, createdAt: Long) {
        noteDao.update(NoteEntity(id = id, title = title, content = content, createdAt = createdAt))
    }

    suspend fun deleteNote(id: Int) {
        noteDao.getById(id)?.let { noteDao.delete(it) }
    }

    suspend fun getTransaction(id: Int): Transaction? = transactionDao.getById(id)?.toDomain()

    /** Gợi ý autocomplete ô Ghi chú (Cài đặt chung > Autocomplete, gs_autocomplete_enabled) — nguồn là
     * note của giao dịch đã lưu, không tạo bảng lịch sử riêng (docs/screenshot: autocomplete.jpg). */
    suspend fun suggestNotes(query: String, limit: Int = 5): List<String> =
        if (query.isBlank()) emptyList() else transactionDao.suggestNotes(query.trim(), limit)

    /** Debt hiện có của 1 giao dịch (chế độ sửa) — dùng để hiện đúng trạng thái đỏ/xanh khi mở lại note "nợ:". */
    suspend fun getDebtsForTransaction(transactionId: Int): List<Debt> =
        debtDao.getByTransaction(transactionId).map { it.toDomain() }

    /**
     * Docs Phần 2 — gọi từ [BankNotificationListenerService] mỗi khi có noti tiền vào từ MB Bank.
     * Parse → tìm khoản nợ khớp tên (contains, không dấu) + số tiền (lệch ≤1000đ) → nếu khớp:
     * mark isPaid + tự tạo 1 giao dịch Thu nhập ghi nhận số tiền THỰC NHẬN (không phải số nợ gốc).
     * Trả về true nếu vừa khớp+xử lý xong 1 khoản, false nếu không tìm được khoản nào khớp.
     */
    suspend fun matchIncomingTransfer(rawNotificationText: String): Boolean {
        val parsed = BankNotificationParser.parse(rawNotificationText) ?: return false
        val candidates = debtDao.findUnpaidCandidates(parsed.amount)
        val matched = candidates.firstOrNull { parsed.contentNormalized.contains(it.debtorNameNormalized) }
            ?: return false

        debtDao.markPaid(matched.id, System.currentTimeMillis())

        // Tạo giao dịch Thu vào đúng ví của giao dịch nợ gốc; nếu không tìm được category Thu nhập
        // nào để gán thì bỏ qua bước ghi sổ, vẫn giữ nguyên phần mark isPaid ở trên.
        val originAccountId = transactionDao.getById(matched.transactionId)?.accountId ?: return true
        val incomeCategoryId = categoryDao.firstByType(TxType.INCOME.name)?.id ?: return true
        addTransaction(
            categoryId = incomeCategoryId,
            accountId = originAccountId,
            toAccountId = null,
            amount = parsed.amount,
            note = "Thu nợ: ${matched.debtorName}",
            date = LocalDate.now(),
            type = TxType.INCOME,
        )
        return true
    }

    /** Người dùng tự tạo danh mục riêng (nút "+" cuối list chọn HOẶC màn quản lý thể loại
     * category_add_main.jpg/category_sub_add.jpg). [parentId] != null => đây là 1 tiểu thể loại
     * (chỉ 1 cấp — bản thân tiểu thể loại không được có tiểu thể loại con). */
    suspend fun addCategory(name: String, type: TxType, parentId: Int? = null, iconKey: String? = null): Category {
        val newId = (categoryDao.maxId() ?: 0) + 1
        val resolvedIconKey = iconKey
            ?: parentId?.let { categoryDao.getById(it)?.iconKey }
            ?: if (type == TxType.INCOME) "work" else "receipt"
        categoryDao.insert(CategoryEntity(newId, name, resolvedIconKey, type.name, parentId))
        return Category(newId, name, IconRegistry.iconOf(resolvedIconKey), type, parentId)
    }

    /** Sửa tên/icon 1 thể loại (màn category_edit_main.jpg) — giữ nguyên type/parentId/isDeleted hiện có. */
    suspend fun updateCategory(id: Int, name: String, iconKey: String) {
        val existing = categoryDao.getById(id) ?: return
        categoryDao.update(existing.copy(name = name, iconKey = iconKey))
    }

    /** Soft-delete (UPDATE isDeleted = 1, KHÔNG DELETE) — nếu category có tiểu thể loại, cascade
     * soft-delete luôn các tiểu thể loại đó (docs: xoá thể loại cha thì xoá theo con, vẫn là soft-delete). */
    suspend fun softDeleteCategory(id: Int) {
        categoryDao.subCategoryIds(id).forEach { categoryDao.softDelete(it) }
        categoryDao.softDelete(id)
    }

    /** Người dùng tự thêm tài khoản (tab Tài khoản, menu "Thêm" → form Thêm tài khoản). */
    suspend fun addAccount(name: String, group: AccountGroup, initialBalance: Long): Account {
        val newId = (accountDao.maxId() ?: 0) + 1
        accountDao.insertAll(listOf(AccountEntity(newId, name, initialBalance, group.name)))
        return Account(newId, name, initialBalance, group)
    }

    /** Sửa "Thông tin Tài khoản" (tên/nhóm/số dư) — chỉ ghép lại 2 query DAO đã có sẵn
     * (updateNameAndGroup + adjustBalance theo delta), không thêm DB query mới. */
    suspend fun updateAccount(id: Int, name: String, group: AccountGroup, oldBalance: Long, newBalance: Long) {
        accountDao.updateNameAndGroup(id, name, group.name)
        val delta = newBalance - oldBalance
        if (delta != 0L) accountDao.adjustBalance(id, delta)
    }

    /** Soft-delete (UPDATE isDeleted = 1, KHÔNG DELETE) — từ chối nếu đây là account CHƯA XOÁ cuối cùng
     * (mọi user phải còn ít nhất 1 tài khoản để ghi giao dịch). Trả về false nếu bị từ chối. */
    suspend fun softDeleteAccount(id: Int): Boolean {
        val remaining = accountDao.observeSelectable().first()
        if (remaining.size <= 1 && remaining.any { it.id == id }) return false
        accountDao.softDelete(id)
        return true
    }

    /** Khôi phục account đã xoá (docs: màn "Tài khoản/tài sản đã xoá") — account hiện lại ở danh sách
     * chính + picker ngay lập tức. */
    suspend fun restoreAccount(id: Int) {
        accountDao.restore(id)
    }

    suspend fun addTransaction(
        categoryId: Int,
        accountId: Int,
        toAccountId: Int?,
        amount: Long,
        note: String,
        date: LocalDate,
        type: TxType,
    ) {
        val newId = transactionDao.insert(
            TransactionEntity(
                categoryId = categoryId,
                accountId = accountId,
                toAccountId = toAccountId,
                amount = amount,
                note = note,
                epochDay = date.toEpochDay(),
                type = type.name,
            ),
        )
        applyBalanceDelta(accountId, toAccountId, type, amount)
        syncDebts(newId.toInt(), note)
    }

    suspend fun updateTransaction(
        id: Int,
        categoryId: Int,
        accountId: Int,
        toAccountId: Int?,
        amount: Long,
        note: String,
        date: LocalDate,
        type: TxType,
    ) {
        // Hoàn tác ảnh hưởng của giao dịch cũ (trên ví/loại/số tiền cũ) trước khi ghi đè.
        transactionDao.getById(id)?.let { old ->
            revertBalanceDelta(old.accountId, old.toAccountId, TxType.valueOf(old.type), old.amount)
        }
        transactionDao.update(
            TransactionEntity(
                id = id,
                categoryId = categoryId,
                accountId = accountId,
                toAccountId = toAccountId,
                amount = amount,
                note = note,
                epochDay = date.toEpochDay(),
                type = type.name,
            ),
        )
        applyBalanceDelta(accountId, toAccountId, type, amount)
        // Note có thể đã đổi (thêm/sửa/xoá phần "nợ:") — xoá sạch debt cũ của giao dịch này rồi
        // parse lại từ đầu, không cố update từng dòng cho khỏi lệch (docs: đã chốt hướng này).
        syncDebts(id, note)
    }

    suspend fun deleteTransaction(id: Int) {
        val entity = transactionDao.getById(id) ?: return
        transactionDao.delete(entity)
        revertBalanceDelta(entity.accountId, entity.toAccountId, TxType.valueOf(entity.type), entity.amount)
        debtDao.deleteByTransaction(id)
    }

    /** Xoá debt cũ của [transactionId] rồi parse lại từ [note] — không làm gì nếu note không đúng cú pháp "nợ:". */
    private suspend fun syncDebts(transactionId: Int, note: String) {
        debtDao.deleteByTransaction(transactionId)
        val parsed = DebtParser.parse(note)
        if (parsed.isEmpty()) return
        debtDao.insertAll(
            parsed.map { d ->
                DebtEntity(
                    transactionId = transactionId,
                    debtorName = d.name,
                    debtorNameNormalized = DebtParser.normalizeName(d.name),
                    amount = d.amount,
                )
            },
        )
    }

    /** Chi: trừ ví. Thu: cộng ví. Chuyển khoản: trừ ví nguồn (accountId), cộng ví đích (toAccountId). */
    private suspend fun applyBalanceDelta(accountId: Int, toAccountId: Int?, type: TxType, amount: Long) {
        when (type) {
            TxType.EXPENSE -> accountDao.adjustBalance(accountId, -amount)
            TxType.INCOME -> accountDao.adjustBalance(accountId, amount)
            TxType.TRANSFER -> {
                accountDao.adjustBalance(accountId, -amount)
                toAccountId?.let { accountDao.adjustBalance(it, amount) }
            }
        }
    }

    private suspend fun revertBalanceDelta(accountId: Int, toAccountId: Int?, type: TxType, amount: Long) =
        applyBalanceDelta(accountId, toAccountId, type, -amount)

    /** "Đặt lại toàn bộ" (docs #11) — xoá sạch dữ liệu (giao dịch/tài khoản/thể loại/nợ/ghi chú) rồi
     * seed lại categories + accounts giống hệt onCreate của DatabaseModule. KHÔNG đụng DataStore
     * (currency/cài đặt chung/PIN...) — đó là phạm vi của "Đặt lại cấu hình", tách riêng. Bọc trong
     * 1 Room transaction để all-or-nothing, tránh xoá dở dang khi crash giữa chừng. */
    /** Thêm "Loại Tài khoản" mới — sortOrder tự cấp = cuối danh sách hiện có. */
    suspend fun addAccountType(name: String, iconKey: String) {
        val newSortOrder = (accountTypeDao.maxSortOrder() ?: -1) + 1
        accountTypeDao.insert(AccountTypeEntity(name = name, iconKey = iconKey, sortOrder = newSortOrder))
    }

    suspend fun updateAccountType(id: Int, name: String, iconKey: String) {
        // Sửa chỉ gọi từ AccountTypesScreen (danh sách active) — đọc từ accountTypes (đã lọc active) là đủ.
        val current = accountTypeDao.observeActiveAccountTypes().first().firstOrNull { it.id == id } ?: return
        accountTypeDao.update(current.copy(name = name, iconKey = iconKey))
    }

    /** Soft-disable ("-" ở màn Loại Tài khoản) / khôi phục (màn "Loại tài khoản đã xoá") — KHÔNG DELETE,
     * account có thể tham chiếu type này. */
    suspend fun toggleAccountTypeActive(id: Int, isActive: Boolean) {
        accountTypeDao.setActive(id, isActive)
    }

    /** Xoá vĩnh viễn 1 loại tài khoản (nút "Xóa vĩnh viễn" ở màn "Loại tài khoản đã xoá") — CHẶN nếu còn
     * account nào đang tham chiếu (accountTypeId = id), tránh account đó mất tên/icon loại. Trả về false
     * nếu bị chặn (UI tự hiện lỗi), true nếu xoá thành công. */
    suspend fun hardDeleteAccountType(id: Int): Boolean {
        if (accountDao.countAccountsUsingType(id) > 0) return false
        accountTypeDao.hardDelete(id)
        return true
    }

    /** Kéo-thả sắp xếp lại (ReorderableLazyColumn) — [newOrder] là danh sách id theo thứ tự hiển thị mới,
     * ghi lại sortOrder = index cho từng id, bọc 1 @Transaction để all-or-nothing. */
    suspend fun reorderAccountTypes(newOrder: List<Int>) {
        db.withTransaction {
            newOrder.forEachIndexed { index, id -> accountTypeDao.updateSortOrder(id, index) }
        }
    }

    suspend fun resetAllData() {
        db.withTransaction {
            transactionDao.deleteAll()
            debtDao.deleteAll()
            noteDao.deleteAll()
            accountDao.deleteAll()
            categoryDao.deleteAll()
            categoryDao.insertAll(SeedData.categories)
            accountDao.insertAll(SeedData.accounts)
        }
    }
}

private fun DebtEntity.toDomain() = Debt(id, transactionId, debtorName, amount, isPaid, paidAt)
private fun CategoryEntity.toDomain() =
    Category(id, name, IconRegistry.iconOf(iconKey), TxType.valueOf(type), parentId, isDeleted)
private fun AccountEntity.toDomain() = Account(id, name, balance, AccountGroup.valueOf(group), isDeleted, accountTypeId)
private fun AccountWithTypeRow.toDomain() = Account(
    id = account.id,
    name = account.name,
    balance = account.balance,
    group = AccountGroup.valueOf(account.group),
    isDeleted = account.isDeleted,
    accountTypeId = account.accountTypeId,
    accountTypeName = accountTypeName,
    accountTypeIconKey = accountTypeIconKey,
)
private fun AccountTypeEntity.toDomain() = AccountType(id, name, IconRegistry.iconOf(iconKey), sortOrder, isActive)
private fun TransactionEntity.toDomain() = Transaction(
    id = id,
    categoryId = categoryId,
    accountId = accountId,
    toAccountId = toAccountId,
    amount = amount,
    note = note,
    date = LocalDate.ofEpochDay(epochDay),
    type = TxType.valueOf(type),
)