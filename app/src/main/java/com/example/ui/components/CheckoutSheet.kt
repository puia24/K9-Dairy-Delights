package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerProfile
import com.example.data.model.CustomerType
import com.example.data.model.PaymentMethod
import com.example.data.model.PricedLineItem
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EspressoText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.SoftButterYellow
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
    customerType: CustomerType,
    pricedItems: List<PricedLineItem>,
    subtotal: Int,
    deliveryFee: Int,
    grandTotal: Int,
    savedProfile: CustomerProfile,
    isStoreOpen: Boolean,
    minOrderValue: Int,
    onDismiss: () -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        address: String,
        paymentMethod: PaymentMethod,
        upiRef: String,
        upiConfirmed: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(savedProfile.name) }
    var phone by remember { mutableStateOf(savedProfile.phone) }
    var address by remember { mutableStateOf(savedProfile.address) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Populate fields if savedProfile arrives asynchronously on first open
    LaunchedEffect(savedProfile) {
        if (name.isBlank() && savedProfile.name.isNotBlank()) name = savedProfile.name
        if (phone.isBlank() && savedProfile.phone.isNotBlank()) phone = savedProfile.phone
        if (address.isBlank() && savedProfile.address.isNotBlank()) address = savedProfile.address
    }

    ModalBottomSheet(
        onDismissRequest = {
            onSaveProfile(name, phone, address)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = CreamBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Complete Your Order",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepNavy
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftButterYellow
                ) {
                    Text(
                        text = customerType.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepNavy,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Customer Details Form
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmCardSurface,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Delivery Details (auto-saved for next time)",
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmBrown
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            validationError = null
                        },
                        label = { Text("Shop / Store Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            phone = input.filter { it.isDigit() || it == '+' }
                            validationError = null
                        },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            validationError = null
                        },
                        label = { Text("Delivery Address / Locality (e.g., Aizawl area)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_address_input")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bill Summary
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmCardSurface,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Order Summary",
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmBrown
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    pricedItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.productName} × ${item.quantity} (@ ₹${item.unitPrice})",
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
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = WarmOutline
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MutedBrownText)
                        Text("₹$subtotal", style = MaterialTheme.typography.bodyMedium, color = EspressoText)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Delivery Fee", style = MaterialTheme.typography.bodyMedium, color = MutedBrownText)
                        Text(
                            text = if (deliveryFee > 0) "₹$deliveryFee" else "FREE",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (deliveryFee > 0) EspressoText else FreshGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Amount", style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                        Text(
                            text = "₹$grandTotal",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = DeepNavy
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Payment Method (Cash on Delivery / Pay on Delivery)
            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.titleSmall,
                color = WarmBrown
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AlertAmberContainer,
                border = BorderStroke(1.dp, AlertAmber.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_cod_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = AlertAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Cash on Delivery",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(id = R.string.cod_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertAmber
                        )
                    }
                }
            }

            if (validationError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    when {
                        !isStoreOpen -> validationError = "Store is currently closed."
                        subtotal < minOrderValue -> validationError = "Minimum order is ₹$minOrderValue."
                        name.isBlank() -> validationError = "Please enter your Customer or Shop Name."
                        phone.length < 7 -> validationError = "Please enter a valid Phone Number."
                        address.isBlank() -> validationError = "Please enter your Delivery Address / Locality."
                        else -> {
                            onPlaceOrder(
                                name,
                                phone,
                                address,
                                PaymentMethod.COD,
                                "",
                                false
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepNavy,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("place_order_button")
            ) {
                Text(
                    text = "Place Order • ₹$grandTotal",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
