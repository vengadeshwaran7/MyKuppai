package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AttendanceStatus
import com.example.model.CallConstants
import com.example.model.CollectorAttendanceRecord
import com.example.model.CollectorRole
import com.example.model.CollectorShift
import com.example.model.GarbageCollector
import com.example.model.NeighborhoodZone
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CollectorAttendanceRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val collectorsRef get() = db.collection(CallConstants.COLLECTORS_COLLECTION)
    private val attendanceRef get() = db.collection(CallConstants.ATTENDANCE_COLLECTION)

    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "Sign in required" }
        return uid
    }

    fun observeCollectors(): Flow<List<GarbageCollector>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = collectorsRef.addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, CallConstants.COLLECTORS_COLLECTION)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents
                ?.mapNotNull { it.toObject(GarbageCollector::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                ?.sortedWith(compareByDescending<GarbageCollector> { it.active }.thenBy { it.name.lowercase(Locale.US) })
                .orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeAttendanceForDate(dateKey: String): Flow<List<CollectorAttendanceRecord>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = attendanceRef
            .whereEqualTo("dateKey", dateKey)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, CallConstants.ATTENDANCE_COLLECTION)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull {
                        it.toObject(
                            CollectorAttendanceRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun saveCollector(
        existingId: String? = null,
        name: String,
        employeeCode: String,
        phone: String,
        zone: NeighborhoodZone,
        ward: String,
        role: CollectorRole,
        shift: CollectorShift,
        active: Boolean
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanCode = employeeCode.trim().uppercase(Locale.US).take(32)
            require(cleanName.length >= 2) { "Name must be at least 2 characters" }
            require(cleanCode.length >= 2) { "Employee code required" }
            val docId = existingId?.takeIf { it.isNotBlank() }
                ?: "col_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            if (existingId.isNullOrBlank()) {
                val data = hashMapOf(
                    "name" to cleanName,
                    "employeeCode" to cleanCode,
                    "phone" to phone.trim().take(24),
                    "assignedZone" to zone.id,
                    "assignedWard" to ward.trim().take(120),
                    "role" to role.id,
                    "shift" to shift.id,
                    "active" to active,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                collectorsRef.document(docId).set(data).await()
            } else {
                collectorsRef.document(docId).update(
                    mapOf(
                        "name" to cleanName,
                        "employeeCode" to cleanCode,
                        "phone" to phone.trim().take(24),
                        "assignedZone" to zone.id,
                        "assignedWard" to ward.trim().take(120),
                        "role" to role.id,
                        "shift" to shift.id,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, CallConstants.COLLECTORS_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun toggleCollectorActive(collectorId: String, active: Boolean): Result<Unit> {
        return try {
            requireUserId()
            collectorsRef.document(collectorId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${CallConstants.COLLECTORS_COLLECTION}/$collectorId")
            Result.failure(e)
        }
    }

    suspend fun deleteCollector(collectorId: String): Result<Unit> {
        return try {
            requireUserId()
            collectorsRef.document(collectorId).delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "${CallConstants.COLLECTORS_COLLECTION}/$collectorId")
            Result.failure(e)
        }
    }

    suspend fun markAttendance(
        collector: GarbageCollector,
        dateKey: String,
        status: AttendanceStatus,
        note: String,
        markedByName: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val recordId = "${dateKey}_${collector.id}"
            val docRef = attendanceRef.document(recordId)
            val nowTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            val checkIn = if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) nowTime else ""
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "status" to status.id,
                        "checkInTime" to checkIn,
                        "note" to note.trim().take(200),
                        "markedBy" to uid,
                        "markedByName" to markedByName.trim().ifBlank { "Supervisor" }.take(80),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    hashMapOf(
                        "collectorId" to collector.id,
                        "collectorName" to collector.name.take(80),
                        "employeeCode" to collector.employeeCode.take(32),
                        "zoneId" to collector.assignedZone,
                        "dateKey" to dateKey,
                        "status" to status.id,
                        "checkInTime" to checkIn,
                        "note" to note.trim().take(200),
                        "markedBy" to uid,
                        "markedByName" to markedByName.trim().ifBlank { "Supervisor" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, CallConstants.ATTENDANCE_COLLECTION)
            Result.failure(e)
        }
    }

    companion object {
        fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun offsetDateKey(daysOffset: Int): String {
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.DAY_OF_YEAR, daysOffset)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
    }
}
