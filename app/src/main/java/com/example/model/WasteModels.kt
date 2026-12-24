package com.example.model

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class NeighborhoodZone(
    val id: String,
    @StringRes val labelRes: Int,
    val generalDayOfWeek: Int,
    val recyclingDayOfWeek: Int,
    val compostDayOfWeek: Int,
    val ewasteDropDayLabel: String,
    val pickupWindow: String
) {
    CHENNAI_CENTRAL(
        id = "Chennai_Central",
        labelRes = R.string.zone_chennai_central,
        generalDayOfWeek = Calendar.WEDNESDAY,
        recyclingDayOfWeek = Calendar.THURSDAY,
        compostDayOfWeek = Calendar.MONDAY,
        ewasteDropDayLabel = "1st Sat",
        pickupWindow = "06:30 – 09:30"
    ),
    BENGALURU_EAST(
        id = "Bengaluru_East",
        labelRes = R.string.zone_bengaluru_east,
        generalDayOfWeek = Calendar.FRIDAY,
        recyclingDayOfWeek = Calendar.WEDNESDAY,
        compostDayOfWeek = Calendar.MONDAY,
        ewasteDropDayLabel = "2nd Sat",
        pickupWindow = "07:00 – 10:30"
    ),
    MUMBAI_WEST(
        id = "Mumbai_West",
        labelRes = R.string.zone_mumbai_west,
        generalDayOfWeek = Calendar.THURSDAY,
        recyclingDayOfWeek = Calendar.TUESDAY,
        compostDayOfWeek = Calendar.MONDAY,
        ewasteDropDayLabel = "Sat",
        pickupWindow = "07:00 – 10:00"
    ),
    DELHI_SOUTH(
        id = "Delhi_South",
        labelRes = R.string.zone_delhi_south,
        generalDayOfWeek = Calendar.SATURDAY,
        recyclingDayOfWeek = Calendar.WEDNESDAY,
        compostDayOfWeek = Calendar.MONDAY,
        ewasteDropDayLabel = "1st Sun",
        pickupWindow = "07:30 – 11:00"
    ),
    HYDERABAD_WEST(
        id = "Hyderabad_West",
        labelRes = R.string.zone_hyderabad_west,
        generalDayOfWeek = Calendar.FRIDAY,
        recyclingDayOfWeek = Calendar.TUESDAY,
        compostDayOfWeek = Calendar.THURSDAY,
        ewasteDropDayLabel = "2nd Sat",
        pickupWindow = "06:30 – 10:00"
    ),
    KOCHI_CENTRAL(
        id = "Kochi_Central",
        labelRes = R.string.zone_kochi_central,
        generalDayOfWeek = Calendar.SATURDAY,
        recyclingDayOfWeek = Calendar.TUESDAY,
        compostDayOfWeek = Calendar.THURSDAY,
        ewasteDropDayLabel = "3rd Sat",
        pickupWindow = "07:00 – 10:30"
    ),
    PUNE_WEST(
        id = "Pune_West",
        labelRes = R.string.zone_pune_west,
        generalDayOfWeek = Calendar.FRIDAY,
        recyclingDayOfWeek = Calendar.TUESDAY,
        compostDayOfWeek = Calendar.MONDAY,
        ewasteDropDayLabel = "Last Sat",
        pickupWindow = "07:00 – 10:00"
    ),
    KOLKATA_EAST(
        id = "Kolkata_East",
        labelRes = R.string.zone_kolkata_east,
        generalDayOfWeek = Calendar.THURSDAY,
        recyclingDayOfWeek = Calendar.MONDAY,
        compostDayOfWeek = Calendar.WEDNESDAY,
        ewasteDropDayLabel = "2nd Sun",
        pickupWindow = "06:30 – 09:30"
    ),
    AHMEDABAD_WEST(
        id = "Ahmedabad_West",
        labelRes = R.string.zone_ahmedabad_west,
        generalDayOfWeek = Calendar.SATURDAY,
        recyclingDayOfWeek = Calendar.WEDNESDAY,
        compostDayOfWeek = Calendar.MONDAY,
        ewasteDropDayLabel = "1st Sat",
        pickupWindow = "07:00 – 10:30"
    );

    companion object {
        fun fromRaw(raw: String?): NeighborhoodZone =
            entries.firstOrNull { it.id == raw } ?: CHENNAI_CENTRAL
    }
}

enum class WasteStream(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val binNameRes: Int
) {
    COMPOST("COMPOST", R.string.stream_compost_label, R.string.stream_compost_bin),
    RECYCLING("RECYCLING", R.string.stream_recycling_label, R.string.stream_recycling_bin),
    GENERAL("GENERAL", R.string.stream_general_label, R.string.stream_general_bin),
    EWASTE("EWASTE", R.string.stream_ewaste_label, R.string.stream_ewaste_bin),
    CIVIC_REPORT("CIVIC_REPORT", R.string.stream_civic_label, R.string.stream_civic_bin),
    EXPLORER("EXPLORER", R.string.stream_explorer_label, R.string.stream_explorer_bin),
    SCRAP("SCRAP", R.string.home_tile_scrap, R.string.scrap_screen_title),
    COMMUNITY("COMMUNITY", R.string.home_tile_community, R.string.community_title);

    companion object {
        fun fromRaw(raw: String?): WasteStream =
            entries.firstOrNull { it.id == raw } ?: COMPOST
    }
}

enum class PickupCategory(
    val id: String,
    @StringRes val labelRes: Int,
    val defaultPoints: Long
) {
    BULK("BULK", R.string.cat_bulk, 25L),
    EWASTE("EWASTE", R.string.cat_ewaste, 40L),
    GREEN_WASTE("GREEN_WASTE", R.string.cat_green_waste, 30L),
    RECYCLING("RECYCLING", R.string.cat_recycling, 35L),
    HAZARDOUS("HAZARDOUS", R.string.cat_hazardous, 45L);

    companion object {
        val bookingOptions: List<PickupCategory> = listOf(
            GREEN_WASTE,
            RECYCLING,
            HAZARDOUS,
            EWASTE
        )

        fun fromRaw(raw: String?): PickupCategory =
            entries.firstOrNull { it.id == raw } ?: GREEN_WASTE
    }
}

enum class PickupTimeSlot(
    val id: String,
    @StringRes val labelRes: Int,
    val hours: String,
    val defaultHour24: Int,
    val defaultMinute: Int,
    val defaultExactTime: String
) {
    MORNING("MORNING", R.string.slot_morning, "07:00 – 11:00", 9, 0, "09:00 AM"),
    AFTERNOON("AFTERNOON", R.string.slot_afternoon, "12:00 – 16:00", 14, 0, "02:00 PM"),
    EVENING("EVENING", R.string.slot_evening, "17:00 – 20:00", 18, 0, "06:00 PM");

    companion object {
        fun fromRaw(raw: String?): PickupTimeSlot =
            entries.firstOrNull { it.id == raw } ?: MORNING

        fun formatExactTime(hour24: Int, minute: Int): String {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
            }
            return SimpleDateFormat("hh:mm a", Locale.US).format(cal.time)
        }

        fun parseExactTime(exactTime: String, fallbackSlot: PickupTimeSlot): Pair<Int, Int> {
            val clean = exactTime.trim()
            if (clean.isNotEmpty()) {
                try {
                    val parsed = SimpleDateFormat("hh:mm a", Locale.US).parse(clean)
                    if (parsed != null) {
                        val cal = Calendar.getInstance().apply { time = parsed }
                        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
                    }
                } catch (_: Exception) {
                }
            }
            return fallbackSlot.defaultHour24 to fallbackSlot.defaultMinute
        }
    }
}

enum class PickupStatus(
    val id: String,
    @StringRes val labelRes: Int
) {
    SCHEDULED("SCHEDULED", R.string.status_scheduled),
    COMPLETED("COMPLETED", R.string.status_completed),
    CANCELLED("CANCELLED", R.string.status_cancelled);

    companion object {
        fun fromRaw(raw: String?): PickupStatus =
            entries.firstOrNull { it.id == raw } ?: SCHEDULED
    }
}

enum class ReportIssueType(
    val id: String,
    @StringRes val labelRes: Int,
    val titleEn: String,
    val titleTa: String
) {
    OPEN_DUMPING("OPEN_DUMPING", R.string.issue_open_dumping, "Open Dumping", "திறந்தவெளி குப்பை"),
    OVERFLOWING_BIN("OVERFLOWING_BIN", R.string.issue_overflowing_bin, "Overflowing Bin", "நிரம்பிய தொட்டி"),
    GARBAGE_BURNING("GARBAGE_BURNING", R.string.issue_garbage_burning, "Garbage Burning", "குப்பை எரித்தல்"),
    DRAIN_BLOCKAGE("DRAIN_BLOCKAGE", R.string.issue_drain_blockage, "Drain Blockage", "சாக்கடை அடைப்பு"),
    MISSED_PICKUP("MISSED_PICKUP", R.string.issue_missed_pickup, "Missed Pickup", "வண்டி வரவில்லை"),
    ILLEGAL_DUMPING("ILLEGAL_DUMPING", R.string.issue_illegal_dumping, "Illegal Dumping", "சட்டவிரோத குப்பை"),
    DAMAGED_BIN("DAMAGED_BIN", R.string.issue_damaged_bin, "Damaged Bin", "உடைந்த தொட்டி"),
    STREETLIGHT_ISSUE("STREETLIGHT_ISSUE", R.string.issue_streetlight, "Streetlight Issue", "தெருவிளக்கு புகார்"),
    WATER_LEAK("WATER_LEAK", R.string.issue_water_leak, "Water Leak", "குடிநீர் கசிவு");

    companion object {
        val dumpingOptions: List<ReportIssueType> = listOf(
            OPEN_DUMPING,
            OVERFLOWING_BIN,
            GARBAGE_BURNING,
            DRAIN_BLOCKAGE
        )

        fun fromRaw(raw: String?): ReportIssueType =
            entries.firstOrNull { it.id == raw } ?: OPEN_DUMPING
    }
}

enum class ReportSeverity(
    val id: String,
    @StringRes val labelRes: Int
) {
    LOW("LOW", R.string.sev_low),
    MEDIUM("MEDIUM", R.string.sev_medium),
    HIGH("HIGH", R.string.sev_high);

    companion object {
        fun fromRaw(raw: String?): ReportSeverity =
            entries.firstOrNull { it.id == raw } ?: MEDIUM
    }
}

enum class ReportStatus(
    val id: String,
    @StringRes val labelRes: Int
) {
    REPORTED("REPORTED", R.string.status_reported),
    IN_PROGRESS("IN_PROGRESS", R.string.status_in_progress),
    CLEANED("CLEANED", R.string.status_cleaned),
    OPEN("OPEN", R.string.status_reported),
    RESOLVED("RESOLVED", R.string.status_cleaned);

    fun normalized(): ReportStatus = when (this) {
        OPEN -> REPORTED
        RESOLVED -> CLEANED
        else -> this
    }

    companion object {
        val filterOptions: List<ReportStatus> = listOf(
            REPORTED,
            IN_PROGRESS,
            CLEANED
        )

        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.id == raw } ?: REPORTED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val streetAddress: String = "",
    val remindersEnabled: Boolean = true,
    val cleanStreakDays: Long = 0L,
    val lastStreakDate: String = "",
    val exploredTabs: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PickupRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = PickupCategory.GREEN_WASTE.id,
    val title: String = "",
    val address: String = "",
    val scheduledDate: String = "",
    val timeSlot: String = PickupTimeSlot.MORNING.id,
    val exactTime: String = "",
    val estimatedWeightKg: Long = 10L,
    val notes: String = "",
    val status: String = PickupStatus.SCHEDULED.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WasteReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val issueType: String = ReportIssueType.OPEN_DUMPING.id,
    val location: String = "",
    val description: String = "",
    val severity: String = ReportSeverity.MEDIUM.id,
    val status: String = ReportStatus.REPORTED.id,
    val anonymous: Boolean = false,
    val beforePhotoUri: String = "",
    val afterPhotoUri: String = "",
    val photoData: String = "",
    val afterPhotoData: String = "",
    val voiceNoteData: String = "",
    val voiceNoteDurationSec: Long = 0L,
    val aiWasteType: String = "",
    val aiSeverityScore: Long = 0L,
    val aiRoutedAuthority: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CivicNudgeTip(
    val english: String,
    val tamil: String
)

object DailyCivicNudges {
    val tips: List<CivicNudgeTip> = listOf(
        CivicNudgeTip(
            english = "Did you know? Wet waste mixed with plastic ruins an entire load of compost.",
            tamil = "தெரியுமா? ஈரக் குப்பையில் பிளாஸ்டிக் கலந்தால் முழு உரமும் வீணாகிவிடும்."
        ),
        CivicNudgeTip(
            english = "Never burn dry leaves or plastic — toxic smoke harms children and elders.",
            tamil = "இலைகள் அல்லது பிளாஸ்டிக்கை எரிக்காதீர்கள் — அதன் புகை ஆரோக்கியத்திற்கு ஆபத்தானது."
        ),
        CivicNudgeTip(
            english = "Rinse milk covers and plastic jars before dropping them in the Blue Bin.",
            tamil = "பால் கவர் மற்றும் பிளாஸ்டிக் பாட்டில்களைக் கழுவி உலர்த்தி நீலத் தொட்டியில் போடுங்கள்."
        ),
        CivicNudgeTip(
            english = "Keep old chargers, bulbs, and batteries out of regular bins — book E-Waste pickup.",
            tamil = "பழைய சார்ஜர், பேட்டரி, பல்புகளை சாதாரண குப்பையில் போடாமல் மின்-கழிவு சேகரிப்பில் கொடுங்கள்."
        )
    )

    fun tipForToday(): CivicNudgeTip {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return tips[dayOfYear % tips.size]
    }
}

@Keep
@IgnoreExtraProperties
data class WasteLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stream: String = WasteStream.RECYCLING.id,
    val itemLabel: String = "",
    val weightKg: Double = 1.0,
    val ecoPoints: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CivicStanding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val streetName: String = "",
    val ecoPoints: Long = 0L,
    val cleanStreakDays: Long = 0L,
    val pickupsCompleted: Long = 0L,
    val reportsCount: Long = 0L,
    val cleanedSpotsCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AdminRole(
    val id: String,
    @StringRes val labelRes: Int
) {
    COLLECTOR("COLLECTOR", R.string.admin_role_collector),
    LOCAL_REP("LOCAL_REP", R.string.admin_role_local_rep);

    fun defaultPostRes(): Int = when (this) {
        COLLECTOR -> R.string.admin_post_door_collector
        LOCAL_REP -> R.string.admin_post_ward_councillor
    }

    fun presetPostResList(): List<Int> = when (this) {
        COLLECTOR -> listOf(
            R.string.admin_post_door_collector,
            R.string.admin_post_truck_driver,
            R.string.admin_post_sanitation_worker,
            R.string.admin_post_ewaste_crew
        )
        LOCAL_REP -> listOf(
            R.string.admin_post_ward_councillor,
            R.string.admin_post_sanitary_inspector,
            R.string.admin_post_nodal_officer,
            R.string.admin_post_health_officer
        )
    }

    companion object {
        fun fromRaw(raw: String?): AdminRole =
            entries.firstOrNull { it.id == raw } ?: COLLECTOR
    }
}

enum class ComplaintTargetRole(
    val id: String,
    @StringRes val labelRes: Int
) {
    COLLECTOR("COLLECTOR", R.string.complaint_target_collector),
    LOCAL_REP("LOCAL_REP", R.string.complaint_target_rep),
    BOTH("BOTH", R.string.complaint_target_both);

    companion object {
        fun fromRaw(raw: String?): ComplaintTargetRole =
            entries.firstOrNull { it.id == raw } ?: LOCAL_REP
    }
}

enum class ComplaintStatus(
    val id: String,
    @StringRes val labelRes: Int
) {
    OPEN("OPEN", R.string.complaint_status_open),
    IN_PROGRESS("IN_PROGRESS", R.string.complaint_status_in_progress),
    RESOLVED("RESOLVED", R.string.complaint_status_resolved);

    companion object {
        fun fromRaw(raw: String?): ComplaintStatus =
            entries.firstOrNull { it.id == raw } ?: OPEN
    }
}

enum class DispatchStage(
    val id: String,
    @StringRes val labelRes: Int
) {
    PENDING("PENDING", R.string.dispatch_stage_pending),
    ASSIGNED("ASSIGNED", R.string.dispatch_stage_assigned),
    EN_ROUTE("EN_ROUTE", R.string.dispatch_stage_en_route),
    COLLECTED("COLLECTED", R.string.dispatch_stage_collected),
    CANCELLED("CANCELLED", R.string.status_cancelled);

    companion object {
        fun fromRaw(raw: String?): DispatchStage =
            entries.firstOrNull { it.id == raw } ?: PENDING
    }
}

enum class BroadcastPriority(
    val id: String,
    @StringRes val labelRes: Int
) {
    INFO("INFO", R.string.broadcast_priority_info),
    URGENT("URGENT", R.string.broadcast_priority_urgent);

    companion object {
        fun fromRaw(raw: String?): BroadcastPriority =
            entries.firstOrNull { it.id == raw } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class AdminProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = AdminRole.COLLECTOR.id,
    val postTitle: String = "",
    val assignedZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val wardOrVehicle: String = "",
    val onDuty: Boolean = true,
    val pickupsHandled: Long = 0L,
    val reportsResolved: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffAccessRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val requestedRole: String = AdminRole.COLLECTOR.id,
    val postTitle: String = "",
    val assignedZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val wardOrVehicle: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DispatchPickup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val citizenName: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val category: String = PickupCategory.GREEN_WASTE.id,
    val title: String = "",
    val address: String = "",
    val scheduledDate: String = "",
    val timeSlot: String = PickupTimeSlot.MORNING.id,
    val exactTime: String = "",
    val estimatedWeightKg: Long = 10L,
    val notes: String = "",
    val status: String = PickupStatus.SCHEDULED.id,
    val dispatchStage: String = DispatchStage.PENDING.id,
    val assignedCollectorId: String = "",
    val assignedCollectorName: String = "",
    val collectorNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DispatchReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterLabel: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val issueType: String = ReportIssueType.OPEN_DUMPING.id,
    val location: String = "",
    val description: String = "",
    val severity: String = ReportSeverity.MEDIUM.id,
    val status: String = ReportStatus.REPORTED.id,
    val anonymous: Boolean = false,
    val beforePhotoUri: String = "",
    val afterPhotoUri: String = "",
    val photoData: String = "",
    val afterPhotoData: String = "",
    val voiceNoteData: String = "",
    val voiceNoteDurationSec: Long = 0L,
    val assignedToId: String = "",
    val assignedToName: String = "",
    val resolutionNote: String = "",
    val aiWasteType: String = "",
    val aiSeverityScore: Long = 0L,
    val aiRoutedAuthority: String = "",
    val aiVerificationStatus: String = "",
    val aiVerificationReason: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WardBroadcast(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = AdminRole.LOCAL_REP.id,
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val title: String = "",
    val message: String = "",
    val priority: String = BroadcastPriority.INFO.id,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ComplaintThread(
    @DocumentId val id: String = "",
    val citizenId: String = "",
    val citizenName: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val targetRole: String = ComplaintTargetRole.LOCAL_REP.id,
    val subject: String = "",
    val status: String = ComplaintStatus.OPEN.id,
    val lastMessagePreview: String = "",
    val lastSenderName: String = "",
    val lastSenderRole: String = "CITIZEN",
    val assignedStaffId: String = "",
    val assignedStaffName: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ComplaintMessage(
    @DocumentId val id: String = "",
    val complaintId: String = "",
    val citizenId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "CITIZEN",
    val senderPost: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CivicVideoScene(
    val captionEn: String,
    val captionTa: String,
    val accentHex: Long
)

data class CivicSenseVideo(
    val id: String,
    val titleEn: String,
    val titleTa: String,
    val durationLabel: String,
    val topicBadge: String,
    val youtubeQuery: String,
    val scenes: List<CivicVideoScene>
)

object CivicSenseVideoCatalog {
    val videos: List<CivicSenseVideo> = listOf(
        CivicSenseVideo(
            id = "segregation_3_bins",
            titleEn = "3-Way Segregation at Home",
            titleTa = "வீட்டிலேயே 3 வகை குப்பை பிரிப்பு",
            durationLabel = "0:24",
            topicBadge = "SWM Rules 2016",
            youtubeQuery = "Swachh Bharat source segregation green blue bin India",
            scenes = listOf(
                CivicVideoScene(
                    captionEn = "Step 1: Wet kitchen & garden scraps go loose into the Green Bin to become compost.",
                    captionTa = "படி 1: காய்கறித் தோல், மீதி உணவுகளைப் பச்சைத் தொட்டியில் போடுங்கள் — இது உரமாக மாறும்.",
                    accentHex = 0xFF15803DL
                ),
                CivicVideoScene(
                    captionEn = "Step 2: Rinse milk pouches & keep paper/plastic dry in the Blue Bin for recycling.",
                    captionTa = "படி 2: பால் கவர், பிளாஸ்டிக் பாட்டில்களைக் கழுவி நீலத் தொட்டியில் சேருங்கள்.",
                    accentHex = 0xFF0284C7L
                ),
                CivicVideoScene(
                    captionEn = "Step 3: Wrap diapers, blades & expired meds safely for the Red Bin — protect sanitation workers.",
                    captionTa = "படி 3: மருத்துவக் கழிவுகளைப் பாதுகாப்பாக சிவப்புத் தொட்டியில் கொடுங்கள் — தூய்மைப் பணியாளர்களைக் காப்போம்.",
                    accentHex = 0xFFDC2626L
                )
            )
        ),
        CivicSenseVideo(
            id = "zero_burn_street",
            titleEn = "Zero-Burn & Stop Open Dumping",
            titleTa = "குப்பை எரித்தல் & திறந்தவெளி கொட்டுதலை நிறுத்துவோம்",
            durationLabel = "0:20",
            topicBadge = "Civic Sense",
            youtubeQuery = "stop open garbage burning waste management awareness India",
            scenes = listOf(
                CivicVideoScene(
                    captionEn = "Burning dry leaves or plastic releases toxic smoke that harms children & elders nearby.",
                    captionTa = "இலைகள் அல்லது பிளாஸ்டிக்கை எரித்தால் வரும் நச்சுப் புகை குழந்தைகள் & பெரியவர்களுக்கு தீங்கானது.",
                    accentHex = 0xFFDC2626L
                ),
                CivicVideoScene(
                    captionEn = "Spot open dumping? Snap a photo in Report Dumping & alert your ward to earn +20 Eco-Points.",
                    captionTa = "திறந்தவெளி குப்பை கண்டால் உடனே புகைப்படம் எடுத்து புகார் அளியுங்கள் (+20 புள்ளிகள்).",
                    accentHex = 0xFFC2410CL
                ),
                CivicVideoScene(
                    captionEn = "Verified Spot Fixes transform street corners & push your street to #1 on the Civic Leaderboard!",
                    captionTa = "சுத்தம் செய்யப்பட்ட இடங்கள் உங்கள் தெருவைத் தரவரிசையில் முதலிடத்திற்குக் கொண்டு வரும்!",
                    accentHex = 0xFF15803DL
                )
            )
        ),
        CivicSenseVideo(
            id = "ewaste_clean_future",
            titleEn = "Safe E-Waste & Clean Ward",
            titleTa = "பாதுகாப்பான மின்-கழிவு மேலாண்மை",
            durationLabel = "0:22",
            topicBadge = "E-Waste 2022",
            youtubeQuery = "e-waste management rules India awareness video",
            scenes = listOf(
                CivicVideoScene(
                    captionEn = "Old chargers, batteries & bulbs leak lead & mercury if thrown into household dustbins.",
                    captionTa = "பழைய சார்ஜர், பேட்டரி, பல்புகளை சாதாரண குப்பையில் போட்டால் நச்சுத்தன்மை பரவும்.",
                    accentHex = 0xFFD97706L
                ),
                CivicVideoScene(
                    captionEn = "Store electronics separately and book an E-Waste Doorstep Pickup right from NammaKuppai.",
                    captionTa = "மின்-கழிவுகளைத் தனியாகச் சேமித்து NammaKuppai மூலம் வீட்டு வாசல் சேகரிப்பு பதிவு செய்யுங்கள்.",
                    accentHex = 0xFF0F766EL
                ),
                CivicVideoScene(
                    captionEn = "Every booking & segregated handover builds a cleaner, healthier neighborhood for everyone.",
                    captionTa = "ஒவ்வொரு சரியான பதிவும் நமது வார்டைத் தூய்மையானதாக மாற்றும்.",
                    accentHex = 0xFF15803DL
                )
            )
        )
    )
}

data class CurbsideCollectionDay(
    val stream: WasteStream,
    val dayOfWeek: Int,
    val daysUntilNext: Int,
    val nextDateLabel: String,
    val dayName: String
)

data class SortingGuideItem(
    val id: String,
    @StringRes val nameRes: Int,
    val stream: WasteStream,
    val isAccepted: Boolean,
    @StringRes val prepTipRes: Int,
    val defaultLogWeightKg: Double,
    val ecoPointsPerLog: Long
)

object ScheduleCalculator {
    fun buildCurbsideDays(zone: NeighborhoodZone, languageCode: String): List<CurbsideCollectionDay> {
        val locale = Locale.forLanguageTag(languageCode)
        val entries = listOf(
            WasteStream.COMPOST to zone.compostDayOfWeek,
            WasteStream.RECYCLING to zone.recyclingDayOfWeek,
            WasteStream.GENERAL to zone.generalDayOfWeek
        )
        return entries.map { (stream, targetDow) ->
            computeNextOccurrence(stream, targetDow, locale)
        }.sortedBy { it.daysUntilNext }
    }

    private fun computeNextOccurrence(
        stream: WasteStream,
        targetDayOfWeek: Int,
        locale: Locale
    ): CurbsideCollectionDay {
        val cal = Calendar.getInstance()
        val currentDow = cal.get(Calendar.DAY_OF_WEEK)
        var delta = targetDayOfWeek - currentDow
        if (delta < 0) delta += 7
        cal.add(Calendar.DAY_OF_YEAR, delta)
        val dateFormat = SimpleDateFormat("EEE, MMM d", locale)
        val dayFormat = SimpleDateFormat("EEEE", locale)
        return CurbsideCollectionDay(
            stream = stream,
            dayOfWeek = targetDayOfWeek,
            daysUntilNext = delta,
            nextDateLabel = dateFormat.format(cal.time),
            dayName = dayFormat.format(cal.time)
        )
    }

    fun upcomingDateOptions(languageCode: String, count: Int = 7): List<Pair<String, String>> {
        val locale = Locale.forLanguageTag(languageCode)
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFormat = SimpleDateFormat("EEE, MMM d", locale)
        val cal = Calendar.getInstance()
        return (1..count).map { offset ->
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, offset)
            isoFormat.format(cal.time) to displayFormat.format(cal.time)
        }
    }
}

object SortingGuideCatalog {
    val items: List<SortingGuideItem> = listOf(
        SortingGuideItem(
            id = "wet_peels",
            nameRes = R.string.guide_wet_peels_name,
            stream = WasteStream.COMPOST,
            isAccepted = true,
            prepTipRes = R.string.guide_wet_peels_tip,
            defaultLogWeightKg = 2.0,
            ecoPointsPerLog = 25L
        ),
        SortingGuideItem(
            id = "coconut",
            nameRes = R.string.guide_coconut_name,
            stream = WasteStream.COMPOST,
            isAccepted = true,
            prepTipRes = R.string.guide_coconut_tip,
            defaultLogWeightKg = 3.0,
            ecoPointsPerLog = 30L
        ),
        SortingGuideItem(
            id = "milk_packets",
            nameRes = R.string.guide_milk_packets_name,
            stream = WasteStream.RECYCLING,
            isAccepted = true,
            prepTipRes = R.string.guide_milk_packets_tip,
            defaultLogWeightKg = 1.0,
            ecoPointsPerLog = 20L
        ),
        SortingGuideItem(
            id = "cardboard",
            nameRes = R.string.guide_cardboard_name,
            stream = WasteStream.RECYCLING,
            isAccepted = true,
            prepTipRes = R.string.guide_cardboard_tip,
            defaultLogWeightKg = 2.5,
            ecoPointsPerLog = 25L
        ),
        SortingGuideItem(
            id = "metal_glass",
            nameRes = R.string.guide_metal_glass_name,
            stream = WasteStream.RECYCLING,
            isAccepted = true,
            prepTipRes = R.string.guide_metal_glass_tip,
            defaultLogWeightKg = 2.0,
            ecoPointsPerLog = 20L
        ),
        SortingGuideItem(
            id = "sanitary",
            nameRes = R.string.guide_sanitary_name,
            stream = WasteStream.GENERAL,
            isAccepted = true,
            prepTipRes = R.string.guide_sanitary_tip,
            defaultLogWeightKg = 0.8,
            ecoPointsPerLog = 10L
        ),
        SortingGuideItem(
            id = "multilayer",
            nameRes = R.string.guide_multilayer_name,
            stream = WasteStream.GENERAL,
            isAccepted = true,
            prepTipRes = R.string.guide_multilayer_tip,
            defaultLogWeightKg = 0.5,
            ecoPointsPerLog = 10L
        ),
        SortingGuideItem(
            id = "batteries",
            nameRes = R.string.guide_batteries_name,
            stream = WasteStream.EWASTE,
            isAccepted = false,
            prepTipRes = R.string.guide_batteries_tip,
            defaultLogWeightKg = 1.0,
            ecoPointsPerLog = 40L
        ),
        SortingGuideItem(
            id = "electronics",
            nameRes = R.string.guide_electronics_name,
            stream = WasteStream.EWASTE,
            isAccepted = false,
            prepTipRes = R.string.guide_electronics_tip,
            defaultLogWeightKg = 3.0,
            ecoPointsPerLog = 45L
        )
    )
}

enum class CommunityTag(
    val id: String,
    val labelEn: String,
    val labelTa: String
) {
    CLEANUP_DRIVE("CleanupDrive", "Cleanup Drive", "தூய்மைப் பணி"),
    OVERFLOWING_BIN("OverflowingBin", "Overflowing Bin", "நிரம்பிய தொட்டி"),
    RECYCLING_TIP("RecyclingTip", "Recycling Tip", "மறுசுழற்சி குறிப்பு"),
    ANNOUNCEMENT("Announcement", "Announcement", "அறிவிப்பு"),
    SEGREGATION("Segregation", "#Segregation", "#தரம்_பிரிப்பு"),
    CLEAN_STREET("CleanStreet", "#CleanStreet", "#தூய்மை_தெரு"),
    COMPOSTING("Composting", "#Composting", "#வீட்டு_உரம்");

    companion object {
        val composerOptions: List<CommunityTag> = listOf(
            CLEANUP_DRIVE,
            OVERFLOWING_BIN,
            RECYCLING_TIP,
            ANNOUNCEMENT
        )

        fun fromRaw(raw: String?): CommunityTag =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CLEANUP_DRIVE
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "Citizen",
    val authorPhotoUrl: String = "",
    val wardOrStreet: String = "",
    val tag: String = CommunityTag.CLEANUP_DRIVE.id,
    val caption: String = "",
    val photoData: String = "",
    val beforePhotoData: String = "",
    val voiceNoteData: String = "",
    val voiceNoteDurationSec: Long = 0L,
    val likesCount: Long = 0L,
    val likedBy: List<String> = emptyList(),
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val reported: Boolean = false,
    val reportedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val voiceNoteData: String = "",
    val voiceNoteDurationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ScrapRateItem(
    val id: String,
    val nameEn: String,
    val nameTa: String,
    val ratePerKgLabel: String,
    val hintEn: String
)

enum class ScrapBagSize(
    val id: String,
    @StringRes val labelRes: Int
) {
    SMALL("SMALL", R.string.scrap_bag_small),
    MEDIUM("MEDIUM", R.string.scrap_bag_medium),
    LARGE("LARGE", R.string.scrap_bag_large);

    companion object {
        fun fromRaw(raw: String?): ScrapBagSize =
            entries.firstOrNull { it.id == raw } ?: MEDIUM
    }
}

data class ScrapDealer(
    val id: String,
    val name: String,
    val areaLabel: String,
    val phone: String,
    val whatsappDigits: String,
    val acceptsLabel: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Double? = null
)

enum class DustbinType(
    val id: String,
    val labelEn: String,
    val labelTa: String
) {
    WET("WET", "Wet Waste Bin", "ஈரக் குப்பை தொட்டி"),
    DRY("DRY", "Dry Waste Bin", "காய்ந்த குப்பை தொட்டி"),
    MIXED("MIXED", "Mixed Bin", "கலப்பு குப்பை தொட்டி");

    companion object {
        fun fromRaw(raw: String?): DustbinType =
            entries.firstOrNull { it.id == raw } ?: MIXED
    }
}

enum class DustbinStatus(val id: String) {
    NORMAL("NORMAL"),
    OVERFLOWING("OVERFLOWING");

    companion object {
        fun fromRaw(raw: String?): DustbinStatus =
            if (raw.equals("OVERFLOWING", ignoreCase = true)) OVERFLOWING else NORMAL
    }
}

@Keep
@IgnoreExtraProperties
data class PublicDustbin(
    @DocumentId val id: String = "",
    val createdBy: String = "",
    val binType: String = DustbinType.MIXED.id,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val note: String = "",
    val areaLabel: String = "",
    val photoData: String = "",
    val overflowPhotoData: String = "",
    val status: String = DustbinStatus.NORMAL.id,
    val isOfficial: Boolean = false,
    val reportedBy: String = "",
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun averageRating(): Float =
        if (ratingCount > 0L) (ratingSum.toFloat() / ratingCount.toFloat()).coerceIn(1f, 5f) else 0f
}

enum class NearbyPlaceCategory {
    SCRAP_DEALER,
    PUBLIC_DUSTBIN,
    RECYCLING_CENTER
}

enum class NearbyMapFilter(
    @StringRes val labelRes: Int
) {
    ALL(R.string.map_filter_all),
    SCRAP_DEALERS(R.string.map_filter_dealers),
    PUBLIC_DUSTBINS(R.string.map_filter_dustbins)
}

data class NearbyPlace(
    val id: String,
    val name: String,
    val category: NearbyPlaceCategory,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double,
    val subtitle: String = "",
    val phone: String = "",
    val whatsappDigits: String = "",
    val acceptsLabel: String = "",
    val binType: DustbinType? = null,
    val isCommunityAdded: Boolean = false,
    val dustbinDocId: String = "",
    val status: DustbinStatus = DustbinStatus.NORMAL,
    val photoData: String = "",
    val overflowPhotoData: String = "",
    val isOfficial: Boolean = false,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L
) {
    fun averageRating(): Float =
        if (ratingCount > 0L) (ratingSum.toFloat() / ratingCount.toFloat()).coerceIn(1f, 5f) else 0f

    fun toScrapDealer(): ScrapDealer = ScrapDealer(
        id = id,
        name = name,
        areaLabel = subtitle,
        phone = phone,
        whatsappDigits = whatsappDigits,
        acceptsLabel = acceptsLabel,
        latitude = latitude,
        longitude = longitude,
        distanceMeters = distanceMeters
    )
}

@Keep
@IgnoreExtraProperties
data class ScrapPickupRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemsSummary: String = "",
    val bagSize: String = ScrapBagSize.MEDIUM.id,
    val address: String = "",
    val dealerId: String = "",
    val dealerName: String = "",
    val dealerPhone: String = "",
    val status: String = "REQUESTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ScrapVerificationStatus(
    val id: String,
    @StringRes val labelRes: Int
) {
    PENDING("PENDING", R.string.scrap_verif_pending),
    VERIFIED("VERIFIED", R.string.scrap_verif_verified),
    REJECTED("REJECTED", R.string.scrap_verif_rejected);

    companion object {
        fun fromRaw(raw: String?): ScrapVerificationStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class ScrapVerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val itemsSummary: String = "",
    val bagSize: String = ScrapBagSize.MEDIUM.id,
    val address: String = "",
    val dealerName: String = "",
    val photoData: String = "",
    val status: String = ScrapVerificationStatus.PENDING.id,
    val pointsAwarded: Long = 0L,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object ScrapCatalog {
    val rateItems: List<ScrapRateItem> = listOf(
        ScrapRateItem(
            id = "paper",
            nameEn = "Paper",
            nameTa = "காகிதம்",
            ratePerKgLabel = "₹14 / kg",
            hintEn = "Newspapers, books & notebooks"
        ),
        ScrapRateItem(
            id = "plastic",
            nameEn = "Plastic",
            nameTa = "பிளாஸ்டிக்",
            ratePerKgLabel = "₹22 / kg",
            hintEn = "Bottles, cans & clean containers"
        ),
        ScrapRateItem(
            id = "iron",
            nameEn = "Iron",
            nameTa = "இரும்பு",
            ratePerKgLabel = "₹32 / kg",
            hintEn = "Old tins, rods & metal scrap"
        ),
        ScrapRateItem(
            id = "cardboard",
            nameEn = "Cardboard",
            nameTa = "அட்டை",
            ratePerKgLabel = "₹12 / kg",
            hintEn = "Flattened parcel boxes & cartons"
        )
    )
}

data class CompostStep(
    val stepNumber: Int,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int
)

object CompostGuideCatalog {
    val steps: List<CompostStep> = listOf(
        CompostStep(1, R.string.compost_step_1_title, R.string.compost_step_1_desc),
        CompostStep(2, R.string.compost_step_2_title, R.string.compost_step_2_desc),
        CompostStep(3, R.string.compost_step_3_title, R.string.compost_step_3_desc),
        CompostStep(4, R.string.compost_step_4_title, R.string.compost_step_4_desc)
    )
}

object ChatConstants {
    const val COMMUNITY_THREAD_ID = "ward_community"
    fun directThreadId(userId: String): String = "direct_$userId"
}

enum class ChatThreadType(val id: String) {
    COMMUNITY("COMMUNITY"),
    DIRECT("DIRECT");

    companion object {
        fun fromRaw(raw: String?): ChatThreadType =
            if (raw.equals("COMMUNITY", ignoreCase = true)) COMMUNITY else DIRECT
    }
}

enum class ChatMessageType(val id: String) {
    TEXT("TEXT"),
    IMAGE("IMAGE"),
    VOICE("VOICE");

    companion object {
        fun fromRaw(raw: String?): ChatMessageType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: TEXT
    }
}

enum class ChatReportStatus(val id: String) {
    OPEN("OPEN"),
    DISMISSED("DISMISSED"),
    REMOVED("REMOVED");

    companion object {
        fun fromRaw(raw: String?): ChatReportStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val threadType: String = ChatThreadType.DIRECT.id,
    val ownerId: String = "",
    val ownerName: String = "",
    val lastMessagePreview: String = "",
    val lastSenderId: String = "",
    val lastSenderName: String = "",
    val lastSenderIsAdmin: Boolean = false,
    val locked: Boolean = false,
    val unreadByAdmin: Long = 0L,
    val unreadByOwner: Long = 0L,
    val reportedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderIsAdmin: Boolean = false,
    val messageType: String = ChatMessageType.TEXT.id,
    val text: String = "",
    val photoData: String = "",
    val voiceNoteData: String = "",
    val voiceNoteDurationSec: Long = 0L,
    val replyToPreview: String = "",
    val reported: Boolean = false,
    val reportReason: String = "",
    val reportedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatReport(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val messageId: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val messagePreview: String = "",
    val reason: String = "",
    val status: String = ChatReportStatus.OPEN.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatBan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val reason: String = "",
    val bannedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ScheduleWasteType(
    val id: String,
    @StringRes val labelRes: Int
) {
    WET("WET", R.string.kuppai_vandi_waste_wet),
    DRY("DRY", R.string.kuppai_vandi_waste_dry),
    EWASTE("EWASTE", R.string.kuppai_vandi_waste_ewaste),
    MIXED("MIXED", R.string.kuppai_vandi_waste_mixed);

    companion object {
        fun fromRaw(raw: String?): ScheduleWasteType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: WET
    }
}

@Keep
@IgnoreExtraProperties
data class WardSchedule(
    @DocumentId val id: String = "",
    val zoneId: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val pickupWindow: String = "06:30 – 09:30 AM",
    val dailyWasteMap: Map<String, String> = emptyMap(),
    val note: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun wasteTypeForDay(dayOfWeek: Int): ScheduleWasteType {
        val raw = dailyWasteMap[dayOfWeek.toString()]
        return if (raw != null) {
            ScheduleWasteType.fromRaw(raw)
        } else {
            defaultWasteTypeForDay(NeighborhoodZone.fromRaw(zoneId), dayOfWeek)
        }
    }

    companion object {
        fun defaultWasteTypeForDay(zone: NeighborhoodZone, dayOfWeek: Int): ScheduleWasteType = when (dayOfWeek) {
            zone.recyclingDayOfWeek -> ScheduleWasteType.DRY
            Calendar.SATURDAY -> ScheduleWasteType.EWASTE
            zone.generalDayOfWeek -> ScheduleWasteType.MIXED
            else -> ScheduleWasteType.WET
        }

        fun defaultForZone(zone: NeighborhoodZone): WardSchedule {
            val map = (Calendar.SUNDAY..Calendar.SATURDAY).associate { day ->
                day.toString() to defaultWasteTypeForDay(zone, day).id
            }
            return WardSchedule(
                id = zone.id,
                zoneId = zone.id,
                pickupWindow = zone.pickupWindow,
                dailyWasteMap = map,
                note = ""
            )
        }
    }
}

enum class ReuseCategory(
    val id: String,
    @StringRes val labelRes: Int
) {
    BOOKS("BOOKS", R.string.reuse_cat_books),
    CLOTHES("CLOTHES", R.string.reuse_cat_clothes),
    TOYS("TOYS", R.string.reuse_cat_toys),
    VESSELS("VESSELS", R.string.reuse_cat_vessels),
    OTHER("OTHER", R.string.reuse_cat_other);

    companion object {
        fun fromRaw(raw: String?): ReuseCategory =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ReuseStatus(val id: String) {
    AVAILABLE("AVAILABLE"),
    GIVEN_AWAY("GIVEN_AWAY");

    companion object {
        fun fromRaw(raw: String?): ReuseStatus =
            if (raw.equals("GIVEN_AWAY", ignoreCase = true)) GIVEN_AWAY else AVAILABLE
    }
}

@Keep
@IgnoreExtraProperties
data class ReuseItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val wardOrStreet: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val category: String = ReuseCategory.OTHER.id,
    val title: String = "",
    val photoData: String = "",
    val contactPhone: String = "",
    val status: String = ReuseStatus.AVAILABLE.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MonthlyCleanlinessSummary(
    val monthLabel: String,
    val totalReported: Int,
    val totalCleaned: Int,
    val missedPickupsTotal: Int,
    val missedPickupsResolved: Int,
    val scorePercent: Int
)

fun computeMonthlyCleanlinessSummary(
    reports: List<WasteReport>,
    nowMillis: Long = System.currentTimeMillis(),
    locale: Locale = Locale.getDefault()
): MonthlyCleanlinessSummary {
    val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val year = calNow.get(Calendar.YEAR)
    val month = calNow.get(Calendar.MONTH)
    val monthLabel = SimpleDateFormat("MMMM yyyy", locale).format(calNow.time)

    val monthReports = reports.filter { report ->
        val ts = report.createdAt?.toDate() ?: return@filter false
        val rc = Calendar.getInstance().apply { time = ts }
        rc.get(Calendar.YEAR) == year && rc.get(Calendar.MONTH) == month
    }
    val totalReported = monthReports.size
    val totalCleaned = monthReports.count {
        ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED
    }
    val missedReports = monthReports.filter {
        ReportIssueType.fromRaw(it.issueType) == ReportIssueType.MISSED_PICKUP
    }
    val missedResolved = missedReports.count {
        ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED
    }
    val scorePercent = if (totalReported == 0) {
        100
    } else {
        ((totalCleaned.toFloat() / totalReported.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }
    return MonthlyCleanlinessSummary(
        monthLabel = monthLabel,
        totalReported = totalReported,
        totalCleaned = totalCleaned,
        missedPickupsTotal = missedReports.size,
        missedPickupsResolved = missedResolved,
        scorePercent = scorePercent
    )
}

enum class RewardItemType(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val pointsCost: Long,
    val requiresUpi: Boolean
) {
    SAPLING_BAG(
        id = "SAPLING_BAG",
        titleRes = R.string.reward_sapling_title,
        subtitleRes = R.string.reward_sapling_sub,
        pointsCost = 150L,
        requiresUpi = false
    ),
    GROCERY_COUPON(
        id = "GROCERY_COUPON",
        titleRes = R.string.reward_grocery_title,
        subtitleRes = R.string.reward_grocery_sub,
        pointsCost = 200L,
        requiresUpi = false
    ),
    UPI_CASHBACK(
        id = "UPI_CASHBACK",
        titleRes = R.string.reward_upi_title,
        subtitleRes = R.string.reward_upi_sub,
        pointsCost = 500L,
        requiresUpi = true
    );

    companion object {
        fun fromRaw(raw: String?): RewardItemType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: GROCERY_COUPON
    }
}

enum class RewardRedemptionStatus(
    val id: String,
    @StringRes val labelRes: Int
) {
    PENDING("PENDING", R.string.reward_status_pending),
    APPROVED("APPROVED", R.string.reward_status_approved),
    FULFILLED("FULFILLED", R.string.reward_status_fulfilled),
    REJECTED("REJECTED", R.string.reward_status_rejected);

    companion object {
        fun fromRaw(raw: String?): RewardRedemptionStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class RewardRedemption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val wardOrStreet: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val rewardType: String = RewardItemType.GROCERY_COUPON.id,
    val rewardTitle: String = "",
    val pointsCost: Long = 0L,
    val upiId: String = "",
    val status: String = RewardRedemptionStatus.PENDING.id,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object RewardWalletMath {
    const val CERTIFICATE_UNLOCK_POINTS = 100L
    const val POINTS_PER_RUPEE = 10L

    fun approxRupees(points: Long): Long = (points.coerceAtLeast(0L)) / POINTS_PER_RUPEE

    fun nextTierPoints(points: Long): Long = when {
        points < 100L -> 100L
        points < 150L -> 150L
        points < 200L -> 200L
        points < 500L -> 500L
        points < 1000L -> 1000L
        else -> ((points / 500L) + 1L) * 500L
    }
}


