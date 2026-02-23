package com.example.billspiliter.data

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class ExpenseWithMember(
    @Embedded val expense: Expense,
    @ColumnInfo(name = "payerName") val payerName: String
)
