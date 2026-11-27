package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

enum class CustomerType(val label: String, val shortLabel: String) {
    RETAIL("Retail Customer", "Retail"),
    WHOLESALE("Shopkeeper / Wholesale", "Wholesale");

    companion object {
        fun fromString(value: String): CustomerType =
            entries.firstOrNull { it.name == value } ?: WHOLESALE
    }
}

enum class PaymentMethod(val displayName: String) {
    UPI("UPI Payment"),
    COD("Cash on Delivery");

    companion object {
        fun fromString(value: String): PaymentMethod =
            entries.firstOrNull { it.name == value } ?: COD
    }
}

enum class PaymentStatus(val displayLabel: String) {
    UPI_VERIFY("UPI - Verify"),
    COD_PENDING("COD - Pending"),
    PAID_CASH("PAID (Cash Collected)"),
    PAID_UPI("PAID (UPI Verified)");

    val isPaid: Boolean
        get() = this == PAID_CASH || this == PAID_UPI

    companion object {
        fun fromString(value: String): PaymentStatus =
            entries.firstOrNull { it.name == value } ?: COD_PENDING
    }
}

enum class StaffRole(val displayName: String) {
    OWNER("Owner (Super Admin)"),
    STAFF("Staff / Delivery");

    companion object {
        fun fromString(value: String): StaffRole =
            entries.firstOrNull { it.name == value } ?: STAFF
    }
}

enum class OrderStatus(val displayLabel: String) {
    NEW("New Order"),
    ACCEPTED("Accepted"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    REJECTED("Declined"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(value: String): OrderStatus =
            entries.firstOrNull { it.name == value } ?: NEW
    }
}

@Keep
@IgnoreExtraProperties
data class OrderItemSnapshot(
    val productId: String = "",
    val name: String = "",
    val quantity: Int = 0,
    val unitPrice: Int = 0,
    val lineTotal: Int = 0,
    val bulkDiscountApplied: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "quantity" to quantity,
        "unitPrice" to unitPrice,
        "lineTotal" to lineTotal,
        "bulkDiscountApplied" to bulkDiscountApplied
    )

    companion object {
        fun fromMap(map: Map<*, *>): OrderItemSnapshot {
            return OrderItemSnapshot(
                productId = map["productId"] as? String ?: "",
                name = map["name"] as? String ?: "",
                quantity = (map["quantity"] as? Number)?.toInt() ?: 0,
                unitPrice = (map["unitPrice"] as? Number)?.toInt() ?: 0,
                lineTotal = (map["lineTotal"] as? Number)?.toInt() ?: 0,
                bulkDiscountApplied = map["bulkDiscountApplied"] as? Boolean ?: false
            )
        }

        fun toJson(items: List<OrderItemSnapshot>): String {
            val array = JSONArray()
            items.forEach { item ->
                val obj = JSONObject().apply {
                    put("productId", item.productId)
                    put("name", item.name)
                    put("quantity", item.quantity)
                    put("unitPrice", item.unitPrice)
                    put("lineTotal", item.lineTotal)
                    put("bulkDiscountApplied", item.bulkDiscountApplied)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun fromJson(json: String): List<OrderItemSnapshot> {
            val result = mutableListOf<OrderItemSnapshot>()
            runCatching {
                val array = JSONArray(json)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    result.add(
                        OrderItemSnapshot(
                            productId = obj.optString("productId"),
                            name = obj.optString("name"),
                            quantity = obj.optInt("quantity"),
                            unitPrice = obj.optInt("unitPrice"),
                            lineTotal = obj.optInt("lineTotal"),
                            bulkDiscountApplied = obj.optBoolean("bulkDiscountApplied", false)
                        )
                    )
                }
            }
            return result
        }
    }
}

data class CustomerProfile(
    val name: String = "",
    val phone: String = "",
    val address: String = ""
)

data class PricedLineItem(
    val productId: String,
    val productName: String,
    val quantity: Int,
    val unitPrice: Int,
    val lineTotal: Int,
    val isBulkDiscountApplied: Boolean,
    val savingsAmount: Int
)

data class ProductEntity(
    val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val retailPrice: Int = 0,
    val wholesalePrice: Int = 0,
    val bulkDiscountPrice: Int = 0,
    val hasBulkDiscount: Boolean = false,
    val inStock: Boolean = true,
    val stockQuantity: Int = 0,
    val imageKey: String = "sweet_dhoi",
    val sortOrder: Int = 0
) {
    val isOrderable: Boolean
        get() = inStock && stockQuantity > 0
}

data class StoreSettingsEntity(
    val id: Int = 1,
    val isStoreOpen: Boolean = true,
    val bulkThreshold: Int = 20,
    val upiId: String = "apuiifanai187@oksbi",
    val whatsappNumber: String = "919774462943",
    val minOrderValue: Int = 0,
    val deliveryFee: Int = 0
)

data class StaffMemberEntity(
    val id: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val pin: String = "",
    val role: String = StaffRole.STAFF.name,
    val inviteHash: String = "",
    val pinInviteHash: String = "",
    val allowedEmail: String = ""
)

data class ShopkeeperEntity(
    val userId: String = "",
    val phoneNumber: String = "",
    val shopName: String = "",
    val contactName: String = "",
    val deliveryAddress: String = "",
    val locality: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val fullAddress: String
        get() = if (locality.isNotBlank()) "$deliveryAddress, $locality" else deliveryAddress
}

data class OrderEntity(
    val orderId: String = "",
    val userId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val customerType: String = CustomerType.WHOLESALE.name,
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val itemsJson: String = "[]",
    val items: List<OrderItemSnapshot> = emptyList(),
    val subtotal: Int = 0,
    val deliveryFee: Int = 0,
    val totalAmount: Int = 0,
    val paymentMethod: String = PaymentMethod.COD.name,
    val upiRefNumber: String = "",
    val upiConfirmedCheck: Boolean = false,
    val paymentStatus: String = PaymentStatus.COD_PENDING.name,
    val confirmedBy: String? = null,
    val confirmedAtMillis: Long? = null,
    val orderStatus: String = OrderStatus.NEW.name,
    val adminResponseNote: String = "",
    val estimatedDelivery: String = "",
    val respondedBy: String? = null,
    val respondedAtMillis: Long? = null,
    val stockRestored: Boolean = false
) {
    val canCustomerCancel: Boolean
        get() {
            val status = OrderStatus.fromString(orderStatus)
            val payStatus = PaymentStatus.fromString(paymentStatus)
            return (status == OrderStatus.NEW || status == OrderStatus.ACCEPTED) && !payStatus.isPaid
        }
}

// Firestore DTO models (1:1 parity with firestore.rules, @Keep & @IgnoreExtraProperties)

@Keep
@IgnoreExtraProperties
data class FirestoreStoreConfig(
    val storeOpen: Boolean = true,
    val bulkThreshold: Long = 20L,
    val upiId: String = "apuiifanai187@oksbi",
    val whatsappNumber: String = "919774462943",
    val minOrderValue: Long = 0L,
    val deliveryFee: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StoreSettingsEntity = StoreSettingsEntity(
        id = 1,
        isStoreOpen = storeOpen,
        bulkThreshold = bulkThreshold.toInt().coerceAtLeast(1),
        upiId = upiId.trim().let {
            if (it.isBlank() || it.equals("k9dairy@okicici", ignoreCase = true)) {
                "apuiifanai187@oksbi"
            } else {
                it
            }
        },
        whatsappNumber = whatsappNumber,
        minOrderValue = minOrderValue.toInt().coerceAtLeast(0),
        deliveryFee = deliveryFee.toInt().coerceAtLeast(0)
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val retailPrice: Long = 0L,
    val wholesalePrice: Long = 0L,
    val bulkDiscountPrice: Long = 0L,
    val hasBulkDiscount: Boolean = false,
    val inStock: Boolean = true,
    val stockQuantity: Long = 0L,
    val imageKey: String = "sweet_dhoi",
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ProductEntity = ProductEntity(
        id = id,
        name = name,
        subtitle = subtitle,
        retailPrice = retailPrice.toInt(),
        wholesalePrice = wholesalePrice.toInt(),
        bulkDiscountPrice = bulkDiscountPrice.toInt(),
        hasBulkDiscount = hasBulkDiscount,
        inStock = inStock,
        stockQuantity = stockQuantity.toInt().coerceAtLeast(0),
        imageKey = imageKey,
        sortOrder = sortOrder.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreShopkeeper(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phoneNumber: String = "",
    val shopName: String = "",
    val contactName: String = "",
    val deliveryAddress: String = "",
    val locality: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ShopkeeperEntity = ShopkeeperEntity(
        userId = userId.ifBlank { id },
        phoneNumber = phoneNumber,
        shopName = shopName,
        contactName = contactName,
        deliveryAddress = deliveryAddress,
        locality = locality,
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreOrder(
    @DocumentId val orderId: String = "",
    val userId: String = "",
    val customerType: String = CustomerType.WHOLESALE.name,
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val totalAmount: Long = 0L,
    val paymentMethod: String = PaymentMethod.COD.name,
    val upiRefNumber: String = "",
    val upiConfirmedCheck: Boolean = false,
    val paymentStatus: String = PaymentStatus.COD_PENDING.name,
    val confirmedBy: String? = null,
    val confirmedAt: Timestamp? = null,
    val orderStatus: String = OrderStatus.NEW.name,
    val adminResponseNote: String = "",
    val estimatedDelivery: String = "",
    val respondedBy: String? = null,
    val respondedAt: Timestamp? = null,
    val stockRestored: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): OrderEntity {
        val parsedItems = items.map { OrderItemSnapshot.fromMap(it) }
        return OrderEntity(
            orderId = orderId,
            userId = userId,
            createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            customerType = CustomerType.fromString(customerType).name,
            customerName = customerName,
            customerPhone = customerPhone,
            deliveryAddress = deliveryAddress,
            itemsJson = OrderItemSnapshot.toJson(parsedItems),
            items = parsedItems,
            subtotal = subtotal.toInt(),
            deliveryFee = deliveryFee.toInt(),
            totalAmount = totalAmount.toInt(),
            paymentMethod = PaymentMethod.fromString(paymentMethod).name,
            upiRefNumber = upiRefNumber,
            upiConfirmedCheck = upiConfirmedCheck,
            paymentStatus = PaymentStatus.fromString(paymentStatus).name,
            confirmedBy = confirmedBy,
            confirmedAtMillis = confirmedAt?.toDate()?.time,
            orderStatus = OrderStatus.fromString(orderStatus).name,
            adminResponseNote = adminResponseNote,
            estimatedDelivery = estimatedDelivery,
            respondedBy = respondedBy,
            respondedAtMillis = respondedAt?.toDate()?.time,
            stockRestored = stockRestored
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreStaffMember(
    @DocumentId val id: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val pin: String = "",
    val role: String = StaffRole.STAFF.name,
    val inviteHash: String = "",
    val pinInviteHash: String = "",
    val allowedEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StaffMemberEntity = StaffMemberEntity(
        id = id,
        name = name,
        phoneNumber = phoneNumber,
        pin = pin,
        role = StaffRole.fromString(role).name,
        inviteHash = inviteHash,
        pinInviteHash = pinInviteHash,
        allowedEmail = allowedEmail
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreTeamInvite(
    @DocumentId val accessKey: String = "",
    val memberId: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val allowedEmail: String = "",
    val role: String = StaffRole.STAFF.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTeamAccess(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val memberId: String = "",
    val accessKey: String = "",
    val name: String = "",
    val role: String = StaffRole.STAFF.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
