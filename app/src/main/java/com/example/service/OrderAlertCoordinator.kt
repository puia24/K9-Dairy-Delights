package com.example.service

import android.content.Context
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.util.NotificationHelper

object OrderAlertCoordinator {

    private val lock = Any()

    /**
     * Synchronized handler shared between foreground ViewModel, background ForegroundService,
     * and Doze SyncReceiver so every newly arriving order fires a notification at most once,
     * even if the app was closed or asleep when the customer submitted the order.
     */
    fun processTeamOrders(context: Context, incoming: List<OrderEntity>): List<OrderEntity> {
        val appContext = context.applicationContext
        synchronized(lock) {
            val knownIds = OrderAlertPreferences.getKnownTeamOrderIds(appContext)
            val knownCancelledIds = OrderAlertPreferences.getKnownCancelledTeamOrderIds(appContext)
            if (!OrderAlertPreferences.isTeamBaselineReady(appContext)) {
                knownIds.addAll(incoming.map { it.orderId })
                knownCancelledIds.addAll(
                    incoming
                        .filter { OrderStatus.fromString(it.orderStatus) == OrderStatus.CANCELLED }
                        .map { it.orderId }
                )
                OrderAlertPreferences.saveKnownTeamOrderIds(appContext, knownIds)
                OrderAlertPreferences.saveKnownCancelledTeamOrderIds(appContext, knownCancelledIds)
                OrderAlertPreferences.setTeamBaselineReady(appContext, true)
                return emptyList()
            }

            val newlyAlerted = mutableListOf<OrderEntity>()
            var changed = false
            var cancelledChanged = false
            incoming.forEach { order ->
                val status = OrderStatus.fromString(order.orderStatus)
                if (knownIds.add(order.orderId)) {
                    changed = true
                    if (status == OrderStatus.NEW) {
                        NotificationHelper.notifyNewOrder(appContext, order)
                        if (PaymentMethod.fromString(order.paymentMethod) == PaymentMethod.UPI) {
                            NotificationHelper.notifyUpiPaymentSubmitted(appContext, order)
                        }
                        newlyAlerted.add(order)
                    }
                }
                if (status == OrderStatus.CANCELLED && knownCancelledIds.add(order.orderId)) {
                    cancelledChanged = true
                    NotificationHelper.notifyOrderCancelledByCustomer(appContext, order)
                }
            }

            if (changed) {
                OrderAlertPreferences.saveKnownTeamOrderIds(appContext, knownIds)
            }
            if (cancelledChanged) {
                OrderAlertPreferences.saveKnownCancelledTeamOrderIds(appContext, knownCancelledIds)
            }
            return newlyAlerted
        }
    }

    fun markTeamOrderKnown(context: Context, orderId: String) {
        if (orderId.isBlank()) return
        val appContext = context.applicationContext
        synchronized(lock) {
            val knownIds = OrderAlertPreferences.getKnownTeamOrderIds(appContext)
            if (knownIds.add(orderId)) {
                OrderAlertPreferences.saveKnownTeamOrderIds(appContext, knownIds)
            }
            if (!OrderAlertPreferences.isTeamBaselineReady(appContext)) {
                OrderAlertPreferences.setTeamBaselineReady(appContext, true)
            }
        }
    }

    /**
     * Synchronized handler for customer order updates so shopkeepers receive instant alerts
     * when Admin/Staff responds with Delivery Time or verifies payment, even while sleeping.
     */
    fun processCustomerOrders(
        context: Context,
        uid: String,
        incoming: List<OrderEntity>
    ): List<OrderEntity> {
        if (uid.isBlank()) return emptyList()
        val appContext = context.applicationContext
        synchronized(lock) {
            val signatures = OrderAlertPreferences.getCustomerOrderSignatures(appContext, uid)
            if (!OrderAlertPreferences.isCustomerBaselineReady(appContext, uid)) {
                incoming.forEach { order ->
                    signatures[order.orderId] = OrderAlertPreferences.orderUpdateSignature(order)
                }
                OrderAlertPreferences.saveCustomerOrderSignatures(appContext, uid, signatures)
                OrderAlertPreferences.setCustomerBaselineReady(appContext, uid, true)
                return emptyList()
            }

            val updatedOrders = mutableListOf<OrderEntity>()
            var changed = false
            incoming.forEach { order ->
                val newSig = OrderAlertPreferences.orderUpdateSignature(order)
                val prevSig = signatures[order.orderId]
                if (prevSig != null && prevSig != newSig) {
                    signatures[order.orderId] = newSig
                    changed = true
                    NotificationHelper.notifyCustomerOrderUpdate(appContext, order)
                    updatedOrders.add(order)
                } else if (prevSig == null) {
                    signatures[order.orderId] = newSig
                    changed = true
                }
            }

            if (changed) {
                OrderAlertPreferences.saveCustomerOrderSignatures(appContext, uid, signatures)
            }
            return updatedOrders
        }
    }

    fun recordPlacedCustomerOrder(context: Context, uid: String, order: OrderEntity) {
        if (uid.isBlank() || order.orderId.isBlank()) return
        val appContext = context.applicationContext
        synchronized(lock) {
            val signatures = OrderAlertPreferences.getCustomerOrderSignatures(appContext, uid)
            signatures[order.orderId] = OrderAlertPreferences.orderUpdateSignature(order)
            OrderAlertPreferences.saveCustomerOrderSignatures(appContext, uid, signatures)
            if (!OrderAlertPreferences.isCustomerBaselineReady(appContext, uid)) {
                OrderAlertPreferences.setCustomerBaselineReady(appContext, uid, true)
            }
        }
    }
}
