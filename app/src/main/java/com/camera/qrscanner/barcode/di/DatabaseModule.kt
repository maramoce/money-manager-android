package com.camera.qrscanner.barcode.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.camera.qrscanner.barcode.BuildConfig
import com.camera.qrscanner.barcode.data.db.AccountDao
import com.camera.qrscanner.barcode.data.db.AccountTypeDao
import com.camera.qrscanner.barcode.data.db.AppDatabase
import com.camera.qrscanner.barcode.data.db.CategoryDao
import com.camera.qrscanner.barcode.data.db.DebtDao
import com.camera.qrscanner.barcode.data.db.NoteDao
import com.camera.qrscanner.barcode.data.db.SeedData
import com.camera.qrscanner.barcode.data.db.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN toAccountId INTEGER")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS debts (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                transactionId INTEGER NOT NULL,
                debtorName TEXT NOT NULL,
                debtorNameNormalized TEXT NOT NULL,
                amount INTEGER NOT NULL,
                isPaid INTEGER NOT NULL DEFAULT 0,
                paidAt INTEGER
            )
            """.trimIndent(),
        )
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE categories ADD COLUMN parentId INTEGER")
        db.execSQL("ALTER TABLE categories ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS account_types (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                iconKey TEXT NOT NULL,
                sortOrder INTEGER NOT NULL,
                isActive INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent(),
        )
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN accountTypeId INTEGER")
        // Seed đúng 5 loại mặc định bằng id CỐ ĐỊNH (khớp SeedData.accountTypes) — để user nâng cấp từ
        // bản cũ (Migration) và user cài mới (onCreate) đều ra cùng 1 bộ dữ liệu, không trùng lặp nếu
        // chạy lại logic này (id cố định, không autoGenerate ở đây).
        db.execSQL("INSERT INTO account_types (id, name, iconKey, sortOrder, isActive) VALUES (1, 'Tiền mặt', 'savings', 0, 1)")
        db.execSQL("INSERT INTO account_types (id, name, iconKey, sortOrder, isActive) VALUES (2, 'Tài khoản ngân hàng', 'receipt', 1, 1)")
        db.execSQL("INSERT INTO account_types (id, name, iconKey, sortOrder, isActive) VALUES (3, 'Thẻ tín dụng', 'shopping_bag', 2, 1)")
        db.execSQL("INSERT INTO account_types (id, name, iconKey, sortOrder, isActive) VALUES (4, 'Đầu tư', 'trending_up', 3, 1)")
        db.execSQL("INSERT INTO account_types (id, name, iconKey, sortOrder, isActive) VALUES (5, 'Bảo hiểm', 'local_hospital', 4, 1)")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        categoryDaoProvider: Provider<CategoryDao>,
        accountDaoProvider: Provider<AccountDao>,
        transactionDaoProvider: Provider<TransactionDao>,
        accountTypeDaoProvider: Provider<AccountTypeDao>,
    ): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "money_manager.db")
            .addMigrations(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
                MIGRATION_7_8,
            )
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Chèn dữ liệu mẫu 1 lần duy nhất khi tạo DB mới (fresh install).
                    CoroutineScope(Dispatchers.IO).launch {
                        categoryDaoProvider.get().insertAll(SeedData.categories)
                        accountDaoProvider.get().insertAll(SeedData.accounts)
                        accountTypeDaoProvider.get().insertAll(SeedData.accountTypes)
                        val seedTxs = SeedData.transactions()
                        transactionDaoProvider.get().insertAll(seedTxs)
                        // insertAll bên trên gọi thẳng DAO, không qua MoneyRepository.addTransaction()
                        // nên phải tự áp delta cho từng giao dịch mẫu — nếu không, số dư ở Tài khoản
                        // (SeedData.accounts) sẽ không khớp lịch sử giao dịch ở Hàng ngày.
                        val accountDao = accountDaoProvider.get()
                        seedTxs.forEach { tx ->
                            when (com.camera.qrscanner.barcode.data.model.TxType.valueOf(tx.type)) {
                                com.camera.qrscanner.barcode.data.model.TxType.EXPENSE ->
                                    accountDao.adjustBalance(tx.accountId, -tx.amount)
                                com.camera.qrscanner.barcode.data.model.TxType.INCOME ->
                                    accountDao.adjustBalance(tx.accountId, tx.amount)
                                com.camera.qrscanner.barcode.data.model.TxType.TRANSFER -> {
                                    accountDao.adjustBalance(tx.accountId, -tx.amount)
                                    tx.toAccountId?.let { accountDao.adjustBalance(it, tx.amount) }
                                }
                            }
                        }
                    }
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    // Debug only: đồng bộ lại category/account theo SeedData mỗi lần mở app,
                    // để sửa tên/icon trong SeedData.kt là thấy ngay sau khi rebuild, không cần xoá app.
                    // Transactions không nằm trong seed nên không bị đụng tới.
                    if (BuildConfig.DEBUG) {
                        CoroutineScope(Dispatchers.IO).launch {
                            categoryDaoProvider.get().upsertAll(SeedData.categories)
                            SeedData.accounts.forEach { acc ->
                                accountDaoProvider.get().updateNameAndGroup(acc.id, acc.name, acc.group)
                            }
                        }
                    }
                }
            })
            .build()

    @Provides
    fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()

    @Provides
    fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideDebtDao(db: AppDatabase): DebtDao = db.debtDao()

    @Provides
    fun provideNoteDao(db: AppDatabase): NoteDao = db.noteDao()

    @Provides
    fun provideAccountTypeDao(db: AppDatabase): AccountTypeDao = db.accountTypeDao()
}