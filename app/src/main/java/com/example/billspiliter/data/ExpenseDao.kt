package com.example.billspiliter.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense): Long

    // 👉 Plain list for uploads / one-shot reads
    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY expenseId DESC")
    suspend fun getExpensesForTripDirect(tripId: Int): List<Expense>

    // 👉 Flow for UI screens that observe changes
    @Transaction
    @Query("""
        SELECT e.*, m.name AS payerName
        FROM expenses e
        JOIN members m ON m.memberId = e.paidById
        WHERE e.tripId = :tripId
        ORDER BY e.expenseId DESC
    """)
    fun getExpensesWithMemberFlow(tripId: Int): Flow<List<ExpenseWithMember>>
}
