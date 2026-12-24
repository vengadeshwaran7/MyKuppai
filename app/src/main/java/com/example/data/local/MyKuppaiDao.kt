package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NammaKuppaiDao {

    @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
    fun observeProfile(id: String = UserProfileEntity.DEFAULT_PROFILE_ID): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM pickups ORDER BY createdAtMillis DESC")
    fun observePickups(): Flow<List<PickupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPickup(pickup: PickupEntity)

    @Query(
        "UPDATE pickups SET title = :title, address = :address, scheduledDate = :scheduledDate, " +
            "timeSlot = :timeSlot, estimatedWeightKg = :estimatedWeightKg, notes = :notes, " +
            "updatedAtMillis = :updatedAtMillis WHERE id = :id"
    )
    suspend fun updatePickupDetails(
        id: String,
        title: String,
        address: String,
        scheduledDate: String,
        timeSlot: String,
        estimatedWeightKg: Long,
        notes: String,
        updatedAtMillis: Long
    )

    @Query("UPDATE pickups SET status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updatePickupStatus(id: String, status: String, updatedAtMillis: Long)

    @Query("DELETE FROM pickups WHERE id = :id")
    suspend fun deletePickup(id: String)

    @Query("SELECT * FROM reports ORDER BY createdAtMillis DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("UPDATE reports SET status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateReportStatus(id: String, status: String, updatedAtMillis: Long)

    @Query("DELETE FROM reports WHERE id = :id")
    suspend fun deleteReport(id: String)

    @Query("SELECT * FROM waste_logs ORDER BY createdAtMillis DESC")
    fun observeWasteLogs(): Flow<List<WasteLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWasteLog(log: WasteLogEntity)

    @Query("DELETE FROM waste_logs WHERE id = :id")
    suspend fun deleteWasteLog(id: String)
}
