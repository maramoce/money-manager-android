package com.camera.qrscanner.barcode.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class, AccountEntity::class, TransactionEntity::class, DebtEntity::class,
        NoteEntity::class, AccountTypeEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun debtDao(): DebtDao
    abstract fun noteDao(): NoteDao
    abstract fun accountTypeDao(): AccountTypeDao
}