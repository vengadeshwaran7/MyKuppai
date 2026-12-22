package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.NeighborhoodZone
import com.example.model.PickupCategory
import com.example.model.PickupRequest
import com.example.model.PickupStatus
import com.example.model.PickupTimeSlot
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.UserProfile
import com.example.model.WasteLog
import com.example.model.WasteReport
import com.example.model.WasteStream
import java.util.UUID

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String = DEFAULT_PROFILE_ID,
    val displayName: String,
    val neighborhoodZone: String,
    val streetAddress: String,
    val remindersEnabled: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): UserProfile = UserProfile(
        userId = id,
        displayName = displayName,
        neighborhoodZone = neighborhoodZone,
        streetAddress = streetAddress,
        remindersEnabled = remindersEnabled
    )

    companion object {
        const val DEFAULT_PROFILE_ID = "local_resident"
    }
}

@Entity(tableName = "pickups")
data class PickupEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val category: String = PickupCategory.BULK.id,
    val title: String,
    val address: String,
    val scheduledDate: String,
    val timeSlot: String = PickupTimeSlot.MORNING.id,
    val estimatedWeightKg: Long = 10L,
    val notes: String = "",
    val status: String = PickupStatus.SCHEDULED.id,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): PickupRequest = PickupRequest(
        id = id,
        userId = UserProfileEntity.DEFAULT_PROFILE_ID,
        category = category,
        title = title,
        address = address,
        scheduledDate = scheduledDate,
        timeSlot = timeSlot,
        estimatedWeightKg = estimatedWeightKg,
        notes = notes,
        status = status
    )
}

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val issueType: String = ReportIssueType.MISSED_PICKUP.id,
    val location: String,
    val description: String,
    val severity: String = ReportSeverity.MEDIUM.id,
    val status: String = ReportStatus.OPEN.id,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): WasteReport = WasteReport(
        id = id,
        userId = UserProfileEntity.DEFAULT_PROFILE_ID,
        issueType = issueType,
        location = location,
        description = description,
        severity = severity,
        status = status
    )
}

@Entity(tableName = "waste_logs")
data class WasteLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val stream: String = WasteStream.RECYCLING.id,
    val itemLabel: String,
    val weightKg: Double = 1.0,
    val ecoPoints: Long = 10L,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): WasteLog = WasteLog(
        id = id,
        userId = UserProfileEntity.DEFAULT_PROFILE_ID,
        stream = stream,
        itemLabel = itemLabel,
        weightKg = weightKg,
        ecoPoints = ecoPoints
    )
}
