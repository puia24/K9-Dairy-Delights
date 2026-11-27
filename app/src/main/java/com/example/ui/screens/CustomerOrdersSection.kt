package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EspressoText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.util.WhatsAppFormatter

@Composable
fun CustomerOrderHistoryCard(
    order: OrderEntity,
    whatsappNumber: String,
    isStoreOpen: Boolean,
    onReorder: (OrderEntity) -> Unit,
    onCancelClick: (OrderEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val items = remember(order.itemsJson) { OrderItemSnapshot.fromJson(order.itemsJson) }
    val paymentMethod = PaymentMethod.fromString(order.paymentMethod)
    val status = PaymentStatus.fromString(order.paymentStatus)
    val orderStatus = OrderStatus.fromString(order.orderStatus)

    val statusBg = if (status.isPaid) FreshGreenContainer else AlertAmberContainer
    val statusColor = if (status.isPaid) FreshGreen else AlertAmber

    val (orderStatusBg, orderStatusColor) = when (orderStatus) {
        OrderStatus.DELIVERED -> FreshGreenContainer to FreshGreen
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> AlertRedContainer to AlertRed
        OrderStatus.ACCEPTED, OrderStatus.OUT_FOR_DELIVERY -> CreamSurface to DeepNavy
        OrderStatus.NEW -> AlertAmberContainer to AlertAmber
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_order_${order.orderId}"),
        shape = RoundedCornerShape(20.dp),
        color = WarmCardSurface,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.orderId,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy
                    )
                    Text(
                        text = WhatsAppFormatter.formatTimestamp(order.createdAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedBrownText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = status.displayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Order Progress / Admin & Staff Response Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = orderStatusBg,
                border = BorderStroke(1.dp, orderStatusColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = orderStatusColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Order Status: ${orderStatus.displayLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = orderStatusColor
                        )
                    }
                    if (order.estimatedDelivery.isNotBlank() &&
                        orderStatus != OrderStatus.CANCELLED &&
                        orderStatus != OrderStatus.REJECTED
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = FreshGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Expected Delivery: ${order.estimatedDelivery}",
                                style = MaterialTheme.typography.labelLarge,
                                color = FreshGreen
                            )
                        }
                    }
                    if (order.adminResponseNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"${order.adminResponseNote}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EspressoText
                        )
                    }
                    if (order.respondedBy != null && order.respondedAtMillis != null) {
                        Text(
                            text = "Updated by ${order.respondedBy} • ${
                                WhatsAppFormatter.formatTimestamp(order.respondedAtMillis)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedBrownText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${order.customerName} • ${order.customerPhone}",
                style = MaterialTheme.typography.titleSmall,
                color = EspressoText
            )
            Text(
                text = order.deliveryAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MutedBrownText
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = WarmOutline)

            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.name} × ${item.quantity} (@ ₹${item.unitPrice})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EspressoText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "₹${item.lineTotal}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EspressoText
                    )
                }
            }

            if (order.deliveryFee > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Delivery Fee", style = MaterialTheme.typography.bodySmall, color = MutedBrownText)
                    Text("₹${order.deliveryFee}", style = MaterialTheme.typography.bodySmall, color = EspressoText)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = paymentMethod.displayName +
                        if (order.upiRefNumber.isNotBlank()) " (Ref: ${order.upiRefNumber})" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmBrown,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Total: ₹${order.totalAmount}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = DeepNavy
                )
            }

            if (status.isPaid && order.confirmedAtMillis != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FreshGreenContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = FreshGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Paid on ${WhatsAppFormatter.formatTimestamp(order.confirmedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onReorder(order) },
                    enabled = isStoreOpen,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reorder_button_${order.orderId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reorder", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = {
                        val url = WhatsAppFormatter.buildWhatsAppUrl(whatsappNumber, order)
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            clipboard.setText(AnnotatedString(WhatsAppFormatter.formatOrderMessage(order)))
                            Toast.makeText(
                                context,
                                "WhatsApp unavailable. Order summary copied!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (order.canCustomerCancel) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onCancelClick(order) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                    border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_order_button_${order.orderId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cancel,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cancel Order", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun EmptyOrdersCard(
    onGoToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = WarmCardSurface,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = null,
                tint = MutedBrownText,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No orders placed yet",
                style = MaterialTheme.typography.titleLarge,
                color = DeepNavy
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Your wholesale order history and payment statuses will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedBrownText
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onGoToMenu,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepNavy,
                    contentColor = Color.White
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Browse Wholesale Menu", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
