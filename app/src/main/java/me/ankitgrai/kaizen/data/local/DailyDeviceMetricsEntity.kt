package me.ankitgrai.kaizen.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_device_metrics")
data class DailyDeviceMetricsEntity(
    @PrimaryKey val date: String,
    val unlockCount: Int,
    val firstPickupMinute: Int?,
)
