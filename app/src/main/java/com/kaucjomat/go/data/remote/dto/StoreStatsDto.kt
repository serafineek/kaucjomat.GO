package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.HourlyBucket
import com.kaucjomat.go.domain.model.StoreMachineStats
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HourlyBucketDto(
    @SerialName("hour_label") val hourLabel: String,
    @SerialName("items_count") val itemsCount: Int = 0,
)

@Serializable
data class StoreMachineStatsDto(
    @SerialName("machine_id") val machineId: Long,
    @SerialName("today_count") val todayCount: Int = 0,
    @SerialName("month_count") val monthCount: Int = 0,
    @SerialName("avg_emptying_minutes") val avgEmptyingMinutes: Int = 14,
    @SerialName("hourly_buckets") val hourlyBuckets: List<HourlyBucketDto> = emptyList(),
) {
    fun toDomain(): StoreMachineStats {
        val peakValue = hourlyBuckets.maxOfOrNull { it.itemsCount } ?: 0
        val mappedBuckets = hourlyBuckets.map { bucket ->
            HourlyBucket(
                hourLabel = bucket.hourLabel,
                itemsCount = bucket.itemsCount.coerceAtLeast(0),
                isPeak = peakValue > 0 && bucket.itemsCount >= (peakValue * 0.78),
            )
        }
        return StoreMachineStats(
            machineId = machineId,
            todayCount = todayCount.coerceAtLeast(0),
            monthCount = monthCount.coerceAtLeast(0),
            avgEmptyingMinutes = avgEmptyingMinutes.coerceAtLeast(1),
            hourlyBuckets = mappedBuckets,
        )
    }
}
