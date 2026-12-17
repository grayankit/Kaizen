package me.ankitgrai.kaizen.data.local

import androidx.room.Entity

@Entity(
    tableName = "hourly_app_usage",
    primaryKeys = ["date", "hour", "packageName"],
)
data class HourlyAppUsageEntity(
    val date: String,
    val hour: Int,
    val packageName: String,
    val totalUsageMillis: Long,
)

@Entity(
    tableName = "hourly_app_coverage",
    primaryKeys = ["date"],
)
data class HourlyAppCoverageEntity(
    val date: String,
)
