package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WalkieChannel(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val zoneId: String = "ALL",
    val channelCode: String = "",
    val isOfficial: Boolean = false,
    val isEmergency: Boolean = false,
    val locked: Boolean = false,
    val createdBy: String = "",
    val createdByName: String = "",
    val activeSpeakerId: String = "",
    val activeSpeakerName: String = "",
    val activeSpeakerIsAdmin: Boolean = false,
    val activeSpeakerSince: Timestamp? = null,
    val activeSpeakerExpiresAt: Timestamp? = null,
    val lastTransmissionPreview: String = "",
    val lastTransmissionBy: String = "",
    val lastTransmissionUrgent: Boolean = false,
    val lastTransmissionAt: Timestamp? = null,
    val transmissionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasActiveSpeaker(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (activeSpeakerId.isBlank()) return false
        val expiresMs = activeSpeakerExpiresAt?.toDate()?.time ?: return true
        return expiresMs > nowMs
    }
}

@Keep
@IgnoreExtraProperties
data class WalkieTransmission(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderIsAdmin: Boolean = false,
    val senderWard: String = "",
    val voiceNoteData: String = "",
    val voiceNoteDurationSec: Long = 0L,
    val caption: String = "",
    val isUrgent: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationLabel: String = "",
    val waveformPeaks: List<Long> = emptyList(),
    val replyToId: String = "",
    val replyToSpeaker: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun hasLocation(): Boolean =
        (latitude != 0.0 || longitude != 0.0) &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
}

@Keep
@IgnoreExtraProperties
data class WalkieListenerPresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val isAdmin: Boolean = false,
    val wardOrStreet: String = "",
    val status: String = WalkiePresenceStatus.LISTENING.id,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
) {
    fun isOnline(nowMs: Long = System.currentTimeMillis(), maxStaleMs: Long = 95_000L): Boolean {
        val seenMs = lastSeenAt?.toDate()?.time ?: return false
        return (nowMs - seenMs) <= maxStaleMs
    }
}

enum class WalkiePresenceStatus(val id: String) {
    LISTENING("LISTENING"),
    TALKING("TALKING"),
    PLAYING("PLAYING");

    companion object {
        fun fromRaw(raw: String?): WalkiePresenceStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: LISTENING
    }
}

data class WalkieSettings(
    val autoPlayQueue: Boolean = true,
    val speakerphoneEnabled: Boolean = true,
    val rogerBeepEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val latchModeEnabled: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val attachGpsLocation: Boolean = false,
    val urgentAlertSound: Boolean = true
)

object WalkieConstants {
    const val FLOOR_LEASE_SECONDS = 40L
    const val PRESENCE_HEARTBEAT_MS = 30_000L
    const val PRESENCE_ONLINE_WINDOW_MS = 95_000L
    const val MAX_WAVEFORM_SAMPLES = 36
    const val MAX_CHANNELS_QUERY = 50L
    const val MAX_TRANSMISSIONS_QUERY = 100L
}
