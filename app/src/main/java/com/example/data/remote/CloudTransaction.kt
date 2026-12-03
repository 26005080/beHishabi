package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.TransactionEntity
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Keep
@IgnoreExtraProperties
data class CloudTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateEpochDay: Long = 0L,
    val type: String = TransactionType.EXPENSE.name,
    val category: String = "",
    val description: String = "",
    val amountPaisa: Long = 0L,
    val account: String = "Cash",
    val clientCreatedAt: Long = 0L,
    val clientUpdatedAt: Long = 0L,
    val deleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toTransactionType(): TransactionType =
        TransactionType.entries.firstOrNull { it.name == type } ?: TransactionType.EXPENSE

    fun toLocalEntity(): TransactionEntity? {
        if (id.isBlank() || amountPaisa <= 0L || category.isBlank()) return null
        val txType = CategoryCatalog.typeForCategory(category) ?: toTransactionType()
        return TransactionEntity(
            dateEpochDay = dateEpochDay,
            type = txType,
            category = category,
            description = description,
            amountPaisa = amountPaisa,
            account = account.ifBlank { "Cash" },
            createdAt = clientCreatedAt.coerceAtLeast(0L),
            syncId = id,
            updatedAt = clientUpdatedAt.coerceAtLeast(0L),
            deleted = deleted
        )
    }

    companion object {
        fun toCreateMap(userId: String, entity: TransactionEntity): Map<String, Any> = mapOf(
            "userId" to userId,
            "dateEpochDay" to entity.dateEpochDay,
            "type" to entity.type.name,
            "category" to entity.category.take(100),
            "description" to entity.description.take(2000),
            "amountPaisa" to entity.amountPaisa,
            "account" to entity.account.ifBlank { "Cash" }.take(80),
            "clientCreatedAt" to entity.createdAt.coerceAtLeast(0L),
            "clientUpdatedAt" to entity.updatedAt.coerceAtLeast(0L),
            "deleted" to entity.deleted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(entity: TransactionEntity): Map<String, Any> = mapOf(
            "dateEpochDay" to entity.dateEpochDay,
            "type" to entity.type.name,
            "category" to entity.category.take(100),
            "description" to entity.description.take(2000),
            "amountPaisa" to entity.amountPaisa,
            "account" to entity.account.ifBlank { "Cash" }.take(80),
            "clientUpdatedAt" to entity.updatedAt.coerceAtLeast(0L),
            "deleted" to entity.deleted,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
