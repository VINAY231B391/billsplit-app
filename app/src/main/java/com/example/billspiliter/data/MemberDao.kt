package com.example.billspiliter.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.OnConflictStrategy

@Dao
interface MemberDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Or your preferred conflict strategy
    suspend fun insert(member: Member): Long // <--- THIS IS THE FIX: Ensure it returns Long

    @Query("SELECT * FROM members WHERE tripId = :tripId")
    suspend fun getMembersForTripDirect(tripId: Int): List<Member>

    @Query("SELECT * FROM members WHERE tripId = :tripId")
    fun getMembersForTrip(tripId: Int): Flow<List<Member>>

    @Query("DELETE FROM members WHERE tripId = :tripId")
    suspend fun deleteMembersForTrip(tripId: Int)
}
