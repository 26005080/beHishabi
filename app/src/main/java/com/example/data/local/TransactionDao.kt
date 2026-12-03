package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

data class TypeTotals(
    val incomePaisa: Long,
    val expensePaisa: Long
) {
    val netPaisa: Long get() = incomePaisa - expensePaisa
}

data class CategoryTotal(
    val category: String,
    val type: TransactionType,
    val totalPaisa: Long,
    val txCount: Int
)

data class DailyTotal(
    val dateEpochDay: Long,
    val incomePaisa: Long,
    val expensePaisa: Long
) {
    val netPaisa: Long get() = incomePaisa - expensePaisa
}

data class DataSummary(
    val totalCount: Int,
    val minDateEpochDay: Long?,
    val maxDateEpochDay: Long?,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val incomeCount: Int = 0
) {
    val netPaisa: Long get() = totalIncomePaisa - totalExpensePaisa
}

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions WHERE deleted = 0 ORDER BY dateEpochDay DESC, id DESC")
    fun getAllOrderedDesc(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted = 0 ORDER BY dateEpochDay ASC, id ASC")
    fun getAllOrderedAsc(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted = 0 ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getAllSnapshotAsc(): List<TransactionEntity>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllIncludingDeletedSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE deleted = 0")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAllIncludingDeleted(): Int

    @Query(
        """
        SELECT 
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS incomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS expensePaisa
        FROM transactions
        WHERE deleted = 0 AND dateEpochDay = :epochDay
        """
    )
    fun getTotalsForDate(epochDay: Long): Flow<TypeTotals>

    @Query(
        """
        SELECT 
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS incomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS expensePaisa
        FROM transactions
        WHERE deleted = 0 AND dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        """
    )
    fun getTotalsInRange(startEpochDay: Long, endEpochDay: Long): Flow<TypeTotals>

    @Query(
        """
        SELECT 
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS incomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS expensePaisa
        FROM transactions
        WHERE deleted = 0 AND dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        """
    )
    suspend fun getTotalsInRangeOnce(startEpochDay: Long, endEpochDay: Long): TypeTotals

    @Query(
        """
        SELECT 
            dateEpochDay,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS incomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS expensePaisa
        FROM transactions
        WHERE deleted = 0 AND dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        GROUP BY dateEpochDay
        ORDER BY dateEpochDay DESC
        """
    )
    fun getDailyTotalsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<DailyTotal>>

    @Query(
        """
        SELECT 
            dateEpochDay,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS incomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS expensePaisa
        FROM transactions
        WHERE deleted = 0
        GROUP BY dateEpochDay
        ORDER BY dateEpochDay DESC
        """
    )
    fun getAllDailyTotals(): Flow<List<DailyTotal>>

    @Query(
        """
        SELECT 
            category,
            type,
            COALESCE(SUM(amountPaisa), 0) AS totalPaisa,
            COUNT(*) AS txCount
        FROM transactions
        WHERE deleted = 0
        GROUP BY category, type
        ORDER BY totalPaisa DESC
        """
    )
    fun getCategoryTotals(): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT 
            category,
            type,
            COALESCE(SUM(amountPaisa), 0) AS totalPaisa,
            COUNT(*) AS txCount
        FROM transactions
        WHERE deleted = 0 AND dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        GROUP BY category, type
        ORDER BY totalPaisa DESC
        """
    )
    fun getCategoryTotalsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT 
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS incomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS expensePaisa
        FROM transactions
        WHERE deleted = 0
        """
    )
    fun getAllTimeTotals(): Flow<TypeTotals>

    @Query(
        """
        SELECT 
            COUNT(*) AS totalCount,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN 1 ELSE 0 END), 0) AS incomeCount,
            MIN(dateEpochDay) AS minDateEpochDay,
            MAX(dateEpochDay) AS maxDateEpochDay,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountPaisa ELSE 0 END), 0) AS totalIncomePaisa,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountPaisa ELSE 0 END), 0) AS totalExpensePaisa
        FROM transactions
        WHERE deleted = 0
        """
    )
    fun getDataSummary(): Flow<DataSummary>

    @Query(
        """
        SELECT * FROM transactions
        WHERE deleted = 0 AND description LIKE '%' || :query || '%'
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    fun searchByDescription(query: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted = 0 AND category = :category ORDER BY dateEpochDay DESC, id DESC")
    fun getByCategory(category: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted = 0 AND dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay DESC, id DESC")
    fun getInRangeDesc(startEpochDay: Long, endEpochDay: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted = 0 AND dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getInRangeDescOnce(startEpochDay: Long, endEpochDay: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE deleted = 0 ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getAllOrderedDescOnce(): List<TransactionEntity>

    @Query(
        """
        SELECT description FROM transactions
        WHERE deleted = 0 AND TRIM(description) != ''
        GROUP BY description
        ORDER BY CASE WHEN type = :preferredType THEN 0 ELSE 1 END, MAX(updatedAt) DESC, COUNT(*) DESC
        LIMIT 300
        """
    )
    fun getSuggestedDescriptions(preferredType: TransactionType): Flow<List<String>>

    @Query("SELECT MAX(dateEpochDay) FROM transactions WHERE deleted = 0")
    suspend fun getMaxDateEpochDay(): Long?

    @Query("SELECT MIN(dateEpochDay) FROM transactions WHERE deleted = 0")
    suspend fun getMinDateEpochDay(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("UPDATE transactions SET category = :newCategory, updatedAt = :updatedAt WHERE type = :type AND category = :oldCategory AND deleted = 0")
    suspend fun renameCategoryInTransactions(
        type: TransactionType,
        oldCategory: String,
        newCategory: String,
        updatedAt: Long
    )

    @Query("SELECT COUNT(*) FROM transactions WHERE deleted = 0 AND type = :type AND category = :category")
    suspend fun countByTypeAndCategory(type: TransactionType, category: String): Int

    @Query("UPDATE transactions SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteById(id: Long, updatedAt: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("DELETE FROM transactions WHERE syncId LIKE 'tx_%' AND createdAt BETWEEN 1700000000000 AND 1700000010000")
    suspend fun deleteAutoSeededDemoRows()
}
