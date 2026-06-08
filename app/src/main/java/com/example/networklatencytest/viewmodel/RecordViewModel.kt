package com.example.networklatencytest.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.networklatencytest.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class RecordViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: RecordRepository
    val allRecords: StateFlow<List<Record>>
    val recordsByTimeRange: StateFlow<List<Record>>
    val totalsByCategory: StateFlow<List<CategoryTotal>>
    val totalsByCategoryAndTime: StateFlow<List<CategoryTotal>>
    val totalAmount: StateFlow<Double?>
    val totalAmountByTime: StateFlow<Double?>

    private val _timeRangeType = MutableStateFlow<TimeRangeType>(TimeRangeType.ALL)
    val timeRangeType: StateFlow<TimeRangeType> = _timeRangeType

    init {
        val recordDao = AppDatabase.getDatabase(application).recordDao()
        repository = RecordRepository(recordDao)

        allRecords = repository.allRecords.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        recordsByTimeRange = repository.allRecords.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        totalsByCategory = repository.totalsByCategory.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        totalsByCategoryAndTime = repository.totalsByCategory.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        totalAmount = repository.totalAmount.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )

        totalAmountByTime = repository.totalAmount.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )
    }

    fun setTimeRange(type: TimeRangeType) {
        _timeRangeType.value = type
        refreshTimeRangeRecords()
    }

    fun refreshTimeRangeRecords() {
        val (startTime, endTime) = getTimeRange(_timeRangeType.value)
        viewModelScope.launch {
            repository.getRecordsByTimeRange(startTime, endTime)
                .collect { records ->
                    (recordsByTimeRange as MutableStateFlow).value = records
                }
        }
        viewModelScope.launch {
            repository.getTotalsByCategoryAndTime(startTime, endTime)
                .collect { totals ->
                    (totalsByCategoryAndTime as MutableStateFlow).value = totals
                }
        }
        viewModelScope.launch {
            repository.getTotalAmountByTime(startTime, endTime)
                .collect { total ->
                    (totalAmountByTime as MutableStateFlow).value = total
                }
        }
    }

    fun addRecord(amount: Double, categoryId: Int, categoryName: String, note: String) {
        viewModelScope.launch {
            val record = Record(
                amount = amount,
                categoryId = categoryId,
                categoryName = categoryName,
                note = note
            )
            repository.insert(record)
        }
    }

    fun deleteRecord(record: Record) {
        viewModelScope.launch {
            repository.delete(record)
        }
    }

    private fun getTimeRange(type: TimeRangeType): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis

        when (type) {
            TimeRangeType.TODAY -> {
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
            }
            TimeRangeType.WEEK -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
            }
            TimeRangeType.MONTH -> {
                calendar.add(Calendar.MONTH, 1)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
            }
            TimeRangeType.ALL -> {
                return Pair(0, endTime)
            }
        }

        return Pair(calendar.timeInMillis, endTime)
    }

    fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatAmount(amount: Double): String {
        return String.format("%.2f", amount)
    }
}

enum class TimeRangeType(val label: String) {
    TODAY("今天"),
    WEEK("本周"),
    MONTH("本月"),
    ALL("全部")
}
