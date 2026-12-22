package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DustbinRequestStatus(val id: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    INSTALLED("INSTALLED"),
    REJECTED("REJECTED");

    companion object {
        fun fromRaw(raw: String?): DustbinRequestStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class DustbinRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val streetOrWard: String = "",
    val binType: String = DustbinType.WET.id,
    val reason: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val photoData: String = "",
    val status: String = DustbinRequestStatus.PENDING.id,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DustbinRating(
    @DocumentId val id: String = "",
    val binId: String = "",
    val userId: String = "",
    val userName: String = "",
    val stars: Long = 5L,
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VanLocation(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val vehicleLabel: String = "",
    val zoneId: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val active: Boolean = false,
    val isDemoRoute: Boolean = false,
    val ppeVerified: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompostProof(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val note: String = "",
    val photoData: String = "",
    val dateKey: String = "",
    val pointsAwarded: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class HotspotZone(
    val id: String,
    val centerLat: Double,
    val centerLon: Double,
    val complaintCount: Int,
    val areaLabel: String,
    val radiusMeters: Double = 250.0,
    val recommendation: String = ""
)

enum class GovernanceTier(
    val id: String,
    val shortTitleEn: String,
    val shortTitleTa: String,
    val shortTitleHi: String,
    val levelNumber: Int
) {
    CITIZEN("CITIZEN", "Citizen", "குடிமகன்", "नागरिक", 1),
    SAFAI_MITRA("SAFAI_MITRA", "SafaiMitra / Driver", "தூய்மைப் பணியாளர்", "सफाई मित्र / चालक", 2),
    WARD_INSPECTOR("WARD_INSPECTOR", "Ward Inspector", "வார்டு ஆய்வாளர்", "वार्ड निरीक्षक", 3),
    COLLECTOR_DM("COLLECTOR_DM", "Collector / DM", "மாவட்ட ஆட்சியர்", "जिलाधिकारी (DM)", 4),
    CHIEF_MINISTER("CHIEF_MINISTER", "Chief Minister", "முதல்வர் / மாநிலம்", "मुख्यमंत्री / राज्य", 5),
    PRIME_MINISTER("PRIME_MINISTER", "PMO War Room", "பிரதமர் அலுவலகம்", "प्रधानमंत्री कार्यालय", 6);

    companion object {
        fun fromRaw(raw: String?): GovernanceTier =
            entries.firstOrNull { it.id == raw } ?: WARD_INSPECTOR
    }
}

@Keep
@IgnoreExtraProperties
data class NationalDirective(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorTier: String = GovernanceTier.PRIME_MINISTER.id,
    val directiveType: String = "DIRECTIVE", // DIRECTIVE or APPRECIATION
    val targetState: String = "ALL",
    val targetZoneId: String = "ALL",
    val title: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class IndiaDistrictEntry(
    val state: String,
    val district: String,
    val wards: List<String>,
    val mappedZoneId: String
)

object IndiaLocationCatalog {
    val entries: List<IndiaDistrictEntry> = listOf(
        IndiaDistrictEntry(
            state = "Tamil Nadu",
            district = "Chennai",
            wards = listOf("Ward 118 – T. Nagar", "Ward 121 – Mylapore", "Ward 173 – Adyar", "Ward 102 – Anna Nagar"),
            mappedZoneId = NeighborhoodZone.CHENNAI_CENTRAL.id
        ),
        IndiaDistrictEntry(
            state = "Tamil Nadu",
            district = "Coimbatore",
            wards = listOf("Ward 23 – RS Puram", "Ward 45 – Gandhipuram", "Ward 71 – Peelamedu"),
            mappedZoneId = NeighborhoodZone.CHENNAI_CENTRAL.id
        ),
        IndiaDistrictEntry(
            state = "Tamil Nadu",
            district = "Madurai",
            wards = listOf("Ward 12 – Anna Nagar", "Ward 38 – KK Nagar", "Ward 54 – Tallakulam"),
            mappedZoneId = NeighborhoodZone.CHENNAI_CENTRAL.id
        ),
        IndiaDistrictEntry(
            state = "Delhi",
            district = "South Delhi",
            wards = listOf("Ward 151 – Hauz Khas", "Ward 162 – Saket", "Ward 168 – Malviya Nagar"),
            mappedZoneId = NeighborhoodZone.DELHI_SOUTH.id
        ),
        IndiaDistrictEntry(
            state = "Maharashtra",
            district = "Mumbai Suburban",
            wards = listOf("H/West – Bandra", "K/West – Andheri", "P/South – Goregaon"),
            mappedZoneId = NeighborhoodZone.MUMBAI_WEST.id
        ),
        IndiaDistrictEntry(
            state = "Maharashtra",
            district = "Pune",
            wards = listOf("Ward 9 – Baner", "Ward 14 – Kothrud", "Ward 21 – Shivajinagar"),
            mappedZoneId = NeighborhoodZone.PUNE_WEST.id
        ),
        IndiaDistrictEntry(
            state = "Uttar Pradesh",
            district = "Lucknow",
            wards = listOf("Ward 18 – Gomti Nagar", "Ward 32 – Hazratganj", "Ward 44 – Indira Nagar"),
            mappedZoneId = NeighborhoodZone.DELHI_SOUTH.id
        ),
        IndiaDistrictEntry(
            state = "Karnataka",
            district = "Bengaluru Urban",
            wards = listOf("Ward 80 – Indiranagar", "Ward 112 – Whitefield", "Ward 151 – Koramangala"),
            mappedZoneId = NeighborhoodZone.BENGALURU_EAST.id
        ),
        IndiaDistrictEntry(
            state = "Kerala",
            district = "Ernakulam (Kochi)",
            wards = listOf("Division 1 – Fort Kochi", "Division 28 – Edappally", "Division 61 – Ernakulam South"),
            mappedZoneId = NeighborhoodZone.KOCHI_CENTRAL.id
        ),
        IndiaDistrictEntry(
            state = "Madhya Pradesh",
            district = "Indore",
            wards = listOf("Ward 42 – Vijay Nagar", "Ward 51 – Rajwada", "Ward 66 – Palasia"),
            mappedZoneId = NeighborhoodZone.AHMEDABAD_WEST.id
        )
    )

    val states: List<String> = entries.map { it.state }.distinct()

    fun districtsFor(state: String): List<IndiaDistrictEntry> =
        entries.filter { it.state == state }
}

data class ScrapEditableRate(
    val id: String,
    val labelEn: String,
    val labelTa: String,
    val labelHi: String,
    val defaultRateInrPerKg: Int,
    val defaultKg: Float = 0f
)

object ScrapRateDefaults {
    val items: List<ScrapEditableRate> = listOf(
        ScrapEditableRate("newspaper", "Newspapers", "செய்தித்தாள்", "अखबार", 14, 2f),
        ScrapEditableRate("cardboard", "Cardboard", "அட்டைப் பெட்டி", "गत्ता", 10, 1f),
        ScrapEditableRate("plastic", "Plastic Bottles", "பிளாஸ்டிக் பாட்டில்", "प्लास्टिक बोतल", 18, 1f),
        ScrapEditableRate("metal", "Iron / Metal", "இரும்பு / உலோகம்", "लोहा / धातु", 28, 0f),
        ScrapEditableRate("ewaste", "E-Waste", "மின்-கழிவு", "ई-कचरा", 35, 0f)
    )
}

enum class OfflineQueueType(val id: String) {
    WASTE_REPORT("WASTE_REPORT"),
    DUSTBIN_REQUEST("DUSTBIN_REQUEST"),
    MISSED_PICKUP("MISSED_PICKUP");

    companion object {
        fun fromRaw(raw: String?): OfflineQueueType =
            entries.firstOrNull { it.id == raw } ?: WASTE_REPORT
    }
}

data class OfflineQueueItem(
    val id: String,
    val type: OfflineQueueType,
    val issueType: String = ReportIssueType.OPEN_DUMPING.id,
    val location: String = "",
    val description: String = "",
    val severity: String = ReportSeverity.MEDIUM.id,
    val anonymous: Boolean = false,
    val photoData: String = "",
    val binType: String = DustbinType.WET.id,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val neighborhoodZone: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val createdAtMs: Long = System.currentTimeMillis()
)
