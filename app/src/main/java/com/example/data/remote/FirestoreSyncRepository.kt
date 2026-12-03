package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.repository.TransactionRepository
import com.example.domain.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CloudBackupSummary(
    val txCount: Int,
    val categoryCount: Int,
    val syncedAtMillis: Long
)

data class CloudSyncResult(
    val pushedCount: Int,
    val pulledCount: Int,
    val syncedAtMillis: Long,
    val backupSummary: CloudBackupSummary? = null
)

data class CloudRestoreResult(
    val restoredCount: Int,
    val syncedAtMillis: Long
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val localRepository: TransactionRepository,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null
) {
    constructor(context: Context, localRepository: TransactionRepository) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localRepository = localRepository,
        appContext = context.applicationContext
    )

    private val syncMutex = Mutex()
    private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

    companion object {
        private const val MANUAL_BACKUP_DOC_ID = "manual_latest"
        private const val BACKUP_CHUNK_TX_LIMIT = 1500
    }

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Google সাইন-ইন প্রয়োজন।")
        check(uid == expectedUid) { "ব্যবহারকারীর অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
        return uid
    }

    private fun currentLocalWipeMillis(): Long =
        appContext?.let { localRepository.getLocalWipeTimestampMillis(it) } ?: 0L

    fun observeRemoteTransactions(userId: String): Flow<List<CloudTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        userId: String,
        email: String?,
        displayName: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "users/$userId"
        try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().awaitTask()
            if (existing.exists()) {
                val updates = buildMap<String, Any> {
                    if (!email.isNullOrBlank()) put("email", email.take(320))
                    if (!displayName.isNullOrBlank()) put("displayName", displayName.take(120))
                    put("lastSyncedAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).awaitTask()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    if (!email.isNullOrBlank()) put("email", email.take(320))
                    if (!displayName.isNullOrBlank()) put("displayName", displayName.take(120))
                    put("lastSyncedAt", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Performs full two-way sync between local Room and Firestore `/users/{uid}/transactions`.
     * When [saveManualBackup] is true and local active data exists, also writes an immutable
     * restore snapshot under `/users/{uid}/backups/manual_latest`.
     */
    suspend fun syncAllWithCloud(
        userId: String,
        email: String?,
        displayName: String?,
        saveManualBackup: Boolean = false
    ): Result<CloudSyncResult> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val collectionPath = "users/$userId/transactions"
            try {
                val uid = requireUserId(userId)
                upsertUserProfile(uid, email, displayName).getOrThrow()

                val snapshot = db.collection("users")
                    .document(uid)
                    .collection("transactions")
                    .get()
                    .awaitTask()

                val remoteList = snapshot.toObjects(
                    CloudTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val remoteIds = remoteList.map { it.id }.toHashSet()

                val plan = localRepository.reconcileRemoteTransactions(
                    remoteTransactions = remoteList,
                    minRemoteUpdatedAtMillis = currentLocalWipeMillis()
                )
                val toPush = plan.transactionsToPush.filter { isValidForRules(it) }

                var pushed = 0
                val colRef = db.collection("users").document(uid).collection("transactions")
                for (chunk in toPush.chunked(400)) {
                    val batch = db.batch()
                    for (tx in chunk) {
                        val docRef = colRef.document(tx.syncId)
                        if (tx.syncId in remoteIds) {
                            batch.update(docRef, CloudTransaction.toUpdateMap(tx))
                        } else {
                            batch.set(docRef, CloudTransaction.toCreateMap(uid, tx))
                        }
                        pushed++
                    }
                    batch.commit().awaitTask()
                }

                // Update lastSyncedAt on profile
                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "lastSyncedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .awaitTask()

                val nowMillis = System.currentTimeMillis()
                val backupSummary = if (saveManualBackup) {
                    val activeTx = localRepository.getAllActiveSnapshotAsc()
                    if (activeTx.isNotEmpty()) {
                        saveManualBackupSnapshotLocked(uid, activeTx, nowMillis)
                    } else {
                        fetchManualBackupSummaryLocked(uid)
                    }
                } else {
                    fetchManualBackupSummaryLocked(uid)
                }

                Result.success(
                    CloudSyncResult(
                        pushedCount = pushed,
                        pulledCount = plan.appliedFromRemoteCount,
                        syncedAtMillis = nowMillis,
                        backupSummary = backupSummary
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FirestoreSync", "Full sync failed", e)
                handleFirestoreError(e, OperationType.WRITE, collectionPath)
                Result.failure(e)
            }
        }
    }

    /**
     * Reconciles a realtime snapshot list from Firestore into local Room.
     */
    suspend fun applyRemoteSnapshot(
        userId: String,
        remoteList: List<CloudTransaction>
    ): Result<Int> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                requireUserId(userId)
                val plan = localRepository.reconcileRemoteTransactions(
                    remoteTransactions = remoteList,
                    minRemoteUpdatedAtMillis = currentLocalWipeMillis()
                )
                Result.success(plan.appliedFromRemoteCount)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "users/$userId/transactions")
                Result.failure(e)
            }
        }
    }

    /**
     * Clears the active synced `/users/{uid}/transactions` documents after user explicitly
     * wipes all local data, while preserving `/users/{uid}/backups/manual_latest` for restore.
     */
    suspend fun clearCloudActiveTransactions(userId: String): Result<Unit> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val path = "users/$userId/transactions"
            try {
                val uid = requireUserId(userId)
                val colRef = db.collection("users").document(uid).collection("transactions")
                val snapshot = colRef.get().awaitTask()
                val docs = snapshot.documents
                for (chunk in docs.chunked(400)) {
                    val batch = db.batch()
                    for (doc in chunk) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().awaitTask()
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, path)
                Result.failure(e)
            }
        }
    }

    suspend fun fetchManualBackupSummary(userId: String): CloudBackupSummary? =
        withContext(Dispatchers.IO) {
            try {
                val uid = requireUserId(userId)
                fetchManualBackupSummaryLocked(uid)
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Restores the user's manually-synced Gmail backup into local Room and re-populates
     * active `/users/{uid}/transactions` so everything stays in sync.
     */
    suspend fun restoreFromManualBackup(
        userId: String,
        email: String?,
        displayName: String?
    ): Result<CloudRestoreResult> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val context = appContext ?: return@withContext Result.failure(
                IllegalStateException("Application context unavailable")
            )
            val backupPath = "users/$userId/backups/$MANUAL_BACKUP_DOC_ID"
            try {
                val uid = requireUserId(userId)
                val backupDocRef = db.collection("users")
                    .document(uid)
                    .collection("backups")
                    .document(MANUAL_BACKUP_DOC_ID)

                val backupSnap = backupDocRef.get().awaitTask()
                val restoredCategories: List<CategoryEntity>
                val restoredTransactions: List<TransactionEntity>
                var backupTimestamp = System.currentTimeMillis()

                if (backupSnap.exists()) {
                    val catJson = backupSnap.getString("categoriesJson").orEmpty()
                    restoredCategories = decodeCategoriesJson(catJson)
                    backupTimestamp = backupSnap.getLong("clientSyncedAt") ?: backupTimestamp

                    val chunkSnaps = backupDocRef.collection("chunks")
                        .get()
                        .awaitTask()
                        .documents
                        .sortedBy { it.getLong("chunkIndex") ?: 0L }

                    val txList = ArrayList<TransactionEntity>()
                    for (chunkDoc in chunkSnaps) {
                        val payload = chunkDoc.getString("payloadJson").orEmpty()
                        txList.addAll(decodeTransactionsJson(payload))
                    }
                    restoredTransactions = txList
                } else {
                    // Fallback to active cloud transactions if user manually synced on an earlier version
                    restoredCategories = emptyList()
                    val txDocs = db.collection("users")
                        .document(uid)
                        .collection("transactions")
                        .get()
                        .awaitTask()
                        .toObjects(
                            CloudTransaction::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    restoredTransactions = txDocs
                        .filter { !it.deleted }
                        .mapNotNull { it.toLocalEntity() }
                }

                if (restoredTransactions.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("কোনো সংরক্ষিত Gmail ব্যাকআপ পাওয়া যায়নি")
                    )
                }

                val restoredCount = localRepository.replaceAllWithRestoredData(
                    context = context,
                    transactions = restoredTransactions,
                    categories = restoredCategories
                )

                // Re-populate active `/users/{uid}/transactions` to match restored state
                upsertUserProfile(uid, email, displayName)
                val activeCol = db.collection("users").document(uid).collection("transactions")
                val existingRemoteIds = activeCol.get().awaitTask().documents.map { it.id }.toHashSet()
                val localRestored = localRepository.getAllActiveSnapshotAsc().filter { isValidForRules(it) }
                for (chunk in localRestored.chunked(400)) {
                    val batch = db.batch()
                    for (tx in chunk) {
                        val docRef = activeCol.document(tx.syncId)
                        if (tx.syncId in existingRemoteIds) {
                            batch.update(docRef, CloudTransaction.toUpdateMap(tx))
                        } else {
                            batch.set(docRef, CloudTransaction.toCreateMap(uid, tx))
                        }
                    }
                    batch.commit().awaitTask()
                }

                Result.success(
                    CloudRestoreResult(
                        restoredCount = restoredCount,
                        syncedAtMillis = backupTimestamp
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FirestoreSync", "Restore failed", e)
                handleFirestoreError(e, OperationType.GET, backupPath)
                Result.failure(e)
            }
        }
    }

    private suspend fun saveManualBackupSnapshotLocked(
        uid: String,
        activeTransactions: List<TransactionEntity>,
        nowMillis: Long
    ): CloudBackupSummary {
        val categories = localRepository.getAllCategoriesSnapshot()
        val categoriesJson = encodeCategoriesJson(categories)
        val chunks = activeTransactions.chunked(BACKUP_CHUNK_TX_LIMIT)

        val backupDocRef = db.collection("users")
            .document(uid)
            .collection("backups")
            .document(MANUAL_BACKUP_DOC_ID)

        val chunksCol = backupDocRef.collection("chunks")
        chunks.forEachIndexed { idx, list ->
            val chunkPayload = encodeTransactionsJson(list)
            val chunkDoc = chunksCol.document("chunk_$idx")
            chunkDoc.set(
                mapOf(
                    "userId" to uid,
                    "chunkIndex" to idx,
                    "payloadJson" to chunkPayload,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
        }

        // Remove any stale higher-index chunks from larger older backups
        val existingChunks = chunksCol.get().awaitTask().documents
        val staleChunks = existingChunks.filter { doc ->
            val idx = (doc.getLong("chunkIndex") ?: -1L).toInt()
            idx >= chunks.size || idx < 0
        }
        if (staleChunks.isNotEmpty()) {
            for (group in staleChunks.chunked(400)) {
                val batch = db.batch()
                group.forEach { batch.delete(it.reference) }
                batch.commit().awaitTask()
            }
        }

        val existingMeta = backupDocRef.get().awaitTask()
        val createdAtValue: Any = existingMeta.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
        backupDocRef.set(
            mapOf(
                "userId" to uid,
                "txCount" to activeTransactions.size,
                "categoryCount" to categories.size,
                "chunkCount" to chunks.size,
                "categoriesJson" to categoriesJson,
                "clientSyncedAt" to nowMillis,
                "createdAt" to createdAtValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).awaitTask()

        return CloudBackupSummary(
            txCount = activeTransactions.size,
            categoryCount = categories.size,
            syncedAtMillis = nowMillis
        )
    }

    private suspend fun fetchManualBackupSummaryLocked(uid: String): CloudBackupSummary? {
        val backupSnap = db.collection("users")
            .document(uid)
            .collection("backups")
            .document(MANUAL_BACKUP_DOC_ID)
            .get()
            .awaitTask()

        if (backupSnap.exists()) {
            val txCount = (backupSnap.getLong("txCount") ?: 0L).toInt()
            val catCount = (backupSnap.getLong("categoryCount") ?: 0L).toInt()
            val syncedAt = backupSnap.getLong("clientSyncedAt")
                ?: backupSnap.getTimestamp("updatedAt")?.toDate()?.time
                ?: 0L
            if (txCount > 0) {
                return CloudBackupSummary(txCount, catCount, syncedAt)
            }
        }
        return null
    }

    private fun encodeCategoriesJson(categories: List<CategoryEntity>): String {
        val arr = JSONArray()
        for (cat in categories) {
            arr.put(
                JSONObject().apply {
                    put("n", cat.name)
                    put("t", cat.type.name)
                    put("o", cat.sortOrder)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCategoriesJson(raw: String): List<CategoryEntity> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("n").trim()
                    val typeName = obj.optString("t")
                    val type = TransactionType.entries.firstOrNull { it.name == typeName } ?: continue
                    val order = obj.optInt("o", i)
                    if (name.isNotEmpty()) {
                        add(CategoryEntity(name = name, type = type, sortOrder = order))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeTransactionsJson(list: List<TransactionEntity>): String {
        val arr = JSONArray()
        for (tx in list) {
            arr.put(
                JSONObject().apply {
                    put("s", tx.syncId)
                    put("d", tx.dateEpochDay)
                    put("t", tx.type.name)
                    put("c", tx.category)
                    put("m", tx.description)
                    put("a", tx.amountPaisa)
                    put("k", tx.account)
                    put("ca", tx.createdAt)
                    put("ua", tx.updatedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeTransactionsJson(raw: String): List<TransactionEntity> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val syncId = obj.optString("s").ifBlank { TransactionEntity.newRandomSyncId() }
                    val epochDay = obj.optLong("d", 0L)
                    val typeName = obj.optString("t")
                    val type = TransactionType.entries.firstOrNull { it.name == typeName } ?: TransactionType.EXPENSE
                    val category = obj.optString("c").trim()
                    val desc = obj.optString("m", "")
                    val amountPaisa = obj.optLong("a", 0L)
                    val account = obj.optString("k", "Cash").ifBlank { "Cash" }
                    val createdAt = obj.optLong("ca", System.currentTimeMillis())
                    val updatedAt = obj.optLong("ua", createdAt)
                    if (category.isNotEmpty() && amountPaisa > 0L) {
                        add(
                            TransactionEntity(
                                dateEpochDay = epochDay,
                                type = type,
                                category = category,
                                description = desc,
                                amountPaisa = amountPaisa,
                                account = account,
                                createdAt = createdAt,
                                syncId = syncId,
                                updatedAt = updatedAt,
                                deleted = false
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isValidForRules(tx: TransactionEntity): Boolean {
        return validIdRegex.matches(tx.syncId) &&
            tx.amountPaisa in 1L..1_000_000_000_000L &&
            tx.category.isNotBlank() &&
            tx.dateEpochDay in -36524L..100000L
    }
}
