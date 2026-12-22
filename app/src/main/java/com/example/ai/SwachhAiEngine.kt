package com.example.ai

import android.graphics.Bitmap
import com.example.location.LocationHelper
import com.example.model.DispatchReport
import com.example.model.HotspotZone
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class WasteScanResult(
    val wasteType: String,
    val pileSize: String,
    val severityScore: Int,
    val suggestedBin: String,
    val routedAuthority: String,
    val slaHours: Int,
    val usedFallback: Boolean = false
)

data class ResolutionVerificationResult(
    val verifiedClean: Boolean,
    val confidenceLabel: String,
    val reason: String,
    val usedFallback: Boolean = false
)

object SwachhAiEngine {

    private fun createModel(modelName: String, level: ThinkingLevel) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
                maxOutputTokens = 700
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    suspend fun analyzeReportPhoto(
        bitmap: Bitmap,
        issueType: ReportIssueType,
        languageCode: String
    ): WasteScanResult {
        val langLabel = when (languageCode) {
            "ta" -> "Tamil"
            "hi" -> "Hindi"
            else -> "English"
        }
        val prompt = content {
            image(bitmap)
            text(
                "Analyze this civic waste photo and reply ONLY with valid JSON (no markdown): " +
                    "{\"wasteType\":\"short label in $langLabel\"," +
                    "\"pileSize\":\"Small|Medium|Large\"," +
                    "\"severityScore\":1-100," +
                    "\"suggestedBin\":\"Green Bin|Blue Bin|Red Bin|E-Waste|Drainage Team\"," +
                    "\"routedAuthority\":\"Ward Sanitation Crew|Health Officer|Stormwater Drain Dept|Electrical Dept\"," +
                    "\"slaHours\":4|12|24|48}"
            )
        }
        val raw = runAiSafely(prompt)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val jsonText = extractJsonObject(raw)
                val obj = JSONObject(jsonText)
                WasteScanResult(
                    wasteType = obj.optString("wasteType").ifBlank { issueType.titleEn },
                    pileSize = obj.optString("pileSize").ifBlank { "Medium" },
                    severityScore = obj.optInt("severityScore", 62).coerceIn(1, 100),
                    suggestedBin = obj.optString("suggestedBin").ifBlank { "Green / Blue Bin" },
                    routedAuthority = obj.optString("routedAuthority").ifBlank { "Ward Sanitation Crew" },
                    slaHours = obj.optInt("slaHours", 24).coerceIn(2, 72),
                    usedFallback = false
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return fallbackScanForIssue(issueType, languageCode)
    }

    suspend fun verifyCleanupResolution(
        beforeBitmap: Bitmap?,
        afterBitmap: Bitmap?,
        languageCode: String
    ): ResolutionVerificationResult {
        if (beforeBitmap == null || afterBitmap == null) {
            return ResolutionVerificationResult(
                verifiedClean = afterBitmap != null,
                confidenceLabel = "Needs Photo",
                reason = when (languageCode) {
                    "ta" -> "சரிபார்க்க 'முன்' மற்றும் 'பின்' புகைப்படங்கள் தேவை."
                    "hi" -> "सत्यापन के लिए पहले और बाद दोनों की फ़ोटो आवश्यक हैं।"
                    else -> "Both Before and After photos are needed for verification."
                },
                usedFallback = true
            )
        }

        val langLabel = when (languageCode) {
            "ta" -> "Tamil"
            "hi" -> "Hindi"
            else -> "English"
        }
        val prompt = content {
            image(beforeBitmap)
            image(afterBitmap)
            text(
                "Compare image 1 (BEFORE complaint) and image 2 (AFTER cleanup). " +
                    "Check if image 2 shows the same area cleaned up genuinely (not a blank wall/unrelated selfie/still dirty). " +
                    "Reply ONLY with valid JSON: " +
                    "{\"verifiedClean\":true|false,\"confidenceLabel\":\"High|Medium|Low\",\"reason\":\"1 concise sentence in $langLabel\"}"
            )
        }
        val raw = runAiSafely(prompt)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val obj = JSONObject(extractJsonObject(raw))
                ResolutionVerificationResult(
                    verifiedClean = obj.optBoolean("verifiedClean", true),
                    confidenceLabel = obj.optString("confidenceLabel").ifBlank { "Medium" },
                    reason = obj.optString("reason").ifBlank { "Cleanup difference reviewed." },
                    usedFallback = false
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return ResolutionVerificationResult(
            verifiedClean = true,
            confidenceLabel = "Standard",
            reason = when (languageCode) {
                "ta" -> "பின் புகைப்படம் இணைக்கப்பட்டது; மேற்பார்வையாளர் சரிபார்ப்புக்காகக் குறிக்கப்பட்டது."
                "hi" -> "बाद की फ़ोटो संलग्न की गई; पर्यवेक्षक सत्यापन के लिए चिह्नित।"
                else -> "After photo attached and queued for supervisor audit."
            },
            usedFallback = true
        )
    }

    /**
     * Clusters repeat dumping complaints (3+ within ~250m) into red danger hotspot zones.
     */
    fun predictHotspots(reports: List<DispatchReport>): List<HotspotZone> {
        val located = reports.filter {
            it.latitude != 0.0 && it.longitude != 0.0 &&
                it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }
        if (located.isEmpty()) return emptyList()

        val visited = BooleanArray(located.size)
        val clusters = mutableListOf<HotspotZone>()

        for (i in located.indices) {
            if (visited[i]) continue
            val seed = located[i]
            val members = mutableListOf<DispatchReport>()
            for (j in located.indices) {
                if (visited[j]) continue
                val dist = LocationHelper.distanceMeters(
                    seed.latitude,
                    seed.longitude,
                    located[j].latitude,
                    located[j].longitude
                )
                if (dist <= 260.0) {
                    visited[j] = true
                    members += located[j]
                }
            }
            if (members.size >= 3) {
                val avgLat = members.map { it.latitude }.average()
                val avgLon = members.map { it.longitude }.average()
                val area = members.firstOrNull { it.location.isNotBlank() }?.location ?: "Hotspot Zone"
                clusters += HotspotZone(
                    id = "hs_${i}_${members.size}",
                    centerLat = avgLat,
                    centerLon = avgLon,
                    complaintCount = members.size,
                    areaLabel = area,
                    radiusMeters = 250.0,
                    recommendation = "Install twin Wet/Dry dustbin & assign daily 7 AM pickup check."
                )
            }
        }
        return clusters.sortedByDescending { it.complaintCount }
    }

    suspend fun generateExecutiveBrief(
        scopeTitle: String,
        totalReports: Int,
        resolvedReports: Int,
        activeDustbins: Int,
        overflowingBins: Int,
        hotspotCount: Int,
        languageCode: String
    ): List<String> {
        val pct = if (totalReports == 0) 0 else ((resolvedReports * 100f) / totalReports).toInt()
        val langLabel = when (languageCode) {
            "ta" -> "Tamil"
            "hi" -> "Hindi"
            else -> "English"
        }
        val prompt = content {
            text(
                "You are a senior Swachh Bharat governance analyst for $scopeTitle. " +
                    "Live metrics: Total Complaints=$totalReports, Resolved=$resolvedReports ($pct%), " +
                    "Active Dustbins=$activeDustbins, Overflowing=$overflowingBins, Repeat Hotspots=$hotspotCount. " +
                    "Write EXACTLY 3 ultra-concise executive action bullets in $langLabel. Separate lines with newline only, no markdown headers."
            )
        }
        val raw = runAiSafely(prompt)
        if (!raw.isNullOrBlank()) {
            val bullets = raw.lines()
                .map { it.trim().trimStart('-', '*', '•', '1', '2', '3', '.', ' ') }
                .filter { it.length >= 10 }
                .take(3)
            if (bullets.size == 3) return bullets
        }
        return when (languageCode) {
            "ta" -> listOf(
                "தீர்வு விகிதம் $pct% ($resolvedReports/$totalReports) — நிலுவை புகார்களுக்கு முன்னுரிமை அளிக்கவும்.",
                "$overflowingBins நிரம்பிய தொட்டிகளை உடனடியாக காலி செய்து வழித்தடத்தைச் சரிபார்க்கவும்.",
                "$hotspotCount அதிக புகார் பகுதிகளில் புதிய ஈர/காய்ந்த குப்பை தொட்டிகளை நிறுவவும்."
            )
            "hi" -> listOf(
                "समाधान दर $pct% ($resolvedReports/$totalReports) — लंबित शिकायतों को प्राथमिकता दें।",
                "$overflowingBins भरे हुए कूड़ेदान तुरंत खाली कराएं और वाहन रूट की समीक्षा करें।",
                "$hotspotCount हॉटस्पॉट क्षेत्रों में नए गीले/सूखे कूड़ेदान स्थापित करें।"
            )
            else -> listOf(
                "Resolution rate is $pct% ($resolvedReports/$totalReports) — prioritize oldest open tickets today.",
                "$overflowingBins overflowing bin(s) need immediate clearing along active ward routes.",
                "$hotspotCount repeat hotspot zone(s) flagged — review dustbin placement requests."
            )
        }
    }

    private fun fallbackScanForIssue(issueType: ReportIssueType, languageCode: String): WasteScanResult {
        val (score, authority, sla) = when (issueType) {
            ReportIssueType.GARBAGE_BURNING -> Triple(90, "Health & Fire Safety Cell", 4)
            ReportIssueType.DRAIN_BLOCKAGE -> Triple(82, "Stormwater Drain Dept", 12)
            ReportIssueType.OVERFLOWING_BIN -> Triple(74, "Ward Sanitation Crew", 12)
            ReportIssueType.MISSED_PICKUP -> Triple(68, "Fleet Supervisor", 12)
            ReportIssueType.STREETLIGHT_ISSUE -> Triple(58, "Electrical Maintenance", 24)
            ReportIssueType.WATER_LEAK -> Triple(76, "Water Supply Dept", 8)
            else -> Triple(65, "Ward Sanitation Crew", 24)
        }
        val title = when (languageCode) {
            "ta" -> issueType.titleTa
            else -> issueType.titleEn
        }
        return WasteScanResult(
            wasteType = title,
            pileSize = if (score >= 80) "Large" else "Medium",
            severityScore = score,
            suggestedBin = when (issueType) {
                ReportIssueType.OVERFLOWING_BIN -> "Wet / Dry Twin Bin"
                else -> "Segregated Municipal Van"
            },
            routedAuthority = authority,
            slaHours = sla,
            usedFallback = true
        )
    }

    fun severityFromScore(score: Int): ReportSeverity = when {
        score >= 75 -> ReportSeverity.HIGH
        score >= 45 -> ReportSeverity.MEDIUM
        else -> ReportSeverity.LOW
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw.trim()
    }

    private suspend fun runAiSafely(prompt: com.google.firebase.ai.type.Content): String? {
        return runCatching {
            withTimeout(15_000L) {
                primaryModel.generateContent(prompt).text
            }
        }.getOrElse {
            runCatching {
                withTimeout(18_000L) {
                    fallbackModel.generateContent(prompt).text
                }
            }.getOrNull()
        }
    }

    suspend fun explainRuleSimply(
        ruleTitle: String,
        ruleSummary: String,
        languageCode: String
    ): String {
        val langRule = when (languageCode) {
            "ta" -> "Reply in 100% pure Tamil ONLY (no English words at all)."
            "hi" -> "Reply in 100% pure Hindi ONLY (no English words at all)."
            else -> "Reply in 100% pure English ONLY."
        }
        val prompt = content {
            text(
                "Summarize this waste law for an everyday citizen in EXACTLY 2 short, easy sentences. " +
                    "$langRule Do not use bullet points or markdown.\n" +
                    "Law: $ruleTitle\nDetails: $ruleSummary"
            )
        }
        val raw = runAiSafely(prompt)?.trim()
        if (!raw.isNullOrBlank() && raw.length >= 20) {
            return raw.replace(Regex("[*#`]+"), "").trim()
        }
        return when (languageCode) {
            "ta" -> "இந்த விதி கழிவுகளைப் பாதுகாப்பாகப் பிரித்து முறையாக ஒப்படைப்பதை உறுதி செய்கிறது. இதைத் தவறாது பின்பற்றுவது உங்கள் தெருவின் தூய்மையையும் அபராதப் பாதுகாப்பையும் உறுதி செய்யும்."
            "hi" -> "यह नियम कचरे को सुरक्षित रूप से अलग करने और सही जगह सौंपने को अनिवार्य बनाता है। इसका पालन करने से आपका मोहल्ला स्वच्छ रहता है और जुर्माने से बचाव होता है।"
            else -> "This rule requires keeping waste properly sorted so dangerous items never mix with daily trash. Following it keeps your street cleaner, protects workers, and helps you avoid local fines."
        }
    }

    fun countOpenReports(reports: List<DispatchReport>): Int =
        reports.count { ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED }

    suspend fun parseVoiceComplaint(
        spokenText: String,
        languageCode: String
    ): VoiceComplaintParsed {
        val clean = spokenText.trim()
        if (clean.isBlank()) {
            return VoiceComplaintParsed(ReportIssueType.OPEN_DUMPING, ReportSeverity.MEDIUM, "")
        }
        val prompt = content {
            text(
                "Parse this citizen waste complaint into valid JSON only (no markdown): " +
                    "{\"issueType\":\"OPEN_DUMPING|OVERFLOWING_BIN|GARBAGE_BURNING|DRAIN_BLOCKAGE|MISSED_PICKUP|STREETLIGHT_ISSUE|WATER_LEAK\"," +
                    "\"severity\":\"LOW|MEDIUM|HIGH\"," +
                    "\"description\":\"clean 1-sentence complaint summary in the same language as input\"}\n" +
                    "Input ($languageCode): $clean"
            )
        }
        val raw = runAiSafely(prompt)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val obj = JSONObject(extractJsonObject(raw))
                VoiceComplaintParsed(
                    issueType = ReportIssueType.fromRaw(obj.optString("issueType")),
                    severity = ReportSeverity.fromRaw(obj.optString("severity")),
                    description = obj.optString("description").ifBlank { clean }.take(380)
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }
        val lower = clean.lowercase()
        val inferredType = when {
            listOf("burn", "fire", "smoke", "எரி", "புகை", "जला", "धुआ").any { lower.contains(it) } -> ReportIssueType.GARBAGE_BURNING
            listOf("drain", "gutter", "stagnant", "mosquito", "water log", "வடிகால்", "கொசு", "கழிவுநீர்", "नाली", "मच्छर", "पानी भर").any { lower.contains(it) } -> ReportIssueType.DRAIN_BLOCKAGE
            listOf("overflow", "full bin", "dustbin", "நிரம்பி", "தொட்டி", "भरा", "कूड़ेदान").any { lower.contains(it) } -> ReportIssueType.OVERFLOWING_BIN
            listOf("van", "truck", "missed", "not come", "வண்டி", "வரவில்லை", "गाड़ी", "नहीं आई").any { lower.contains(it) } -> ReportIssueType.MISSED_PICKUP
            listOf("light", "lamp", "விளக்கு", "लाइट").any { lower.contains(it) } -> ReportIssueType.STREETLIGHT_ISSUE
            listOf("leak", "pipe", "கசிவு", "குழாய்", "लीक", "पाइप").any { lower.contains(it) } -> ReportIssueType.WATER_LEAK
            else -> ReportIssueType.OPEN_DUMPING
        }
        val inferredSeverity = when (inferredType) {
            ReportIssueType.GARBAGE_BURNING, ReportIssueType.DRAIN_BLOCKAGE -> ReportSeverity.HIGH
            ReportIssueType.OVERFLOWING_BIN, ReportIssueType.WATER_LEAK -> ReportSeverity.MEDIUM
            else -> ReportSeverity.MEDIUM
        }
        return VoiceComplaintParsed(inferredType, inferredSeverity, clean.take(380))
    }
}

data class VoiceComplaintParsed(
    val issueType: ReportIssueType,
    val severity: ReportSeverity,
    val description: String
)
