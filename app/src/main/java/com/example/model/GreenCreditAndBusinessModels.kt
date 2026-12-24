package com.example.model

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.max

object GreenCreditConstants {
    const val BIG_BUSINESSES_COLLECTION = "bigBusinesses"
    const val LISTINGS_COLLECTION = "greenCreditListings"
    const val TRADES_COLLECTION = "greenCreditTrades"
    const val ECO_POINTS_PER_CREDIT = 10
    const val CO2_KG_PER_CREDIT_ESTIMATE = 2.5
    const val BWG_DAILY_WASTE_KG_THRESHOLD = 100.0
    const val BWG_FLOOR_AREA_SQM_THRESHOLD = 20000.0
}

object GreenCreditMath {
    fun earnedCreditsFromEcoPoints(totalEcoPoints: Int): Int =
        max(0, totalEcoPoints / GreenCreditConstants.ECO_POINTS_PER_CREDIT)

    fun computeAvailableCredits(
        totalEcoPoints: Int,
        userId: String,
        listings: List<GreenCreditListing>,
        trades: List<GreenCreditTrade>
    ): Int {
        val earned = earnedCreditsFromEcoPoints(totalEcoPoints)
        val bought = trades.filter { it.buyerId == userId }.sumOf { it.creditsAmount }
        val soldInTrades = trades.filter { it.sellerId == userId }.sumOf { it.creditsAmount }
        val lockedInOpenSells = listings
            .filter {
                it.sellerId == userId &&
                    it.listingType == CreditListingType.SELL.id &&
                    it.status == CreditListingStatus.OPEN.id
            }
            .sumOf { it.creditsAmount }
        return max(0, earned + bought - soldInTrades - lockedInOpenSells)
    }

    fun averageTradePriceInr(trades: List<GreenCreditTrade>): Double {
        val valid = trades.filter { it.creditsAmount > 0 && it.totalPriceInr > 0.0 }
        if (valid.isEmpty()) return 0.0
        val totalVolume = valid.sumOf { it.totalPriceInr }
        val totalCredits = valid.sumOf { it.creditsAmount }
        return if (totalCredits > 0) totalVolume / totalCredits else 0.0
    }

    fun isBulkWasteGenerator(dailyWasteKg: Double, floorAreaSqm: Double): Boolean =
        dailyWasteKg >= GreenCreditConstants.BWG_DAILY_WASTE_KG_THRESHOLD ||
            floorAreaSqm >= GreenCreditConstants.BWG_FLOOR_AREA_SQM_THRESHOLD
}

enum class BusinessSector(val id: String, @StringRes val labelRes: Int) {
    IT_PARK("IT_PARK", R.string.biz_sector_it_park),
    HOSPITAL("HOSPITAL", R.string.biz_sector_hospital),
    HOTEL("HOTEL", R.string.biz_sector_hotel),
    MALL_RETAIL("MALL_RETAIL", R.string.biz_sector_mall),
    APARTMENT_COMPLEX("APARTMENT_COMPLEX", R.string.biz_sector_apartment),
    MANUFACTURING("MANUFACTURING", R.string.biz_sector_manufacturing),
    UNIVERSITY("UNIVERSITY", R.string.biz_sector_university),
    OTHER("OTHER", R.string.biz_sector_other);

    companion object {
        fun fromRaw(raw: String?): BusinessSector =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ComplianceStatus(val id: String, @StringRes val labelRes: Int) {
    COMPLIANT("COMPLIANT", R.string.biz_status_compliant),
    UNDER_REVIEW("UNDER_REVIEW", R.string.biz_status_review),
    ACTION_REQUIRED("ACTION_REQUIRED", R.string.biz_status_action),
    SUSPENDED("SUSPENDED", R.string.biz_status_suspended);

    companion object {
        fun fromRaw(raw: String?): ComplianceStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: UNDER_REVIEW
    }
}

enum class CreditListingType(val id: String) {
    SELL("SELL"),
    BUY("BUY");

    companion object {
        fun fromRaw(raw: String?): CreditListingType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SELL
    }
}

enum class CreditListingStatus(val id: String) {
    OPEN("OPEN"),
    FILLED("FILLED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromRaw(raw: String?): CreditListingStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class BigBusiness(
    @DocumentId val id: String = "",
    val name: String = "",
    val sector: String = BusinessSector.IT_PARK.id,
    val registrationCode: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val email: String = "",
    val zoneId: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val address: String = "",
    val dailyWasteKg: Double = 0.0,
    val floorAreaSqm: Double = 0.0,
    val complianceStatus: String = ComplianceStatus.UNDER_REVIEW.id,
    val greenCreditsHeld: Int = 0,
    val creditsTarget: Int = 0,
    val notes: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GreenCreditListing(
    @DocumentId val id: String = "",
    val listingType: String = CreditListingType.SELL.id,
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerIsBusiness: Boolean = false,
    val businessId: String = "",
    val businessName: String = "",
    val zoneId: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val creditsAmount: Int = 0,
    val pricePerCreditInr: Double = 0.0,
    val totalPriceInr: Double = 0.0,
    val status: String = CreditListingStatus.OPEN.id,
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerBusinessId: String = "",
    val buyerBusinessName: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GreenCreditTrade(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val zoneId: String = NeighborhoodZone.CHENNAI_CENTRAL.id,
    val creditsAmount: Int = 0,
    val pricePerCreditInr: Double = 0.0,
    val totalPriceInr: Double = 0.0,
    val tradeKind: String = "P2P",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
