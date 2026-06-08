package com.example.networklatencytest.data

import kotlinx.coroutines.flow.Flow

class RecordRepository(private val recordDao: RecordDao) {
    val allRecords: Flow<List<Record>> = recordDao.getAllRecords()
    val totalsByCategory: Flow<List<CategoryTotal>> = recordDao.getTotalsByCategory()
    val totalAmount: Flow<Double?> = recordDao.getTotalAmount()

    fun getRecordsByTimeRange(startTime: Long, endTime: Long): Flow<List<Record>> {
        return recordDao.getRecordsByTimeRange(startTime, endTime)
    }

    fun getTotalsByCategoryAndTime(startTime: Long, endTime: Long): Flow<List<CategoryTotal>> {
        return recordDao.getTotalsByCategoryAndTime(startTime, endTime)
    }

    fun getTotalAmountByTime(startTime: Long, endTime: Long): Flow<Double?> {
        return recordDao.getTotalAmountByTime(startTime, endTime)
    }

    suspend fun insert(record: Record): Long {
        return recordDao.insert(record)
    }

    suspend fun delete(record: Record) {
        recordDao.delete(record)
    }
}
