package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.AdminAuditLog
import com.example.data.model.AiMatchStatus
import com.example.data.model.CustomerNotification
import com.example.data.model.NotificationType
import com.example.data.model.OwnerWorkflowItem
import com.example.data.model.OwnerWorkflowKind
import com.example.data.model.OwnerWorkflowState
import com.example.data.model.QuotationDraft
import com.example.data.model.QuotationRequest
import com.example.data.model.QuotationStatus
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

/**
 * Firestore repository targeting the named Energia Cooling database exclusively
 * via R.string.firestore_database_id. Enforces per-user query scoping and owner RBAC.
 */
class FirestoreWorkflowRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to access Energia Cooling cloud services.")
        }
        return uid
    }

    suspend fun verifyOwnerRole(): Boolean {
        val user = auth.currentUser ?: return false
        if (EnergiaAuthHelper.isVerifiedOwnerEmail(user)) return true
        val path = "admins/${user.uid}"
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    // --- Customer Profile ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(profile: UserProfile): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanFullName = profile.fullName.trim().take(120)
            val cleanEmail = profile.email.trim().take(160)
            val cleanPhone = profile.phone.trim().take(40)
            val cleanCompany = profile.company.trim().take(120)
            val cleanLocation = profile.deliveryLocation.trim().take(200)
            val cleanLang = if (profile.language == "ar") "ar" else "en"

            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanFullName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "company" to cleanCompany,
                    "deliveryLocation" to cleanLocation,
                    "language" to cleanLang,
                    "notifyQuotations" to profile.notifyQuotations,
                    "notifyOrders" to profile.notifyOrders,
                    "notifyShipping" to profile.notifyShipping,
                    "notifyReplies" to profile.notifyReplies,
                    "notifyPromotions" to profile.notifyPromotions,
                    "favouritePartIds" to profile.favouritePartIds.take(50),
                    "recentSearches" to profile.recentSearches.take(20),
                    "recentPartIds" to profile.recentPartIds.take(20),
                    "documentNotes" to profile.documentNotes.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updateMap = mapOf<String, Any?>(
                    "fullName" to cleanFullName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "company" to cleanCompany,
                    "deliveryLocation" to cleanLocation,
                    "language" to cleanLang,
                    "notifyQuotations" to profile.notifyQuotations,
                    "notifyOrders" to profile.notifyOrders,
                    "notifyShipping" to profile.notifyShipping,
                    "notifyReplies" to profile.notifyReplies,
                    "notifyPromotions" to profile.notifyPromotions,
                    "favouritePartIds" to profile.favouritePartIds.take(50),
                    "recentSearches" to profile.recentSearches.take(20),
                    "recentPartIds" to profile.recentPartIds.take(20),
                    "documentNotes" to profile.documentNotes.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Customer Quotations ---

    fun observeCustomerQuotations(uid: String): Flow<List<QuotationRequest>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "quotationRequests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuotationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitQuotationRequest(
        draft: QuotationDraft,
        customerName: String,
        phoneNumber: String,
        email: String,
        company: String,
        deliveryLocation: String
    ): Result<QuotationRequest> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = "req_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "quotationRequests/$docId"
        return try {
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val suffix = (1000..9999).random()
            val refNumber = "EC-$year-$suffix"

            val safeName = customerName.trim().ifBlank { "Energia Customer" }.take(120)
            val safeEquipment = draft.equipmentType.trim().ifBlank { "Air-cooled chillers" }.take(80)
            val safeQty = draft.quantity.coerceIn(1, 10000).toLong()

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "referenceNumber" to refNumber,
                "customerName" to safeName,
                "phoneNumber" to phoneNumber.trim().take(40),
                "email" to email.trim().take(160),
                "company" to company.trim().take(120),
                "deliveryLocation" to deliveryLocation.trim().take(200),
                "equipmentType" to safeEquipment,
                "manufacturer" to draft.manufacturer.trim().take(80),
                "modelNumber" to draft.modelNumber.trim().take(80),
                "serialNumber" to draft.serialNumber.trim().take(80),
                "partNumber" to draft.partNumber.trim().take(80),
                "partName" to draft.partName.trim().take(160),
                "quantity" to safeQty,
                "errorCode" to draft.errorCode.trim().take(40),
                "customerNotes" to draft.customerNotes.trim().take(1000),
                "attachmentLabels" to draft.attachmentLabels.take(10),
                "aiMatchStatus" to draft.aiMatchStatus.name,
                "aiExtractedSummary" to draft.aiExtractedSummary.trim().take(1000),
                "aiMatchApproved" to false,
                "status" to QuotationStatus.SUBMITTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("quotationRequests").document(docId).set(payload).await()

            // Create matching confirmation notification for customer
            createNotificationInternal(
                targetUserId = uid,
                type = NotificationType.QUOTATION_UPDATE,
                title = "Quotation Request $refNumber Submitted",
                body = "Energia Cooling received your enquiry${if (draft.partNumber.isNotBlank()) " for part ${draft.partNumber}" else ""}. Our HVAC engineers are reviewing it.",
                referenceId = refNumber
            )

            Result.success(
                QuotationRequest(
                    id = docId,
                    userId = uid,
                    referenceNumber = refNumber,
                    customerName = safeName,
                    phoneNumber = phoneNumber.trim(),
                    email = email.trim(),
                    company = company.trim(),
                    deliveryLocation = deliveryLocation.trim(),
                    equipmentType = safeEquipment,
                    manufacturer = draft.manufacturer.trim(),
                    modelNumber = draft.modelNumber.trim(),
                    serialNumber = draft.serialNumber.trim(),
                    partNumber = draft.partNumber.trim(),
                    partName = draft.partName.trim(),
                    quantity = safeQty,
                    errorCode = draft.errorCode.trim(),
                    customerNotes = draft.customerNotes.trim(),
                    attachmentLabels = draft.attachmentLabels.take(10),
                    aiMatchStatus = draft.aiMatchStatus.name,
                    aiExtractedSummary = draft.aiExtractedSummary.trim(),
                    aiMatchApproved = false,
                    status = QuotationStatus.SUBMITTED.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveCustomerQuotation(requestId: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "quotationRequests/$requestId"
        return try {
            db.collection("quotationRequests").document(requestId).update(
                mapOf(
                    "status" to QuotationStatus.ORDERED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---

    fun observeCustomerNotifications(uid: String): Flow<List<CustomerNotification>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomerNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "notifications/$notificationId"
        return try {
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(
        targetUserId: String,
        type: NotificationType,
        title: String,
        body: String,
        referenceId: String
    ) {
        val id = "ntf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "notifications/$id"
        try {
            val payload = mapOf<String, Any?>(
                "userId" to targetUserId,
                "type" to type.name,
                "title" to title.take(140),
                "body" to body.take(500),
                "referenceId" to referenceId.take(64),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("notifications").document(id).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    // --- Account Deletion (Google Play Policy Compliant) ---

    suspend fun deleteUserAccountAndData(): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            val reqs = db.collection("quotationRequests").whereEqualTo("userId", uid).get().await()
            reqs.documents.forEach { it.reference.delete().await() }

            val notifs = db.collection("notifications").whereEqualTo("userId", uid).get().await()
            notifs.documents.forEach { it.reference.delete().await() }

            db.collection("users").document(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- PRIVATE OWNER DASHBOARD OPERATIONS (Enforced by firestore.rules isAdmin()) ---

    fun observeAllQuotationsForOwner(): Flow<List<QuotationRequest>> = flow {
        val user = auth.currentUser
        if (user == null) {
            emit(emptyList())
            return@flow
        }
        val path = "quotationRequests"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuotationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOwnerWorkflows(): Flow<List<OwnerWorkflowItem>> = flow {
        val user = auth.currentUser
        if (user == null) {
            emit(emptyList())
            return@flow
        }
        val path = "ownerWorkflows"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OwnerWorkflowItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        val user = auth.currentUser
        if (user == null) {
            emit(emptyList())
            return@flow
        }
        val path = "adminAuditLogs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ownerUpdateQuotation(
        request: QuotationRequest,
        newStatus: QuotationStatus,
        approveAiMatch: Boolean,
        quotedPriceAed: Double?,
        quoteDraftNotes: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val email = auth.currentUser?.email ?: "owner@energiacooling.com"
        val path = "quotationRequests/${request.id}"
        return try {
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "aiMatchApproved" to approveAiMatch,
                "quoteDraftNotes" to quoteDraftNotes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (approveAiMatch) {
                updates["aiMatchStatus"] = AiMatchStatus.VERIFIED_MATCH.name
            }
            if (quotedPriceAed != null && quotedPriceAed >= 0.0) {
                updates["quotedPriceAed"] = quotedPriceAed
            }

            db.collection("quotationRequests").document(request.id).update(updates).await()

            val quoteSummary = quotedPriceAed?.let { " | Quoted AED ${"%.2f".format(it)}" } ?: ""
            val actionName = if (approveAiMatch && !request.aiMatchApproved) "APPROVE_AI_MATCH_AND_QUOTE" else "UPDATE_QUOTATION_STATUS"
            appendAuditLog(
                actorUid = uid,
                actorEmail = email,
                action = actionName,
                targetCollection = "quotationRequests",
                targetId = request.id,
                summary = "${request.referenceNumber}: status -> ${newStatus.labelEn}$quoteSummary"
            )

            // Notify customer of status/quotation update
            val notifType = when (newStatus) {
                QuotationStatus.ORDERED -> NotificationType.ORDER_CONFIRMATION
                QuotationStatus.SHIPPED -> NotificationType.SHIPPING_UPDATE
                QuotationStatus.QUOTATION_PREPARED, QuotationStatus.AWAITING_CUSTOMER_APPROVAL -> NotificationType.QUOTATION_UPDATE
                else -> NotificationType.ENERGIA_REPLY
            }
            val priceLine = quotedPriceAed?.let { " Quoted price: AED ${"%.2f".format(it)}." } ?: ""
            createNotificationInternal(
                targetUserId = request.userId,
                type = notifType,
                title = "${request.referenceNumber}: ${newStatus.labelEn}",
                body = "Your enquiry for ${request.partNumber.ifBlank { request.equipmentType }} is now '${newStatus.labelEn}'.$priceLine",
                referenceId = request.referenceNumber
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOwnerWorkflowItem(
        kind: OwnerWorkflowKind,
        title: String,
        detail: String,
        relatedPartNumber: String = ""
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val email = auth.currentUser?.email ?: "owner@energiacooling.com"
        val docId = "wf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "ownerWorkflows/$docId"
        return try {
            val payload = mapOf<String, Any?>(
                "kind" to kind.name,
                "title" to title.trim().take(160),
                "detail" to detail.trim().take(1000),
                "relatedPartNumber" to relatedPartNumber.trim().take(80),
                "workflowState" to OwnerWorkflowState.OPEN.name,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ownerWorkflows").document(docId).set(payload).await()
            appendAuditLog(
                actorUid = uid,
                actorEmail = email,
                action = "CREATE_WORKFLOW_${kind.name}",
                targetCollection = "ownerWorkflows",
                targetId = docId,
                summary = title.trim().take(200)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveOwnerWorkflowItem(
        item: OwnerWorkflowItem,
        newState: OwnerWorkflowState
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val email = auth.currentUser?.email ?: "owner@energiacooling.com"
        val path = "ownerWorkflows/${item.id}"
        return try {
            db.collection("ownerWorkflows").document(item.id).update(
                mapOf(
                    "workflowState" to newState.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                actorUid = uid,
                actorEmail = email,
                action = "WORKFLOW_${newState.name}",
                targetCollection = "ownerWorkflows",
                targetId = item.id,
                summary = "${item.parsedKind.labelEn}: ${item.title} -> ${newState.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(
        actorUid: String,
        actorEmail: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        val logId = "aud_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "adminAuditLogs/$logId"
        try {
            val payload = mapOf(
                "actorUid" to actorUid,
                "actorEmail" to actorEmail.take(160),
                "action" to action.take(80),
                "targetCollection" to targetCollection.take(80),
                "targetId" to targetId.take(128),
                "summary" to summary.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("adminAuditLogs").document(logId).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }
}
