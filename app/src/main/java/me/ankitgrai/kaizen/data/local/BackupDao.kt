package me.ankitgrai.kaizen.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BackupDao {
    @Query("SELECT * FROM daily_device_usage ORDER BY date")
    suspend fun dailyDeviceUsage(): List<DailyDeviceUsageEntity>

    @Query("SELECT * FROM daily_app_usage ORDER BY date, packageName")
    suspend fun dailyAppUsage(): List<DailyAppUsageEntity>

    @Query("SELECT * FROM daily_device_metrics ORDER BY date")
    suspend fun dailyDeviceMetrics(): List<DailyDeviceMetricsEntity>

    @Query("SELECT * FROM hourly_device_usage ORDER BY date, hour")
    suspend fun hourlyDeviceUsage(): List<HourlyDeviceUsageEntity>

    @Query("SELECT * FROM hourly_app_usage ORDER BY date, hour, packageName")
    suspend fun hourlyAppUsage(): List<HourlyAppUsageEntity>

    @Query("SELECT * FROM hourly_app_coverage ORDER BY date")
    suspend fun hourlyAppCoverage(): List<HourlyAppCoverageEntity>

    @Query("SELECT * FROM reel_sessions ORDER BY date, packageName")
    suspend fun reelSessions(): List<ReelSessionEntity>

    @Query("SELECT * FROM reel_hour_counts ORDER BY date, hour, packageName")
    suspend fun reelHourCounts(): List<ReelHourEntity>

    @Query("SELECT * FROM custom_categories ORDER BY name")
    suspend fun customCategories(): List<CustomCategoryEntity>

    @Query("SELECT * FROM app_category_overrides ORDER BY packageName")
    suspend fun appCategoryOverrides(): List<AppCategoryOverrideEntity>

    @Query("DELETE FROM daily_device_usage")
    suspend fun clearDailyDeviceUsage()

    @Query("DELETE FROM daily_app_usage")
    suspend fun clearDailyAppUsage()

    @Query("DELETE FROM daily_device_metrics")
    suspend fun clearDailyDeviceMetrics()

    @Query("DELETE FROM hourly_device_usage")
    suspend fun clearHourlyDeviceUsage()

    @Query("DELETE FROM hourly_app_usage")
    suspend fun clearHourlyAppUsage()

    @Query("DELETE FROM hourly_app_coverage")
    suspend fun clearHourlyAppCoverage()

    @Query("DELETE FROM reel_sessions")
    suspend fun clearReelSessions()

    @Query("DELETE FROM reel_hour_counts")
    suspend fun clearReelHourCounts()

    @Query("DELETE FROM custom_categories")
    suspend fun clearCustomCategories()

    @Query("DELETE FROM app_category_overrides")
    suspend fun clearAppCategoryOverrides()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyDeviceUsage(rows: List<DailyDeviceUsageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyAppUsage(rows: List<DailyAppUsageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyDeviceMetrics(rows: List<DailyDeviceMetricsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHourlyDeviceUsage(rows: List<HourlyDeviceUsageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHourlyAppUsage(rows: List<HourlyAppUsageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHourlyAppCoverage(rows: List<HourlyAppCoverageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReelSessions(rows: List<ReelSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReelHourCounts(rows: List<ReelHourEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCategories(rows: List<CustomCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppCategoryOverrides(rows: List<AppCategoryOverrideEntity>)
}
