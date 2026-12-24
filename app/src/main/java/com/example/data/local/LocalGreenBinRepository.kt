package com.example.data.local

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalGreenBinRepository(
    private val dao: NammaKuppaiDao
) {
    fun observeUserProfile(): Flow<UserProfile?> =
        dao.observeProfile().map { it?.toModel() }

    suspend fun saveUserProfile(
        displayName: String,
        zone: NeighborhoodZone,
        streetAddress: String,
        remindersEnabled: Boolean
    ): Result<Unit> {
        return try {
            val cleanName = displayName.trim().ifBlank { "NammaKuppai Resident" }.take(80)
            val cleanAddress = streetAddress.trim().take(160)
            dao.upsertProfile(
                UserProfileEntity(
                    id = UserProfileEntity.DEFAULT_PROFILE_ID,
                    displayName = cleanName,
                    neighborhoodZone = zone.id,
                    streetAddress = cleanAddress,
                    remindersEnabled = remindersEnabled,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePickups(): Flow<List<PickupRequest>> =
        dao.observePickups().map { list -> list.map { it.toModel() } }

    suspend fun createPickup(
        category: PickupCategory,
        title: String,
        address: String,
        scheduledDate: String,
        timeSlot: PickupTimeSlot,
        estimatedWeightKg: Long,
        notes: String
    ): Result<Unit> {
        return try {
            val cleanTitle = title.trim()
            val cleanAddress = address.trim()
            val cleanDate = scheduledDate.trim()
            val cleanNotes = notes.trim().take(300)
            require(cleanTitle.length in 2..80) { "Title must be between 2 and 80 characters." }
            require(cleanAddress.length in 3..160) { "Address must be between 3 and 160 characters." }
            require(cleanDate.length in 8..20) { "Invalid pickup date." }
            val boundedWeight = estimatedWeightKg.coerceIn(1L, 500L)
            val now = System.currentTimeMillis()

            dao.insertPickup(
                PickupEntity(
                    category = category.id,
                    title = cleanTitle,
                    address = cleanAddress,
                    scheduledDate = cleanDate,
                    timeSlot = timeSlot.id,
                    estimatedWeightKg = boundedWeight,
                    notes = cleanNotes,
                    status = PickupStatus.SCHEDULED.id,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePickupDetails(
        pickupId: String,
        title: String,
        address: String,
        scheduledDate: String,
        timeSlot: PickupTimeSlot,
        estimatedWeightKg: Long,
        notes: String
    ): Result<Unit> {
        return try {
            require(pickupId.isNotBlank()) { "Pickup ID must not be blank." }
            val cleanTitle = title.trim()
            val cleanAddress = address.trim()
            val cleanDate = scheduledDate.trim()
            val cleanNotes = notes.trim().take(300)
            require(cleanTitle.length in 2..80) { "Title must be between 2 and 80 characters." }
            require(cleanAddress.length in 3..160) { "Address must be between 3 and 160 characters." }
            require(cleanDate.length in 8..20) { "Invalid pickup date." }
            val boundedWeight = estimatedWeightKg.coerceIn(1L, 500L)

            dao.updatePickupDetails(
                id = pickupId,
                title = cleanTitle,
                address = cleanAddress,
                scheduledDate = cleanDate,
                timeSlot = timeSlot.id,
                estimatedWeightKg = boundedWeight,
                notes = cleanNotes,
                updatedAtMillis = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePickupStatus(pickupId: String, status: PickupStatus): Result<Unit> {
        return try {
            require(pickupId.isNotBlank()) { "Pickup ID must not be blank." }
            require(status == PickupStatus.COMPLETED || status == PickupStatus.CANCELLED) {
                "Pickup status can only transition to Completed or Cancelled."
            }
            dao.updatePickupStatus(pickupId, status.id, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePickup(pickupId: String): Result<Unit> {
        return try {
            require(pickupId.isNotBlank()) { "Pickup ID must not be blank." }
            dao.deletePickup(pickupId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeReports(): Flow<List<WasteReport>> =
        dao.observeReports().map { list -> list.map { it.toModel() } }

    suspend fun createReport(
        issueType: ReportIssueType,
        location: String,
        description: String,
        severity: ReportSeverity
    ): Result<Unit> {
        return try {
            val cleanLocation = location.trim()
            val cleanDesc = description.trim()
            require(cleanLocation.length in 3..160) { "Location must be between 3 and 160 characters." }
            require(cleanDesc.length in 5..400) { "Description must be between 5 and 400 characters." }
            val now = System.currentTimeMillis()

            dao.insertReport(
                ReportEntity(
                    issueType = issueType.id,
                    location = cleanLocation,
                    description = cleanDesc,
                    severity = severity.id,
                    status = ReportStatus.OPEN.id,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String): Result<Unit> {
        return try {
            require(reportId.isNotBlank()) { "Report ID must not be blank." }
            dao.updateReportStatus(reportId, ReportStatus.RESOLVED.id, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        return try {
            require(reportId.isNotBlank()) { "Report ID must not be blank." }
            dao.deleteReport(reportId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeWasteLogs(): Flow<List<WasteLog>> =
        dao.observeWasteLogs().map { list -> list.map { it.toModel() } }

    suspend fun logWasteDiversion(
        stream: WasteStream,
        itemLabel: String,
        weightKg: Double,
        ecoPoints: Long
    ): Result<Unit> {
        return try {
            val cleanLabel = itemLabel.trim()
            require(cleanLabel.length in 2..80) { "Item label must be between 2 and 80 characters." }
            val boundedWeight = weightKg.coerceIn(0.1, 200.0)
            val boundedPoints = ecoPoints.coerceIn(1L, 1000L)

            dao.insertWasteLog(
                WasteLogEntity(
                    stream = stream.id,
                    itemLabel = cleanLabel,
                    weightKg = boundedWeight,
                    ecoPoints = boundedPoints,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteWasteLog(logId: String): Result<Unit> {
        return try {
            require(logId.isNotBlank()) { "Log ID must not be blank." }
            dao.deleteWasteLog(logId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
