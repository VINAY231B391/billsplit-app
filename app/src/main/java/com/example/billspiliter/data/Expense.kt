package com.example.billspiliter.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = Member::class,   // ✅ reference correct entity
            parentColumns = ["memberId"],
            childColumns = ["paidById"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Trip::class,
            parentColumns = ["tripId"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("paidById"), Index("tripId")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) val expenseId: Int = 0,
    val amount: Double,
    val description: String,
    val tripId: Int,
    val paidById: Int,
    val timestamp: Long = System.currentTimeMillis()
)