package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.TransactionType

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["type", "name"], unique = true)
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
