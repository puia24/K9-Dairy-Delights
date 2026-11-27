package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FirestoreOrder
import com.example.data.model.FirestoreProduct
import com.example.data.model.FirestoreStoreConfig
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.StoreSettingsEntity
import com.example.service.OrderAlertCoordinator
import com.example.service.OrderAlertPreferences
import com.example.util.UpiPaymentStatus
import com.example.util.UpiQrGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        OrderAlertPreferences.clearTeamMonitor(context)
    }

    @Test
    fun `read app name and firestore database id from resources`() {
        assertEquals("K9 Dairy Delights", context.getString(R.string.app_name))
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue(dbId.isNotBlank())
    }

    @Test
    fun `upi deep link builds clean uri without tr by default and clean p2p uri without am`() {
        assertEquals("apuiifanai187@oksbi", StoreSettingsEntity().upiId)
        assertEquals(
            "apuiifanai187@oksbi",
            FirestoreStoreConfig(upiId = "k9dairy@okicici").toDomain().upiId
        )

        val defaultUri = Uri.parse(
            UpiQrGenerator.buildUpiUri(
                upiId = "apuiifanai187@oksbi",
                amount = 360
            )
        )
        assertEquals("upi", defaultUri.scheme)
        assertEquals("pay", defaultUri.host)
        assertEquals("apuiifanai187@oksbi", defaultUri.getQueryParameter("pa"))
        assertEquals("360.00", defaultUri.getQueryParameter("am"))
        assertEquals("INR", defaultUri.getQueryParameter("cu"))
        assertNull(defaultUri.getQueryParameter("tr"))

        val p2pUri = Uri.parse(UpiQrGenerator.buildCleanP2PUpiUri("apuiifanai187@oksbi"))
        assertEquals("apuiifanai187@oksbi", p2pUri.getQueryParameter("pa"))
        assertNull(p2pUri.getQueryParameter("am"))
        assertNull(p2pUri.getQueryParameter("tr"))

        val result = UpiQrGenerator.parseUpiResponse(
            "txnId=TXN9988&responseCode=00&Status=SUCCESS&txnRef=K9123456&ApprovalRefNo=412345678901"
        )
        assertEquals(UpiPaymentStatus.SUCCESS, result.status)
        assertEquals("412345678901", result.bestReferenceId)

        val failedResult = UpiQrGenerator.parseUpiResponse("Status=FAILURE")
        assertEquals(UpiPaymentStatus.FAILURE, failedResult.status)
    }

    @Test
    fun `firestore dtos map safely to domain entities including estimatedDelivery`() {
        val config = FirestoreStoreConfig(
            storeOpen = true,
            bulkThreshold = 20L,
            upiId = "k9@upi",
            whatsappNumber = "919774462943",
            minOrderValue = 100L,
            deliveryFee = 20L
        ).toDomain()
        assertTrue(config.isStoreOpen)
        assertEquals(20, config.bulkThreshold)
        assertEquals(100, config.minOrderValue)

        val product = FirestoreProduct(
            id = "sweet_dhoi",
            name = "Sweet Dhoi",
            subtitle = "Perfect Sweet Indulgence",
            retailPrice = 18L,
            wholesalePrice = 18L,
            bulkDiscountPrice = 17L,
            hasBulkDiscount = true,
            inStock = true,
            stockQuantity = 50L,
            imageKey = "sweet_dhoi",
            sortOrder = 1L
        ).toDomain()
        assertEquals(18, product.wholesalePrice)
        assertTrue(product.isOrderable)

        val order = FirestoreOrder(
            orderId = "K9-2611-1001",
            userId = "uid-1",
            customerType = "WHOLESALE",
            customerName = "Aizawl Store",
            customerPhone = "9774462943",
            deliveryAddress = "Republic Venglai",
            items = listOf(
                OrderItemSnapshot("sweet_dhoi", "Sweet Dhoi", 10, 18, 180, false).toMap()
            ),
            subtotal = 180L,
            deliveryFee = 0L,
            totalAmount = 180L,
            paymentMethod = PaymentMethod.UPI.name,
            upiRefNumber = "412345678901",
            upiConfirmedCheck = true,
            paymentStatus = PaymentStatus.UPI_VERIFY.name,
            orderStatus = OrderStatus.ACCEPTED.name,
            estimatedDelivery = "In 1 hr (by 11:00 AM)"
        ).toDomain()

        assertEquals("K9-2611-1001", order.orderId)
        assertEquals(180, order.totalAmount)
        assertEquals("In 1 hr (by 11:00 AM)", order.estimatedDelivery)
        assertFalse(order.items.isEmpty())
        assertEquals("Sweet Dhoi", order.items.first().name)
    }

    @Test
    fun `order alert coordinator detects new team orders and customer status updates without duplicates`() {
        val existingOrder = OrderEntity(
            orderId = "K9-2611-1000",
            userId = "cust-1",
            orderStatus = OrderStatus.NEW.name,
            paymentStatus = PaymentStatus.COD_PENDING.name
        )
        // First snapshot sets baseline -> no spam alerts
        assertTrue(OrderAlertCoordinator.processTeamOrders(context, listOf(existingOrder)).isEmpty())

        // Second snapshot introduces a brand new order -> alerted once
        val newOrder = existingOrder.copy(orderId = "K9-2611-1001")
        val firstPass = OrderAlertCoordinator.processTeamOrders(context, listOf(existingOrder, newOrder))
        assertEquals(listOf("K9-2611-1001"), firstPass.map { it.orderId })

        // Duplicate snapshot (e.g. from Doze alarm & service) -> not alerted again
        val secondPass = OrderAlertCoordinator.processTeamOrders(context, listOf(existingOrder, newOrder))
        assertTrue(secondPass.isEmpty())

        // Customer places order -> recorded immediately -> Admin responds -> customer alert fires once
        OrderAlertCoordinator.recordPlacedCustomerOrder(context, "cust-1", newOrder)
        val respondedOrder = newOrder.copy(
            orderStatus = OrderStatus.ACCEPTED.name,
            estimatedDelivery = "In 30 mins",
            adminResponseNote = "Packing now"
        )
        val customerUpdates = OrderAlertCoordinator.processCustomerOrders(
            context,
            "cust-1",
            listOf(respondedOrder)
        )
        assertEquals(listOf("K9-2611-1001"), customerUpdates.map { it.orderId })
        assertTrue(
            OrderAlertCoordinator.processCustomerOrders(context, "cust-1", listOf(respondedOrder)).isEmpty()
        )
    }

    @Test
    fun `default staff has no public pin invite hashes and staff dto preserves allowedEmail`() {
        val defaults = com.example.data.repository.K9FirestoreRepository.defaultStaff()
        assertTrue(defaults.all { it.pinInviteHash.isEmpty() && it.inviteHash.isEmpty() })

        val staff = com.example.data.model.FirestoreStaffMember(
            id = "co_owner_1",
            name = "Co Owner",
            phoneNumber = "9436108888",
            pin = "4455",
            role = "OWNER",
            inviteHash = "abc",
            pinInviteHash = "",
            allowedEmail = "coowner@example.com"
        ).toDomain()
        assertEquals("coowner@example.com", staff.allowedEmail)
        assertEquals("9436108888", staff.phoneNumber)
    }

    @Test
    fun `customer can cancel NEW or ACCEPTED unpaid orders only`() {
        val newCod = OrderEntity(
            orderId = "K9-2711-0001",
            orderStatus = OrderStatus.NEW.name,
            paymentStatus = PaymentStatus.COD_PENDING.name
        )
        assertTrue(newCod.canCustomerCancel)

        val acceptedUpiVerify = newCod.copy(
            orderStatus = OrderStatus.ACCEPTED.name,
            paymentStatus = PaymentStatus.UPI_VERIFY.name
        )
        assertTrue(acceptedUpiVerify.canCustomerCancel)

        val outForDelivery = newCod.copy(orderStatus = OrderStatus.OUT_FOR_DELIVERY.name)
        assertFalse(outForDelivery.canCustomerCancel)

        val delivered = newCod.copy(orderStatus = OrderStatus.DELIVERED.name)
        assertFalse(delivered.canCustomerCancel)

        val cancelled = newCod.copy(orderStatus = OrderStatus.CANCELLED.name)
        assertFalse(cancelled.canCustomerCancel)

        val alreadyPaidUpi = acceptedUpiVerify.copy(paymentStatus = PaymentStatus.PAID_UPI.name)
        assertFalse(alreadyPaidUpi.canCustomerCancel)

        val mapped = FirestoreOrder(
            orderId = "K9-2711-0002",
            orderStatus = "CANCELLED",
            stockRestored = true
        ).toDomain()
        assertEquals(OrderStatus.CANCELLED.name, mapped.orderStatus)
        assertTrue(mapped.stockRestored)
        assertFalse(mapped.canCustomerCancel)
    }

    @Test
    fun `generated store upi qr bitmap decodes back and parses apuiifanai187@oksbi`() {
        val cleanUri = UpiQrGenerator.buildCleanP2PUpiUri("apuiifanai187@oksbi")
        val bitmap = UpiQrGenerator.generateQrBitmap(cleanUri, sizePx = 400)
        val decoded = UpiQrGenerator.decodeQrFromBitmap(bitmap!!)
        assertEquals(cleanUri, decoded)

        val scannedFromUri = UpiQrGenerator.parseScannedUpiQr(decoded)
        assertEquals("apuiifanai187@oksbi", scannedFromUri?.upiId)
        assertEquals("K9 Dairy Delights", scannedFromUri?.payeeName)

        val scannedFromPlainVpa = UpiQrGenerator.parseScannedUpiQr("apuiifanai187@oksbi")
        assertEquals("apuiifanai187@oksbi", scannedFromPlainVpa?.upiId)

        assertNull(UpiQrGenerator.parseScannedUpiQr("https://example.com/not-upi"))
        assertNull(UpiQrGenerator.parseScannedUpiQr("   "))
    }
}
