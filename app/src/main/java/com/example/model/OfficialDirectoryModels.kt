package com.example.model

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OfficialLevel(
    val id: String,
    @StringRes val labelRes: Int,
    val rank: Int
) {
    PANCHAYAT_WARD("PANCHAYAT_WARD", R.string.official_level_panchayat, 1),
    LOCAL_BODY("LOCAL_BODY", R.string.official_level_local_body, 2),
    DISTRICT_COLLECTOR("DISTRICT_COLLECTOR", R.string.official_level_collector, 3),
    STATE_SECRETARY("STATE_SECRETARY", R.string.official_level_secretary, 4);

    companion object {
        fun fromRaw(raw: String?): OfficialLevel =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: LOCAL_BODY
    }
}

@Keep
@IgnoreExtraProperties
data class OfficialContact(
    @DocumentId val id: String = "",
    val district: String = "",
    val level: String = OfficialLevel.LOCAL_BODY.id,
    val designation: String = "",
    val officerName: String = "",
    val localBodyName: String = "",
    val phone: String = "",
    val email: String = "",
    val officeAddress: String = "",
    val portalUrl: String = "",
    val verified: Boolean = false,
    val isBuiltIn: Boolean = false,
    val submittedBy: String = "",
    val submittedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppPublicSettings(
    @DocumentId val id: String = "public",
    val donationUpiId: String = "vengu77@ybl",
    val donationPayeeName: String = "NammaKuppai Green Initiatives",
    val privacyContactEmail: String = "",
    val orgName: String = "NammaKuppai Civic Community",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object TamilNaduOfficialsSeed {

    val allDistricts: List<String> = listOf(
        "Ariyalur", "Chengalpattu", "Chennai", "Coimbatore", "Cuddalore",
        "Dharmapuri", "Dindigul", "Erode", "Kallakurichi", "Kancheepuram",
        "Kanniyakumari", "Karur", "Krishnagiri", "Madurai", "Mayiladuthurai",
        "Nagapattinam", "Namakkal", "Nilgiris", "Perambalur", "Pudukkottai",
        "Ramanathapuram", "Ranipet", "Salem", "Sivaganga", "Tenkasi",
        "Thanjavur", "Theni", "Thiruvallur", "Thiruvarur", "Thoothukudi",
        "Tiruchirappalli", "Tirunelveli", "Tirupathur", "Tiruppur",
        "Tiruvannamalai", "Vellore", "Viluppuram", "Virudhunagar"
    )

    private fun collector(
        district: String,
        phone: String,
        email: String,
        portalSlug: String,
        address: String = ""
    ) = OfficialContact(
        id = "tn_collr_${district.lowercase().replace(" ", "_")}",
        district = district,
        level = OfficialLevel.DISTRICT_COLLECTOR.id,
        designation = "District Collector",
        localBodyName = "$district Collectorate",
        phone = phone,
        email = email,
        officeAddress = address.ifBlank { "District Collectorate, $district, Tamil Nadu" },
        portalUrl = "https://$portalSlug.nic.in",
        verified = true,
        isBuiltIn = true
    )

    val stateSecretariesAndHelplines: List<OfficialContact> = listOf(
        OfficialContact(
            id = "tn_state_maws_sec",
            district = "All Districts",
            level = OfficialLevel.STATE_SECRETARY.id,
            designation = "Principal Secretary, Municipal Admin & Water Supply",
            localBodyName = "Secretariat, Government of Tamil Nadu",
            phone = "044-25670491",
            email = "mawssec@tn.gov.in",
            officeAddress = "Fort St. George, Secretariat, Chennai - 600009",
            portalUrl = "https://www.tn.gov.in",
            verified = true,
            isBuiltIn = true
        ),
        OfficialContact(
            id = "tn_state_rdpr_sec",
            district = "All Districts",
            level = OfficialLevel.STATE_SECRETARY.id,
            designation = "Principal Secretary, Rural Development & Panchayat Raj",
            localBodyName = "Secretariat, Government of Tamil Nadu",
            phone = "044-25670769",
            email = "ruralsec@tn.gov.in",
            officeAddress = "Fort St. George, Secretariat, Chennai - 600009",
            portalUrl = "https://www.tn.gov.in",
            verified = true,
            isBuiltIn = true
        ),
        OfficialContact(
            id = "tn_state_env_sec",
            district = "All Districts",
            level = OfficialLevel.STATE_SECRETARY.id,
            designation = "Secretary, Environment, Climate Change & Forests",
            localBodyName = "Secretariat, Government of Tamil Nadu",
            phone = "044-25671511",
            email = "forsec@tn.gov.in",
            officeAddress = "Fort St. George, Secretariat, Chennai - 600009",
            portalUrl = "https://www.environment.tn.gov.in",
            verified = true,
            isBuiltIn = true
        ),
        OfficialContact(
            id = "tn_state_cm_helpline",
            district = "All Districts",
            level = OfficialLevel.STATE_SECRETARY.id,
            designation = "Chief Minister's Helpline (Grievances)",
            localBodyName = "Tamil Nadu State Grievance Cell",
            phone = "1100",
            email = "",
            officeAddress = "Toll-Free Statewide Grievance Helpline",
            portalUrl = "https://cmhelpline.tnega.org",
            verified = true,
            isBuiltIn = true
        ),
        OfficialContact(
            id = "tn_state_collectorate_ctrl",
            district = "All Districts",
            level = OfficialLevel.DISTRICT_COLLECTOR.id,
            designation = "Collectorate Control Room (Any District)",
            localBodyName = "District Disaster & Grievance Control",
            phone = "1077",
            email = "",
            officeAddress = "Toll-Free Control Room across Tamil Nadu",
            portalUrl = "https://tndistricts.nic.in",
            verified = true,
            isBuiltIn = true
        )
    )

    val districtCollectors: List<OfficialContact> = listOf(
        collector("Ariyalur", "04329-228336", "collrari@nic.in", "ariyalur"),
        collector("Chengalpattu", "044-27427412", "collr-cpt@nic.in", "chengalpattu"),
        collector("Chennai", "044-25228025", "collrchn@nic.in", "chennai", "62 Rajaji Salai, Chennai - 600001"),
        collector("Coimbatore", "0422-2301114", "collrcbe@nic.in", "coimbatore", "State Bank Road, Gopalapuram, Coimbatore - 641018"),
        collector("Cuddalore", "04142-230999", "collrcud@nic.in", "cuddalore"),
        collector("Dharmapuri", "04342-230500", "collrdpi@nic.in", "dharmapuri"),
        collector("Dindigul", "0451-2461199", "collrdgl@nic.in", "dindigul"),
        collector("Erode", "0424-2266700", "collrerd@nic.in", "erode"),
        collector("Kallakurichi", "04151-222000", "collr-kki@nic.in", "kallakurichi"),
        collector("Kancheepuram", "044-27237433", "collrknc@nic.in", "kancheepuram"),
        collector("Kanniyakumari", "04652-279090", "collrkkm@nic.in", "kanniyakumari"),
        collector("Karur", "04324-257555", "collrkar@nic.in", "karur"),
        collector("Krishnagiri", "04343-239400", "collrkgi@nic.in", "krishnagiri"),
        collector("Madurai", "0452-2531110", "collrmdu@nic.in", "madurai", "District Collectorate, Madurai - 625001"),
        collector("Mayiladuthurai", "04364-290760", "collr-myd@nic.in", "mayiladuthurai"),
        collector("Nagapattinam", "04365-252500", "collrngp@nic.in", "nagapattinam"),
        collector("Namakkal", "04286-281100", "collrnmk@nic.in", "namakkal"),
        collector("Nilgiris", "0423-2442344", "collrnlg@nic.in", "nilgiris", "District Collectorate, Udhagamandalam"),
        collector("Perambalur", "04328-225700", "collrpmb@nic.in", "perambalur"),
        collector("Pudukkottai", "04322-221663", "collrpdk@nic.in", "pudukkottai"),
        collector("Ramanathapuram", "04567-230056", "collrrmd@nic.in", "ramanathapuram"),
        collector("Ranipet", "04172-271000", "collr-rpt@nic.in", "ranipet"),
        collector("Salem", "0427-2452244", "collrslm@nic.in", "salem"),
        collector("Sivaganga", "04575-241466", "collrsvg@nic.in", "sivaganga"),
        collector("Tenkasi", "04633-290547", "collr-tks@gov.in", "tenkasi"),
        collector("Thanjavur", "04362-230102", "collrtnj@nic.in", "thanjavur"),
        collector("Theni", "04546-253676", "collrthn@nic.in", "theni"),
        collector("Thiruvallur", "044-27661600", "collrtlr@nic.in", "tiruvallur"),
        collector("Thiruvarur", "04366-223344", "collrtvr@nic.in", "tiruvarur"),
        collector("Thoothukudi", "0461-2340600", "collrtut@nic.in", "thoothukudi"),
        collector("Tiruchirappalli", "0431-2415031", "collrtry@nic.in", "tiruchirappalli", "Cantonment, Tiruchirappalli - 620001"),
        collector("Tirunelveli", "0462-2501222", "collrtnv@nic.in", "tirunelveli"),
        collector("Tirupathur", "04179-222111", "collrtpt@gov.in", "tirupathur"),
        collector("Tiruppur", "0421-2971100", "collrtup@nic.in", "tiruppur"),
        collector("Tiruvannamalai", "04175-233333", "collrtvm@nic.in", "tiruvannamalai"),
        collector("Vellore", "0416-2252345", "collrvel@nic.in", "vellore"),
        collector("Viluppuram", "04146-222450", "collrvpm@nic.in", "viluppuram"),
        collector("Virudhunagar", "04562-252525", "collrvnr@nic.in", "virudhunagar")
    )

    val allBuiltIn: List<OfficialContact> = districtCollectors + stateSecretariesAndHelplines
}
