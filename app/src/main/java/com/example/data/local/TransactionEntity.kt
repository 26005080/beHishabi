package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.TransactionType
import java.util.UUID

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["category"]),
        Index(value = ["type"]),
        Index(value = ["syncId"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateEpochDay: Long,
    val type: TransactionType,
    val category: String,
    val description: String,
    val amountPaisa: Long,
    val account: String = "Cash",
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = newRandomSyncId(),
    val updatedAt: Long = createdAt,
    val deleted: Boolean = false
) {
    companion object {
        fun newRandomSyncId(): String =
            "tx_${UUID.randomUUID().toString().replace("-", "")}"
    }
}
