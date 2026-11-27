package com.example.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.service.OrderSyncReceiver

object NotificationHelper {

    const val CHANNEL_ORDERS = "k9_orders_channel"
    const val CHANNEL_PAYMENTS = "k9_payments_channel"
    const val CHANNEL_CUSTOMER_UPDATES = "k9_customer_updates_channel"
    const val CHANNEL_MONITOR_SERVICE = "k9_monitor_service_channel"
    const val NOTIFICATION_ID_MONITOR = 9009

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ordersChannel = NotificationChannel(
                CHANNEL_ORDERS,
                "New Wholesale Orders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts Admin and Staff when a new shopkeeper order arrives."
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val paymentsChannel = NotificationChannel(
                CHANNEL_PAYMENTS,
                "Payment Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts Admin and Staff on UPI submissions and COD cash collections."
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val customerUpdatesChannel = NotificationChannel(
                CHANNEL_CUSTOMER_UPDATES,
                "Order Status & Delivery Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts for shopkeepers when K9 Admin/Staff responds with delivery time or payment confirmation."
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val monitorChannel = NotificationChannel(
                CHANNEL_MONITOR_SERVICE,
                "Background Order Listener",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Keeps live order & delivery alerts active even when the phone is in sleep mode."
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(ordersChannel)
            manager.createNotificationChannel(paymentsChannel)
            manager.createNotificationChannel(customerUpdatesChannel)
            manager.createNotificationChannel(monitorChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private inline fun withShortWakeLock(context: Context, tagSuffix: String, block: () -> Unit) {
        val wakeLock = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "K9Dairy:$tagSuffix")?.apply {
                setReferenceCounted(false)
                acquire(5_000L)
            }
        }.getOrNull()
        try {
            block()
        } finally {
            runCatching {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            }
        }
    }

    private fun buildAdminPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("k9dairy://order?admin=k9"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildCustomerOrdersPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("k9dairy://order?tab=orders"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildMonitorServiceNotification(
        context: Context,
        isTeamActive: Boolean,
        staffLabel: String
    ): Notification {
        ensureChannels(context)
        val contentIntent = if (isTeamActive) {
            buildAdminPendingIntent(context, 9010)
        } else {
            buildCustomerOrdersPendingIntent(context, 9011)
        }
        val pauseIntent = Intent(context, OrderSyncReceiver::class.java).apply {
            action = OrderSyncReceiver.ACTION_PAUSE_MONITOR
        }
        val pausePendingIntent = PendingIntent.getBroadcast(
            context,
            9012,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTeamActive) {
            "K9 Admin Alerts Active" + if (staffLabel.isNotBlank()) " ($staffLabel)" else ""
        } else {
            "K9 Live Order Updates Active"
        }
        val text = if (isTeamActive) {
            "Ready to alert on new customer orders even in sleep mode."
        } else {
            "Watching for K9 Dairy delivery & order status updates."
        }

        return NotificationCompat.Builder(context, CHANNEL_MONITOR_SERVICE)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentIntent)
            .addAction(0, "Pause Alerts", pausePendingIntent)
            .build()
    }

    fun notifyNewOrder(context: Context, order: OrderEntity) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val items = OrderItemSnapshot.fromJson(order.itemsJson)
        val totalCups = items.sumOf { it.quantity }
        val paymentMethod = PaymentMethod.fromString(order.paymentMethod)
        val itemSummary = items.joinToString(", ") { "${it.name} x${it.quantity}" }

        val title = "New Order ${order.orderId} • ₹${order.totalAmount}"
        val body = "${order.customerName} ($totalCups cups) • ${paymentMethod.displayName}: $itemSummary"

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(buildAdminPendingIntent(context, order.orderId.hashCode()))
            .build()

        withShortWakeLock(context, "NewOrderNotify") {
            runCatching {
                NotificationManagerCompat.from(context)
                    .notify(order.orderId.hashCode(), notification)
            }
        }
    }

    fun notifyOrderCancelledByCustomer(context: Context, order: OrderEntity) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val title = "Order ${order.orderId} Cancelled • ₹${order.totalAmount}"
        val noteText = order.adminResponseNote.ifBlank { "Cancelled by customer." }
        val body = "${order.customerName}: $noteText"

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(buildAdminPendingIntent(context, (order.orderId + "_cancel").hashCode()))
            .build()

        withShortWakeLock(context, "CancelOrderNotify") {
            runCatching {
                NotificationManagerCompat.from(context)
                    .notify((order.orderId + "_cancel").hashCode(), notification)
            }
        }
    }

    fun notifyUpiPaymentSubmitted(context: Context, order: OrderEntity) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val refText = order.upiRefNumber.ifBlank { "Payment confirmed by shopkeeper" }
        val title = "UPI Payment Submitted • ₹${order.totalAmount}"
        val body = "${order.customerName} (${order.orderId}) • Ref: $refText. Tap to verify."

        val notification = NotificationCompat.Builder(context, CHANNEL_PAYMENTS)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(buildAdminPendingIntent(context, (order.orderId + "_upi").hashCode()))
            .build()

        withShortWakeLock(context, "UpiNotify") {
            runCatching {
                NotificationManagerCompat.from(context)
                    .notify((order.orderId + "_upi").hashCode(), notification)
            }
        }
    }

    fun notifyPaymentConfirmed(
        context: Context,
        order: OrderEntity,
        status: PaymentStatus,
        confirmedBy: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val title = "${status.displayLabel} • ₹${order.totalAmount}"
        val body = "Order ${order.orderId} (${order.customerName}) confirmed by $confirmedBy."

        val notification = NotificationCompat.Builder(context, CHANNEL_PAYMENTS)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(buildAdminPendingIntent(context, (order.orderId + "_paid").hashCode()))
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((order.orderId + "_paid").hashCode(), notification)
        }
    }

    fun notifyOrderResponse(
        context: Context,
        order: OrderEntity,
        status: OrderStatus,
        responseNote: String,
        estimatedDelivery: String,
        respondedBy: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val title = "Order ${order.orderId} • ${status.displayLabel}"
        val body = buildString {
            append("Updated by $respondedBy for ${order.customerName}")
            if (estimatedDelivery.isNotBlank()) {
                append(" • Delivery: $estimatedDelivery")
            }
            if (responseNote.isNotBlank()) {
                append(": \"$responseNote\"")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(buildAdminPendingIntent(context, (order.orderId + "_resp").hashCode()))
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((order.orderId + "_resp").hashCode(), notification)
        }
    }

    fun notifyCustomerOrderUpdate(context: Context, order: OrderEntity) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val orderStatus = OrderStatus.fromString(order.orderStatus)
        val paymentStatus = PaymentStatus.fromString(order.paymentStatus)
        val title = "K9 Order ${order.orderId} • ${orderStatus.displayLabel}"
        val body = buildString {
            if (order.estimatedDelivery.isNotBlank()) {
                append("Delivery Time: ${order.estimatedDelivery}")
            }
            if (order.adminResponseNote.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(order.adminResponseNote)
            }
            if (paymentStatus.isPaid) {
                if (isNotEmpty()) append(" • ")
                append(paymentStatus.displayLabel)
            }
            if (isEmpty()) {
                append("Status updated to ${orderStatus.displayLabel} by K9 Dairy Delights.")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_CUSTOMER_UPDATES)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(
                buildCustomerOrdersPendingIntent(context, (order.orderId + "_cust").hashCode())
            )
            .build()

        withShortWakeLock(context, "CustomerOrderNotify") {
            runCatching {
                NotificationManagerCompat.from(context)
                    .notify((order.orderId + "_cust").hashCode(), notification)
            }
        }
    }

    fun sendTestAlert(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS)
            .setSmallIcon(R.drawable.ic_k9_logo)
            .setContentTitle("K9 Alerts Active")
            .setContentText("Admin & Staff will receive instant alerts even when the phone is in sleep mode.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(buildAdminPendingIntent(context, 9001))
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(9001, notification)
            true
        }.getOrDefault(false)
    }
}
