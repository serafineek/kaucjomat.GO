package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.HourlyBucket
import com.kaucjomat.go.domain.model.StoreMachineStats
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * Lokalne statystyki kaucjomatów wykorzystywane w trybie demo / offline,
 * aktualizowane na bieżąco po rejestracji oddanych opakowań.
 */
object SampleStoreStats {
    private val defaultSlotVolumes = linkedMapOf(
        "08:00" to 118,
        "11:00" to 210,
        "14:00" to 295,
        "17:00" to 360,
        "19:00" to 245,
        "21:00" to 96,
    )

    private val extraTodayByMachine = ConcurrentHashMap<Long, Int>()
    private val extraSlotByMachine = ConcurrentHashMap<Long, MutableMap<String, Int>>()

    fun getForMachine(machineId: Long): StoreMachineStats {
        val baseToday = when (machineId) {
            4L -> 342
            11L -> 418
            7L -> 186
            19L -> 274
            else -> 120
        }
        val baseMonth = when (machineId) {
            4L -> 8_940
            11L -> 11_320
            7L -> 5_180
            19L -> 7_410
            else -> 2_450
        }
        val avgMinutes = when (machineId) {
            4L -> 14
            11L -> 18
            7L -> 11
            19L -> 16
            else -> 15
        }

        val scaleFactor = baseToday.toDouble() / 342.0
        val extraToday = extraTodayByMachine[machineId] ?: 0
        val slotExtras = extraSlotByMachine[machineId] ?: emptyMap()

        val rawBuckets = defaultSlotVolumes.map { (label, baseVol) ->
            val scaled = (baseVol * scaleFactor).toInt().coerceAtLeast(10)
            label to (scaled + (slotExtras[label] ?: 0))
        }
        val peakValue = rawBuckets.maxOfOrNull { it.second } ?: 0
        val buckets = rawBuckets.map { (label, count) ->
            HourlyBucket(
                hourLabel = label,
                itemsCount = count,
                isPeak = peakValue > 0 && count >= (peakValue * 0.78),
            )
        }

        return StoreMachineStats(
            machineId = machineId,
            todayCount = baseToday + extraToday,
            monthCount = baseMonth + extraToday,
            avgEmptyingMinutes = avgMinutes,
            hourlyBuckets = buckets,
        )
    }

    fun recordReturn(
        machineId: Long,
        itemsCount: Int,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ) {
        if (itemsCount <= 0) return
        extraTodayByMachine.merge(machineId, itemsCount, Int::plus)
        val slotLabel = resolveSlotLabel(hourOfDay)
        val machineSlots = extraSlotByMachine.getOrPut(machineId) { ConcurrentHashMap() }
        machineSlots.merge(slotLabel, itemsCount, Int::plus)
    }

    internal fun resolveSlotLabel(hourOfDay: Int): String = when (hourOfDay) {
        in 6..9 -> "08:00"
        in 10..12 -> "11:00"
        in 13..15 -> "14:00"
        in 16..17 -> "17:00"
        in 18..19 -> "19:00"
        else -> "21:00"
    }
}
