package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun currentEmailNormalized(): String =
        auth.currentUser?.email?.trim()?.lowercase(Locale.US).orEmpty()

    suspend fun bootstrapSession(): Result<StudioSessionContext> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: error("Not authenticated")
            val uid = user.uid
            val email = currentEmailNormalized()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").takeIf { it.isNotBlank() }
                ?: "Studio Member").take(100)

            // 1. Check for any active studio invites for this verified email
            val invites: List<StudioInvite> = if (email.isNotBlank() && user.isEmailVerified) {
                path = "studio_invites"
                db.collection("studio_invites")
                    .whereEqualTo("email", email)
                    .get()
                    .await()
                    .toObjects(StudioInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "ACTIVE" }
            } else {
                emptyList()
            }

            // Claim unclaimed invites and link UID to corresponding record
            for (invite in invites) {
                if (invite.claimedUid != uid && invite.id.isNotBlank()) {
                    try {
                        db.collection("studio_invites").document(invite.id)
                            .update(
                                mapOf(
                                    "claimedUid" to uid,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        val subCollection = when (invite.accountType) {
                            "STAFF" -> "staff_accounts"
                            else -> "customers"
                        }
                        db.collection("studios").document(invite.studioId)
                            .collection(subCollection).document(invite.linkedRecordId)
                            .update(
                                mapOf(
                                    "linkedUid" to uid,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.UPDATE, "studio_invites/${invite.id}")
                    }
                }
            }

            // 2. Ensure UserProfile exists
            path = "users/$uid"
            val userDocRef = db.collection("users").document(uid)
            val existingUserSnap = userDocRef.get().await()
            val primaryInvite = invites.firstOrNull()
            val defaultStudioId = existingUserSnap.getString("activeStudioId")
                ?.takeIf { it.isNotBlank() }
                ?: primaryInvite?.studioId
                ?: uid

            if (!existingUserSnap.exists()) {
                userDocRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "email" to email,
                        "activeStudioId" to defaultStudioId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                ).await()
            }

            // 3. Determine active role & studio
            val selectedInvite = invites.firstOrNull { it.studioId == defaultStudioId } ?: primaryInvite
            val activeRole = when {
                defaultStudioId == uid -> AccountRole.OWNER
                selectedInvite?.accountType == "STAFF" -> AccountRole.STAFF
                selectedInvite?.accountType == "CUSTOMER" -> AccountRole.CUSTOMER
                else -> AccountRole.OWNER
            }
            val resolvedStudioId = if (activeRole == AccountRole.OWNER) uid else selectedInvite?.studioId ?: uid

            if (activeRole == AccountRole.OWNER) {
                path = "studios/$uid"
                val studioRef = db.collection("studios").document(uid)
                val studioSnap = studioRef.get().await()
                if (!studioSnap.exists()) {
                    studioRef.set(
                        mapOf(
                            "ownerId" to uid,
                            "name" to "Aman Studio",
                            "city" to "Jhang",
                            "phone" to "0308-6300266",
                            "services" to "PHOTO | VIDEO | DRONE | EDITING",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(
                StudioSessionContext(
                    currentUid = uid,
                    userEmail = email,
                    displayName = displayName,
                    studioId = resolvedStudioId,
                    studioName = selectedInvite?.studioName ?: "Aman Studio",
                    activeRole = activeRole,
                    availableInvites = invites,
                    linkedRecordId = selectedInvite?.linkedRecordId.orEmpty()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun switchActiveStudio(targetStudioId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            requireUserId()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "activeStudioId" to targetStudioId,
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

    // --- Real-time Collection Streams ---

    private fun <T> safeSnapshotsList(
        query: Query,
        path: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeEvents(studioId: String, role: AccountRole, userEmail: String): Flow<List<StudioEvent>> {
        val path = "studios/$studioId/events"
        val col = db.collection("studios").document(studioId).collection("events")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = when (role) {
            AccountRole.OWNER -> col
            AccountRole.STAFF -> if (userEmail.isNotBlank()) col.whereEqualTo("assignedStaffEmail", userEmail) else col.whereEqualTo("assignedStaffUid", uid)
            AccountRole.CUSTOMER -> if (userEmail.isNotBlank()) col.whereEqualTo("customerEmail", userEmail) else col.whereEqualTo("customerUid", uid)
        }
        return safeSnapshotsList(query, path, StudioEvent::class.java)
            .map { list -> list.sortedByDescending { it.eventDate } }
    }

    fun observeSales(studioId: String, role: AccountRole, userEmail: String): Flow<List<SaleTransaction>> {
        val path = "studios/$studioId/sales"
        val col = db.collection("studios").document(studioId).collection("sales")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = when (role) {
            AccountRole.OWNER -> col
            AccountRole.STAFF -> if (userEmail.isNotBlank()) col.whereEqualTo("staffEmail", userEmail) else col.whereEqualTo("staffUid", uid)
            AccountRole.CUSTOMER -> if (userEmail.isNotBlank()) col.whereEqualTo("partyEmail", userEmail) else col.whereEqualTo("partyUid", uid)
        }
        return safeSnapshotsList(query, path, SaleTransaction::class.java)
            .map { list -> list.sortedByDescending { it.saleDate } }
    }

    fun observeStaff(studioId: String, role: AccountRole, userEmail: String): Flow<List<StaffMember>> {
        if (role == AccountRole.CUSTOMER) return flowOf(emptyList())
        val path = "studios/$studioId/staff_accounts"
        val col = db.collection("studios").document(studioId).collection("staff_accounts")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = when (role) {
            AccountRole.OWNER -> col
            AccountRole.STAFF -> if (userEmail.isNotBlank()) col.whereEqualTo("email", userEmail) else col.whereEqualTo("linkedUid", uid)
            AccountRole.CUSTOMER -> return flowOf(emptyList())
        }
        return safeSnapshotsList(query, path, StaffMember::class.java)
            .map { list -> list.sortedBy { it.name.lowercase(Locale.US) } }
    }

    fun observePartners(studioId: String, role: AccountRole, userEmail: String): Flow<List<PartnerStudio>> {
        if (role != AccountRole.OWNER) return flowOf(emptyList())
        val path = "studios/$studioId/partner_studios"
        val col = db.collection("studios").document(studioId).collection("partner_studios")
        return safeSnapshotsList(col, path, PartnerStudio::class.java)
            .map { list -> list.sortedBy { it.studioName.lowercase(Locale.US) } }
    }

    fun observeCustomers(studioId: String, role: AccountRole, userEmail: String): Flow<List<CustomerAccount>> {
        if (role == AccountRole.STAFF) return flowOf(emptyList())
        val path = "studios/$studioId/customers"
        val col = db.collection("studios").document(studioId).collection("customers")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = when (role) {
            AccountRole.OWNER -> col
            AccountRole.CUSTOMER -> if (userEmail.isNotBlank()) col.whereEqualTo("email", userEmail) else col.whereEqualTo("linkedUid", uid)
            AccountRole.STAFF -> return flowOf(emptyList())
        }
        return safeSnapshotsList(query, path, CustomerAccount::class.java)
            .map { list -> list.sortedBy { it.name.lowercase(Locale.US) } }
    }

    fun observeSalaries(studioId: String, role: AccountRole, userEmail: String): Flow<List<SalaryRecord>> {
        if (role == AccountRole.CUSTOMER) return flowOf(emptyList())
        val path = "studios/$studioId/salary_records"
        val col = db.collection("studios").document(studioId).collection("salary_records")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = when (role) {
            AccountRole.OWNER -> col
            AccountRole.STAFF -> if (userEmail.isNotBlank()) col.whereEqualTo("staffEmail", userEmail) else col.whereEqualTo("staffUid", uid)
            AccountRole.CUSTOMER -> return flowOf(emptyList())
        }
        return safeSnapshotsList(query, path, SalaryRecord::class.java)
            .map { list -> list.sortedByDescending { it.monthKey } }
    }

    fun observeEquipment(studioId: String, role: AccountRole): Flow<List<EquipmentItem>> {
        if (role == AccountRole.CUSTOMER) return flowOf(emptyList())
        val path = "studios/$studioId/equipment"
        val col = db.collection("studios").document(studioId).collection("equipment")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = if (role == AccountRole.OWNER) {
            col
        } else {
            col.whereArrayContains("viewerUids", uid)
        }
        return safeSnapshotsList(query, path, EquipmentItem::class.java)
            .map { list -> list.sortedBy { it.name.lowercase(Locale.US) } }
    }

    fun observeEquipmentBookings(studioId: String, role: AccountRole): Flow<List<EquipmentBooking>> {
        if (role == AccountRole.CUSTOMER) return flowOf(emptyList())
        val path = "studios/$studioId/equipment_bookings"
        val col = db.collection("studios").document(studioId).collection("equipment_bookings")
        val uid = auth.currentUser?.uid ?: ""
        val query: Query = if (role == AccountRole.OWNER) {
            col
        } else {
            col.whereEqualTo("bookerUid", uid)
        }
        return safeSnapshotsList(query, path, EquipmentBooking::class.java)
            .map { list -> list.sortedByDescending { it.bookingDate } }
    }

    // --- Mutations ---

    suspend fun saveEvent(
        studioId: String,
        event: StudioEvent,
        alsoRecordAdvanceSale: Boolean = false,
        todayIso: String = ""
    ): Result<Unit> {
        var path = "studios/$studioId/events"
        return try {
            val uid = requireUserId()
            require(event.title.trim().length in 1..120) { "Event title must be 1–120 characters." }
            require(event.clientName.trim().length in 1..80) { "Client name must be 1–80 characters." }
            require(event.eventDate.length == 10) { "Valid event date (YYYY-MM-DD) is required." }

            val total = event.totalAmountPkr.coerceAtLeast(0L)
            val advance = event.advancePaidPkr.coerceIn(0L, maxOf(total, event.advancePaidPkr))
            val remaining = (total - advance).coerceAtLeast(0L)
            val paymentStatus = when {
                total > 0L && remaining == 0L -> "PAID"
                advance > 0L -> "PARTIAL"
                else -> "UNPAID"
            }

            val eventsCol = db.collection("studios").document(studioId).collection("events")
            if (event.id.isBlank()) {
                val docRef = eventsCol.document()
                path = docRef.path
                val payload = mapOf(
                    "studioId" to studioId,
                    "title" to event.title.trim().take(120),
                    "eventType" to event.eventType.ifBlank { "WEDDING" }.take(40),
                    "eventDate" to event.eventDate,
                    "eventShift" to event.eventShift.ifBlank { "DAY" },
                    "eventTime" to event.eventTime.trim().take(30),
                    "venue" to event.venue.trim().take(160),
                    "servicesSummary" to event.servicesSummary.trim().take(120),
                    "sourceType" to event.sourceType.ifBlank { "OWNER_DIRECT" },
                    "clientName" to event.clientName.trim().take(80),
                    "clientPhone" to event.clientPhone.trim().take(30),
                    "customerId" to event.customerId.take(128),
                    "customerUid" to event.customerUid.take(128),
                    "customerEmail" to event.customerEmail.trim().lowercase(Locale.US).take(120),
                    "partnerId" to event.partnerId.take(128),
                    "partnerName" to event.partnerName.trim().take(100),
                    "partnerUid" to event.partnerUid.take(128),
                    "partnerEmail" to event.partnerEmail.trim().lowercase(Locale.US).take(120),
                    "assignedStaffId" to event.assignedStaffId.take(128),
                    "assignedStaffName" to event.assignedStaffName.trim().take(80),
                    "assignedStaffUid" to event.assignedStaffUid.take(128),
                    "assignedStaffEmail" to event.assignedStaffEmail.trim().lowercase(Locale.US).take(120),
                    "totalAmountPkr" to total,
                    "advancePaidPkr" to advance,
                    "remainingBalancePkr" to remaining,
                    "eventStatus" to event.eventStatus.ifBlank { "BOOKED" },
                    "paymentStatus" to paymentStatus,
                    "notes" to event.notes.trim().take(400),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                if (alsoRecordAdvanceSale && advance > 0L) {
                    val saleRef = db.collection("studios").document(studioId).collection("sales").document()
                    val isShopOrder = event.partnerId.isNotBlank() || event.sourceType == "SHOP_ORDER" || event.sourceType == "PARTNER_STUDIO"
                    val partyType = if (isShopOrder) "PARTNER_STUDIO" else "CUSTOMER"
                    val partyName = if (isShopOrder && event.partnerName.isNotBlank()) event.partnerName else event.clientName
                    saleRef.set(
                        mapOf(
                            "studioId" to studioId,
                            "title" to "Advance: ${event.title.trim()}".take(120),
                            "category" to if (isShopOrder) "PARTNER_PAYMENT" else "EVENT_PAYMENT",
                            "amountPkr" to advance,
                            "saleDate" to todayIso.ifBlank { event.eventDate },
                            "partyType" to partyType,
                            "partyId" to (event.partnerId.ifBlank { event.customerId }).take(128),
                            "partyName" to partyName.trim().take(100),
                            "partyUid" to (event.partnerUid.ifBlank { event.customerUid }).take(128),
                            "partyEmail" to (event.partnerEmail.ifBlank { event.customerEmail }).trim().lowercase(Locale.US).take(120),
                            "staffId" to event.assignedStaffId.take(128),
                            "staffName" to event.assignedStaffName.trim().take(80),
                            "staffUid" to event.assignedStaffUid.take(128),
                            "staffEmail" to event.assignedStaffEmail.trim().lowercase(Locale.US).take(120),
                            "eventId" to docRef.id,
                            "paymentMethod" to "CASH",
                            "notes" to "Initial booking advance",
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val docRef = eventsCol.document(event.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to event.title.trim().take(120),
                        "eventType" to event.eventType.ifBlank { "WEDDING" }.take(40),
                        "eventDate" to event.eventDate,
                        "eventShift" to event.eventShift.ifBlank { "DAY" },
                        "eventTime" to event.eventTime.trim().take(30),
                        "venue" to event.venue.trim().take(160),
                        "servicesSummary" to event.servicesSummary.trim().take(120),
                        "sourceType" to event.sourceType.ifBlank { "OWNER_DIRECT" },
                        "clientName" to event.clientName.trim().take(80),
                        "clientPhone" to event.clientPhone.trim().take(30),
                        "customerId" to event.customerId.take(128),
                        "customerUid" to event.customerUid.take(128),
                        "customerEmail" to event.customerEmail.trim().lowercase(Locale.US).take(120),
                        "partnerId" to event.partnerId.take(128),
                        "partnerName" to event.partnerName.trim().take(100),
                        "assignedStaffId" to event.assignedStaffId.take(128),
                        "assignedStaffName" to event.assignedStaffName.trim().take(80),
                        "assignedStaffUid" to event.assignedStaffUid.take(128),
                        "assignedStaffEmail" to event.assignedStaffEmail.trim().lowercase(Locale.US).take(120),
                        "totalAmountPkr" to total,
                        "advancePaidPkr" to advance,
                        "remainingBalancePkr" to remaining,
                        "eventStatus" to event.eventStatus.ifBlank { "BOOKED" },
                        "paymentStatus" to paymentStatus,
                        "notes" to event.notes.trim().take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordEventInstallment(
        studioId: String,
        event: StudioEvent,
        paymentAmountPkr: Long,
        paymentMethod: PaymentMethod,
        saleDate: String,
        notes: String
    ): Result<Unit> {
        var path = "studios/$studioId/events/${event.id}"
        return try {
            val uid = requireUserId()
            require(paymentAmountPkr > 0L) { "Payment amount must be greater than zero." }
            val newPaid = event.advancePaidPkr + paymentAmountPkr
            val newRemaining = (event.totalAmountPkr - newPaid).coerceAtLeast(0L)
            val newStatus = when {
                event.totalAmountPkr > 0L && newRemaining == 0L -> "PAID"
                newPaid > 0L -> "PARTIAL"
                else -> "UNPAID"
            }
            db.collection("studios").document(studioId).collection("events").document(event.id)
                .update(
                    mapOf(
                        "advancePaidPkr" to newPaid,
                        "remainingBalancePkr" to newRemaining,
                        "paymentStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val saleRef = db.collection("studios").document(studioId).collection("sales").document()
            path = saleRef.path
            val isShopOrder = event.partnerId.isNotBlank() || event.sourceType == "SHOP_ORDER" || event.sourceType == "PARTNER_STUDIO"
            saleRef.set(
                mapOf(
                    "studioId" to studioId,
                    "title" to "Payment: ${event.title}".take(120),
                    "category" to if (isShopOrder) "PARTNER_PAYMENT" else "EVENT_PAYMENT",
                    "amountPkr" to paymentAmountPkr,
                    "saleDate" to saleDate,
                    "partyType" to if (isShopOrder) "PARTNER_STUDIO" else "CUSTOMER",
                    "partyId" to (event.partnerId.ifBlank { event.customerId }).take(128),
                    "partyName" to (if (isShopOrder && event.partnerName.isNotBlank()) event.partnerName else event.clientName).take(100),
                    "partyUid" to (event.partnerUid.ifBlank { event.customerUid }).take(128),
                    "partyEmail" to (event.partnerEmail.ifBlank { event.customerEmail }).take(120),
                    "staffId" to event.assignedStaffId.take(128),
                    "staffName" to event.assignedStaffName.take(80),
                    "staffUid" to event.assignedStaffUid.take(128),
                    "staffEmail" to event.assignedStaffEmail.take(120),
                    "eventId" to event.id,
                    "paymentMethod" to paymentMethod.name,
                    "notes" to notes.trim().take(300),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateEventByStaff(
        studioId: String,
        eventId: String,
        newShift: EventShift,
        newStatus: EventStatus,
        eventTime: String,
        venue: String,
        notes: String
    ): Result<Unit> {
        val path = "studios/$studioId/events/$eventId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "eventShift" to newShift.name,
                    "eventStatus" to newStatus.name,
                    "eventTime" to eventTime.trim().take(30),
                    "venue" to venue.trim().take(160),
                    "notes" to notes.trim().take(400),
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

    suspend fun deleteEvent(studioId: String, eventId: String): Result<Unit> {
        val path = "studios/$studioId/events/$eventId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addSale(studioId: String, sale: SaleTransaction): Result<Unit> {
        var path = "studios/$studioId/sales"
        return try {
            val uid = requireUserId()
            require(sale.title.trim().length in 1..120) { "Sale title is required." }
            require(sale.amountPkr >= 0L) { "Amount cannot be negative." }
            require(sale.saleDate.length == 10) { "Valid date (YYYY-MM-DD) is required." }
            val docRef = db.collection("studios").document(studioId).collection("sales").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "studioId" to studioId,
                    "title" to sale.title.trim().take(120),
                    "category" to sale.category,
                    "amountPkr" to sale.amountPkr,
                    "saleDate" to sale.saleDate,
                    "partyType" to sale.partyType,
                    "partyId" to sale.partyId.take(128),
                    "partyName" to sale.partyName.trim().take(100),
                    "partyUid" to sale.partyUid.take(128),
                    "partyEmail" to sale.partyEmail.trim().lowercase(Locale.US).take(120),
                    "staffId" to sale.staffId.take(128),
                    "staffName" to sale.staffName.trim().take(80),
                    "staffUid" to sale.staffUid.take(128),
                    "staffEmail" to sale.staffEmail.trim().lowercase(Locale.US).take(120),
                    "eventId" to sale.eventId.take(128),
                    "paymentMethod" to sale.paymentMethod,
                    "notes" to sale.notes.trim().take(300),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSale(studioId: String, saleId: String): Result<Unit> {
        val path = "studios/$studioId/sales/$saleId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffMember(studioId: String, staff: StaffMember, studioName: String = "Aman Studio"): Result<Unit> {
        var path = "studios/$studioId/staff_accounts"
        return try {
            requireUserId()
            require(staff.name.trim().length in 1..80) { "Staff name is required." }
            val normalizedEmail = staff.email.trim().lowercase(Locale.US).take(120)
            val col = db.collection("studios").document(studioId).collection("staff_accounts")
            val docRef = if (staff.id.isBlank()) col.document() else col.document(staff.id)
            path = docRef.path

            if (staff.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "studioId" to studioId,
                        "name" to staff.name.trim().take(80),
                        "phone" to staff.phone.trim().take(30),
                        "email" to normalizedEmail,
                        "specialty" to staff.specialty.trim().ifBlank { "Photographer" }.take(60),
                        "baseSalaryPkr" to staff.baseSalaryPkr.coerceAtLeast(0L),
                        "commissionPerEventPkr" to staff.commissionPerEventPkr.coerceAtLeast(0L),
                        "status" to staff.status.ifBlank { "ACTIVE" },
                        "linkedUid" to staff.linkedUid.take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to staff.name.trim().take(80),
                        "phone" to staff.phone.trim().take(30),
                        "email" to normalizedEmail,
                        "specialty" to staff.specialty.trim().ifBlank { "Photographer" }.take(60),
                        "baseSalaryPkr" to staff.baseSalaryPkr.coerceAtLeast(0L),
                        "commissionPerEventPkr" to staff.commissionPerEventPkr.coerceAtLeast(0L),
                        "status" to staff.status.ifBlank { "ACTIVE" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (normalizedEmail.contains("@")) {
                upsertInvite(
                    studioId = studioId,
                    studioName = studioName,
                    email = normalizedEmail,
                    accountType = "STAFF",
                    linkedRecordId = docRef.id,
                    displayName = staff.name.trim().take(100),
                    status = staff.status.ifBlank { "ACTIVE" }
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePartnerStudio(studioId: String, partner: PartnerStudio): Result<Unit> {
        var path = "studios/$studioId/partner_studios"
        return try {
            requireUserId()
            require(partner.studioName.trim().length in 1..100) { "Shop / studio name is required." }
            require(partner.contactName.trim().length in 1..80) { "Contact name is required." }
            val normalizedEmail = partner.email.trim().lowercase(Locale.US).take(120)
            val col = db.collection("studios").document(studioId).collection("partner_studios")
            val docRef = if (partner.id.isBlank()) col.document() else col.document(partner.id)
            path = docRef.path

            if (partner.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "studioId" to studioId,
                        "studioName" to partner.studioName.trim().take(100),
                        "contactName" to partner.contactName.trim().take(80),
                        "phone" to partner.phone.trim().take(30),
                        "email" to normalizedEmail,
                        "city" to partner.city.trim().take(60),
                        "status" to partner.status.ifBlank { "ACTIVE" },
                        "linkedUid" to "",
                        "notes" to partner.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "studioName" to partner.studioName.trim().take(100),
                        "contactName" to partner.contactName.trim().take(80),
                        "phone" to partner.phone.trim().take(30),
                        "email" to normalizedEmail,
                        "city" to partner.city.trim().take(60),
                        "status" to partner.status.ifBlank { "ACTIVE" },
                        "notes" to partner.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomer(studioId: String, customer: CustomerAccount, studioName: String = "Aman Studio"): Result<Unit> {
        var path = "studios/$studioId/customers"
        return try {
            requireUserId()
            require(customer.name.trim().length in 1..80) { "Customer name is required." }
            val normalizedEmail = customer.email.trim().lowercase(Locale.US).take(120)
            val col = db.collection("studios").document(studioId).collection("customers")
            val docRef = if (customer.id.isBlank()) col.document() else col.document(customer.id)
            path = docRef.path

            if (customer.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "studioId" to studioId,
                        "name" to customer.name.trim().take(80),
                        "phone" to customer.phone.trim().take(30),
                        "email" to normalizedEmail,
                        "address" to customer.address.trim().take(200),
                        "notes" to customer.notes.trim().take(300),
                        "linkedUid" to customer.linkedUid.take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to customer.name.trim().take(80),
                        "phone" to customer.phone.trim().take(30),
                        "email" to normalizedEmail,
                        "address" to customer.address.trim().take(200),
                        "notes" to customer.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (normalizedEmail.contains("@")) {
                upsertInvite(
                    studioId = studioId,
                    studioName = studioName,
                    email = normalizedEmail,
                    accountType = "CUSTOMER",
                    linkedRecordId = docRef.id,
                    displayName = customer.name.trim().take(100),
                    status = "ACTIVE"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun upsertInvite(
        studioId: String,
        studioName: String,
        email: String,
        accountType: String,
        linkedRecordId: String,
        displayName: String,
        status: String
    ) {
        val inviteId = "${studioId}_${accountType.lowercase(Locale.US)}_$linkedRecordId".take(128)
        val inviteRef = db.collection("studio_invites").document(inviteId)
        val existing = inviteRef.get().await()
        if (existing.exists()) {
            inviteRef.update(
                mapOf(
                    "studioName" to studioName,
                    "email" to email,
                    "accountType" to accountType,
                    "linkedRecordId" to linkedRecordId,
                    "displayName" to displayName,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            inviteRef.set(
                mapOf(
                    "studioId" to studioId,
                    "studioName" to studioName,
                    "email" to email,
                    "accountType" to accountType,
                    "linkedRecordId" to linkedRecordId,
                    "displayName" to displayName,
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun saveSalaryRecord(studioId: String, record: SalaryRecord): Result<Unit> {
        var path = "studios/$studioId/salary_records"
        return try {
            requireUserId()
            require(record.staffId.isNotBlank()) { "Staff member is required." }
            require(record.monthKey.length == 7) { "Valid month (YYYY-MM) is required." }
            val netPayable = (record.baseSalaryPkr + record.commissionPkr + record.bonusPkr - record.advanceDeductedPkr).coerceAtLeast(0L)
            val paid = record.paidAmountPkr.coerceAtLeast(0L)
            val status = when {
                paid >= netPayable && netPayable > 0L -> "PAID"
                paid > 0L -> "PARTIAL"
                else -> "PENDING"
            }

            val col = db.collection("studios").document(studioId).collection("salary_records")
            val docRef = if (record.id.isBlank()) col.document() else col.document(record.id)
            path = docRef.path

            if (record.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "studioId" to studioId,
                        "staffId" to record.staffId.take(128),
                        "staffName" to record.staffName.trim().take(80),
                        "staffUid" to record.staffUid.take(128),
                        "staffEmail" to record.staffEmail.trim().lowercase(Locale.US).take(120),
                        "monthKey" to record.monthKey,
                        "baseSalaryPkr" to record.baseSalaryPkr.coerceAtLeast(0L),
                        "commissionPkr" to record.commissionPkr.coerceAtLeast(0L),
                        "bonusPkr" to record.bonusPkr.coerceAtLeast(0L),
                        "advanceDeductedPkr" to record.advanceDeductedPkr.coerceAtLeast(0L),
                        "netPayablePkr" to netPayable,
                        "paidAmountPkr" to paid,
                        "status" to status,
                        "paidDate" to record.paidDate.take(10),
                        "notes" to record.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "staffId" to record.staffId.take(128),
                        "staffName" to record.staffName.trim().take(80),
                        "staffUid" to record.staffUid.take(128),
                        "staffEmail" to record.staffEmail.trim().lowercase(Locale.US).take(120),
                        "monthKey" to record.monthKey,
                        "baseSalaryPkr" to record.baseSalaryPkr.coerceAtLeast(0L),
                        "commissionPkr" to record.commissionPkr.coerceAtLeast(0L),
                        "bonusPkr" to record.bonusPkr.coerceAtLeast(0L),
                        "advanceDeductedPkr" to record.advanceDeductedPkr.coerceAtLeast(0L),
                        "netPayablePkr" to netPayable,
                        "paidAmountPkr" to paid,
                        "status" to status,
                        "paidDate" to record.paidDate.take(10),
                        "notes" to record.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEquipmentItem(
        studioId: String,
        item: EquipmentItem,
        viewerUids: List<String>
    ): Result<Unit> {
        var path = "studios/$studioId/equipment"
        return try {
            requireUserId()
            require(item.name.trim().length in 1..100) { "Equipment name is required." }
            val boundedViewers = viewerUids.filter { it.isNotBlank() }.distinct().take(50)
            val col = db.collection("studios").document(studioId).collection("equipment")
            val docRef = if (item.id.isBlank()) col.document() else col.document(item.id)
            path = docRef.path

            if (item.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "studioId" to studioId,
                        "name" to item.name.trim().take(100),
                        "category" to item.category,
                        "brandModel" to item.brandModel.trim().take(100),
                        "serialNumber" to item.serialNumber.trim().take(80),
                        "dailyRentalPkr" to item.dailyRentalPkr.coerceAtLeast(0L),
                        "status" to item.status,
                        "condition" to item.condition,
                        "assignedToName" to item.assignedToName.trim().take(80),
                        "assignedToId" to item.assignedToId.take(128),
                        "viewerUids" to boundedViewers,
                        "notes" to item.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to item.name.trim().take(100),
                        "category" to item.category,
                        "brandModel" to item.brandModel.trim().take(100),
                        "serialNumber" to item.serialNumber.trim().take(80),
                        "dailyRentalPkr" to item.dailyRentalPkr.coerceAtLeast(0L),
                        "status" to item.status,
                        "condition" to item.condition,
                        "assignedToName" to item.assignedToName.trim().take(80),
                        "assignedToId" to item.assignedToId.take(128),
                        "viewerUids" to boundedViewers,
                        "notes" to item.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEquipmentItem(studioId: String, itemId: String): Result<Unit> {
        val path = "studios/$studioId/equipment/$itemId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEquipmentBooking(studioId: String, booking: EquipmentBooking): Result<Unit> {
        var path = "studios/$studioId/equipment_bookings"
        return try {
            val uid = requireUserId()
            require(booking.equipmentId.isNotBlank()) { "Select camera or accessory." }
            require(booking.bookingDate.length == 10 && booking.returnDate.length == 10) { "Valid booking & return dates required." }
            val fee = booking.rentalFeePkr.coerceAtLeast(0L)
            val adv = booking.advancePaidPkr.coerceIn(0L, maxOf(fee, booking.advancePaidPkr))
            val rem = (fee - adv).coerceAtLeast(0L)
            val col = db.collection("studios").document(studioId).collection("equipment_bookings")
            val docRef = if (booking.id.isBlank()) col.document() else col.document(booking.id)
            path = docRef.path

            if (booking.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "studioId" to studioId,
                        "equipmentId" to booking.equipmentId.take(128),
                        "equipmentName" to booking.equipmentName.trim().take(100),
                        "equipmentCategory" to booking.equipmentCategory.take(40),
                        "bookerType" to booking.bookerType,
                        "bookerId" to booking.bookerId.take(128),
                        "bookerName" to booking.bookerName.trim().take(100),
                        "bookerUid" to booking.bookerUid.ifBlank { uid }.take(128),
                        "bookerEmail" to booking.bookerEmail.trim().lowercase(Locale.US).take(120),
                        "bookingDate" to booking.bookingDate,
                        "returnDate" to booking.returnDate,
                        "rentalFeePkr" to fee,
                        "advancePaidPkr" to adv,
                        "remainingPkr" to rem,
                        "status" to booking.status,
                        "notes" to booking.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "status" to booking.status,
                        "advancePaidPkr" to adv,
                        "remainingPkr" to rem,
                        "notes" to booking.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
