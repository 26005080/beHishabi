package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(raw: String): TransactionType = TransactionType.valueOf(raw)
}
