package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ProductEntity
import com.example.data.model.StaffMemberEntity
import com.example.data.model.StoreSettingsEntity
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EspressoText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.util.NotificationHelper

@Composable
fun OwnerSettingsSection(
    settings: StoreSettingsEntity,
    products: List<ProductEntity>,
    staffMembers: List<StaffMemberEntity>,
    currentStaffId: String,
    hasNotificationPermission: Boolean,
    backgroundAlertsEnabled: Boolean,
    onToggleBackgroundAlerts: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSaveSettings: (StoreSettingsEntity) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onSaveStaff: (StaffMemberEntity, (Boolean, String?) -> Unit) -> Unit,
    onDeleteStaff: (StaffMemberEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBatteryUnrestricted = NotificationHelper.isIgnoringBatteryOptimizations(context)
    var bulkThresholdText by remember(settings.bulkThreshold) {
        mutableStateOf(settings.bulkThreshold.toString())
    }
    var upiIdText by remember(settings.upiId) { mutableStateOf(settings.upiId) }
    var whatsappText by remember(settings.whatsappNumber) {
        mutableStateOf(settings.whatsappNumber)
    }
    var minOrderText by remember(settings.minOrderValue) {
        mutableStateOf(settings.minOrderValue.toString())
    }
    var deliveryFeeText by remember(settings.deliveryFee) {
        mutableStateOf(settings.deliveryFee.toString())
    }

    var editingStaff by remember { mutableStateOf<StaffMemberEntity?>(null) }
    var showNewStaffDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Store Status Toggle
        item {
            SettingsCard(
                title = "Store Status",
                icon = Icons.Default.Storefront
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.isStoreOpen) "Store is OPEN" else "Store is CLOSED",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (settings.isStoreOpen) FreshGreen else AlertRed
                        )
                        Text(
                            text = if (settings.isStoreOpen) {
                                "Shopkeepers can browse and place wholesale orders."
                            } else {
                                "Ordering is disabled with a closed banner."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedBrownText
                        )
                    }
                    Switch(
                        checked = settings.isStoreOpen,
                        onCheckedChange = { open ->
                            onSaveSettings(settings.copy(isStoreOpen = open))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = FreshGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = AlertRed
                        ),
                        modifier = Modifier.testTag("store_open_switch")
                    )
                }
            }
        }

        // 1b. Order & Payment Push Notifications (Including Sleep Mode)
        item {
            SettingsCard(
                title = "Order & Sleep-Mode Alerts",
                icon = Icons.Default.NotificationsActive
            ) {
                Text(
                    text = if (hasNotificationPermission) {
                        "Notifications are enabled. Admin & Staff receive live order alerts even when the app is closed or phone is in sleep mode."
                    } else {
                        "Notification permission is currently off. Enable it to receive new order and payment alerts."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasNotificationPermission) FreshGreen else AlertRed
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Always-On Sleep Mode Listener",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy
                        )
                        Text(
                            text = "Keeps background sync & Doze alarms active when the screen is off.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedBrownText
                        )
                    }
                    Switch(
                        checked = backgroundAlertsEnabled,
                        onCheckedChange = onToggleBackgroundAlerts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = FreshGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MutedBrownText
                        ),
                        modifier = Modifier.testTag("background_alerts_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!hasNotificationPermission) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Enable Alerts")
                        }
                    }
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Send Test Alert")
                    }
                }

                if (!isBatteryUnrestricted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Unrestricted Battery (For Sleep Mode)")
                    }
                }
            }
        }

        // 2. Product & Stock Manager
        item {
            SettingsCard(
                title = "Product & Stock Manager",
                icon = Icons.Default.Inventory2
            ) {
                OutlinedTextField(
                    value = bulkThresholdText,
                    onValueChange = { input ->
                        bulkThresholdText = input.filter { it.isDigit() }
                    },
                    label = { Text("Bulk Discount Threshold (cups)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val threshold = (bulkThresholdText.toIntOrNull() ?: 20).coerceAtLeast(1)
                        onSaveSettings(settings.copy(bulkThreshold = threshold))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Bulk Threshold")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = WarmOutline)

                products.forEachIndexed { index, product ->
                    ProductEditorRow(
                        product = product,
                        onSaveProduct = onSaveProduct
                    )
                    if (index < products.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = WarmOutline
                        )
                    }
                }
            }
        }

        // 3. Payment & Delivery Settings
        item {
            SettingsCard(
                title = "Payment & Delivery Settings",
                icon = Icons.Default.Payments
            ) {
                OutlinedTextField(
                    value = upiIdText,
                    onValueChange = { upiIdText = it },
                    label = { Text("Store UPI ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Displayed on the Owner & Staff Store UPI QR Code for in-person payment collection.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedBrownText
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = whatsappText,
                    onValueChange = { input -> whatsappText = input.filter { it.isDigit() } },
                    label = { Text("WhatsApp Order Number (with country code)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minOrderText,
                        onValueChange = { input -> minOrderText = input.filter { it.isDigit() } },
                        label = { Text("Min Order (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deliveryFeeText,
                        onValueChange = { input -> deliveryFeeText = input.filter { it.isDigit() } },
                        label = { Text("Delivery Fee (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                upiId = upiIdText.trim().ifBlank { "apuiifanai187@oksbi" },
                                whatsappNumber = whatsappText.trim(),
                                minOrderValue = minOrderText.toIntOrNull() ?: 0,
                                deliveryFee = deliveryFeeText.toIntOrNull() ?: 0
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_payment_settings_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Payment & Delivery Settings")
                }
            }
        }

        // 4. Staff & Owner Mobile Access Manager
        item {
            SettingsCard(
                title = "Staff & Owner Access (Mobile No.)",
                icon = Icons.Default.Key
            ) {
                StaffManagerCardContent(
                    staffMembers = staffMembers,
                    currentStaffId = currentStaffId,
                    onAddClick = { showNewStaffDialog = true },
                    onEditClick = { editingStaff = it },
                    onDeleteStaff = onDeleteStaff
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showNewStaffDialog) {
        StaffEditorDialog(
            initial = null,
            onDismiss = { showNewStaffDialog = false },
            onSave = { staff, callback -> onSaveStaff(staff, callback) }
        )
    }

    if (editingStaff != null) {
        StaffEditorDialog(
            initial = editingStaff,
            onDismiss = { editingStaff = null },
            onSave = { staff, callback -> onSaveStaff(staff, callback) }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmCardSurface,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = WarmBrown,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepNavy
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ProductEditorRow(
    product: ProductEntity,
    onSaveProduct: (ProductEntity) -> Unit
) {
    var wholesaleText by remember(product.wholesalePrice) {
        mutableStateOf(product.wholesalePrice.toString())
    }
    var bulkText by remember(product.bulkDiscountPrice) {
        mutableStateOf(product.bulkDiscountPrice.toString())
    }
    var stockQtyText by remember(product.stockQuantity) {
        mutableStateOf(product.stockQuantity.toString())
    }
    var inStock by remember(product.inStock) { mutableStateOf(product.inStock) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoText
                )
                Text(
                    text = if (inStock && (stockQtyText.toIntOrNull() ?: 0) > 0) {
                        "In Stock (${stockQtyText.ifBlank { "0" }} cups)"
                    } else {
                        "Out of Stock"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (inStock && (stockQtyText.toIntOrNull() ?: 0) > 0) FreshGreen else AlertRed
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (inStock) "In Stock" else "Out",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedBrownText
                )
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = inStock,
                    onCheckedChange = { checked ->
                        inStock = checked
                        if (checked && (stockQtyText.toIntOrNull() ?: 0) == 0) {
                            stockQtyText = "20"
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = FreshGreen,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = AlertRed.copy(alpha = 0.7f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = wholesaleText,
                onValueChange = { input -> wholesaleText = input.filter { it.isDigit() } },
                label = { Text("Wholesale ₹") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            if (product.hasBulkDiscount) {
                OutlinedTextField(
                    value = bulkText,
                    onValueChange = { input -> bulkText = input.filter { it.isDigit() } },
                    label = { Text("Bulk ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = stockQtyText,
                onValueChange = { input -> stockQtyText = input.filter { it.isDigit() } },
                label = { Text("Stock Qty (cups)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    val current = stockQtyText.toIntOrNull() ?: 0
                    stockQtyText = (current + 20).toString()
                    inStock = true
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("+20")
            }
            Button(
                onClick = {
                    val qty = stockQtyText.toIntOrNull() ?: product.stockQuantity
                    val wholesale = wholesaleText.toIntOrNull() ?: product.wholesalePrice
                    onSaveProduct(
                        product.copy(
                            retailPrice = wholesale,
                            wholesalePrice = wholesale,
                            bulkDiscountPrice = bulkText.toIntOrNull() ?: product.bulkDiscountPrice,
                            stockQuantity = qty,
                            inStock = inStock && qty > 0
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Save")
            }
        }
    }
}
