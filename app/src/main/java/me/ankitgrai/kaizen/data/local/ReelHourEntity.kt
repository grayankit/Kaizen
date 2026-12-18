package me.ankitgrai.kaizen.data.local

import androidx.room.Entity

@Entity(
    tableName = "reel_hour_counts",
    primaryKeys = ["date", "hour", "packageName"],
)
data class ReelHourEntity(
    val date: String,
    val hour: Int,
    val packageName: String,
    val swipeCount: Int,
)
