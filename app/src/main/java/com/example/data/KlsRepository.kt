package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AllocationItem
import com.example.model.AllocationStatus
import com.example.model.AppUser
import com.example.model.CustomFieldDefinition
import com.example.model.InventoryItem
import com.example.model.LeadItem
import com.example.model.LeadStage
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withTimeoutOrNull

class KlsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ).apply {
            runCatching {
                firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(persistentCacheSettings {})
                }
            }
        }
    )

    companion object {
        private const val COL_USERS = "users"
        private const val COL_ADMINS = "admins"
        private const val COL_INVENTORY = "inventory"
        private const val COL_LEADS = "leads"
        private const val COL_ALLOCATIONS = "allocations"
        private const val COL_CUSTOM_FIELDS = "customFieldDefinitions"

        val ADMIN_EMAILS = setOf(
            "klspowersolar@klspowersolar.com",
            "ac2113800@gmail.com"
        )
    }

    private val auth: FirebaseAuth = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in first.")

    fun currentFirebaseUser(): FirebaseUser? = auth.currentUser

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun observeUserSessionProfile(uid: String, email: String?, fallbackName: String?): Flow<AppUser> {
        val userDocFlow = db.collection(COL_USERS).document(uid)
            .snapshots(com.google.firebase.firestore.MetadataChanges.EXCLUDE)
            .map { snap ->
                snap.toObject(FirestoreUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "$COL_USERS/$uid")
                }
                emit(null)
            }
            .onStart { emit(null) }

        val adminDocFlow = db.collection(COL_ADMINS).document(uid)
            .snapshots()
            .map { snap -> snap.exists() }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(false)
            }
            .onStart { emit(false) }

        return combine(userDocFlow, adminDocFlow) { userDoc, isAdminDoc ->
            val cleanEmail = (userDoc?.email ?: email.orEmpty()).trim().lowercase()
            val isBootstrapAdmin = cleanEmail in ADMIN_EMAILS
            val effectiveAdmin = isAdminDoc || isBootstrapAdmin ||
                userDoc?.role.equals(UserRole.ADMIN.storageKey, ignoreCase = true)

            if (userDoc != null) {
                userDoc.toDomain(forceAdmin = effectiveAdmin)
            } else {
                AppUser(
                    uid = uid,
                    email = cleanEmail,
                    displayName = fallbackName?.takeIf { it.isNotBlank() }
                        ?: cleanEmail.substringBefore("@").ifBlank { "KLS Team" },
                    role = if (effectiveAdmin) UserRole.ADMIN else UserRole.WORKER,
                    createdAt = 0L
                )
            }
        }
    }

    suspend fun syncSignedInUser(
        firebaseUser: FirebaseUser,
        explicitDisplayName: String? = null
    ): Result<AppUser> = try {
        val uid = firebaseUser.uid
        val normalizedEmail = (firebaseUser.email ?: "").trim().lowercase().take(254)
        val resolvedName = (explicitDisplayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: firebaseUser.displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: normalizedEmail.substringBefore("@").ifBlank { "KLS User" })
            .take(120)

        val userRef = db.collection(COL_USERS).document(uid)
        val adminRef = db.collection(COL_ADMINS).document(uid)

        val (existingUserSnap, existingAdminSnap) = coroutineScope {
            val userDeferred = async {
                runCatching {
                    withTimeoutOrNull(2500L) { userRef.get().awaitResult() }
                }.getOrNull()
            }
            val adminDeferred = async {
                runCatching {
                    withTimeoutOrNull(2500L) { adminRef.get().awaitResult() }
                }.getOrNull()
            }
            userDeferred.await() to adminDeferred.await()
        }

        val isAdminEmail = normalizedEmail in ADMIN_EMAILS
        val isAdmin = isAdminEmail || (existingAdminSnap?.exists() == true) ||
            (existingUserSnap?.getString("role")?.equals(UserRole.ADMIN.storageKey, ignoreCase = true) == true)

        val roleKey = if (isAdmin) UserRole.ADMIN.storageKey else UserRole.WORKER.storageKey

        if (isAdminEmail && existingAdminSnap?.exists() != true) {
            runCatching {
                withTimeoutOrNull(3000L) {
                    adminRef.set(
                        mapOf(
                            "uid" to uid,
                            "email" to normalizedEmail,
                            "createdAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    ).awaitResult()
                }
            }.onFailure { err ->
                Log.w("Auth", "Admin marker bootstrap sync skipped/failed for $uid: ${err.message}")
            }
        }

        val updatePayload = hashMapOf<String, Any>(
            "uid" to uid,
            "email" to normalizedEmail,
            "displayName" to resolvedName,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isAdminEmail || existingUserSnap != null) {
            updatePayload["role"] = roleKey
        }

        withTimeoutOrNull(4000L) {
            when {
                existingUserSnap?.exists() == true -> {
                    userRef.update(updatePayload).awaitResult()
                }
                existingUserSnap?.exists() == false -> {
                    val createPayload = HashMap(updatePayload).apply {
                        put("role", roleKey)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    userRef.set(createPayload).awaitResult()
                }
                else -> {
                    try {
                        userRef.update(updatePayload).awaitResult()
                    } catch (e: FirebaseFirestoreException) {
                        if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                            val createPayload = HashMap(updatePayload).apply {
                                put("role", roleKey)
                                put("createdAt", FieldValue.serverTimestamp())
                            }
                            userRef.set(createPayload).awaitResult()
                        } else {
                            throw e
                        }
                    }
                }
            }
        }

        Log.d("Auth", "Synced Firestore user doc for uid=$uid role=$roleKey")
        Result.success(
            AppUser(
                uid = uid,
                email = normalizedEmail,
                displayName = resolvedName,
                role = if (isAdmin) UserRole.ADMIN else UserRole.WORKER,
                createdAt = existingUserSnap?.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COL_USERS/${firebaseUser.uid}")
        Result.failure(e)
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<AppUser> = try {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).awaitResult()
        val user = result.user ?: error("Google sign-in returned no user.")
        Log.d("Auth", "FirebaseAuth signInWithCredential succeeded for uid=${user.uid}")
        syncSignedInUser(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "FirebaseAuth signInWithCredential failed", e)
        Result.failure(e)
    }

    fun signOut() {
        auth.signOut()
    }

    fun observeInventory(): Flow<List<InventoryItem>> =
        db.collection(COL_INVENTORY)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreInventoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
                    .sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, COL_INVENTORY)
                throw error
            }

    fun observeLeads(): Flow<List<LeadItem>> =
        db.collection(COL_LEADS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreLeadDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
                    .sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, COL_LEADS)
                throw error
            }

    fun observeAllocations(): Flow<List<AllocationItem>> =
        db.collection(COL_ALLOCATIONS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreAllocationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
                    .sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, COL_ALLOCATIONS)
                throw error
            }

    fun observeCustomFields(): Flow<List<CustomFieldDefinition>> =
        db.collection(COL_CUSTOM_FIELDS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreCustomFieldDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
                    .sortedBy { it.createdAt }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, COL_CUSTOM_FIELDS)
                throw error
            }

    fun observeUsers(isAdmin: Boolean): Flow<List<AppUser>> {
        if (!isAdmin) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection(COL_USERS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
                    .sortedBy { it.createdAt }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, COL_USERS)
                emit(emptyList())
            }
    }

    suspend fun toggleUserRole(targetUid: String, actor: AppUser): Result<Unit> = try {
        requireAdmin(actor)
        val userRef = db.collection(COL_USERS).document(targetUid)
        val adminRef = db.collection(COL_ADMINS).document(targetUid)
        val snap = userRef.get().awaitResult()
        val email = snap.getString("email").orEmpty()
        val currentRole = UserRole.fromStorage(snap.getString("role").orEmpty())
        val nextRole = if (currentRole == UserRole.ADMIN) UserRole.WORKER else UserRole.ADMIN

        if (currentRole == UserRole.ADMIN && targetUid == actor.uid) {
            error("You cannot demote your own active Admin session.")
        }

        val batch = db.batch()
        batch.update(userRef, mapOf("role" to nextRole.storageKey, "updatedAt" to FieldValue.serverTimestamp()))
        if (nextRole == UserRole.ADMIN) {
            batch.set(adminRef, mapOf("uid" to targetUid, "email" to email, "createdAt" to FieldValue.serverTimestamp()))
        } else {
            batch.delete(adminRef)
        }
        batch.commit().awaitResult()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "$COL_USERS/$targetUid")
        Result.failure(e)
    }

    suspend fun saveInventoryItem(item: InventoryItem, actor: AppUser): Result<Unit> {
        var path = COL_INVENTORY
        return try {
            requireUid()
            requireAdmin(actor)
            require(item.sku.isNotBlank()) { "SKU is required" }
            require(item.name.isNotBlank()) { "Name is required" }
            require(item.unitPrice >= 0.0) { "Price cannot be negative" }
            require(item.onHand >= 0L) { "On-hand stock cannot be negative" }
            require(item.reserved in 0L..item.onHand) { "Reserved exceeds on-hand (${item.onHand})" }

            val docRef = if (item.id.isBlank()) {
                db.collection(COL_INVENTORY).document()
            } else {
                db.collection(COL_INVENTORY).document(item.id)
            }
            path = docRef.path

            val payload = hashMapOf<String, Any>(
                "sku" to item.sku,
                "name" to item.name,
                "category" to item.category.label,
                "manufacturer" to item.manufacturer,
                "wattageOrCapacity" to item.wattageOrCapacity,
                "unit" to item.unit.label,
                "unitPrice" to item.unitPrice,
                "onHand" to item.onHand,
                "reserved" to item.reserved,
                "reorderThreshold" to item.reorderThreshold,
                "warehouseLocation" to item.warehouseLocation,
                "customValues" to item.customValues,
                "updatedBy" to actor.email,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (item.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).awaitResult()
            } else {
                docRef.update(payload).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustInventoryOnHand(itemId: String, delta: Long, actor: AppUser): Result<Unit> {
        val path = "$COL_INVENTORY/$itemId"
        return try {
            requireUid()
            requireAdmin(actor)
            val docRef = db.collection(COL_INVENTORY).document(itemId)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) error("Inventory SKU not found")
                val currentOnHand = snap.safeLong("onHand")
                val currentReserved = snap.safeLong("reserved")
                val nextOnHand = currentOnHand + delta
                require(nextOnHand >= 0L) { "Stock cannot be negative" }
                require(nextOnHand >= currentReserved) { "Cannot go below reserved ($currentReserved)" }
                tx.update(
                    docRef,
                    mapOf(
                        "onHand" to nextOnHand,
                        "updatedBy" to actor.email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(itemId: String, actor: AppUser): Result<Unit> {
        val path = "$COL_INVENTORY/$itemId"
        return try {
            requireUid()
            requireAdmin(actor)
            val active = db.collection(COL_ALLOCATIONS)
                .whereEqualTo("inventoryItemId", itemId)
                .whereEqualTo("status", AllocationStatus.RESERVED.label)
                .get().awaitResult()
            require(active.isEmpty) { "Release or fulfill ${active.size()} active reservation(s) first." }
            db.collection(COL_INVENTORY).document(itemId).delete().awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLead(lead: LeadItem, actor: AppUser): Result<Unit> {
        var path = COL_LEADS
        return try {
            requireUid()
            requireAdmin(actor)
            require(lead.customerName.isNotBlank()) { "Customer name is required" }
            require(lead.systemSizeKw >= 0.0) { "System size cannot be negative" }
            require(lead.estimatedValue >= 0.0) { "Value cannot be negative" }

            val docRef = if (lead.id.isBlank()) {
                db.collection(COL_LEADS).document()
            } else {
                db.collection(COL_LEADS).document(lead.id)
            }
            path = docRef.path

            val payload = hashMapOf<String, Any>(
                "customerName" to lead.customerName,
                "propertyType" to lead.propertyType.label,
                "email" to lead.email,
                "phone" to lead.phone,
                "address" to lead.address,
                "systemSizeKw" to lead.systemSizeKw,
                "estimatedValue" to lead.estimatedValue,
                "stage" to lead.stage.label,
                "source" to lead.source.label,
                "assignedTo" to lead.assignedTo,
                "notes" to lead.notes,
                "customValues" to lead.customValues,
                "updatedBy" to actor.email,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lead.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).awaitResult()
            } else {
                docRef.update(payload).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLeadStage(leadId: String, stage: LeadStage, actor: AppUser): Result<Unit> {
        val path = "$COL_LEADS/$leadId"
        return try {
            requireUid()
            requireAdmin(actor)
            db.collection(COL_LEADS).document(leadId).update(
                mapOf(
                    "stage" to stage.label,
                    "updatedBy" to actor.email,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLead(leadId: String, actor: AppUser): Result<Unit> {
        val path = "$COL_LEADS/$leadId"
        return try {
            requireUid()
            requireAdmin(actor)
            db.collection(COL_LEADS).document(leadId).delete().awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createAllocation(
        leadId: String,
        inventoryItemId: String,
        quantity: Long,
        customValues: Map<String, String>,
        actor: AppUser
    ): Result<Unit> {
        val allocRef = db.collection(COL_ALLOCATIONS).document()
        return try {
            requireUid()
            requireAdmin(actor)
            require(quantity > 0L) { "Quantity must be greater than zero" }
            val leadRef = db.collection(COL_LEADS).document(leadId)
            val itemRef = db.collection(COL_INVENTORY).document(inventoryItemId)

            db.runTransaction { tx ->
                val leadSnap = tx.get(leadRef)
                val itemSnap = tx.get(itemRef)
                if (!leadSnap.exists()) error("Lead not found")
                if (!itemSnap.exists()) error("Inventory SKU not found")

                val onHand = itemSnap.safeLong("onHand")
                val reserved = itemSnap.safeLong("reserved")
                val available = onHand - reserved
                val sku = itemSnap.getString("sku").orEmpty()
                val itemName = itemSnap.getString("name").orEmpty()
                val leadName = leadSnap.getString("customerName").orEmpty()

                require(quantity <= available) { "Only $available available for $sku" }

                tx.update(
                    itemRef,
                    mapOf(
                        "reserved" to (reserved + quantity),
                        "updatedBy" to actor.email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    allocRef,
                    mapOf(
                        "leadId" to leadId,
                        "leadName" to leadName,
                        "inventoryItemId" to inventoryItemId,
                        "itemName" to itemName,
                        "sku" to sku,
                        "quantity" to quantity,
                        "status" to AllocationStatus.RESERVED.label,
                        "customValues" to customValues,
                        "updatedBy" to actor.email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, allocRef.path)
            Result.failure(e)
        }
    }

    suspend fun fulfillAllocation(allocationId: String, actor: AppUser): Result<Unit> {
        val allocRef = db.collection(COL_ALLOCATIONS).document(allocationId)
        return try {
            requireUid()
            requireAdmin(actor)
            db.runTransaction { tx ->
                val allocSnap = tx.get(allocRef)
                if (!allocSnap.exists()) error("Allocation not found")
                val status = allocSnap.getString("status").orEmpty()
                require(status == AllocationStatus.RESERVED.label) { "Allocation is not Reserved" }
                val itemId = allocSnap.getString("inventoryItemId").orEmpty()
                val qty = allocSnap.safeLong("quantity")
                val itemRef = db.collection(COL_INVENTORY).document(itemId)
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists()) error("Inventory SKU not found")

                val onHand = itemSnap.safeLong("onHand")
                val reserved = itemSnap.safeLong("reserved")
                val nextOnHand = (onHand - qty).coerceAtLeast(0L)
                val nextReserved = (reserved - qty).coerceAtLeast(0L)
                require(nextReserved <= nextOnHand) { "Invalid stock state" }

                tx.update(
                    itemRef,
                    mapOf(
                        "onHand" to nextOnHand,
                        "reserved" to nextReserved,
                        "updatedBy" to actor.email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    allocRef,
                    mapOf(
                        "status" to AllocationStatus.FULFILLED.label,
                        "updatedBy" to actor.email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, allocRef.path)
            Result.failure(e)
        }
    }

    suspend fun releaseAllocation(allocationId: String, actor: AppUser): Result<Unit> {
        val allocRef = db.collection(COL_ALLOCATIONS).document(allocationId)
        return try {
            requireUid()
            requireAdmin(actor)
            db.runTransaction { tx ->
                val allocSnap = tx.get(allocRef)
                if (!allocSnap.exists()) error("Allocation not found")
                val status = allocSnap.getString("status").orEmpty()
                require(status == AllocationStatus.RESERVED.label) { "Allocation is not Reserved" }
                val itemId = allocSnap.getString("inventoryItemId").orEmpty()
                val qty = allocSnap.safeLong("quantity")
                val itemRef = db.collection(COL_INVENTORY).document(itemId)
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists()) error("Inventory SKU not found")

                val reserved = itemSnap.safeLong("reserved")
                val nextReserved = (reserved - qty).coerceAtLeast(0L)

                tx.update(
                    itemRef,
                    mapOf(
                        "reserved" to nextReserved,
                        "updatedBy" to actor.email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    allocRef,
                    mapOf(
                        "status" to AllocationStatus.RELEASED.label,
                        "updatedBy" to actor.email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, allocRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomField(field: CustomFieldDefinition, actor: AppUser): Result<Unit> {
        var path = COL_CUSTOM_FIELDS
        return try {
            requireUid()
            requireAdmin(actor)
            require(field.label.isNotBlank()) { "Field label is required" }
            require(field.fieldKey.isNotBlank()) { "Field key is required" }

            val docRef = if (field.id.isBlank()) {
                db.collection(COL_CUSTOM_FIELDS).document()
            } else {
                db.collection(COL_CUSTOM_FIELDS).document(field.id)
            }
            path = docRef.path

            val payload = hashMapOf<String, Any>(
                "targetEntity" to field.targetEntity.storageKey,
                "fieldKey" to field.fieldKey,
                "label" to field.label,
                "fieldType" to field.fieldType.storageKey,
                "options" to field.options,
                "required" to field.required,
                "createdBy" to actor.email,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (field.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).awaitResult()
            } else {
                docRef.update(payload).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomField(fieldId: String, actor: AppUser): Result<Unit> {
        val path = "$COL_CUSTOM_FIELDS/$fieldId"
        return try {
            requireUid()
            requireAdmin(actor)
            db.collection(COL_CUSTOM_FIELDS).document(fieldId).delete().awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(actor: AppUser): Result<Unit> = try {
        requireUid()
        requireAdmin(actor)
        val invExisting = db.collection(COL_INVENTORY).limit(1).get().awaitResult()
        val leadsExisting = db.collection(COL_LEADS).limit(1).get().awaitResult()
        require(invExisting.isEmpty && leadsExisting.isEmpty) { "Catalog already contains records" }

        val now = System.currentTimeMillis()
        val batch = db.batch()

        StarterCatalog.buildCustomFields(actor.email, now).forEach { cf ->
            batch.set(
                db.collection(COL_CUSTOM_FIELDS).document(cf.id),
                mapOf(
                    "targetEntity" to cf.targetEntity.storageKey,
                    "fieldKey" to cf.fieldKey,
                    "label" to cf.label,
                    "fieldType" to cf.fieldType.storageKey,
                    "options" to cf.options,
                    "required" to cf.required,
                    "createdBy" to actor.email,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        StarterCatalog.buildInventory(actor.email, now).forEach { item ->
            batch.set(
                db.collection(COL_INVENTORY).document(item.id),
                mapOf(
                    "sku" to item.sku,
                    "name" to item.name,
                    "category" to item.category.label,
                    "manufacturer" to item.manufacturer,
                    "wattageOrCapacity" to item.wattageOrCapacity,
                    "unit" to item.unit.label,
                    "unitPrice" to item.unitPrice,
                    "onHand" to item.onHand,
                    "reserved" to item.reserved,
                    "reorderThreshold" to item.reorderThreshold,
                    "warehouseLocation" to item.warehouseLocation,
                    "customValues" to item.customValues,
                    "updatedBy" to actor.email,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        StarterCatalog.buildLeads(actor.email, now).forEach { lead ->
            batch.set(
                db.collection(COL_LEADS).document(lead.id),
                mapOf(
                    "customerName" to lead.customerName,
                    "propertyType" to lead.propertyType.label,
                    "email" to lead.email,
                    "phone" to lead.phone,
                    "address" to lead.address,
                    "systemSizeKw" to lead.systemSizeKw,
                    "estimatedValue" to lead.estimatedValue,
                    "stage" to lead.stage.label,
                    "source" to lead.source.label,
                    "assignedTo" to lead.assignedTo,
                    "notes" to lead.notes,
                    "customValues" to lead.customValues,
                    "updatedBy" to actor.email,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        StarterCatalog.buildAllocations(actor.email, now).forEach { alloc ->
            batch.set(
                db.collection(COL_ALLOCATIONS).document(alloc.id),
                mapOf(
                    "leadId" to alloc.leadId,
                    "leadName" to alloc.leadName,
                    "inventoryItemId" to alloc.inventoryItemId,
                    "itemName" to alloc.itemName,
                    "sku" to alloc.sku,
                    "quantity" to alloc.quantity,
                    "status" to alloc.status.label,
                    "customValues" to alloc.customValues,
                    "updatedBy" to actor.email,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit().awaitResult()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "starterCatalogBatch")
        Result.failure(e)
    }

    private fun requireAdmin(actor: AppUser) {
        if (!actor.isAdmin) {
            throw SecurityException("Admin permission required.")
        }
    }
}
