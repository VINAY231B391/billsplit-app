package com.example.billspiliter.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface TripDao {

    @Insert
    suspend fun insert(trip: Trip): Long

    @Insert
    suspend fun insertAndReturnId(trip: Trip): Long

    @Update
    suspend fun update(trip: Trip)


    @Delete
    suspend fun delete(trip: Trip)

    @Query("SELECT * FROM trips")
    fun getAllTripsFlow(): kotlinx.coroutines.flow.Flow<List<Trip>>

    @Query("SELECT * FROM trips WHERE tripId = :id LIMIT 1")
    suspend fun getTripById(id: Int): Trip
}


