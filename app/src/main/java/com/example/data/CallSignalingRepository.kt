package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CallConstants
import com.example.model.CallRoom
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.IceCandidateData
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

class CallSignalingRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val roomsRef get() = db.collection(CallConstants.CALL_ROOMS_COLLECTION)

    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "Sign in required for calling" }
        return uid
    }

    suspend fun createCallRoom(
        callerName: String,
        calleeId: String,
        calleeName: String,
        callType: CallType,
        callerApp: String,
        offerSdp: String,
        offerType: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val roomId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val payload = hashMapOf(
                "callerId" to uid,
                "callerName" to callerName.trim().ifBlank { "Citizen" }.take(80),
                "calleeId" to calleeId.trim().take(128),
                "calleeName" to calleeName.trim().ifBlank { "Support" }.take(80),
                "callType" to callType.id,
                "status" to CallStatus.RINGING.id,
                "callerApp" to if (callerApp == "ADMIN") "ADMIN" else "CITIZEN",
                "offerSdp" to offerSdp,
                "offerType" to offerType.ifBlank { "offer" }.take(32),
                "answerSdp" to "",
                "answerType" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomsRef.document(roomId).set(payload).await()
            Result.success(roomId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, CallConstants.CALL_ROOMS_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun setAnswer(roomId: String, answerSdp: String, answerType: String): Result<Unit> {
        return try {
            requireUserId()
            roomsRef.document(roomId).update(
                mapOf(
                    "answerSdp" to answerSdp,
                    "answerType" to answerType.ifBlank { "answer" }.take(32),
                    "status" to CallStatus.ACCEPTED.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${CallConstants.CALL_ROOMS_COLLECTION}/$roomId")
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(roomId: String, status: CallStatus): Result<Unit> {
        return try {
            requireUserId()
            roomsRef.document(roomId).update(
                mapOf(
                    "status" to status.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${CallConstants.CALL_ROOMS_COLLECTION}/$roomId")
            Result.failure(e)
        }
    }

    suspend fun addIceCandidate(
        roomId: String,
        isCaller: Boolean,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val sub = if (isCaller) CallConstants.CALLER_CANDIDATES_SUB else CallConstants.CALLEE_CANDIDATES_SUB
            roomsRef.document(roomId).collection(sub).add(
                mapOf(
                    "sdpMid" to sdpMid.take(64),
                    "sdpMLineIndex" to sdpMLineIndex,
                    "candidate" to candidate.take(2048)
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "${CallConstants.CALL_ROOMS_COLLECTION}/$roomId")
            Result.failure(e)
        }
    }

    fun observeCallRoom(roomId: String): Flow<CallRoom?> = callbackFlow {
        val reg = roomsRef.document(roomId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, "${CallConstants.CALL_ROOMS_COLLECTION}/$roomId")
                trySend(null)
                return@addSnapshotListener
            }
            val room = snapshot?.toObject(CallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            trySend(room)
        }
        awaitClose { reg.remove() }
    }

    fun observeRemoteCandidates(roomId: String, listenToCaller: Boolean): Flow<List<IceCandidateData>> = callbackFlow {
        val sub = if (listenToCaller) CallConstants.CALLER_CANDIDATES_SUB else CallConstants.CALLEE_CANDIDATES_SUB
        val reg = roomsRef.document(roomId).collection(sub).addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(IceCandidateData::class.java)
            }.orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun getCallRoom(roomId: String): CallRoom? {
        return try {
            val snap = roomsRef.document(roomId).get().await()
            snap.toObject(CallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    fun observeIncomingCalls(userId: String, isAdmin: Boolean): Flow<CallRoom?> = callbackFlow {
        if (userId.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val query: Query = if (isAdmin) {
            roomsRef.whereEqualTo("status", CallStatus.RINGING.id)
        } else {
            roomsRef.whereEqualTo("calleeId", userId)
                .whereEqualTo("status", CallStatus.RINGING.id)
        }
        val reg = query.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            val nowMs = System.currentTimeMillis()
            val ringing = snap?.documents
                ?.mapNotNull { it.toObject(CallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                ?.filter { room ->
                    val isFresh = room.createdAt?.toDate()?.time?.let { createdMs ->
                        (nowMs - createdMs) in -120_000L..300_000L
                    } ?: true
                    val isForMe = if (isAdmin) {
                        val isCitizenSupportCall = room.calleeId == CallConstants.ADMIN_SUPPORT_CALLEE_ID && room.callerApp != "ADMIN"
                        val isDirectToAdmin = room.calleeId == userId && room.callerApp != "ADMIN"
                        isCitizenSupportCall || isDirectToAdmin
                    } else {
                        room.calleeId == userId && (room.callerApp == "ADMIN" || room.callerId != userId)
                    }
                    isForMe && isFresh && room.offerSdp.isNotBlank()
                }
                ?.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
            trySend(ringing)
        }
        awaitClose { reg.remove() }
    }

    fun observeCallHistory(userId: String, isAdmin: Boolean): Flow<List<CallRoom>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val query: Query = if (isAdmin) {
            roomsRef.orderBy("createdAt", Query.Direction.DESCENDING).limit(40)
        } else {
            roomsRef.whereEqualTo("callerId", userId).limit(30)
        }
        val reg = query.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val items = snap?.documents
                ?.mapNotNull { it.toObject(CallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .orEmpty()
            trySend(items)
        }
        awaitClose { reg.remove() }
    }
}
