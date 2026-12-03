package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.csv.CsvCodec
import com.example.data.csv.CsvParseResult
import com.example.data.local.BeHisabiDatabase
import com.example.data.local.CategoryDao
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryTotal
import com.example.data.local.DailyTotal
import com.example.data.local.DataSummary
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.TypeTotals
import com.example.data.remote.CloudTransaction
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

data class TransactionWithBalance(
    val transaction: TransactionEntity,
    val runningBalancePaisa: Long
)

data class ReconcilePlan(
    val transactionsToPush: List<TransactionEntity>,
    val appliedFromRemoteCount: Int
)

class TransactionRepository(
    private val database: BeHisabiDatabase,
    private val dao: TransactionDao = database.transactionDao(),
    private val categoryDao: CategoryDao = database.categoryDao()
) {
    private val seedMutex = Mutex()
    private val _localMutationEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    val localMutationEvents: SharedFlow<Unit> = _localMutationEvents.asSharedFlow()

    companion object {
        private const val PREFS_NAME = "behisabi_prefs"
        private const val KEY_SEED_IMPORTED = "seed_csv_imported_v1"
        private const val KEY_DEMO_PURGED_V1 = "demo_data_purged_v1"
        private const val KEY_LOCAL_WIPE_AT_MILLIS = "local_wipe_at_millis_v1"
    }

    val allTransactionsDesc: Flow<List<TransactionEntity>> = dao.getAllOrderedDesc()

    /**
     * Computes exact running balance by ordering chronologically (date ASC, insertion id ASC)
     * and accumulating in Long paisa, then returns list in newest-first order for display.
     */
    val allTransactionsWithRunningBalanceDesc: Flow<List<TransactionWithBalance>> =
        dao.getAllOrderedAsc().map { ascList ->
            var running = 0L
            val withBalance = ArrayList<TransactionWithBalance>(ascList.size)
            for (tx in ascList) {
                running += if (tx.type == TransactionType.INCOME) tx.amountPaisa else -tx.amountPaisa
                withBalance.add(TransactionWithBalance(tx, running))
            }
            withBalance.asReversed()
        }

    val allTimeTotals: Flow<TypeTotals> = dao.getAllTimeTotals()
    val dataSummary: Flow<DataSummary> = dao.getDataSummary()
    val categoryTotals: Flow<List<CategoryTotal>> = dao.getCategoryTotals()
    val allDailyTotals: Flow<List<DailyTotal>> = dao.getAllDailyTotals()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllOrdered()

    fun getTotalsForDate(epochDay: Long): Flow<TypeTotals> = dao.getTotalsForDate(epochDay)

    fun getTotalsInRange(startEpochDay: Long, endEpochDay: Long): Flow<TypeTotals> =
        dao.getTotalsInRange(startEpochDay, endEpochDay)

    fun getTotalsForMonth(yearMonth: AppYearMonth): Flow<TypeTotals> =
        dao.getTotalsInRange(yearMonth.startEpochDay, yearMonth.endEpochDay)

    fun getDailyTotalsForMonth(yearMonth: AppYearMonth): Flow<List<DailyTotal>> =
        dao.getDailyTotalsInRange(yearMonth.startEpochDay, yearMonth.endEpochDay)

    fun getDailyTotalsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<DailyTotal>> =
        dao.getDailyTotalsInRange(startEpochDay, endEpochDay)

    fun getCategoryTotalsForMonth(yearMonth: AppYearMonth): Flow<List<CategoryTotal>> =
        dao.getCategoryTotalsInRange(yearMonth.startEpochDay, yearMonth.endEpochDay)

    fun getCategoryTotalsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<CategoryTotal>> =
        dao.getCategoryTotalsInRange(startEpochDay, endEpochDay)

    fun getTransactionsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TransactionEntity>> =
        dao.getInRangeDesc(startEpochDay, endEpochDay)

    fun getTransactionsByCategory(category: String): Flow<List<TransactionEntity>> =
        dao.getByCategory(category)

    fun getSuggestedDescriptions(preferredType: TransactionType): Flow<List<String>> =
        dao.getSuggestedDescriptions(preferredType)

    suspend fun getTransactionsInRangeSnapshot(
        startEpochDay: Long?,
        endEpochDay: Long?
    ): List<TransactionEntity> = withContext(Dispatchers.IO) {
        if (startEpochDay != null && endEpochDay != null) {
            dao.getInRangeDescOnce(startEpochDay, endEpochDay)
        } else {
            dao.getAllOrderedDescOnce()
        }
    }

    suspend fun getById(id: Long): TransactionEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun getAllIncludingDeletedSnapshot(): List<TransactionEntity> = withContext(Dispatchers.IO) {
        dao.getAllIncludingDeletedSnapshot()
    }

    suspend fun getAllActiveSnapshotAsc(): List<TransactionEntity> = withContext(Dispatchers.IO) {
        dao.getAllSnapshotAsc()
    }

    suspend fun getAllCategoriesSnapshot(): List<CategoryEntity> = withContext(Dispatchers.IO) {
        categoryDao.getAllSnapshot()
    }

    fun getLocalWipeTimestampMillis(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LOCAL_WIPE_AT_MILLIS, 0L)

    fun clearLocalWipeTimestamp(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LOCAL_WIPE_AT_MILLIS, 0L)
            .apply()
    }

    suspend fun getLatestTransactionYearMonth(): AppYearMonth? = withContext(Dispatchers.IO) {
        val maxDay = dao.getMaxDateEpochDay() ?: return@withContext null
        DateUtils.fromEpochDay(maxDay).yearMonth
    }

    suspend fun getLatestTransactionEpochDay(): Long? = withContext(Dispatchers.IO) {
        dao.getMaxDateEpochDay()
    }

    suspend fun insert(transaction: TransactionEntity): Long = withContext(Dispatchers.IO) {
        val id = dao.insert(transaction)
        _localMutationEvents.tryEmit(Unit)
        id
    }

    suspend fun update(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        dao.update(transaction)
        _localMutationEvents.tryEmit(Unit)
    }

    suspend fun delete(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        dao.softDeleteById(transaction.id, System.currentTimeMillis())
        _localMutationEvents.tryEmit(Unit)
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        dao.softDeleteById(id, System.currentTimeMillis())
        _localMutationEvents.tryEmit(Unit)
    }

    suspend fun ensureDefaultCategoriesSeeded() = withContext(Dispatchers.IO) {
        if (categoryDao.countAll() > 0) return@withContext
        val now = System.currentTimeMillis()
        val defaults = buildList {
            CategoryCatalog.incomeCategories.forEachIndexed { idx, name ->
                add(CategoryEntity(name = name, type = TransactionType.INCOME, sortOrder = idx, createdAt = now))
            }
            CategoryCatalog.expenseCategories.forEachIndexed { idx, name ->
                add(CategoryEntity(name = name, type = TransactionType.EXPENSE, sortOrder = idx, createdAt = now))
            }
        }
        database.withTransaction {
            if (categoryDao.countAll() == 0) {
                categoryDao.insertAll(defaults)
            }
        }
    }

    suspend fun isCategoryValid(name: String, type: TransactionType): Boolean = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withContext false
        if (categoryDao.countAll() == 0) {
            return@withContext CategoryCatalog.isValid(trimmed, type)
        }
        categoryDao.findByTypeAndName(type, trimmed) != null
    }

    suspend fun addCategory(name: String, type: TransactionType): Result<CategoryEntity> =
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("ক্যাটাগরির নাম লিখুন"))
            }
            val existing = categoryDao.findByTypeAndName(type, trimmed)
            if (existing != null) {
                return@withContext Result.failure(IllegalStateException("এই নামে ক্যাটাগরি ইতিমধ্যে আছে"))
            }
            val nextOrder = (categoryDao.getMaxSortOrder(type) ?: -1) + 1
            val entity = CategoryEntity(
                name = trimmed,
                type = type,
                sortOrder = nextOrder,
                createdAt = System.currentTimeMillis()
            )
            val id = categoryDao.insert(entity)
            if (id <= 0L) {
                return@withContext Result.failure(IllegalStateException("ক্যাটাগরি যোগ করা যায়নি"))
            }
            Result.success(entity.copy(id = id))
        }

    suspend fun updateCategory(
        categoryId: Long,
        newName: String,
        newType: TransactionType? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("ক্যাটাগরির নাম লিখুন"))
        }
        database.withTransaction {
            val existing = categoryDao.getById(categoryId)
                ?: return@withTransaction Result.failure(IllegalStateException("ক্যাটাগরি পাওয়া যায়নি"))
            val targetType = newType ?: existing.type
            val txCount = dao.countByTypeAndCategory(existing.type, existing.name)
            if (targetType != existing.type && txCount > 0) {
                return@withTransaction Result.failure(
                    IllegalStateException("লেনদেন থাকায় এই ক্যাটাগরির ধরণ (আয়/ব্যয়) পরিবর্তন করা যাবে না")
                )
            }
            val duplicate = categoryDao.findByTypeAndName(targetType, trimmed)
            if (duplicate != null && duplicate.id != existing.id) {
                return@withTransaction Result.failure(IllegalStateException("এই নামে ক্যাটাগরি ইতিমধ্যে আছে"))
            }
            categoryDao.update(existing.copy(name = trimmed, type = targetType))
            if (existing.name != trimmed && txCount > 0) {
                dao.renameCategoryInTransactions(
                    type = existing.type,
                    oldCategory = existing.name,
                    newCategory = trimmed,
                    updatedAt = System.currentTimeMillis()
                )
                _localMutationEvents.tryEmit(Unit)
            }
            Result.success(Unit)
        }
    }

    suspend fun deleteCategory(categoryId: Long): Result<Int> = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = categoryDao.getById(categoryId)
                ?: return@withTransaction Result.failure(IllegalStateException("ক্যাটাগরি পাওয়া যায়নি"))
            val sameTypeCount = categoryDao.getAllSnapshot().count { it.type == existing.type }
            if (sameTypeCount <= 1) {
                return@withTransaction Result.failure(
                    IllegalStateException("অন্তত একটি ${existing.type.bengaliLabel} ক্যাটাগরি রাখতে হবে")
                )
            }
            val affectedTxCount = dao.countByTypeAndCategory(existing.type, existing.name)
            categoryDao.deleteById(categoryId)
            Result.success(affectedTxCount)
        }
    }

    /**
     * Ensures default categories are present with zero demo transactions on fresh launch,
     * and cleans up any legacy auto-seeded demo rows on upgrade without touching user entries.
     */
    suspend fun ensureSeedDataImported(context: Context): Boolean = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            ensureDefaultCategoriesSeeded()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadySeededLegacy = prefs.getBoolean(KEY_SEED_IMPORTED, false)
            val alreadyPurged = prefs.getBoolean(KEY_DEMO_PURGED_V1, false)
            if (!alreadyPurged) {
                if (alreadySeededLegacy) {
                    dao.deleteAutoSeededDemoRows()
                }
                prefs.edit()
                    .putBoolean(KEY_SEED_IMPORTED, true)
                    .putBoolean(KEY_DEMO_PURGED_V1, true)
                    .apply()
            } else if (!alreadySeededLegacy) {
                prefs.edit().putBoolean(KEY_SEED_IMPORTED, true).apply()
            }
            false
        }
    }

    /**
     * Permanently deletes all existing transaction records locally while preventing automatic
     * seed re-import on restart or pre-wipe cloud snapshot resurrection.
     */
    suspend fun deleteAllExistingData(context: Context): Long = withContext(Dispatchers.IO) {
        val wipeTime = System.currentTimeMillis()
        database.withTransaction {
            dao.deleteAll()
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SEED_IMPORTED, true)
            .putLong(KEY_LOCAL_WIPE_AT_MILLIS, wipeTime)
            .apply()
        wipeTime
    }

    /**
     * Replaces local transactions with restored transactions & categories from manual Gmail backup.
     */
    suspend fun replaceAllWithRestoredData(
        context: Context,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            ensureDefaultCategoriesSeeded()
            for (cat in categories) {
                if (categoryDao.findByTypeAndName(cat.type, cat.name) == null) {
                    val nextOrder = (categoryDao.getMaxSortOrder(cat.type) ?: -1) + 1
                    categoryDao.insert(
                        CategoryEntity(
                            name = cat.name,
                            type = cat.type,
                            sortOrder = nextOrder,
                            createdAt = now
                        )
                    )
                }
            }
            for (tx in transactions) {
                if (categoryDao.findByTypeAndName(tx.type, tx.category) == null) {
                    val nextOrder = (categoryDao.getMaxSortOrder(tx.type) ?: -1) + 1
                    categoryDao.insert(
                        CategoryEntity(
                            name = tx.category,
                            type = tx.type,
                            sortOrder = nextOrder,
                            createdAt = now
                        )
                    )
                }
            }
            dao.deleteAll()
            if (transactions.isNotEmpty()) {
                val refreshed = transactions.map { tx ->
                    tx.copy(
                        id = 0L,
                        updatedAt = maxOf(tx.updatedAt, now),
                        deleted = false
                    )
                }
                dao.insertAll(refreshed)
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SEED_IMPORTED, true)
            .putLong(KEY_LOCAL_WIPE_AT_MILLIS, 0L)
            .apply()
        transactions.size
    }

    suspend fun importCsv(inputStream: InputStream, replaceExisting: Boolean): CsvParseResult =
        withContext(Dispatchers.IO) {
            ensureDefaultCategoriesSeeded()
            val knownCats = categoryDao.getAllSnapshot().map { it.name to it.type }.toSet()
            val result = CsvCodec.parse(inputStream, knownCats)
            if (result.transactions.isNotEmpty()) {
                database.withTransaction {
                    if (replaceExisting) {
                        val now = System.currentTimeMillis()
                        val existing = dao.getAllIncludingDeletedSnapshot()
                        val incomingSyncIds = result.transactions.map { it.syncId }.toHashSet()
                        // Soft delete any existing records not in replacement CSV so cloud sync stays accurate
                        existing.forEach { old ->
                            if (old.syncId !in incomingSyncIds && !old.deleted) {
                                dao.softDeleteById(old.id, now)
                            }
                        }
                        for (incoming in result.transactions) {
                            val current = dao.getBySyncId(incoming.syncId)
                            if (current != null) {
                                dao.update(
                                    incoming.copy(
                                        id = current.id,
                                        updatedAt = now,
                                        deleted = false
                                    )
                                )
                            } else {
                                dao.insert(incoming.copy(updatedAt = now))
                            }
                        }
                    } else {
                        val now = System.currentTimeMillis()
                        for (incoming in result.transactions) {
                            val existing = dao.getBySyncId(incoming.syncId)
                            if (existing != null) {
                                dao.insert(
                                    incoming.copy(
                                        syncId = TransactionEntity.newRandomSyncId(),
                                        createdAt = now,
                                        updatedAt = now
                                    )
                                )
                            } else {
                                dao.insert(incoming.copy(createdAt = now, updatedAt = now))
                            }
                        }
                    }
                }
                _localMutationEvents.tryEmit(Unit)
            }
            result
        }

    suspend fun exportCsv(outputStream: OutputStream): Int = withContext(Dispatchers.IO) {
        val all = dao.getAllSnapshotAsc()
        CsvCodec.export(all, outputStream)
        all.size
    }

    /**
     * Reconciles remote Firestore transactions with local Room transactions by `syncId`
     * using deterministic last-writer-wins on `updatedAt`/`clientUpdatedAt`, without duplicating seed rows.
     */
    suspend fun reconcileRemoteTransactions(
        remoteTransactions: List<CloudTransaction>,
        minRemoteUpdatedAtMillis: Long = 0L
    ): ReconcilePlan = withContext(Dispatchers.IO) {
        database.withTransaction {
            val localAll = dao.getAllIncludingDeletedSnapshot()
            val localBySyncId = localAll.associateBy { it.syncId }
            val remoteBySyncId = remoteTransactions.associateBy { it.id }

            var appliedCount = 0
            val toInsert = ArrayList<TransactionEntity>()
            val toUpdate = ArrayList<TransactionEntity>()

            for (remote in remoteTransactions) {
                if (remote.id.isBlank()) continue
                val local = localBySyncId[remote.id]
                if (local == null) {
                    if (!remote.deleted && remote.clientUpdatedAt > minRemoteUpdatedAtMillis) {
                        remote.toLocalEntity()?.let {
                            toInsert.add(it)
                            appliedCount++
                        }
                    }
                } else if (remote.clientUpdatedAt > local.updatedAt) {
                    val mapped = remote.toLocalEntity()
                    if (mapped != null) {
                        toUpdate.add(mapped.copy(id = local.id))
                        appliedCount++
                    }
                }
            }

            if (toInsert.isNotEmpty()) {
                dao.insertAll(toInsert)
            }
            for (upd in toUpdate) {
                dao.update(upd)
            }

            // Ensure any custom categories present in synced transactions are registered locally
            val touched = (toInsert + toUpdate).filter { !it.deleted }
            for (tx in touched) {
                if (categoryDao.findByTypeAndName(tx.type, tx.category) == null) {
                    val nextOrder = (categoryDao.getMaxSortOrder(tx.type) ?: -1) + 1
                    categoryDao.insert(
                        CategoryEntity(
                            name = tx.category,
                            type = tx.type,
                            sortOrder = nextOrder,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            val toPush = ArrayList<TransactionEntity>()
            for (local in localAll) {
                val remote = remoteBySyncId[local.syncId]
                if (remote == null) {
                    if (!local.deleted) {
                        toPush.add(local)
                    }
                } else if (local.updatedAt > remote.clientUpdatedAt) {
                    toPush.add(local)
                }
            }

            ReconcilePlan(
                transactionsToPush = toPush,
                appliedFromRemoteCount = appliedCount
            )
        }
    }
}
