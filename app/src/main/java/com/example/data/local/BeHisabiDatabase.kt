package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType

@Database(
    entities = [TransactionEntity::class, CategoryEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BeHisabiDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: BeHisabiDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE transactions SET updatedAt = createdAt WHERE updatedAt = 0")
                db.execSQL("UPDATE transactions SET syncId = 'legacy_' || id WHERE syncId = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_syncId ON transactions(syncId)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_categories_type_name ON categories(type, name)"
                )
                val now = System.currentTimeMillis()
                CategoryCatalog.incomeCategories.forEachIndexed { idx, name ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO categories (name, type, sortOrder, createdAt) VALUES (?, ?, ?, ?)",
                        arrayOf<Any>(name, TransactionType.INCOME.name, idx, now)
                    )
                }
                CategoryCatalog.expenseCategories.forEachIndexed { idx, name ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO categories (name, type, sortOrder, createdAt) VALUES (?, ?, ?, ?)",
                        arrayOf<Any>(name, TransactionType.EXPENSE.name, idx, now)
                    )
                }
            }
        }

        fun getInstance(context: Context): BeHisabiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BeHisabiDatabase::class.java,
                    "behisabi_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
