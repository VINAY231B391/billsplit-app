package com.example.billspiliter.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "members", // 👈 force correct table name
    foreignKeys = [ForeignKey(
        entity = Trip::class,
        parentColumns = ["tripId"],
        childColumns = ["tripId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class Member(
    @PrimaryKey(autoGenerate = true) val memberId: Int = 0,
    val name: String,
    val tripId: Int
)
