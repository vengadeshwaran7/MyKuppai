package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class GreenCertificateItem(
    val id: String,
    val code: String,
    val title: String,
    val issuer: String,
    val category: String, // Recycling, Tree Planting, Composting, Clean Energy
    val co2KgOffset: Double,
    val askPriceInr: Int,
    val ownerName: String,
    val forTrade: Boolean = false,
    val ownedByMe: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class BondHoldingItem(
    val id: String,
    val name: String,
    val bondType: String, // GREEN_BOND, SOCIAL_BOND
    val issuer: String,
    val unitPriceInr: Int,
    val annualYieldPct: Double,
    val impactMetric: String,
    val unitsHeld: Int = 0
)

data class SocietyContributionItem(
    val id: String,
    val title: String,
    val category: String, // Volunteer, Fund, Compost Drive, Cleanup
    val quantityLabel: String,
    val dateLabel: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TreePlantingItem(
    val id: String,
    val species: String,
    val location: String,
    val count: Int,
    val photoUri: String = "",
    val note: String = "",
    val estimatedCo2KgPerYear: Double = count * 21.0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class PollutionReportItem(
    val id: String,
    val type: String, // Air, Water, Noise, Soil, Open Burning
    val location: String,
    val description: String,
    val severity: String, // LOW, MEDIUM, HIGH, CRITICAL
    val photoUri: String = "",
    val status: String = "OPEN",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CarbonMachineItem(
    val id: String,
    val name: String,
    val category: String, // Generator, Vehicle, Tractor, AC/HVAC, Boiler, Compressor
    val fuelType: String, // Diesel, Petrol, LPG, CNG, Electricity
    val ratePerHour: Double, // liters or kWh per hour
    val hoursPerWeek: Double,
    val co2KgPerMonth: Double
)

data class CarbonTransactionItem(
    val id: String,
    val source: String, // SMS/Email Auto-Parse, Manual
    val category: String, // Fuel, Flight, Electricity, LPG, Transport
    val rawSnippet: String,
    val amountInr: Double,
    val unitsLabel: String,
    val co2Kg: Double,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class EcoProjectItem(
    val id: String,
    val title: String,
    val category: String, // Waste-to-Wealth, Water, Solar, Compost, Clean-Up
    val location: String,
    val summary: String,
    val membersCount: Int,
    val joined: Boolean = false
)

data class OfficialMailLogItem(
    val id: String,
    val recipientName: String,
    val recipientEmail: String,
    val designation: String,
    val subject: String,
    val body: String,
    val ccEmail: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class WasteStreamLogItem(
    val id: String,
    val stream: String, // FARM, HOME, INDUSTRIAL
    val title: String,
    val quantityKg: Double,
    val actionTaken: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ConsultantBookingItem(
    val id: String,
    val consultantName: String,
    val specialty: String,
    val requestNote: String,
    val status: String = "REQUESTED",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class EnvProtestItem(
    val id: String,
    val title: String,
    val cause: String,
    val cityOrCountry: String,
    val dateTimeLabel: String,
    val organizer: String,
    val narrativeText: String,
    val hashtags: List<String> = emptyList(),
    val participantsCount: Int = 1,
    val joined: Boolean = false,
    val checklistDoneKeys: List<String> = emptyList()
)

data class CountryEnvProblemItem(
    val id: String,
    val country: String,
    val scope: String, // DOMESTIC, INTERNATIONAL
    val problemTitle: String,
    val description: String,
    val protestStatus: String,
    val protestorsCount: Int,
    val upvotes: Int,
    val upvoted: Boolean = false,
    val proposedSolutions: List<String> = emptyList()
)

data class ProtestCampaignItem(
    val id: String,
    val title: String,
    val goalDescription: String,
    val targetCount: Int,
    val currentCount: Int,
    val milestoneSummary: String,
    val joined: Boolean = false
)

data class EnvPetitionItem(
    val id: String,
    val title: String,
    val targetAuthority: String,
    val summary: String,
    val targetSignatures: Int,
    val signaturesCount: Int,
    val signedByMe: Boolean = false
)

data class HouseholdBinAuditItem(
    val id: String,
    val houseLabel: String,
    val ward: String,
    val residentName: String,
    val hasWetBin: Boolean,
    val hasDryBin: Boolean,
    val hasHazardBin: Boolean,
    val hasEwasteBin: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val missingCount: Int
        get() = listOf(hasWetBin, hasDryBin, hasHazardBin, hasEwasteBin).count { !it }
}

data class InAppOrderItem(
    val id: String,
    val orderType: String, // DUSTBIN_KIT, APPLIANCE
    val itemsSummary: String,
    val totalInr: Int,
    val paymentMethod: String,
    val deliveryAddress: String,
    val status: String = "CONFIRMED",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class KuppaiDriverItem(
    val id: String,
    val name: String,
    val phone: String,
    val vehicleNumber: String,
    val ward: String,
    val routeName: String,
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Float = 45f,
    val speedKmph: Int = 18,
    val isLiveGps: Boolean = false,
    val routeStepIndex: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class SuperAppExtendedState(
    val certificates: List<GreenCertificateItem> = emptyList(),
    val bonds: List<BondHoldingItem> = emptyList(),
    val contributions: List<SocietyContributionItem> = emptyList(),
    val trees: List<TreePlantingItem> = emptyList(),
    val pollutionReports: List<PollutionReportItem> = emptyList(),
    val machines: List<CarbonMachineItem> = emptyList(),
    val carbonTransactions: List<CarbonTransactionItem> = emptyList(),
    val projects: List<EcoProjectItem> = emptyList(),
    val sentMails: List<OfficialMailLogItem> = emptyList(),
    val wasteStreamLogs: List<WasteStreamLogItem> = emptyList(),
    val consultantBookings: List<ConsultantBookingItem> = emptyList(),
    val protests: List<EnvProtestItem> = emptyList(),
    val countryProblems: List<CountryEnvProblemItem> = emptyList(),
    val campaigns: List<ProtestCampaignItem> = emptyList(),
    val petitions: List<EnvPetitionItem> = emptyList(),
    val householdAudits: List<HouseholdBinAuditItem> = emptyList(),
    val inAppOrders: List<InAppOrderItem> = emptyList(),
    val kuppaiDrivers: List<KuppaiDriverItem> = emptyList(),
    val autoFollowAllSaviours: Boolean = false,
    val followedSaviourIds: Set<String> = emptySet()
)

object CarbonEmissionFactors {
    const val PETROL_PER_LITER = 2.31
    const val DIESEL_PER_LITER = 2.68
    const val LPG_PER_KG = 2.98
    const val CNG_PER_KG = 2.75
    const val ELECTRICITY_PER_KWH = 0.716 // India CEA grid avg kg CO2/kWh
    const val FLIGHT_PER_KM = 0.145
    const val TRAIN_PER_KM = 0.014
    const val BUS_AUTO_PER_KM = 0.089

    fun fuelFactor(fuelType: String): Double = when (fuelType.lowercase(Locale.US)) {
        "petrol" -> PETROL_PER_LITER
        "diesel" -> DIESEL_PER_LITER
        "lpg" -> LPG_PER_KG
        "cng" -> CNG_PER_KG
        "electricity" -> ELECTRICITY_PER_KWH
        else -> DIESEL_PER_LITER
    }

    fun monthlyMachineCo2Kg(fuelType: String, ratePerHour: Double, hoursPerWeek: Double): Double {
        val monthlyUnits = ratePerHour.coerceAtLeast(0.0) * hoursPerWeek.coerceAtLeast(0.0) * 4.33
        return monthlyUnits * fuelFactor(fuelType)
    }

    fun parseTransactionText(rawText: String): CarbonTransactionItem? {
        val clean = rawText.trim()
        if (clean.length < 6) return null
        val lower = clean.lowercase(Locale.US)

        val amountRegex = Regex("""(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        val amountInr = amountRegex.find(clean)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

        val litersRegex = Regex("""(\d+(?:\.\d{1,2})?)\s*(?:l|ltr|litre|liter|liters|litres)\b""", RegexOption.IGNORE_CASE)
        val kwhRegex = Regex("""(\d+(?:\.\d{1,2})?)\s*(?:kwh|units?)\b""", RegexOption.IGNORE_CASE)
        val kmRegex = Regex("""(\d+(?:\.\d{1,2})?)\s*(?:km|kms)\b""", RegexOption.IGNORE_CASE)

        val category: String
        val unitsLabel: String
        val co2Kg: Double

        when {
            listOf("flight", "indigo", "air india", "vistara", "akasa", "spicejet", "boarding", "pnr", "airlines").any { lower.contains(it) } -> {
                category = "Flight"
                val km = kmRegex.find(clean)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: when {
                        lower.contains("del") || lower.contains("delhi") -> 1750.0
                        lower.contains("bom") || lower.contains("mumbai") -> 1030.0
                        lower.contains("blr") || lower.contains("bengaluru") -> 290.0
                        lower.contains("international") || lower.contains("dxb") || lower.contains("sin") -> 2900.0
                        amountInr > 0 -> (amountInr / 6.0).coerceIn(250.0, 4000.0)
                        else -> 800.0
                    }
                unitsLabel = "${km.toInt()} km est."
                co2Kg = km * FLIGHT_PER_KM
            }
            listOf("diesel", "iocl", "bpcl", "hpcl", "petrol", "fuel", "shell", "bharat petroleum", "indian oil", "nayara").any { lower.contains(it) } -> {
                category = "Fuel"
                val isDiesel = lower.contains("diesel")
                val pricePerL = if (isDiesel) 92.0 else 101.0
                val liters = litersRegex.find(clean)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: if (amountInr > 0) amountInr / pricePerL else 10.0
                unitsLabel = String.format(Locale.US, "%.1f L %s", liters, if (isDiesel) "Diesel" else "Petrol")
                co2Kg = liters * (if (isDiesel) DIESEL_PER_LITER else PETROL_PER_LITER)
            }
            listOf("tangedco", "eb bill", "electricity", "bescom", "power bill", "kwh").any { lower.contains(it) } -> {
                category = "Electricity"
                val kwh = kwhRegex.find(clean)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: if (amountInr > 0) (amountInr / 6.5).coerceAtLeast(10.0) else 150.0
                unitsLabel = String.format(Locale.US, "%.0f kWh", kwh)
                co2Kg = kwh * ELECTRICITY_PER_KWH
            }
            listOf("lpg", "indane", "hp gas", "bharat gas", "cylinder").any { lower.contains(it) } -> {
                category = "LPG"
                val kg = if (lower.contains("commercial")) 19.0 else 14.2
                unitsLabel = "$kg kg cylinder"
                co2Kg = kg * LPG_PER_KG
            }
            listOf("uber", "ola", "rapido", "cab", "bus", "metro", "irctc", "train", "fastag", "toll").any { lower.contains(it) } -> {
                category = "Transport"
                val isRail = lower.contains("irctc") || lower.contains("train") || lower.contains("metro")
                val km = kmRegex.find(clean)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: if (amountInr > 0) (amountInr / (if (isRail) 1.5 else 16.0)).coerceIn(3.0, 1200.0) else 15.0
                unitsLabel = String.format(Locale.US, "%.1f km (%s)", km, if (isRail) "Rail" else "Road")
                co2Kg = km * (if (isRail) TRAIN_PER_KM else BUS_AUTO_PER_KM)
            }
            else -> return null
        }

        return CarbonTransactionItem(
            id = "ctx_${UUID.randomUUID().toString().take(8)}",
            source = "SMS/Email Auto-Parse",
            category = category,
            rawSnippet = clean.take(160),
            amountInr = amountInr,
            unitsLabel = unitsLabel,
            co2Kg = co2Kg
        )
    }
}

object SuperAppExtendedStore {
    private const val PREFS = "nammakuppai_super_ext_v1"
    private const val KEY_JSON = "extended_state_json"

    private var loaded = false
    private val _state = MutableStateFlow(SuperAppExtendedState())
    val state: StateFlow<SuperAppExtendedState> = _state.asStateFlow()

    fun ensureLoaded(context: Context): SuperAppExtendedState {
        if (loaded) return _state.value
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_JSON, null)
        val snap = if (raw.isNullOrBlank()) seedState() else decode(raw)
        if (raw.isNullOrBlank()) {
            prefs.edit().putString(KEY_JSON, encode(snap)).apply()
        }
        _state.value = snap
        loaded = true
        return snap
    }

    fun resetForTesting(context: Context) {
        loaded = false
        val snap = seedState()
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_JSON, encode(snap)).commit()
        _state.value = snap
        loaded = true
    }

    private fun update(context: Context, transform: (SuperAppExtendedState) -> SuperAppExtendedState) {
        ensureLoaded(context)
        val next = transform(_state.value)
        _state.value = next
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_JSON, encode(next)).apply()
    }

    // Green Certificates
    fun mintCertificate(context: Context, title: String, category: String, co2Kg: Double, askPriceInr: Int, owner: String) {
        val cert = GreenCertificateItem(
            id = "cert_${UUID.randomUUID().toString().take(8)}",
            code = "NK-GC-${(1000..9999).random()}",
            title = title.trim().ifBlank { "Verified Eco Certificate" },
            issuer = "Namma Kuppai Civic Registry",
            category = category,
            co2KgOffset = co2Kg.coerceAtLeast(1.0),
            askPriceInr = askPriceInr.coerceAtLeast(10),
            ownerName = owner.ifBlank { "Resident" },
            forTrade = false,
            ownedByMe = true
        )
        update(context) { it.copy(certificates = listOf(cert) + it.certificates) }
    }

    fun toggleCertificateTrade(context: Context, certId: String, forTrade: Boolean) {
        update(context) { st ->
            st.copy(certificates = st.certificates.map { c -> if (c.id == certId) c.copy(forTrade = forTrade) else c })
        }
    }

    fun buyMarketCertificate(context: Context, certId: String) {
        update(context) { st ->
            st.copy(certificates = st.certificates.map { c ->
                if (c.id == certId) c.copy(ownedByMe = true, forTrade = false, ownerName = "Me (Verified)") else c
            })
        }
    }

    // Bonds
    fun investBond(context: Context, bondId: String, units: Int = 1) {
        update(context) { st ->
            st.copy(bonds = st.bonds.map { b -> if (b.id == bondId) b.copy(unitsHeld = b.unitsHeld + units) else b })
        }
    }

    // Society Contributions
    fun addContribution(context: Context, title: String, category: String, qtyLabel: String, dateLabel: String) {
        val item = SocietyContributionItem(
            id = "sc_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            category = category,
            quantityLabel = qtyLabel.trim(),
            dateLabel = dateLabel
        )
        update(context) { it.copy(contributions = listOf(item) + it.contributions) }
    }

    // Trees
    fun addTreePlanting(context: Context, species: String, location: String, count: Int, photoUri: String, note: String) {
        val safeCount = count.coerceIn(1, 5000)
        val item = TreePlantingItem(
            id = "tree_${UUID.randomUUID().toString().take(8)}",
            species = species.trim().ifBlank { "Neem (Vembu)" },
            location = location.trim().ifBlank { "Ward Park" },
            count = safeCount,
            photoUri = photoUri,
            note = note.trim(),
            estimatedCo2KgPerYear = safeCount * 21.0
        )
        update(context) { it.copy(trees = listOf(item) + it.trees) }
    }

    // Pollution Reports
    fun addPollutionReport(context: Context, type: String, location: String, desc: String, severity: String, photoUri: String) {
        val item = PollutionReportItem(
            id = "pol_${UUID.randomUUID().toString().take(8)}",
            type = type,
            location = location.trim(),
            description = desc.trim(),
            severity = severity,
            photoUri = photoUri,
            status = "OPEN"
        )
        update(context) { it.copy(pollutionReports = listOf(item) + it.pollutionReports) }
    }

    // Carbon Machines & Transactions
    fun addCarbonMachine(context: Context, name: String, category: String, fuelType: String, ratePerHour: Double, hoursPerWeek: Double) {
        val co2 = CarbonEmissionFactors.monthlyMachineCo2Kg(fuelType, ratePerHour, hoursPerWeek)
        val m = CarbonMachineItem(
            id = "m_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            category = category,
            fuelType = fuelType,
            ratePerHour = ratePerHour,
            hoursPerWeek = hoursPerWeek,
            co2KgPerMonth = co2
        )
        update(context) { it.copy(machines = listOf(m) + it.machines) }
    }

    fun deleteCarbonMachine(context: Context, id: String) {
        update(context) { st -> st.copy(machines = st.machines.filterNot { it.id == id }) }
    }

    fun addCarbonTransaction(context: Context, tx: CarbonTransactionItem) {
        update(context) { it.copy(carbonTransactions = listOf(tx) + it.carbonTransactions) }
    }

    // Projects
    fun toggleJoinProject(context: Context, id: String) {
        update(context) { st ->
            st.copy(projects = st.projects.map { p ->
                if (p.id == id) {
                    val nowJoined = !p.joined
                    p.copy(joined = nowJoined, membersCount = (p.membersCount + if (nowJoined) 1 else -1).coerceAtLeast(1))
                } else p
            })
        }
    }

    fun addProject(context: Context, title: String, category: String, location: String, summary: String) {
        val item = EcoProjectItem(
            id = "prj_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            category = category,
            location = location.trim(),
            summary = summary.trim(),
            membersCount = 1,
            joined = true
        )
        update(context) { it.copy(projects = listOf(item) + it.projects) }
    }

    // In-App Official Mail Log
    fun logOfficialMail(
        context: Context,
        recipientName: String,
        email: String,
        designation: String,
        subject: String,
        body: String,
        ccEmail: String = ""
    ) {
        val mail = OfficialMailLogItem(
            id = "mail_${UUID.randomUUID().toString().take(8)}",
            recipientName = recipientName.ifBlank { email },
            recipientEmail = email.trim(),
            designation = designation.ifBlank { "In-App Email" },
            subject = subject.trim(),
            body = body.trim(),
            ccEmail = ccEmail.trim()
        )
        update(context) { it.copy(sentMails = listOf(mail) + it.sentMails) }
    }

    fun deleteOfficialMail(context: Context, mailId: String) {
        update(context) { st -> st.copy(sentMails = st.sentMails.filterNot { it.id == mailId }) }
    }

    // Waste Stream Logs (Farm / Home / Industrial)
    fun addWasteStreamLog(context: Context, stream: String, title: String, qtyKg: Double, actionTaken: String) {
        val item = WasteStreamLogItem(
            id = "ws_${UUID.randomUUID().toString().take(8)}",
            stream = stream,
            title = title.trim(),
            quantityKg = qtyKg.coerceAtLeast(0.1),
            actionTaken = actionTaken.trim()
        )
        update(context) { it.copy(wasteStreamLogs = listOf(item) + it.wasteStreamLogs) }
    }

    // Consultant Bookings
    fun bookConsultant(context: Context, name: String, specialty: String, note: String) {
        val b = ConsultantBookingItem(
            id = "cb_${UUID.randomUUID().toString().take(8)}",
            consultantName = name,
            specialty = specialty,
            requestNote = note.trim()
        )
        update(context) { it.copy(consultantBookings = listOf(b) + it.consultantBookings) }
    }

    // Environmental Protests, Global Problems, Campaigns & Petitions
    fun createProtest(
        context: Context,
        title: String,
        cause: String,
        cityOrCountry: String,
        dateTimeLabel: String,
        organizer: String,
        narrativeText: String,
        hashtags: List<String>
    ) {
        val item = EnvProtestItem(
            id = "pr_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            cause = cause.trim().ifBlank { "Climate & Zero Waste" },
            cityOrCountry = cityOrCountry.trim().ifBlank { "Chennai, India" },
            dateTimeLabel = dateTimeLabel.trim().ifBlank { "This Sunday, 8:00 AM" },
            organizer = organizer.trim().ifBlank { "Citizen Coalition" },
            narrativeText = narrativeText.trim(),
            hashtags = hashtags.filter { it.isNotBlank() }.distinct(),
            participantsCount = 1,
            joined = true,
            checklistDoneKeys = emptyList()
        )
        update(context) { it.copy(protests = listOf(item) + it.protests) }
    }

    fun toggleJoinProtest(context: Context, protestId: String) {
        update(context) { st ->
            st.copy(protests = st.protests.map { p ->
                if (p.id == protestId) {
                    val nextJoined = !p.joined
                    p.copy(
                        joined = nextJoined,
                        participantsCount = (p.participantsCount + if (nextJoined) 1 else -1).coerceAtLeast(1)
                    )
                } else p
            })
        }
    }

    fun toggleProtestChecklistItem(context: Context, protestId: String, itemKey: String) {
        update(context) { st ->
            st.copy(protests = st.protests.map { p ->
                if (p.id == protestId) {
                    val nextKeys = if (p.checklistDoneKeys.contains(itemKey)) {
                        p.checklistDoneKeys - itemKey
                    } else {
                        p.checklistDoneKeys + itemKey
                    }
                    p.copy(checklistDoneKeys = nextKeys)
                } else p
            })
        }
    }

    fun upvoteCountryProblem(context: Context, problemId: String) {
        update(context) { st ->
            st.copy(countryProblems = st.countryProblems.map { cp ->
                if (cp.id == problemId) {
                    val next = !cp.upvoted
                    cp.copy(upvoted = next, upvotes = (cp.upvotes + if (next) 1 else -1).coerceAtLeast(0))
                } else cp
            })
        }
    }

    fun proposeCountrySolution(context: Context, problemId: String, solutionText: String) {
        val clean = solutionText.trim()
        if (clean.isBlank()) return
        update(context) { st ->
            st.copy(countryProblems = st.countryProblems.map { cp ->
                if (cp.id == problemId) cp.copy(proposedSolutions = listOf(clean) + cp.proposedSolutions) else cp
            })
        }
    }

    fun createCampaign(context: Context, title: String, goalDescription: String, targetCount: Int, milestoneSummary: String) {
        val item = ProtestCampaignItem(
            id = "cmp_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            goalDescription = goalDescription.trim(),
            targetCount = targetCount.coerceAtLeast(10),
            currentCount = 1,
            milestoneSummary = milestoneSummary.trim().ifBlank { "Phase 1: Mobilizing Ward Volunteers" },
            joined = true
        )
        update(context) { it.copy(campaigns = listOf(item) + it.campaigns) }
    }

    fun toggleJoinCampaign(context: Context, campaignId: String) {
        update(context) { st ->
            st.copy(campaigns = st.campaigns.map { c ->
                if (c.id == campaignId) {
                    val next = !c.joined
                    c.copy(
                        joined = next,
                        currentCount = (c.currentCount + if (next) 1 else -1).coerceAtLeast(1)
                    )
                } else c
            })
        }
    }

    fun createPetition(context: Context, title: String, targetAuthority: String, summary: String, targetSignatures: Int) {
        val item = EnvPetitionItem(
            id = "pet_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            targetAuthority = targetAuthority.trim().ifBlank { "Ministry of Environment / Municipal Commissioner" },
            summary = summary.trim(),
            targetSignatures = targetSignatures.coerceAtLeast(50),
            signaturesCount = 1,
            signedByMe = true
        )
        update(context) { it.copy(petitions = listOf(item) + it.petitions) }
    }

    fun signPetition(context: Context, petitionId: String) {
        update(context) { st ->
            st.copy(petitions = st.petitions.map { pt ->
                if (pt.id == petitionId && !pt.signedByMe) {
                    pt.copy(signedByMe = true, signaturesCount = pt.signaturesCount + 1)
                } else pt
            })
        }
    }

    // Door-to-Door 4-Bin Audits & In-App Purchases
    fun recordHouseholdBinAudit(
        context: Context,
        houseLabel: String,
        ward: String,
        residentName: String,
        hasWetBin: Boolean,
        hasDryBin: Boolean,
        hasHazardBin: Boolean,
        hasEwasteBin: Boolean
    ) {
        val item = HouseholdBinAuditItem(
            id = "hb_${UUID.randomUUID().toString().take(8)}",
            houseLabel = houseLabel.trim().ifBlank { "Door #${(10..99).random()}" },
            ward = ward.trim().ifBlank { "Ward 14" },
            residentName = residentName.trim().ifBlank { "Resident" },
            hasWetBin = hasWetBin,
            hasDryBin = hasDryBin,
            hasHazardBin = hasHazardBin,
            hasEwasteBin = hasEwasteBin
        )
        update(context) { it.copy(householdAudits = listOf(item) + it.householdAudits) }
    }

    fun toggleHouseholdBinFlag(context: Context, auditId: String, binIndex: Int) {
        update(context) { st ->
            st.copy(householdAudits = st.householdAudits.map { a ->
                if (a.id != auditId) a else when (binIndex) {
                    0 -> a.copy(hasWetBin = !a.hasWetBin, updatedAtMillis = System.currentTimeMillis())
                    1 -> a.copy(hasDryBin = !a.hasDryBin, updatedAtMillis = System.currentTimeMillis())
                    2 -> a.copy(hasHazardBin = !a.hasHazardBin, updatedAtMillis = System.currentTimeMillis())
                    else -> a.copy(hasEwasteBin = !a.hasEwasteBin, updatedAtMillis = System.currentTimeMillis())
                }
            })
        }
    }

    fun placeInAppOrder(
        context: Context,
        orderType: String,
        itemsSummary: String,
        totalInr: Int,
        paymentMethod: String,
        deliveryAddress: String,
        markAuditIdComplete: String? = null
    ) {
        val order = InAppOrderItem(
            id = "ord_${UUID.randomUUID().toString().take(8)}",
            orderType = orderType,
            itemsSummary = itemsSummary.trim(),
            totalInr = totalInr.coerceAtLeast(0),
            paymentMethod = paymentMethod,
            deliveryAddress = deliveryAddress.trim().ifBlank { "Ward Delivery" }
        )
        update(context) { st ->
            val updatedAudits = if (markAuditIdComplete != null) {
                st.householdAudits.map { a ->
                    if (a.id == markAuditIdComplete) {
                        a.copy(hasWetBin = true, hasDryBin = true, hasHazardBin = true, hasEwasteBin = true, updatedAtMillis = System.currentTimeMillis())
                    } else a
                }
            } else st.householdAudits
            st.copy(
                inAppOrders = listOf(order) + st.inAppOrders,
                householdAudits = updatedAudits
            )
        }
    }

    // Kuppai Vandi Drivers & Live GPS
    fun addKuppaiDriver(
        context: Context,
        name: String,
        phone: String,
        vehicleNumber: String,
        ward: String,
        routeName: String,
        latitude: Double = 13.0850,
        longitude: Double = 80.2101
    ) {
        val d = KuppaiDriverItem(
            id = "kd_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            phone = phone.trim(),
            vehicleNumber = vehicleNumber.trim().uppercase(Locale.US),
            ward = ward.trim().ifBlank { "Ward 14" },
            routeName = routeName.trim().ifBlank { "Main Market Loop" },
            latitude = latitude,
            longitude = longitude,
            headingDeg = 35f,
            speedKmph = 16,
            isLiveGps = true
        )
        update(context) { it.copy(kuppaiDrivers = listOf(d) + it.kuppaiDrivers) }
    }

    fun deleteKuppaiDriver(context: Context, driverId: String) {
        update(context) { st -> st.copy(kuppaiDrivers = st.kuppaiDrivers.filterNot { it.id == driverId }) }
    }

    fun updateDriverLocation(
        context: Context,
        driverId: String,
        latitude: Double,
        longitude: Double,
        headingDeg: Float? = null,
        speedKmph: Int? = null,
        isLiveGps: Boolean = true,
        routeStepIndex: Int? = null
    ) {
        update(context) { st ->
            st.copy(kuppaiDrivers = st.kuppaiDrivers.map { d ->
                if (d.id == driverId) {
                    d.copy(
                        latitude = latitude,
                        longitude = longitude,
                        headingDeg = headingDeg ?: d.headingDeg,
                        speedKmph = speedKmph ?: d.speedKmph,
                        isLiveGps = isLiveGps,
                        routeStepIndex = routeStepIndex ?: d.routeStepIndex,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else d
            })
        }
    }

    fun toggleDriverLive(context: Context, driverId: String, live: Boolean) {
        update(context) { st ->
            st.copy(kuppaiDrivers = st.kuppaiDrivers.map { d ->
                if (d.id == driverId) d.copy(isLiveGps = live, updatedAtMillis = System.currentTimeMillis()) else d
            })
        }
    }

    // Environment Saviours Auto-Follow
    fun setAutoFollowAllSaviours(context: Context, enabled: Boolean, allSaviourIds: List<String>) {
        update(context) { st ->
            st.copy(
                autoFollowAllSaviours = enabled,
                followedSaviourIds = if (enabled) st.followedSaviourIds + allSaviourIds else emptySet()
            )
        }
    }

    fun toggleFollowSaviour(context: Context, saviourId: String) {
        update(context) { st ->
            val next = if (st.followedSaviourIds.contains(saviourId)) {
                st.followedSaviourIds - saviourId
            } else {
                st.followedSaviourIds + saviourId
            }
            st.copy(
                followedSaviourIds = next,
                autoFollowAllSaviours = st.autoFollowAllSaviours && next.contains(saviourId)
            )
        }
    }

    private fun seedProtests(): List<EnvProtestItem> = listOf(
        EnvProtestItem(
            id = "pr_1",
            title = "Save Pallikaranai & Ennore Wetlands March",
            cause = "Wetland Protection & Zero Industrial Dumping",
            cityOrCountry = "Chennai, India",
            dateTimeLabel = "Saturday, 7:30 AM • Velachery Gate",
            organizer = "Chennai Climate Collective",
            narrativeText = "Protect our urban wetlands from untreated leachate and fly-ash dumping! Demand zero-discharge enforcement and buffer restoration today.",
            hashtags = listOf("#SavePallikaranai", "#CleanChennai", "#ZeroWasteIndia", "#ClimateActionNow"),
            participantsCount = 318,
            joined = false,
            checklistDoneKeys = listOf("permits", "water")
        ),
        EnvProtestItem(
            id = "pr_2",
            title = "Ban Single-Use Plastic Wrappers Rally",
            cause = "Extended Producer Responsibility & Plastic-Free Wards",
            cityOrCountry = "Coimbatore & Madurai, India",
            dateTimeLabel = "Sunday, 8:00 AM • Race Course",
            organizer = "TN Zero-Plastic Youth Alliance",
            narrativeText = "Multi-layer plastic sachets choke storm drains and soil. Enforce strict EPR buyback and refill stations across every local market!",
            hashtags = listOf("#BeatPlasticPollution", "#ZeroWasteTN", "#HoldPollutersAccountable"),
            participantsCount = 245,
            joined = true,
            checklistDoneKeys = listOf("permits", "placards", "bags")
        ),
        EnvProtestItem(
            id = "pr_3",
            title = "Fridays For Future — Clean Air & Just Transition",
            cause = "Urban AQI & Fossil Phase-Out",
            cityOrCountry = "Global / Stockholm & Delhi",
            dateTimeLabel = "Every Friday, 10:00 AM",
            organizer = "Fridays For Future Coalition",
            narrativeText = "Clean air is a human right. Accelerate EV transit, green waste-to-biogas grids, and transparent emissions reporting now!",
            hashtags = listOf("#FridaysForFuture", "#ClimateJustice", "#CleanAirNow"),
            participantsCount = 1420,
            joined = false,
            checklistDoneKeys = listOf("livestream")
        )
    )

    private fun seedCountryProblems(): List<CountryEnvProblemItem> = listOf(
        CountryEnvProblemItem(
            id = "cp_1",
            country = "India (Tamil Nadu & NCR)",
            scope = "DOMESTIC",
            problemTitle = "Unsegregated Landfill Fires & Leachate",
            description = "Legacy dumpsites in Perungudi, Kodungaiyur, and Ghazipur emit methane and toxic smoke during summer heatwaves.",
            protestStatus = "Active Citizen PIL & Ward Pickets",
            protestorsCount = 12800,
            upvotes = 940,
            proposedSolutions = listOf(
                "Mandatory 4-bin door-to-door segregation + biomining with RDF recovery.",
                "Ward-level biogas plants for market wet waste to stop landfill organic load."
            )
        ),
        CountryEnvProblemItem(
            id = "cp_2",
            country = "India (Cauvery & Cooum Basins)",
            scope = "DOMESTIC",
            problemTitle = "Untreated Dye & Sewage Effluent in Rivers",
            description = "Industrial foam and domestic sewage enter freshwater channels bypassing Common Effluent Treatment Plants.",
            protestStatus = "Farmers & Fisherfolk Sit-In",
            protestorsCount = 8400,
            upvotes = 715,
            proposedSolutions = listOf(
                "Public real-time ZLD sensor dashboards with auto-cutoff valves."
            )
        ),
        CountryEnvProblemItem(
            id = "cp_3",
            country = "Sweden & European Union",
            scope = "INTERNATIONAL",
            problemTitle = "Fast-Fashion Textile Waste & Forest Logging",
            description = "Youth movements challenge old-growth boreal logging and excessive incinerated textile packaging.",
            protestStatus = "Fridays For Future School Strikes",
            protestorsCount = 45000,
            upvotes = 1120,
            proposedSolutions = listOf(
                "EU Right-to-Repair mandates + mandatory textile EPR deposit schemes."
            )
        ),
        CountryEnvProblemItem(
            id = "cp_4",
            country = "Indonesia & Philippines",
            scope = "INTERNATIONAL",
            problemTitle = "Imported Plastic Waste & Coastal Microplastics",
            description = "Coastal communities protest illegal foreign plastic waste shipments and river-mouth marine debris.",
            protestStatus = "Coastal Audits & Port Blockades",
            protestorsCount = 19500,
            upvotes = 680,
            proposedSolutions = listOf(
                "Strict Basel Convention port inspections and river plastic interceptors."
            )
        ),
        CountryEnvProblemItem(
            id = "cp_5",
            country = "Brazil (Amazon Basin)",
            scope = "INTERNATIONAL",
            problemTitle = "Deforestation & Illegal Mining Fires",
            description = "Indigenous alliances defend primary rainforest corridors from cattle-ranch clearing and mercury runoff.",
            protestStatus = "Indigenous Land Defense Marches",
            protestorsCount = 62000,
            upvotes = 1540,
            proposedSolutions = listOf(
                "Satellite deforestation supply-chain bans + community ranger funding."
            )
        )
    )

    private fun seedCampaigns(): List<ProtestCampaignItem> = listOf(
        ProtestCampaignItem(
            id = "cmp_1",
            title = "100% 4-Bin Streets Across Ward 14",
            goalDescription = "Ensure every household has Green, Blue, Hazard & E-Waste bins with daily segregated handoff.",
            targetCount = 500,
            currentCount = 342,
            milestoneSummary = "Phase 2: 342/500 doors audited & equipped",
            joined = true
        ),
        ProtestCampaignItem(
            id = "cmp_2",
            title = "Zero Open-Burning Enforcement Drive",
            goalDescription = "Replace night leaf-burning with street-corner leaf shredders & community compost pits.",
            targetCount = 1000,
            currentCount = 685,
            milestoneSummary = "Phase 3: 18 compost bays active across zones",
            joined = false
        )
    )

    private fun seedPetitions(): List<EnvPetitionItem> = listOf(
        EnvPetitionItem(
            id = "pet_1",
            title = "Mandate Zero-Waste Ward Audits & Public GPS Van Tracking",
            targetAuthority = "Commissioner of Municipal Administration & MoEFCC",
            summary = "Publish live GPS routes for every Kuppai Vandi and fine repeat commercial mixed-waste dumpers.",
            targetSignatures = 5000,
            signaturesCount = 3840,
            signedByMe = false
        ),
        EnvPetitionItem(
            id = "pet_2",
            title = "Ban Single-Use Plastic Covers Below 120 Microns in Markets",
            targetAuthority = "Tamil Nadu Pollution Control Board (TNPCB)",
            summary = "Subsidize cloth/manjappai kiosks outside every vegetable market and enforce manufacturer EPR.",
            targetSignatures = 3000,
            signaturesCount = 2190,
            signedByMe = false
        )
    )

    private fun seedHouseholdAudits(): List<HouseholdBinAuditItem> = listOf(
        HouseholdBinAuditItem("hb_1", "Door #12, 3rd Main Road", "Ward 14 • Anna Nagar", "Lakshmi Narayanan", true, true, false, false),
        HouseholdBinAuditItem("hb_2", "Door #18A, Bharathi Street", "Ward 14 • Anna Nagar", "Aravind Kumar", true, true, true, true),
        HouseholdBinAuditItem("hb_3", "Door #45, Lake View Colony", "Ward 22 • Adyar", "Meenakshi S", true, false, false, false)
    )

    private fun seedDrivers(): List<KuppaiDriverItem> = listOf(
        KuppaiDriverItem(
            id = "kd_1",
            name = "Murugan S",
            phone = "+919840112233",
            vehicleNumber = "TN-01-NK-4021",
            ward = "Ward 14 • Anna Nagar",
            routeName = "2nd Avenue -> Tower Park -> Roundtana",
            latitude = 13.0850,
            longitude = 80.2101,
            headingDeg = 45f,
            speedKmph = 19,
            isLiveGps = true,
            routeStepIndex = 1
        ),
        KuppaiDriverItem(
            id = "kd_2",
            name = "Selvamani K",
            phone = "+919840998877",
            vehicleNumber = "TN-07-NK-1188",
            ward = "Ward 22 • Adyar",
            routeName = "LB Road -> Besant Avenue -> Canal Bank",
            latitude = 13.0067,
            longitude = 80.2572,
            headingDeg = 120f,
            speedKmph = 22,
            isLiveGps = true,
            routeStepIndex = 2
        )
    )

    private fun seedState(): SuperAppExtendedState = SuperAppExtendedState(
        certificates = listOf(
            GreenCertificateItem("cert_1", "NK-GC-4081", "100 kg Plastic Diverted Certificate", "Tamil Nadu MRF Registry", "Recycling", 180.0, 450, "Anna Nagar Eco Club", forTrade = true, ownedByMe = false),
            GreenCertificateItem("cert_2", "NK-GC-5192", "Home Composting 6-Month Badge", "Namma Kuppai Civic Registry", "Composting", 95.0, 280, "Me (Verified)", forTrade = false, ownedByMe = true),
            GreenCertificateItem("cert_3", "NK-GC-6240", "10 Native Trees Carbon Certificate", "Urban Forest Trust", "Tree Planting", 210.0, 620, "Adyar Green Forum", forTrade = true, ownedByMe = false)
        ),
        bonds = listOf(
            BondHoldingItem("gb_1", "Chennai Solar & Biogas Green Bond 2030", "GREEN_BOND", "Greater Chennai Civic Green Fund", 1000, 7.6, "Offsets 2.4t CO₂ per ₹10k bond"),
            BondHoldingItem("gb_2", "Tamil Nadu Zero-Landfill MRF Bond", "GREEN_BOND", "TN Urban Infra Authority", 500, 7.4, "Funds 120 ward dry-waste centers"),
            BondHoldingItem("sb_1", "SafaiMitra Health & PPE Social Bond", "SOCIAL_BOND", "Clean Workers Welfare Trust", 500, 6.9, "Covers health insurance for 500 workers"),
            BondHoldingItem("sb_2", "Women SHG Composting Livelihood Bond", "SOCIAL_BOND", "Kudumbashree / TN Mahalir Thittam", 250, 7.1, "Creates jobs for 200 SHG recyclers")
        ),
        contributions = listOf(
            SocietyContributionItem("sc_1", "Weekend Beach & Canal Cleanup", "Cleanup", "4 hours • 22 kg plastic", "18 Dec"),
            SocietyContributionItem("sc_2", "Apartment Compost Pit Setup", "Compost Drive", "18 households onboarded", "10 Dec")
        ),
        trees = listOf(
            TreePlantingItem("tr_1", "Neem (Vembu)", "Anna Nagar Tower Park", 3, estimatedCo2KgPerYear = 63.0, note = "Drip-watered weekly"),
            TreePlantingItem("tr_2", "Pungam (Pongamia)", "Adyar Eco Trail", 5, estimatedCo2KgPerYear = 105.0, note = "Native shade saplings")
        ),
        pollutionReports = listOf(
            PollutionReportItem("pol_1", "Open Burning", "Perungudi Marsh Edge", "Late-night plastic & garden waste burning creating heavy smoke.", "HIGH", status = "OPEN"),
            PollutionReportItem("pol_2", "Water", "Cooum Feeder Drain, Aminjikarai", "Foaming discharge spotted near storm drain outfall.", "CRITICAL", status = "ASSIGNED")
        ),
        machines = listOf(
            CarbonMachineItem("m_1", "Diesel Backup Generator 25kVA", "Generator", "Diesel", 4.5, 6.0, CarbonEmissionFactors.monthlyMachineCo2Kg("Diesel", 4.5, 6.0)),
            CarbonMachineItem("m_2", "Family Petrol Car", "Vehicle", "Petrol", 3.2, 8.0, CarbonEmissionFactors.monthlyMachineCo2Kg("Petrol", 3.2, 8.0))
        ),
        carbonTransactions = listOf(
            CarbonTransactionItem("tx_1", "Manual", "Electricity", "Monthly home EB bill", 2400.0, "340 kWh", 340 * CarbonEmissionFactors.ELECTRICITY_PER_KWH),
            CarbonTransactionItem("tx_2", "Manual", "Fuel", "IndianOil Petrol Refill", 2020.0, "20.0 L Petrol", 20 * CarbonEmissionFactors.PETROL_PER_LITER)
        ),
        projects = listOf(
            EcoProjectItem("prj_1", "Ward-Level Plastic Brick Makers", "Waste-to-Wealth", "Madurai & Chennai", "Convert clean MLP wrappers into interlocking paver blocks for school walkways.", 42, joined = false),
            EcoProjectItem("prj_2", "Community Kitchen Biogas Micro-Plant", "Waste-to-Wealth", "T. Nagar, Ward 117", "Collect hotel wet waste to power street lamps and community kitchen stoves.", 68, joined = true),
            EcoProjectItem("prj_3", "Miyawaki Mini-Forest Drive", "Water", "Coimbatore Canal Bank", "Plant 1,200 native saplings to cool urban heat islands and recharge groundwater.", 119, joined = false)
        ),
        wasteStreamLogs = listOf(
            WasteStreamLogItem("ws_1", "FARM", "Paddy Straw Mulching & Biochar", 250.0, "Diverted from stubble burning"),
            WasteStreamLogItem("ws_2", "HOME", "Kitchen Wet Waste Composting", 14.5, "Khamba terracotta compost"),
            WasteStreamLogItem("ws_3", "INDUSTRIAL", "Recycled Textile Offcuts", 80.0, "Routed to Tiruppur MRF")
        ),
        protests = seedProtests(),
        countryProblems = seedCountryProblems(),
        campaigns = seedCampaigns(),
        petitions = seedPetitions(),
        householdAudits = seedHouseholdAudits(),
        kuppaiDrivers = seedDrivers()
    )

    private fun encodeStringArray(list: List<String>): JSONArray = JSONArray().apply { list.forEach { put(it) } }
    private fun decodeStringArray(arr: JSONArray?): List<String> =
        if (arr == null) emptyList() else List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }

    private fun encode(s: SuperAppExtendedState): String {
        val root = JSONObject()
        root.put("certificates", JSONArray().apply {
            s.certificates.forEach {
                put(JSONObject().put("id", it.id).put("code", it.code).put("title", it.title).put("issuer", it.issuer)
                    .put("category", it.category).put("co2", it.co2KgOffset).put("price", it.askPriceInr)
                    .put("owner", it.ownerName).put("forTrade", it.forTrade).put("mine", it.ownedByMe).put("ts", it.createdAtMillis))
            }
        })
        root.put("bonds", JSONArray().apply {
            s.bonds.forEach {
                put(JSONObject().put("id", it.id).put("name", it.name).put("type", it.bondType).put("issuer", it.issuer)
                    .put("price", it.unitPriceInr).put("yield", it.annualYieldPct).put("impact", it.impactMetric).put("held", it.unitsHeld))
            }
        })
        root.put("contributions", JSONArray().apply {
            s.contributions.forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("cat", it.category).put("qty", it.quantityLabel).put("date", it.dateLabel).put("ts", it.createdAtMillis))
            }
        })
        root.put("trees", JSONArray().apply {
            s.trees.forEach {
                put(JSONObject().put("id", it.id).put("species", it.species).put("loc", it.location).put("count", it.count)
                    .put("photo", it.photoUri).put("note", it.note).put("co2", it.estimatedCo2KgPerYear).put("ts", it.createdAtMillis))
            }
        })
        root.put("pollution", JSONArray().apply {
            s.pollutionReports.forEach {
                put(JSONObject().put("id", it.id).put("type", it.type).put("loc", it.location).put("desc", it.description)
                    .put("sev", it.severity).put("photo", it.photoUri).put("status", it.status).put("ts", it.createdAtMillis))
            }
        })
        root.put("machines", JSONArray().apply {
            s.machines.forEach {
                put(JSONObject().put("id", it.id).put("name", it.name).put("cat", it.category).put("fuel", it.fuelType)
                    .put("rate", it.ratePerHour).put("hrs", it.hoursPerWeek).put("co2", it.co2KgPerMonth))
            }
        })
        root.put("transactions", JSONArray().apply {
            s.carbonTransactions.forEach {
                put(JSONObject().put("id", it.id).put("src", it.source).put("cat", it.category).put("raw", it.rawSnippet)
                    .put("amt", it.amountInr).put("units", it.unitsLabel).put("co2", it.co2Kg).put("ts", it.createdAtMillis))
            }
        })
        root.put("projects", JSONArray().apply {
            s.projects.forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("cat", it.category).put("loc", it.location)
                    .put("sum", it.summary).put("members", it.membersCount).put("joined", it.joined))
            }
        })
        root.put("mails", JSONArray().apply {
            s.sentMails.forEach {
                put(JSONObject().put("id", it.id).put("name", it.recipientName).put("email", it.recipientEmail)
                    .put("desig", it.designation).put("sub", it.subject).put("body", it.body).put("cc", it.ccEmail).put("ts", it.createdAtMillis))
            }
        })
        root.put("wsLogs", JSONArray().apply {
            s.wasteStreamLogs.forEach {
                put(JSONObject().put("id", it.id).put("stream", it.stream).put("title", it.title)
                    .put("qty", it.quantityKg).put("act", it.actionTaken).put("ts", it.createdAtMillis))
            }
        })
        root.put("consults", JSONArray().apply {
            s.consultantBookings.forEach {
                put(JSONObject().put("id", it.id).put("name", it.consultantName).put("spec", it.specialty)
                    .put("note", it.requestNote).put("status", it.status).put("ts", it.createdAtMillis))
            }
        })
        root.put("protests", JSONArray().apply {
            s.protests.forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("cause", it.cause).put("city", it.cityOrCountry)
                    .put("dt", it.dateTimeLabel).put("org", it.organizer).put("nar", it.narrativeText)
                    .put("tags", encodeStringArray(it.hashtags)).put("cnt", it.participantsCount).put("joined", it.joined)
                    .put("chk", encodeStringArray(it.checklistDoneKeys)))
            }
        })
        root.put("countryProblems", JSONArray().apply {
            s.countryProblems.forEach {
                put(JSONObject().put("id", it.id).put("country", it.country).put("scope", it.scope).put("title", it.problemTitle)
                    .put("desc", it.description).put("pstat", it.protestStatus).put("pcnt", it.protestorsCount)
                    .put("up", it.upvotes).put("upped", it.upvoted).put("sols", encodeStringArray(it.proposedSolutions)))
            }
        })
        root.put("campaigns", JSONArray().apply {
            s.campaigns.forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("goal", it.goalDescription)
                    .put("tgt", it.targetCount).put("cur", it.currentCount).put("mile", it.milestoneSummary).put("joined", it.joined))
            }
        })
        root.put("petitions", JSONArray().apply {
            s.petitions.forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("auth", it.targetAuthority)
                    .put("sum", it.summary).put("tgt", it.targetSignatures).put("cnt", it.signaturesCount).put("signed", it.signedByMe))
            }
        })
        root.put("householdAudits", JSONArray().apply {
            s.householdAudits.forEach {
                put(JSONObject().put("id", it.id).put("house", it.houseLabel).put("ward", it.ward).put("res", it.residentName)
                    .put("wet", it.hasWetBin).put("dry", it.hasDryBin).put("haz", it.hasHazardBin).put("ew", it.hasEwasteBin).put("ts", it.updatedAtMillis))
            }
        })
        root.put("inAppOrders", JSONArray().apply {
            s.inAppOrders.forEach {
                put(JSONObject().put("id", it.id).put("type", it.orderType).put("sum", it.itemsSummary).put("tot", it.totalInr)
                    .put("pay", it.paymentMethod).put("addr", it.deliveryAddress).put("stat", it.status).put("ts", it.createdAtMillis))
            }
        })
        root.put("kuppaiDrivers", JSONArray().apply {
            s.kuppaiDrivers.forEach {
                put(JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone).put("veh", it.vehicleNumber)
                    .put("ward", it.ward).put("route", it.routeName).put("lat", it.latitude).put("lng", it.longitude)
                    .put("hdg", it.headingDeg.toDouble()).put("spd", it.speedKmph).put("live", it.isLiveGps)
                    .put("step", it.routeStepIndex).put("ts", it.updatedAtMillis))
            }
        })
        root.put("autoFollowAllSaviours", s.autoFollowAllSaviours)
        root.put("followedSaviourIds", encodeStringArray(s.followedSaviourIds.toList()))
        return root.toString()
    }

    private fun decode(raw: String): SuperAppExtendedState = runCatching {
        val o = JSONObject(raw)
        fun arr(k: String) = o.optJSONArray(k) ?: JSONArray()
        SuperAppExtendedState(
            certificates = arr("certificates").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                GreenCertificateItem(it.optString("id"), it.optString("code"), it.optString("title"), it.optString("issuer"),
                    it.optString("category"), it.optDouble("co2"), it.optInt("price"), it.optString("owner"),
                    it.optBoolean("forTrade"), it.optBoolean("mine"), it.optLong("ts"))
            } } },
            bonds = arr("bonds").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                BondHoldingItem(it.optString("id"), it.optString("name"), it.optString("type"), it.optString("issuer"),
                    it.optInt("price"), it.optDouble("yield"), it.optString("impact"), it.optInt("held"))
            } } },
            contributions = arr("contributions").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                SocietyContributionItem(it.optString("id"), it.optString("title"), it.optString("cat"), it.optString("qty"), it.optString("date"), it.optLong("ts"))
            } } },
            trees = arr("trees").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                TreePlantingItem(it.optString("id"), it.optString("species"), it.optString("loc"), it.optInt("count"),
                    it.optString("photo"), it.optString("note"), it.optDouble("co2"), it.optLong("ts"))
            } } },
            pollutionReports = arr("pollution").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                PollutionReportItem(it.optString("id"), it.optString("type"), it.optString("loc"), it.optString("desc"),
                    it.optString("sev"), it.optString("photo"), it.optString("status"), it.optLong("ts"))
            } } },
            machines = arr("machines").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                CarbonMachineItem(it.optString("id"), it.optString("name"), it.optString("cat"), it.optString("fuel"),
                    it.optDouble("rate"), it.optDouble("hrs"), it.optDouble("co2"))
            } } },
            carbonTransactions = arr("transactions").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                CarbonTransactionItem(it.optString("id"), it.optString("src"), it.optString("cat"), it.optString("raw"),
                    it.optDouble("amt"), it.optString("units"), it.optDouble("co2"), it.optLong("ts"))
            } } },
            projects = arr("projects").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                EcoProjectItem(it.optString("id"), it.optString("title"), it.optString("cat"), it.optString("loc"),
                    it.optString("sum"), it.optInt("members"), it.optBoolean("joined"))
            } } },
            sentMails = arr("mails").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                OfficialMailLogItem(it.optString("id"), it.optString("name"), it.optString("email"),
                    it.optString("desig"), it.optString("sub"), it.optString("body"), it.optString("cc"), it.optLong("ts"))
            } } },
            wasteStreamLogs = arr("wsLogs").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                WasteStreamLogItem(it.optString("id"), it.optString("stream"), it.optString("title"),
                    it.optDouble("qty"), it.optString("act"), it.optLong("ts"))
            } } },
            consultantBookings = arr("consults").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                ConsultantBookingItem(it.optString("id"), it.optString("name"), it.optString("spec"),
                    it.optString("note"), it.optString("status"), it.optLong("ts"))
            } } },
            protests = if (!o.has("protests")) seedProtests() else arr("protests").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                EnvProtestItem(it.optString("id"), it.optString("title"), it.optString("cause"), it.optString("city"),
                    it.optString("dt"), it.optString("org"), it.optString("nar"), decodeStringArray(it.optJSONArray("tags")),
                    it.optInt("cnt"), it.optBoolean("joined"), decodeStringArray(it.optJSONArray("chk")))
            } } },
            countryProblems = if (!o.has("countryProblems")) seedCountryProblems() else arr("countryProblems").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                CountryEnvProblemItem(it.optString("id"), it.optString("country"), it.optString("scope"), it.optString("title"),
                    it.optString("desc"), it.optString("pstat"), it.optInt("pcnt"), it.optInt("up"),
                    it.optBoolean("upped"), decodeStringArray(it.optJSONArray("sols")))
            } } },
            campaigns = if (!o.has("campaigns")) seedCampaigns() else arr("campaigns").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                ProtestCampaignItem(it.optString("id"), it.optString("title"), it.optString("goal"),
                    it.optInt("tgt"), it.optInt("cur"), it.optString("mile"), it.optBoolean("joined"))
            } } },
            petitions = if (!o.has("petitions")) seedPetitions() else arr("petitions").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                EnvPetitionItem(it.optString("id"), it.optString("title"), it.optString("auth"),
                    it.optString("sum"), it.optInt("tgt"), it.optInt("cnt"), it.optBoolean("signed"))
            } } },
            householdAudits = if (!o.has("householdAudits")) seedHouseholdAudits() else arr("householdAudits").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                HouseholdBinAuditItem(it.optString("id"), it.optString("house"), it.optString("ward"), it.optString("res"),
                    it.optBoolean("wet"), it.optBoolean("dry"), it.optBoolean("haz"), it.optBoolean("ew"), it.optLong("ts"))
            } } },
            inAppOrders = arr("inAppOrders").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                InAppOrderItem(it.optString("id"), it.optString("type"), it.optString("sum"),
                    it.optInt("tot"), it.optString("pay"), it.optString("addr"), it.optString("stat"), it.optLong("ts"))
            } } },
            kuppaiDrivers = if (!o.has("kuppaiDrivers")) seedDrivers() else arr("kuppaiDrivers").let { a -> List(a.length()) { i -> a.getJSONObject(i).let {
                KuppaiDriverItem(it.optString("id"), it.optString("name"), it.optString("phone"), it.optString("veh"),
                    it.optString("ward"), it.optString("route"), it.optDouble("lat"), it.optDouble("lng"),
                    it.optDouble("hdg", 45.0).toFloat(), it.optInt("spd", 18), it.optBoolean("live"),
                    it.optInt("step"), it.optLong("ts"))
            } } },
            autoFollowAllSaviours = o.optBoolean("autoFollowAllSaviours", false),
            followedSaviourIds = decodeStringArray(o.optJSONArray("followedSaviourIds")).toSet()
        )
    }.getOrDefault(seedState())
}
