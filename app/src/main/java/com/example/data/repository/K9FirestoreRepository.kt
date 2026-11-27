package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CustomerType
import com.example.data.model.FirestoreOrder
import com.example.data.model.FirestoreProduct
import com.example.data.model.FirestoreShopkeeper
import com.example.data.model.FirestoreStaffMember
import com.example.data.model.FirestoreStoreConfig
import com.example.data.model.FirestoreTeamAccess
import com.example.data.model.FirestoreTeamInvite
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.model.ShopkeeperEntity
import com.example.data.model.StaffMemberEntity
import com.example.data.model.StaffRole
import com.example.data.model.StoreSettingsEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class K9FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val seedMutex = Mutex()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before continuing.")
    }

    fun isBootstrappedOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email?.trim()?.equals(BOOTSTRAPPED_OWNER_EMAIL, ignoreCase = true) == true
    }

    fun observeProducts(): Flow<List<ProductEntity>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_PRODUCTS
        emitAll(
            db.collection(COLLECTION_PRODUCTS)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreProduct::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.toDomain()
                        }
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    logIfSignedIn(uid, firestoreError ?: (error as? Exception), OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSettings(): Flow<StoreSettingsEntity> = flow {
        val uid = requireUserId()
        val docRef = db.collection(COLLECTION_STORE_CONFIG).document(DOC_MAIN_CONFIG)
        val path = docRef.path
        emitAll(
            docRef.snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.toObject(
                        FirestoreStoreConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain() ?: StoreSettingsEntity()
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    logIfSignedIn(uid, firestoreError ?: (error as? Exception), OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeShopkeeper(userId: String): Flow<ShopkeeperEntity?> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection(COLLECTION_SHOPKEEPERS).document(userId)
        val path = docRef.path
        emitAll(
            docRef.snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            FirestoreShopkeeper::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    logIfSignedIn(uid, firestoreError ?: (error as? Exception), OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<OrderEntity>> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = COLLECTION_ORDERS
        emitAll(
            db.collection(COLLECTION_ORDERS)
                .whereEqualTo("userId", userId)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreOrder::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.toDomain()
                        }
                        .sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    logIfSignedIn(uid, firestoreError ?: (error as? Exception), OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<OrderEntity>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_ORDERS
        emitAll(
            db.collection(COLLECTION_ORDERS)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreOrder::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.toDomain()
                        }
                        .sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    logIfSignedIn(uid, firestoreError ?: (error as? Exception), OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStaffMembers(): Flow<List<StaffMemberEntity>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_STAFF_MEMBERS
        emitAll(
            db.collection(COLLECTION_STAFF_MEMBERS)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreStaffMember::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.toDomain()
                        }
                        .sortedWith(compareBy({ it.role }, { it.name }))
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    logIfSignedIn(uid, firestoreError ?: (error as? Exception), OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeHasTeamAccess(userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "User ID must not be blank" }
        if (isBootstrappedOwner()) {
            emit(true)
            return@flow
        }
        val docRef = db.collection(COLLECTION_TEAM_ACCESS).document(userId)
        emitAll(
            docRef.snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        false
                    } else {
                        val access = snapshot.toObject(
                            FirestoreTeamAccess::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (access == null || !access.active || access.accessKey.isBlank()) {
                            false
                        } else {
                            val inviteSnap = runCatching {
                                db.collection(COLLECTION_TEAM_INVITES)
                                    .document(access.accessKey)
                                    .get()
                                    .await()
                            }.getOrNull()
                            val invite = inviteSnap?.toObject(
                                FirestoreTeamInvite::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            val valid = invite != null && isInviteValidForCurrentAccount(invite)
                            if (!valid && inviteSnap != null) {
                                runCatching { docRef.delete().await() }
                            }
                            valid
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(false)
                }
        )
    }

    suspend fun ensureSeededIfOwner(): Result<Unit> {
        if (!isBootstrappedOwner()) return Result.success(Unit)
        return seedMutex.withLock {
            try {
                val configRef = db.collection(COLLECTION_STORE_CONFIG).document(DOC_MAIN_CONFIG)
                val configSnap = configRef.get().await()
                if (!configSnap.exists()) {
                    val defaults = StoreSettingsEntity()
                    configRef.set(
                        mapOf(
                            "storeOpen" to defaults.isStoreOpen,
                            "bulkThreshold" to defaults.bulkThreshold,
                            "upiId" to defaults.upiId,
                            "whatsappNumber" to defaults.whatsappNumber,
                            "minOrderValue" to defaults.minOrderValue,
                            "deliveryFee" to defaults.deliveryFee,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val currentUpi = configSnap.getString("upiId").orEmpty().trim()
                    if (currentUpi.isBlank() || currentUpi.equals("k9dairy@okicici", ignoreCase = true)) {
                        configRef.update(
                            mapOf(
                                "upiId" to StoreSettingsEntity().upiId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

                for (product in defaultProducts()) {
                    val prodRef = db.collection(COLLECTION_PRODUCTS).document(product.id)
                    val prodSnap = prodRef.get().await()
                    if (!prodSnap.exists()) {
                        prodRef.set(productToMap(product)).await()
                    }
                }

                val legacyPinKeysToPurge = mutableSetOf(
                    pinAccessKey("1111"),
                    pinAccessKey("2222")
                )

                for (member in defaultStaff()) {
                    val memberRef = db.collection(COLLECTION_STAFF_MEMBERS).document(member.id)
                    val memberSnap = memberRef.get().await()
                    if (!memberSnap.exists()) {
                        memberRef.set(
                            mapOf(
                                "name" to member.name,
                                "phoneNumber" to "",
                                "pin" to member.pin,
                                "role" to member.role,
                                "inviteHash" to "",
                                "pinInviteHash" to "",
                                "allowedEmail" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        val existingMember = memberSnap.toObject(
                            FirestoreStaffMember::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (existingMember != null && existingMember.pinInviteHash.isNotBlank()) {
                            legacyPinKeysToPurge.add(existingMember.pinInviteHash)
                            runCatching {
                                memberRef.update(
                                    mapOf(
                                        "pinInviteHash" to "",
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                }

                // Purge all PIN-only invites and legacy customer team_access claims
                val allStaffSnap = db.collection(COLLECTION_STAFF_MEMBERS).get().await()
                allStaffSnap.documents.forEach { doc ->
                    val staff = doc.toObject(
                        FirestoreStaffMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (staff != null && staff.pinInviteHash.isNotBlank()) {
                        legacyPinKeysToPurge.add(staff.pinInviteHash)
                        runCatching {
                            doc.reference.update(
                                mapOf(
                                    "pinInviteHash" to "",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
                legacyPinKeysToPurge.forEach { legacyKey ->
                    runCatching {
                        db.collection(COLLECTION_TEAM_INVITES).document(legacyKey).delete().await()
                    }
                }
                val ownerUid = auth.currentUser?.uid
                val teamAccessSnap = runCatching {
                    db.collection(COLLECTION_TEAM_ACCESS).get().await()
                }.getOrNull()
                teamAccessSnap?.documents?.forEach { accessDoc ->
                    val access = accessDoc.toObject(
                        FirestoreTeamAccess::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (access != null && accessDoc.id != ownerUid) {
                        val isLegacyPinClaim = access.accessKey in legacyPinKeysToPurge ||
                            access.memberId == "owner_default" ||
                            access.memberId == "staff_default"
                        if (isLegacyPinClaim) {
                            runCatching { accessDoc.reference.delete().await() }
                        }
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, COLLECTION_PRODUCTS)
                Result.failure(e)
            }
        }
    }

    suspend fun loginOrSaveShopkeeper(shopkeeper: ShopkeeperEntity): Result<ShopkeeperEntity> {
        var docPath = COLLECTION_SHOPKEEPERS
        return try {
            val uid = requireUserId()
            val normalizedPhone = normalizePhoneForRule(shopkeeper.phoneNumber)
            require(normalizedPhone.length in 10..15) {
                "Please enter a valid 10-digit mobile number."
            }
            val cleanShopName = shopkeeper.shopName.trim().take(100)
            val cleanContactName = shopkeeper.contactName.trim().take(80)
            val cleanAddress = shopkeeper.deliveryAddress.trim().take(240)
            val cleanLocality = shopkeeper.locality.trim().take(100)
            require(cleanShopName.isNotEmpty() && cleanAddress.isNotEmpty()) {
                "Shop Name and Delivery Address are required."
            }

            val docRef = db.collection(COLLECTION_SHOPKEEPERS).document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "phoneNumber" to normalizedPhone,
                        "shopName" to cleanShopName,
                        "contactName" to cleanContactName,
                        "deliveryAddress" to cleanAddress,
                        "locality" to cleanLocality,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "phoneNumber" to normalizedPhone,
                        "shopName" to cleanShopName,
                        "contactName" to cleanContactName,
                        "deliveryAddress" to cleanAddress,
                        "locality" to cleanLocality,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                shopkeeper.copy(
                    userId = uid,
                    phoneNumber = normalizedPhone,
                    shopName = cleanShopName,
                    contactName = cleanContactName,
                    deliveryAddress = cleanAddress,
                    locality = cleanLocality,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun placeOrderTransaction(
        order: OrderEntity,
        items: List<OrderItemSnapshot>
    ): Result<OrderEntity> {
        var docPath = COLLECTION_ORDERS
        return try {
            val uid = requireUserId()
            require(order.orderId.isNotBlank() && isValidDocId(order.orderId)) {
                "Invalid Order ID"
            }
            require(items.isNotEmpty() && items.size <= 20) {
                "Order must contain between 1 and 20 items."
            }
            val cleanName = order.customerName.trim().take(100)
            val cleanPhone = order.customerPhone.trim().take(20)
            val cleanAddress = order.deliveryAddress.trim().take(300)
            val cleanUpiRef = order.upiRefNumber.trim().take(100)
            require(cleanName.isNotEmpty()) { "Shop name is required." }
            require(cleanPhone.length in 7..20) { "Please enter a valid phone number." }
            require(cleanAddress.isNotEmpty()) { "Delivery address is required." }

            val orderRef = db.collection(COLLECTION_ORDERS).document(order.orderId)
            docPath = orderRef.path
            val itemMaps = items.map { it.toMap() }
            val safeCustomerType = CustomerType.fromString(order.customerType).name
            val safePaymentMethod = PaymentMethod.fromString(order.paymentMethod).name
            val safePaymentStatus = if (safePaymentMethod == PaymentMethod.UPI.name) {
                PaymentStatus.UPI_VERIFY.name
            } else {
                PaymentStatus.COD_PENDING.name
            }

            db.runTransaction { transaction ->
                // Read all product documents before performing any writes
                val productUpdates = mutableListOf<Triple<String, Int, Boolean>>()
                for (item in items) {
                    val prodRef = db.collection(COLLECTION_PRODUCTS).document(item.productId)
                    val prodSnap = transaction.get(prodRef)
                    if (prodSnap.exists()) {
                        val currentQty = (prodSnap.get("stockQuantity") as? Number)?.toInt() ?: 0
                        val currentInStock = prodSnap.getBoolean("inStock") ?: true
                        val remaining = (currentQty - item.quantity).coerceAtLeast(0)
                        val newInStock = if (remaining == 0) false else currentInStock
                        productUpdates.add(Triple(item.productId, remaining, newInStock))
                    }
                }

                val orderPayload = mapOf(
                    "userId" to uid,
                    "customerType" to safeCustomerType,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "items" to itemMaps,
                    "subtotal" to order.subtotal.coerceAtLeast(0),
                    "deliveryFee" to order.deliveryFee.coerceAtLeast(0),
                    "totalAmount" to order.totalAmount.coerceAtLeast(0),
                    "paymentMethod" to safePaymentMethod,
                    "upiRefNumber" to cleanUpiRef,
                    "upiConfirmedCheck" to order.upiConfirmedCheck,
                    "paymentStatus" to safePaymentStatus,
                    "orderStatus" to OrderStatus.NEW.name,
                    "adminResponseNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.set(orderRef, orderPayload)

                for ((productId, remaining, newInStock) in productUpdates) {
                    val prodRef = db.collection(COLLECTION_PRODUCTS).document(productId)
                    transaction.update(
                        prodRef,
                        mapOf(
                            "stockQuantity" to remaining,
                            "inStock" to newInStock,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(
                order.copy(
                    userId = uid,
                    customerType = safeCustomerType,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    deliveryAddress = cleanAddress,
                    upiRefNumber = cleanUpiRef,
                    paymentStatus = safePaymentStatus,
                    items = items,
                    itemsJson = OrderItemSnapshot.toJson(items)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun authenticateByPin(pin: String): Result<StaffMemberEntity?> {
        val cleanPin = pin.trim()
        if (cleanPin.length !in 4..6 || !cleanPin.all { it.isDigit() }) {
            return Result.success(null)
        }
        var docPath = COLLECTION_STAFF_MEMBERS
        return try {
            val uid = requireUserId()
            if (isBootstrappedOwner()) {
                val seedResult = ensureSeededIfOwner()
                if (seedResult.isFailure) {
                    val seedError = seedResult.exceptionOrNull()
                    if (seedError != null) return Result.failure(seedError)
                }
                val staffSnap = db.collection(COLLECTION_STAFF_MEMBERS).get().await()
                val matched = staffSnap.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            FirestoreStaffMember::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    }
                    .firstOrNull { it.pin == cleanPin }

                if (matched != null) {
                    return Result.success(matched)
                }

                if (cleanPin == "1111" && staffSnap.documents.none { it.id == "owner_default" }) {
                    val defaultOwner = defaultStaff().first { it.id == "owner_default" }
                    db.collection(COLLECTION_STAFF_MEMBERS)
                        .document(defaultOwner.id)
                        .set(
                            mapOf(
                                "name" to defaultOwner.name,
                                "phoneNumber" to "",
                                "pin" to defaultOwner.pin,
                                "role" to defaultOwner.role,
                                "inviteHash" to "",
                                "pinInviteHash" to "",
                                "allowedEmail" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                    return Result.success(defaultOwner)
                }
                return Result.success(null)
            }

            // Non-owner accounts can ONLY use Quick PIN if they already hold a verified active team_access grant
            val accessRef = db.collection(COLLECTION_TEAM_ACCESS).document(uid)
            docPath = accessRef.path
            val accessSnap = accessRef.get().await()
            val access = if (accessSnap.exists()) {
                accessSnap.toObject(
                    FirestoreTeamAccess::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            if (access == null || !access.active || access.accessKey.isBlank()) {
                return Result.failure(
                    IllegalStateException("Admin PIN is disabled on customer accounts. Team members must use Mobile No. & PIN.")
                )
            }

            val inviteRef = db.collection(COLLECTION_TEAM_INVITES).document(access.accessKey)
            docPath = inviteRef.path
            val inviteSnap = inviteRef.get().await()
            val invite = if (inviteSnap.exists()) {
                inviteSnap.toObject(
                    FirestoreTeamInvite::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            if (invite == null || !isInviteValidForCurrentAccount(invite)) {
                runCatching { accessRef.delete().await() }
                return Result.failure(
                    IllegalStateException("Customer accounts cannot access Admin with a PIN.")
                )
            }

            val expectedKey = phonePinAccessKey(invite.phoneNumber, cleanPin)
            if (expectedKey != access.accessKey) {
                return Result.success(null)
            }

            Result.success(
                StaffMemberEntity(
                    id = invite.memberId,
                    name = invite.name,
                    phoneNumber = invite.phoneNumber,
                    pin = "",
                    role = StaffRole.fromString(invite.role).name,
                    allowedEmail = invite.allowedEmail
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun authenticateByPhoneAndPin(
        phoneNumber: String,
        pin: String
    ): Result<StaffMemberEntity?> {
        val normalizedPhone = normalizeStaffPhone(phoneNumber)
        val cleanPin = pin.trim()
        if (normalizedPhone.length != 10 || cleanPin.length !in 4..6 || !cleanPin.all { it.isDigit() }) {
            return Result.success(null)
        }
        val accessKey = phonePinAccessKey(normalizedPhone, cleanPin)
        var docPath = "$COLLECTION_TEAM_INVITES/$accessKey"
        return try {
            val uid = requireUserId()
            if (isBootstrappedOwner()) {
                ensureSeededIfOwner()
            }

            val inviteSnap = db.collection(COLLECTION_TEAM_INVITES)
                .document(accessKey)
                .get()
                .await()

            val resolvedInvite = if (inviteSnap.exists()) {
                inviteSnap.toObject(
                    FirestoreTeamInvite::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            if (resolvedInvite == null || !resolvedInvite.active || resolvedInvite.phoneNumber.length < 10) {
                return Result.success(null)
            }

            val currentEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            if (resolvedInvite.allowedEmail.isNotBlank()) {
                if (currentEmail.isBlank() || currentEmail != resolvedInvite.allowedEmail.trim().lowercase()) {
                    return Result.failure(
                        IllegalStateException("This team access is restricted to ${resolvedInvite.allowedEmail}.")
                    )
                }
            } else if (!isBootstrappedOwner()) {
                val shopSnap = db.collection(COLLECTION_SHOPKEEPERS).document(uid).get().await()
                if (shopSnap.exists()) {
                    return Result.failure(
                        IllegalStateException(
                            "Customer shop accounts cannot sign in to Admin. Ask Owner to authorize your Google email or use a separate team account."
                        )
                    )
                }
            }

            val accessRef = db.collection(COLLECTION_TEAM_ACCESS).document(uid)
            docPath = accessRef.path
            val existingAccess = accessRef.get().await()
            if (!existingAccess.exists()) {
                accessRef.set(
                    mapOf(
                        "userId" to uid,
                        "memberId" to resolvedInvite.memberId,
                        "accessKey" to accessKey,
                        "name" to resolvedInvite.name,
                        "role" to resolvedInvite.role,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                accessRef.update(
                    mapOf(
                        "memberId" to resolvedInvite.memberId,
                        "accessKey" to accessKey,
                        "name" to resolvedInvite.name,
                        "role" to resolvedInvite.role,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                StaffMemberEntity(
                    id = resolvedInvite.memberId,
                    name = resolvedInvite.name,
                    phoneNumber = resolvedInvite.phoneNumber,
                    pin = "",
                    role = StaffRole.fromString(resolvedInvite.role).name,
                    allowedEmail = resolvedInvite.allowedEmail
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    private fun isInviteValidForCurrentAccount(invite: FirestoreTeamInvite): Boolean {
        if (!invite.active) return false
        val currentEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
        return if (invite.allowedEmail.isNotBlank()) {
            currentEmail.isNotBlank() && currentEmail == invite.allowedEmail.trim().lowercase()
        } else {
            invite.phoneNumber.trim().length >= 10
        }
    }

    suspend fun respondToOrder(
        orderId: String,
        orderStatus: OrderStatus,
        responseNote: String,
        estimatedDelivery: String,
        respondedBy: String
    ): Result<Unit> {
        var docPath = COLLECTION_ORDERS
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            val docRef = db.collection(COLLECTION_ORDERS).document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "orderStatus" to orderStatus.name,
                    "adminResponseNote" to responseNote.trim().take(300),
                    "estimatedDelivery" to estimatedDelivery.trim().take(100),
                    "respondedBy" to respondedBy.trim().take(100),
                    "respondedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelCustomerOrder(orderId: String, reason: String): Result<String> {
        var docPath = COLLECTION_ORDERS
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            val trimmedReason = reason.trim().take(260)
            val cleanNote = if (trimmedReason.isBlank()) {
                "Cancelled by customer"
            } else {
                "Cancelled by customer: $trimmedReason"
            }.take(300)

            val docRef = db.collection(COLLECTION_ORDERS).document(orderId)
            docPath = docRef.path
            db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Order not found.")
                }
                val ownerUid = snap.getString("userId").orEmpty()
                if (ownerUid != uid) {
                    throw IllegalStateException("You can only cancel your own orders.")
                }
                val currentStatus = OrderStatus.fromString(snap.getString("orderStatus").orEmpty())
                val currentPayStatus = PaymentStatus.fromString(snap.getString("paymentStatus").orEmpty())
                if (currentStatus != OrderStatus.NEW && currentStatus != OrderStatus.ACCEPTED) {
                    throw IllegalStateException(
                        "Cannot cancel order because it is already ${currentStatus.displayLabel}."
                    )
                }
                if (currentPayStatus.isPaid) {
                    throw IllegalStateException("Paid orders cannot be self-cancelled. Please contact the store.")
                }

                transaction.update(
                    docRef,
                    mapOf(
                        "orderStatus" to OrderStatus.CANCELLED.name,
                        "adminResponseNote" to cleanNote,
                        "estimatedDelivery" to "",
                        "respondedBy" to "Customer",
                        "respondedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(cleanNote)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restoreCancelledOrderStock(order: OrderEntity): Result<Unit> {
        var docPath = COLLECTION_ORDERS
        return try {
            requireUserId()
            require(order.orderId.isNotBlank()) { "Order ID is required" }
            val items = if (order.items.isNotEmpty()) {
                order.items
            } else {
                OrderItemSnapshot.fromJson(order.itemsJson)
            }
            val orderRef = db.collection(COLLECTION_ORDERS).document(order.orderId)
            docPath = orderRef.path
            db.runTransaction { transaction ->
                val orderSnap = transaction.get(orderRef)
                if (!orderSnap.exists()) {
                    throw IllegalStateException("Order not found.")
                }
                val currentStatus = OrderStatus.fromString(orderSnap.getString("orderStatus").orEmpty())
                if (currentStatus != OrderStatus.CANCELLED) {
                    throw IllegalStateException("Only cancelled orders can restore stock.")
                }
                val alreadyRestored = orderSnap.getBoolean("stockRestored") ?: false
                if (alreadyRestored) {
                    throw IllegalStateException("Stock for this order was already restored.")
                }

                // Read all product docs before performing writes
                val productUpdates = mutableListOf<Triple<String, Int, Boolean>>()
                for (item in items) {
                    if (item.productId.isBlank() || item.quantity <= 0) continue
                    val prodRef = db.collection(COLLECTION_PRODUCTS).document(item.productId)
                    val prodSnap = transaction.get(prodRef)
                    if (prodSnap.exists()) {
                        val currentQty = (prodSnap.get("stockQuantity") as? Number)?.toInt() ?: 0
                        val restoredQty = (currentQty + item.quantity).coerceIn(0, 100000)
                        productUpdates.add(Triple(item.productId, restoredQty, restoredQty > 0))
                    }
                }

                for ((productId, restoredQty, newInStock) in productUpdates) {
                    val prodRef = db.collection(COLLECTION_PRODUCTS).document(productId)
                    transaction.update(
                        prodRef,
                        mapOf(
                            "stockQuantity" to restoredQty,
                            "inStock" to newInStock,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.update(
                    orderRef,
                    mapOf(
                        "stockRestored" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markOrderPaid(
        orderId: String,
        status: PaymentStatus,
        confirmedBy: String
    ): Result<Unit> {
        var docPath = COLLECTION_ORDERS
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            val docRef = db.collection(COLLECTION_ORDERS).document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "paymentStatus" to status.name,
                    "confirmedBy" to confirmedBy.trim().take(100),
                    "confirmedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        var docPath = COLLECTION_ORDERS
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required" }
            val docRef = db.collection(COLLECTION_ORDERS).document(orderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(product: ProductEntity): Result<Unit> {
        var docPath = COLLECTION_PRODUCTS
        return try {
            requireUserId()
            require(product.id.isNotBlank() && isValidDocId(product.id)) { "Invalid product ID" }
            val docRef = db.collection(COLLECTION_PRODUCTS).document(product.id)
            docPath = docRef.path
            val safeStock = product.stockQuantity.coerceIn(0, 100000)
            val safeWholesale = product.wholesalePrice.coerceIn(0, 10000)
            val safeBulk = product.bulkDiscountPrice.coerceIn(0, 10000)
            docRef.update(
                mapOf(
                    "name" to product.name.trim().take(60).ifBlank { "Item" },
                    "subtitle" to product.subtitle.trim().take(140),
                    "retailPrice" to safeWholesale,
                    "wholesalePrice" to safeWholesale,
                    "bulkDiscountPrice" to safeBulk,
                    "hasBulkDiscount" to product.hasBulkDiscount,
                    "inStock" to (product.inStock && safeStock > 0),
                    "stockQuantity" to safeStock,
                    "imageKey" to product.imageKey,
                    "sortOrder" to product.sortOrder.coerceIn(0, 100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(settings: StoreSettingsEntity): Result<Unit> {
        val docRef = db.collection(COLLECTION_STORE_CONFIG).document(DOC_MAIN_CONFIG)
        return try {
            requireUserId()
            val payload = mapOf(
                "storeOpen" to settings.isStoreOpen,
                "bulkThreshold" to settings.bulkThreshold.coerceIn(1, 1000),
                "upiId" to settings.upiId.trim().take(100).ifBlank { "apuiifanai187@oksbi" },
                "whatsappNumber" to settings.whatsappNumber.filter { it.isDigit() }.take(20),
                "minOrderValue" to settings.minOrderValue.coerceIn(0, 100000),
                "deliveryFee" to settings.deliveryFee.coerceIn(0, 10000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffMember(
        staff: StaffMemberEntity,
        currentRoster: List<StaffMemberEntity>
    ): Result<Unit> {
        var docPath = COLLECTION_STAFF_MEMBERS
        return try {
            requireUserId()
            val trimmedName = staff.name.trim().take(60)
            if (trimmedName.isBlank()) {
                return Result.failure(IllegalArgumentException("Please enter a name."))
            }
            val normalizedPhone = normalizeStaffPhone(staff.phoneNumber)
            if (staff.id.isBlank() && normalizedPhone.length != 10) {
                return Result.failure(IllegalArgumentException("Please enter a valid 10-digit mobile number."))
            }
            if (normalizedPhone.isNotEmpty() && normalizedPhone.length != 10) {
                return Result.failure(IllegalArgumentException("Mobile number must be 10 digits."))
            }
            val trimmedPin = staff.pin.trim()
            if (trimmedPin.length !in 4..6 || !trimmedPin.all { it.isDigit() }) {
                return Result.failure(IllegalArgumentException("PIN must be 4–6 digits."))
            }

            if (normalizedPhone.isNotEmpty()) {
                val conflictPhone = currentRoster.firstOrNull {
                    it.phoneNumber == normalizedPhone && it.id != staff.id
                }
                if (conflictPhone != null) {
                    return Result.failure(
                        IllegalArgumentException("Mobile number is already assigned to ${conflictPhone.name}.")
                    )
                }
            }
            val conflictPin = currentRoster.firstOrNull {
                it.pin == trimmedPin && it.id != staff.id
            }
            if (conflictPin != null) {
                return Result.failure(
                    IllegalArgumentException("This PIN is already assigned to ${conflictPin.name}.")
                )
            }

            val roleName = StaffRole.fromString(staff.role).name
            val cleanAllowedEmail = staff.allowedEmail.trim().lowercase()
            val inviteHash = if (normalizedPhone.isNotEmpty()) {
                phonePinAccessKey(normalizedPhone, trimmedPin)
            } else {
                ""
            }
            val pinInviteHash = ""

            val docRef = if (staff.id.isBlank()) {
                db.collection(COLLECTION_STAFF_MEMBERS).document()
            } else {
                db.collection(COLLECTION_STAFF_MEMBERS).document(staff.id)
            }
            docPath = docRef.path

            val previousMember = currentRoster.firstOrNull { it.id == staff.id }

            if (staff.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "name" to trimmedName,
                        "phoneNumber" to normalizedPhone,
                        "pin" to trimmedPin,
                        "role" to roleName,
                        "inviteHash" to inviteHash,
                        "pinInviteHash" to pinInviteHash,
                        "allowedEmail" to cleanAllowedEmail,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to trimmedName,
                        "phoneNumber" to normalizedPhone,
                        "pin" to trimmedPin,
                        "role" to roleName,
                        "inviteHash" to inviteHash,
                        "pinInviteHash" to pinInviteHash,
                        "allowedEmail" to cleanAllowedEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Remove stale invite tickets if phone, PIN, or legacy PIN-only key existed
            if (previousMember != null) {
                if (previousMember.inviteHash.isNotBlank() && previousMember.inviteHash != inviteHash) {
                    runCatching {
                        db.collection(COLLECTION_TEAM_INVITES).document(previousMember.inviteHash).delete().await()
                    }
                }
                if (previousMember.pinInviteHash.isNotBlank()) {
                    runCatching {
                        db.collection(COLLECTION_TEAM_INVITES).document(previousMember.pinInviteHash).delete().await()
                    }
                }
            }

            if (inviteHash.isNotBlank()) {
                upsertTeamInvite(
                    accessKey = inviteHash,
                    memberId = docRef.id,
                    name = trimmedName,
                    phoneNumber = normalizedPhone,
                    allowedEmail = cleanAllowedEmail,
                    role = roleName,
                    active = true
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffMember(
        staff: StaffMemberEntity,
        currentRoster: List<StaffMemberEntity>
    ): Result<Unit> {
        var docPath = COLLECTION_STAFF_MEMBERS
        return try {
            requireUserId()
            val ownerCount = currentRoster.count { it.role == StaffRole.OWNER.name }
            if (staff.role == StaffRole.OWNER.name && ownerCount <= 1) {
                return Result.failure(IllegalStateException("At least one Owner account must remain."))
            }
            if (staff.id.isBlank()) {
                return Result.failure(IllegalArgumentException("Invalid staff ID"))
            }
            val docRef = db.collection(COLLECTION_STAFF_MEMBERS).document(staff.id)
            docPath = docRef.path
            docRef.delete().await()

            if (staff.inviteHash.isNotBlank()) {
                runCatching {
                    db.collection(COLLECTION_TEAM_INVITES).document(staff.inviteHash).delete().await()
                }
            }
            if (staff.pinInviteHash.isNotBlank()) {
                runCatching {
                    db.collection(COLLECTION_TEAM_INVITES).document(staff.pinInviteHash).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun upsertTeamInvite(
        accessKey: String,
        memberId: String,
        name: String,
        phoneNumber: String,
        allowedEmail: String,
        role: String,
        active: Boolean
    ) {
        val ref = db.collection(COLLECTION_TEAM_INVITES).document(accessKey)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "memberId" to memberId,
                    "name" to name,
                    "phoneNumber" to phoneNumber,
                    "allowedEmail" to allowedEmail,
                    "role" to role,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "memberId" to memberId,
                    "name" to name,
                    "phoneNumber" to phoneNumber,
                    "allowedEmail" to allowedEmail,
                    "role" to role,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private fun productToMap(product: ProductEntity): Map<String, Any> = mapOf(
        "name" to product.name,
        "subtitle" to product.subtitle,
        "retailPrice" to product.retailPrice,
        "wholesalePrice" to product.wholesalePrice,
        "bulkDiscountPrice" to product.bulkDiscountPrice,
        "hasBulkDiscount" to product.hasBulkDiscount,
        "inStock" to product.inStock,
        "stockQuantity" to product.stockQuantity,
        "imageKey" to product.imageKey,
        "sortOrder" to product.sortOrder,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private fun logIfSignedIn(
        uid: String,
        exception: Exception?,
        operationType: OperationType,
        path: String
    ) {
        if (exception != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exception, operationType, path)
        }
    }

    private fun isValidDocId(id: String): Boolean {
        return id.length in 1..128 && id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))
    }

    companion object {
        const val BOOTSTRAPPED_OWNER_EMAIL = "puia4mlbb@gmail.com"
        const val COLLECTION_STORE_CONFIG = "store_config"
        const val DOC_MAIN_CONFIG = "main"
        const val COLLECTION_PRODUCTS = "products"
        const val COLLECTION_SHOPKEEPERS = "shopkeepers"
        const val COLLECTION_ORDERS = "orders"
        const val COLLECTION_STAFF_MEMBERS = "staff_members"
        const val COLLECTION_TEAM_INVITES = "team_invites"
        const val COLLECTION_TEAM_ACCESS = "team_access"

        fun normalizeStaffPhone(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return if (digits.length == 12 && digits.startsWith("91")) {
                digits.drop(2)
            } else {
                digits
            }
        }

        fun normalizePhoneForRule(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return if (digits.length == 12 && digits.startsWith("91")) {
                digits.drop(2)
            } else {
                digits
            }
        }

        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(input.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }

        fun pinAccessKey(pin: String): String = sha256Hex("pin_${pin.trim()}")

        fun phonePinAccessKey(phoneNumber: String, pin: String): String =
            sha256Hex("${normalizeStaffPhone(phoneNumber)}_${pin.trim()}")

        fun defaultProducts(): List<ProductEntity> = listOf(
            ProductEntity(
                id = "sweet_dhoi",
                name = "Sweet Dhoi",
                subtitle = "Perfect Sweet Indulgence",
                retailPrice = 18,
                wholesalePrice = 18,
                bulkDiscountPrice = 17,
                hasBulkDiscount = true,
                inStock = true,
                stockQuantity = 60,
                imageKey = "sweet_dhoi",
                sortOrder = 1
            ),
            ProductEntity(
                id = "plain_dhoi",
                name = "Plain Dhoi",
                subtitle = "100% Pure & Fresh Creamy Curd",
                retailPrice = 18,
                wholesalePrice = 18,
                bulkDiscountPrice = 17,
                hasBulkDiscount = true,
                inStock = true,
                stockQuantity = 60,
                imageKey = "plain_dhoi",
                sortOrder = 2
            ),
            ProductEntity(
                id = "rasmalai",
                name = "Rasmalai",
                subtitle = "Pure Sweetness in Every Bite",
                retailPrice = 40,
                wholesalePrice = 40,
                bulkDiscountPrice = 40,
                hasBulkDiscount = false,
                inStock = true,
                stockQuantity = 40,
                imageKey = "rasmalai",
                sortOrder = 3
            )
        )

        fun defaultStaff(): List<StaffMemberEntity> = listOf(
            StaffMemberEntity(
                id = "owner_default",
                name = "Owner",
                phoneNumber = "",
                pin = "1111",
                role = StaffRole.OWNER.name,
                inviteHash = "",
                pinInviteHash = ""
            ),
            StaffMemberEntity(
                id = "staff_default",
                name = "Delivery Staff",
                phoneNumber = "",
                pin = "2222",
                role = StaffRole.STAFF.name,
                inviteHash = "",
                pinInviteHash = ""
            )
        )
    }
}
