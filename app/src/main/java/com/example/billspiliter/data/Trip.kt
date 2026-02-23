package com.example.billspiliter.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips") // ✅ This must match your DAO queries
data class Trip(
    @PrimaryKey(autoGenerate = true) val tripId: Int = 0,
    val name: String,
    val membersCount: Int = 1,

    val createdAt: Long = System.currentTimeMillis(),
    val shareCode: String? = null


)
