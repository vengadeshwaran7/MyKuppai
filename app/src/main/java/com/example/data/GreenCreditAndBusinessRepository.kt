package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BigBusiness
import com.example.model.BusinessSector
import com.example.model.ComplianceStatus
import com.example.model.CreditListingStatus
import com.example.model.CreditListingType
import com.example.model.GreenCreditConstants
import com.example.model.GreenCreditListing
import com.example.model.GreenCreditTrade
import com.example.model.NeighborhoodZone
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GreenCreditAndBusinessRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val businessesRef get() = db.collection(GreenCreditConstants.BIG_BUSINESSES_COLLECTION)
    private val listingsRef get() = db.collection(GreenCreditConstants.LISTINGS_COLLECTION)
    private val tradesRef get() = db.collection(GreenCreditConstants.TRADES_COLLECTION)

    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "Sign in required" }
        return uid
    }

    fun observeBigBusinesses(): Flow<List<BigBusiness>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = businessesRef.orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, GreenCreditConstants.BIG_BUSINESSES_COLLECTION)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(BigBusiness::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    suspend fun saveBigBusiness(
        existingId: String?,
        name: String,
        sector: BusinessSector,
        registrationCode: String,
        contactPerson: String,
        phone: String,
        email: String,
        zone: NeighborhoodZone,
        address: String,
        dailyWasteKg: Double,
        floorAreaSqm: Double,
        complianceStatus: ComplianceStatus,
        creditsTarget: Int,
        notes: String,
        active: Boolean
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(120)
            require(cleanName.length >= 2) { "Business name must be at least 2 characters." }
            val docId = existingId?.takeIf { it.isNotBlank() }
                ?: "biz_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val safeWaste = dailyWasteKg.coerceIn(0.0, 1_000_000.0)
            val safeArea = floorAreaSqm.coerceIn(0.0, 10_000_000.0)
            val safeTarget = creditsTarget.coerceIn(0, 1_000_000)

            if (existingId.isNullOrBlank()) {
                val payload = hashMapOf(
                    "name" to cleanName,
                    "sector" to sector.id,
                    "registrationCode" to registrationCode.trim().take(64),
                    "contactPerson" to contactPerson.trim().take(80),
                    "phone" to phone.trim().take(24),
                    "email" to email.trim().take(120),
                    "zoneId" to zone.id,
                    "address" to address.trim().take(200),
                    "dailyWasteKg" to safeWaste,
                    "floorAreaSqm" to safeArea,
                    "complianceStatus" to complianceStatus.id,
                    "greenCreditsHeld" to 0,
                    "creditsTarget" to safeTarget,
                    "notes" to notes.trim().take(400),
                    "active" to active,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                businessesRef.document(docId).set(payload).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "name" to cleanName,
                    "sector" to sector.id,
                    "registrationCode" to registrationCode.trim().take(64),
                    "contactPerson" to contactPerson.trim().take(80),
                    "phone" to phone.trim().take(24),
                    "email" to email.trim().take(120),
                    "zoneId" to zone.id,
                    "address" to address.trim().take(200),
                    "dailyWasteKg" to safeWaste,
                    "floorAreaSqm" to safeArea,
                    "complianceStatus" to complianceStatus.id,
                    "creditsTarget" to safeTarget,
                    "notes" to notes.trim().take(400),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                businessesRef.document(docId).update(updates).await()
            }
            Result.success(docId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, GreenCreditConstants.BIG_BUSINESSES_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun deleteBigBusiness(businessId: String): Result<Unit> {
        return try {
            requireUserId()
            require(businessId.isNotBlank())
            businessesRef.document(businessId).delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "${GreenCreditConstants.BIG_BUSINESSES_COLLECTION}/$businessId")
            Result.failure(e)
        }
    }

    fun observeCreditListings(): Flow<List<GreenCreditListing>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = listingsRef.orderBy("createdAt", Query.Direction.DESCENDING).limit(120)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, GreenCreditConstants.LISTINGS_COLLECTION)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(GreenCreditListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllTrades(): Flow<List<GreenCreditTrade>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = tradesRef.orderBy("createdAt", Query.Direction.DESCENDING).limit(150)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, GreenCreditConstants.TRADES_COLLECTION)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(GreenCreditTrade::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observeTradesForUser(userId: String): Flow<List<GreenCreditTrade>> = callbackFlow {
        if (userId.isBlank() || Firebase.auth.currentUser == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        var asSeller: List<GreenCreditTrade> = emptyList()
        var asBuyer: List<GreenCreditTrade> = emptyList()
        fun emitMerged() {
            val merged = (asSeller + asBuyer)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            trySend(merged)
        }
        val reg1 = tradesRef.whereEqualTo("sellerId", userId)
            .addSnapshotListener { snap, _ ->
                asSeller = snap?.documents?.mapNotNull {
                    it.toObject(GreenCreditTrade::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = it.id)
                }.orEmpty()
                emitMerged()
            }
        val reg2 = tradesRef.whereEqualTo("buyerId", userId)
            .addSnapshotListener { snap, _ ->
                asBuyer = snap?.documents?.mapNotNull {
                    it.toObject(GreenCreditTrade::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(id = it.id)
                }.orEmpty()
                emitMerged()
            }
        awaitClose {
            reg1.remove()
            reg2.remove()
        }
    }

    suspend fun createListing(
        listingType: CreditListingType,
        creatorName: String,
        isBusiness: Boolean,
        businessId: String,
        businessName: String,
        zone: NeighborhoodZone,
        creditsAmount: Int,
        pricePerCreditInr: Double,
        note: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(creditsAmount in 1..100_000) { "Credits must be between 1 and 100,000." }
            require(pricePerCreditInr in 0.0..10_000.0) { "Price per credit must be between ₹0 and ₹10,000." }
            val total = creditsAmount * pricePerCreditInr
            val id = "gcl_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = hashMapOf(
                "listingType" to listingType.id,
                "sellerId" to uid,
                "sellerName" to creatorName.trim().ifBlank { "Citizen" }.take(80),
                "sellerIsBusiness" to isBusiness,
                "businessId" to businessId.trim().take(128),
                "businessName" to businessName.trim().take(120),
                "zoneId" to zone.id,
                "creditsAmount" to creditsAmount,
                "pricePerCreditInr" to pricePerCreditInr,
                "totalPriceInr" to total,
                "status" to CreditListingStatus.OPEN.id,
                "buyerId" to "",
                "buyerName" to "",
                "buyerBusinessId" to "",
                "buyerBusinessName" to "",
                "note" to note.trim().take(240),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            listingsRef.document(id).set(payload).await()
            Result.success(id)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, GreenCreditConstants.LISTINGS_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun cancelListing(listingId: String): Result<Unit> {
        return try {
            requireUserId()
            listingsRef.document(listingId).update(
                mapOf(
                    "status" to CreditListingStatus.CANCELLED.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${GreenCreditConstants.LISTINGS_COLLECTION}/$listingId")
            Result.failure(e)
        }
    }

    /**
     * Atomically fills an OPEN listing and creates a corresponding [GreenCreditTrade].
     * When [asAdminForBusiness] is provided, the business's held green credits are incremented too.
     */
    suspend fun acceptListing(
        listing: GreenCreditListing,
        actorName: String,
        asAdminForBusiness: BigBusiness? = null
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank())
            val tradeId = "gct_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val isSellOffer = CreditListingType.fromRaw(listing.listingType) == CreditListingType.SELL
            val isCorporate = asAdminForBusiness != null || listing.sellerIsBusiness || listing.businessId.isNotBlank()

            val sellerId = if (isSellOffer) listing.sellerId else uid
            val sellerName = if (isSellOffer) listing.sellerName else actorName.trim().ifBlank { "Citizen" }.take(80)
            val buyerId = if (isSellOffer) uid else listing.sellerId
            val buyerName = if (isSellOffer) {
                asAdminForBusiness?.name?.ifBlank { actorName } ?: actorName.trim().ifBlank { "Citizen" }.take(80)
            } else {
                listing.businessName.ifBlank { listing.sellerName }
            }
            val bizId = asAdminForBusiness?.id ?: listing.businessId
            val bizName = asAdminForBusiness?.name ?: listing.businessName
            val tradeStatus = if (asAdminForBusiness != null || !isCorporate) "COMPLETED" else "PENDING_SETTLEMENT"

            db.runTransaction { tx ->
                val listDoc = listingsRef.document(listing.id)
                val snap = tx.get(listDoc)
                val currentStatus = snap.getString("status") ?: ""
                if (currentStatus != CreditListingStatus.OPEN.id) {
                    throw IllegalStateException("This listing is no longer open.")
                }
                tx.update(
                    listDoc,
                    mapOf(
                        "status" to CreditListingStatus.FILLED.id,
                        "buyerId" to uid,
                        "buyerName" to actorName.trim().ifBlank { "Citizen" }.take(80),
                        "buyerBusinessId" to (asAdminForBusiness?.id ?: ""),
                        "buyerBusinessName" to (asAdminForBusiness?.name ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val tradePayload = hashMapOf(
                    "listingId" to listing.id,
                    "sellerId" to sellerId,
                    "sellerName" to sellerName,
                    "buyerId" to buyerId,
                    "buyerName" to buyerName,
                    "businessId" to bizId,
                    "businessName" to bizName,
                    "zoneId" to listing.zoneId,
                    "creditsAmount" to listing.creditsAmount,
                    "pricePerCreditInr" to listing.pricePerCreditInr,
                    "totalPriceInr" to listing.totalPriceInr,
                    "tradeKind" to if (isCorporate) "CORPORATE_OFFSET" else "P2P",
                    "status" to tradeStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(tradesRef.document(tradeId), tradePayload)
                if (asAdminForBusiness != null && asAdminForBusiness.id.isNotBlank()) {
                    tx.update(
                        businessesRef.document(asAdminForBusiness.id),
                        mapOf(
                            "greenCreditsHeld" to FieldValue.increment(listing.creditsAmount.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(tradeId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, GreenCreditConstants.TRADES_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun settlePendingCorporateTrade(trade: GreenCreditTrade): Result<Unit> {
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val tradeDoc = tradesRef.document(trade.id)
                val snap = tx.get(tradeDoc)
                val currentStatus = snap.getString("status") ?: ""
                if (currentStatus == "COMPLETED" || currentStatus == "RETIRED") {
                    return@runTransaction
                }
                tx.update(
                    tradeDoc,
                    mapOf(
                        "status" to "COMPLETED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (trade.businessId.isNotBlank()) {
                    tx.update(
                        businessesRef.document(trade.businessId),
                        mapOf(
                            "greenCreditsHeld" to FieldValue.increment(trade.creditsAmount.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${GreenCreditConstants.TRADES_COLLECTION}/${trade.id}")
            Result.failure(e)
        }
    }

    suspend fun retireTrade(tradeId: String): Result<Unit> {
        return try {
            requireUserId()
            tradesRef.document(tradeId).update(
                mapOf(
                    "status" to "RETIRED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${GreenCreditConstants.TRADES_COLLECTION}/$tradeId")
            Result.failure(e)
        }
    }
}
