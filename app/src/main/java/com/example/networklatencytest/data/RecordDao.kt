package com.example.networklatencytest.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: Record): Long

    @Delete
    suspend fun delete(record: Record)

    @Query("SELECT * FROM records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<Record>>

    @Query("SELECT * FROM records WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    fun getRecordsByTimeRange(startTime: Long, endTime: Long): Flow<List<Record>>

    @Query("SELECT categoryId, SUM(amount) as total FROM records GROUP BY categoryId")
    fun getTotalsByCategory(): Flow<List<CategoryTotal>>

    @Query("SELECT categoryId, SUM(amount) as total FROM records WHERE timestamp >= :startTime AND timestamp <= :endTime GROUP BY categoryId")
    fun getTotalsByCategoryAndTime(startTime: Long, endTime: Long): Flow<List<CategoryTotal>>

    @Query("SELECT SUM(amount) FROM records")
    fun getTotalAmount(): Flow<Double?>

    @Query("SELECT SUM(amount) FROM records WHERE timestamp >= :startTime AND timestamp <= :endTime")
    fun getTotalAmountByTime(startTime: Long, endTime: Long): Flow<Double?>
}

data class CategoryTotal(
    val categoryId: Int,
    val total: Double
)
