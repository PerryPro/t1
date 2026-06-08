package com.example.networklatencytest.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "records")
data class Record(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val categoryId: Int,
    val categoryName: String,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)
