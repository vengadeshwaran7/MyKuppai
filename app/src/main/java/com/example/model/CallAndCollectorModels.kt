package com.example.model

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object CallConstants {
    const val ADMIN_SUPPORT_CALLEE_ID = "admin_support"
    const val CALL_ROOMS_COLLECTION = "callRooms"
    const val CALLER_CANDIDATES_SUB = "callerCandidates"
    const val CALLEE_CANDIDATES_SUB = "calleeCandidates"
    const val COLLECTORS_COLLECTION = "collectors"
    const val ATTENDANCE_COLLECTION = "collectorAttendance"
}

enum class CallType(val id: String) {
    VOICE("VOICE"),
    VIDEO("VIDEO");

    companion object {
        fun fromRaw(raw: String): CallType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: VOICE
    }
}

enum class CallStatus(val id: String) {
    RINGING("RINGING"),
    ACCEPTED("ACCEPTED"),
    REJECTED("REJECTED"),
    ENDED("ENDED");

    companion object {
        fun fromRaw(raw: String): CallStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ENDED
    }
}

@Keep
@IgnoreExtraProperties
data class CallRoom(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val callType: String = CallType.VOICE.id,
    val status: String = CallStatus.RINGING.id,
    val callerApp: String = "CITIZEN",
    val offerSdp: String = "",
    val offerType: String = "",
    val answerSdp: String = "",
    val answerType: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IceCandidateData(
    @DocumentId val id: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val candidate: String = ""
)

enum class CollectorRole(val id: String, @StringRes val labelRes: Int) {
    DRIVER("DRIVER", R.string.collector_role_driver),
    LOADER("LOADER", R.string.collector_role_loader),
    SWEEPER("SWEEPER", R.string.collector_role_sweeper),
    SUPERVISOR_ASSISTANT("SUPERVISOR_ASSISTANT", R.string.collector_role_assistant);

    companion object {
        fun fromRaw(raw: String): CollectorRole =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SWEEPER
    }
}

enum class CollectorShift(val id: String, @StringRes val labelRes: Int) {
    MORNING("MORNING", R.string.collector_shift_morning),
    AFTERNOON("AFTERNOON", R.string.collector_shift_afternoon),
    NIGHT("NIGHT", R.string.collector_shift_night);

    companion object {
        fun fromRaw(raw: String): CollectorShift =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MORNING
    }
}

@Keep
@IgnoreExtraProperties
data class GarbageCollector(
    @DocumentId val id: String = "",
    val name: String = "",
    val employeeCode: String = "",
    val phone: String = "",
    val assignedZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val assignedWard: String = "",
    val role: String = CollectorRole.SWEEPER.id,
    val shift: String = CollectorShift.MORNING.id,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AttendanceStatus(val id: String, @StringRes val labelRes: Int) {
    PRESENT("PRESENT", R.string.attendance_present),
    LATE("LATE", R.string.attendance_late),
    ABSENT("ABSENT", R.string.attendance_absent),
    ON_LEAVE("ON_LEAVE", R.string.attendance_on_leave);

    companion object {
        fun fromRaw(raw: String): AttendanceStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ABSENT
    }
}

@Keep
@IgnoreExtraProperties
data class CollectorAttendanceRecord(
    @DocumentId val id: String = "",
    val collectorId: String = "",
    val collectorName: String = "",
    val employeeCode: String = "",
    val zoneId: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val dateKey: String = "",
    val status: String = AttendanceStatus.PRESENT.id,
    val checkInTime: String = "",
    val note: String = "",
    val markedBy: String = "",
    val markedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
