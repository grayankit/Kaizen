package me.ankitgrai.kaizen.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface UsageHistoryDao {
    @Query(
        """
        SELECT * FROM daily_device_usage
        WHERE date >= :start AND date <= :end
        ORDER BY date
        """
    )
    suspend fun deviceUsageBetween(
        start: String,
        end: String
    ): List<DailyDeviceUsageEntity>

    @Query(
        """
        SELECT * FROM daily_device_usage
        WHERE date <= :end
        ORDER BY date
        """
    )
    suspend fun deviceUsageUntil(end: String): List<DailyDeviceUsageEntity>

    @Upsert
    suspend fun upsertDeviceDays(days: List<DailyDeviceUsageEntity>)

    @Query(
        """
        SELECT * FROM hourly_device_usage
        WHERE date = :date
        ORDER BY hour
        """
    )
    suspend fun hoursOnDate(date: String): List<HourlyDeviceUsageEntity>

    @Upsert
    suspend fun upsertDeviceHours(hours: List<HourlyDeviceUsageEntity>)

    @Query(
        """
        SELECT packageName, SUM(totalUsageMillis) AS totalUsageMillis
        FROM daily_app_usage
        WHERE date >= :start AND date <= :end
        GROUP BY packageName
        ORDER BY totalUsageMillis DESC
        """
    )
    suspend fun appUsageTotalsBetween(
        start: String,
        end: String
    ): List<AppUsageTotal>

    @Query(
        """
        SELECT * FROM daily_app_usage
        WHERE packageName = :packageName AND date <= :end
        ORDER BY date
        """
    )
    suspend fun appUsageUntil(
        packageName: String,
        end: String
    ): List<DailyAppUsageEntity>

    @Upsert
    suspend fun upsertAppDays(days: List<DailyAppUsageEntity>)

    @Query(
        """
        SELECT * FROM hourly_app_usage
        WHERE packageName = :packageName AND date = :date
        ORDER BY hour
        """
    )
    suspend fun appHoursOnDate(
        packageName: String,
        date: String,
    ): List<HourlyAppUsageEntity>

    @Query(
        """
        DELETE FROM hourly_app_usage
        WHERE date >= :start AND date <= :end
        """
    )
    suspend fun deleteAppHoursBetween(start: String, end: String)

    @Query(
        """
        DELETE FROM hourly_app_usage
        WHERE date = :date
        """
    )
    suspend fun deleteAppHoursOnDate(date: String)

    @Upsert
    suspend fun upsertAppHours(hours: List<HourlyAppUsageEntity>)

    @Query("SELECT COUNT(*) FROM hourly_app_coverage WHERE date = :date")
    suspend fun appHourCoverageCount(date: String): Int

    @Upsert
    suspend fun upsertAppHourCoverage(days: List<HourlyAppCoverageEntity>)

    @Query(
        """
        SELECT * FROM daily_device_metrics
        WHERE date >= :start AND date <= :end
        ORDER BY date
        """
    )
    suspend fun deviceMetricsBetween(
        start: String,
        end: String,
    ): List<DailyDeviceMetricsEntity>

    @Upsert
    suspend fun upsertDeviceMetrics(metrics: List<DailyDeviceMetricsEntity>)
}

data class AppUsageTotal(
    val packageName: String,
    val totalUsageMillis: Long
)
