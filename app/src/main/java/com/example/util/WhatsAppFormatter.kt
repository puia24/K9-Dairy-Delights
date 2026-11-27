package com.example.util

import android.net.Uri
import com.example.data.model.CustomerType
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.PaymentMethod
import com.example.data.model.StaffMemberEntity
import com.example.data.model.StaffRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WhatsAppFormatter {

    fun formatOrderMessage(order: OrderEntity): String {
        val items = OrderItemSnapshot.fromJson(order.itemsJson)
        val customerType = CustomerType.fromString(order.customerType)
        val paymentMethod = PaymentMethod.fromString(order.paymentMethod)

        return buildString {
            appendLine("*K9 DAIRY DELIGHTS — NEW ORDER*")
            appendLine("Order ID: *${order.orderId}*")
            appendLine("Customer Type: *${customerType.label}*")
            appendLine()
            appendLine("*Customer Details:*")
            appendLine("Name/Shop: ${order.customerName}")
            appendLine("Phone: ${order.customerPhone}")
            appendLine("Address: ${order.deliveryAddress}")
            appendLine()
            appendLine("*Items Ordered:*")
            items.forEach { item ->
                val bulkNote = if (item.bulkDiscountApplied) " (Bulk Discount)" else ""
                appendLine("• ${item.name} x ${item.quantity} @ ₹${item.unitPrice}/cup$bulkNote = ₹${item.lineTotal}")
            }
            appendLine()
            appendLine("Subtotal: ₹${order.subtotal}")
            if (order.deliveryFee > 0) {
                appendLine("Delivery Fee: ₹${order.deliveryFee}")
            } else {
                appendLine("Delivery Fee: FREE")
            }
            appendLine("*Total Amount: ₹${order.totalAmount}*")
            appendLine()
            appendLine("Payment Mode: *${paymentMethod.displayName}*")
            if (paymentMethod == PaymentMethod.UPI) {
                val ref = order.upiRefNumber.ifBlank { "Payment confirmed by customer" }
                appendLine("UPI Ref / Status: $ref")
            } else {
                appendLine("Note: Cash to be handed over in full upon delivery.")
            }
        }.trim()
    }

    fun buildWhatsAppUrl(whatsappNumber: String, order: OrderEntity): String {
        val cleanPhone = whatsappNumber.filter { it.isDigit() }
        val encodedText = Uri.encode(formatOrderMessage(order))
        return if (cleanPhone.isNotBlank()) {
            "https://wa.me/$cleanPhone?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
    }

    fun buildShopkeeperReplyUrl(
        order: OrderEntity,
        statusLabel: String,
        responseNote: String
    ): String {
        val digits = order.customerPhone.filter { it.isDigit() }
        val formattedPhone = when {
            digits.length == 10 -> "91$digits"
            else -> digits
        }
        val text = buildString {
            appendLine("*K9 DAIRY DELIGHTS — ORDER UPDATE*")
            appendLine("Order ID: *${order.orderId}*")
            appendLine("Shop: ${order.customerName}")
            appendLine("Status: *$statusLabel*")
            if (responseNote.isNotBlank()) {
                appendLine("Message: $responseNote")
            }
            appendLine("Total: ₹${order.totalAmount}")
        }.trim()
        val encodedText = Uri.encode(text)
        return if (formattedPhone.isNotBlank()) {
            "https://wa.me/$formattedPhone?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
    }

    fun buildStaffInviteUrl(staff: StaffMemberEntity): String {
        val digits = staff.phoneNumber.filter { it.isDigit() }
        val formattedPhone = if (digits.length == 10) "91$digits" else digits
        val roleName = StaffRole.fromString(staff.role).displayName
        val text = buildString {
            appendLine("*K9 DAIRY DELIGHTS — TEAM ACCESS*")
            appendLine("Hi ${staff.name}, you have been added as *$roleName*.")
            if (digits.isNotBlank()) {
                appendLine("Mobile No: $digits")
            }
            if (staff.allowedEmail.isNotBlank()) {
                appendLine("Google Account: ${staff.allowedEmail}")
            }
            appendLine("Access PIN: *${staff.pin}*")
            appendLine("To sign in: tap the K9 logo 5 times on the Shop Setup screen, then enter your Mobile No. & PIN.")
        }.trim()
        val encodedText = Uri.encode(text)
        return if (formattedPhone.isNotBlank()) {
            "https://wa.me/$formattedPhone?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}
