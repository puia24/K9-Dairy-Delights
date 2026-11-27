package com.example.ui.components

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerType
import com.example.data.model.OrderEntity
import com.example.data.model.PaymentMethod
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.util.WhatsAppFormatter

@Composable
fun OrderSuccessDialog(
    order: OrderEntity,
    whatsappNumber: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val customerType = CustomerType.fromString(order.customerType)
    val paymentMethod = PaymentMethod.fromString(order.paymentMethod)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmCardSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = FreshGreen,
                modifier = Modifier.size(44.dp)
            )
        },
        title = {
            Text(
                text = stringResource(id = R.string.order_placed_title),
                style = MaterialTheme.typography.headlineSmall,
                color = DeepNavy
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.dp, WarmOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Order ID: ${order.orderId}",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy
                        )
                        Text(
                            text = "${customerType.label} • ${paymentMethod.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedBrownText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Total: ₹${order.totalAmount}",
                            style = MaterialTheme.typography.titleLarge,
                            color = FreshGreen
                        )
                    }
                }

                Text(
                    text = "Tap below to send your formatted order directly to K9 Dairy Delights on WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedBrownText
                )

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
                                "WhatsApp/Browser unavailable. Order summary copied!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_whatsapp_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.send_via_whatsapp),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(WhatsAppFormatter.formatOrderMessage(order)))
                        Toast.makeText(context, "Order summary copied!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Order Summary")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
