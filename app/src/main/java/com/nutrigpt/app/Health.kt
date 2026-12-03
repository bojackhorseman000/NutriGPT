package com.nutrigpt.app

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.*
import org.json.JSONObject

data class HealthDay(val date: String = LocalDate.now().toString(), val steps: Long? = null, val active: Double? = null, val total: Double? = null, val sleep: Long? = null, val pulse: Long? = null, val weight: Double? = null, val fat: Double? = null) {
    fun json() = JSONObject().put("date",date).put("steps",steps ?: JSONObject.NULL).put("active_kcal",active ?: JSONObject.NULL).put("total_kcal",total ?: JSONObject.NULL).put("sleep_minutes_since_yesterday_18",sleep ?: JSONObject.NULL).put("resting_bpm",pulse ?: JSONObject.NULL).put("latest_weight_kg_30d",weight ?: JSONObject.NULL).put("latest_body_fat_percent_30d",fat ?: JSONObject.NULL)
}
object Health {
    val permissions = setOf(StepsRecord::class, ActiveCaloriesBurnedRecord::class, TotalCaloriesBurnedRecord::class, SleepSessionRecord::class, RestingHeartRateRecord::class, WeightRecord::class, BodyFatRecord::class).map { HealthPermission.getReadPermission(it) }.toSet()
    fun available(c: Context) = HealthConnectClient.getSdkStatus(c) == HealthConnectClient.SDK_AVAILABLE
    suspend fun read(c: Context): HealthDay {
        val client = HealthConnectClient.getOrCreate(c)
        val granted = client.permissionController.getGrantedPermissions()
        val zone = ZoneId.systemDefault(); val today = LocalDate.now(zone); val now = Instant.now()
        val start = today.atStartOfDay(zone).toInstant()
        val day = TimeRangeFilter.between(start, now)
        val recent = TimeRangeFilter.between(today.minusDays(29).atStartOfDay(zone).toInstant(), now)
        val sleepRange = TimeRangeFilter.between(today.minusDays(1).atTime(18,0).atZone(zone).toInstant(), now)
        suspend fun <T: Any> agg(metric: androidx.health.connect.client.aggregate.AggregateMetric<T>, range: TimeRangeFilter = day): T? = client.aggregate(AggregateRequest(setOf(metric), range))[metric]
        val steps = if (HealthPermission.getReadPermission(StepsRecord::class) in granted) agg(StepsRecord.COUNT_TOTAL) else null
        val active = if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) agg(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories else null
        val total = if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) agg(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories else null
        val sleep = if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) agg(SleepSessionRecord.SLEEP_DURATION_TOTAL,sleepRange)?.toMinutes() else null
        val pulse = if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted) agg(RestingHeartRateRecord.BPM_AVG) else null
        val weight = if (HealthPermission.getReadPermission(WeightRecord::class) in granted) client.readRecords(ReadRecordsRequest(WeightRecord::class,recent,ascendingOrder=false,pageSize=1)).records.firstOrNull()?.weight?.inKilograms else null
        val fat = if (HealthPermission.getReadPermission(BodyFatRecord::class) in granted) client.readRecords(ReadRecordsRequest(BodyFatRecord::class,recent,ascendingOrder=false,pageSize=1)).records.firstOrNull()?.percentage?.value else null
        return HealthDay(today.toString(),steps,active,total,sleep,pulse,weight,fat)
    }
}
