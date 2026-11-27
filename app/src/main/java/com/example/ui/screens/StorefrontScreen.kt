package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.ui.K9UiState
import com.example.ui.StorefrontTab
import com.example.ui.components.CheckoutSheet
import com.example.ui.components.OrderSuccessDialog
import com.example.ui.components.ProductCard
import com.example.ui.components.StickyCartBar
import com.example.ui.components.StoreHeader
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EspressoText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.util.NotificationHelper

@Composable
fun StorefrontScreen(
    uiState: K9UiState,
    onTabChange: (StorefrontTab) -> Unit,
    onOpenShopProfile: () -> Unit,
    onDismissShopProfile: () -> Unit,
    signedInEmail: String,
    onSaveShopProfile: (
        phone: String,
        shopName: String,
        contactName: String,
        address: String,
        locality: String
    ) -> Unit,
    onSignOutGoogle: () -> Unit,
    onLogoTap: () -> Unit,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (String) -> Unit,
    onAddDelta: (ProductEntity, Int) -> Unit,
    onSetQuantity: (ProductEntity, Int) -> Unit,
    onReorder: (OrderEntity) -> Unit,
    onCancelOrder: (OrderEntity, String) -> Unit = { _, _ -> },
    onSaveProfile: (String, String, String) -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        address: String,
        paymentMethod: PaymentMethod,
        upiRef: String,
        upiConfirmed: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDismissOrderSuccess: () -> Unit,
    onDismissOrderUpdateBanner: () -> Unit = {},
    onNotificationPermissionGranted: () -> Unit = {},
    onConsumeSnackbar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var orderPendingCancel by remember { mutableStateOf<OrderEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNotificationPermissionGranted()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (NotificationHelper.hasNotificationPermission(context)) {
            onNotificationPermissionGranted()
        }
    }

    if (uiState.storefrontTab == StorefrontTab.MY_ORDERS) {
        BackHandler { onTabChange(StorefrontTab.MENU) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onConsumeSnackbar()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CreamBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBackground)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth >= 900.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = if (uiState.totalItemCount > 0) 118.dp else 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(span = { GridItemSpan(columns) }) {
                        StoreHeader(
                            selectedTab = uiState.storefrontTab,
                            orderCount = uiState.customerOrders.size,
                            isStoreOpen = uiState.settings.isStoreOpen,
                            bulkThreshold = uiState.settings.bulkThreshold,
                            loggedInShopkeeper = uiState.loggedInShopkeeper,
                            onOpenShopProfile = onOpenShopProfile,
                            onTabChange = onTabChange,
                            onLogoTap = onLogoTap
                        )
                    }

                    val liveBannerOrder = uiState.latestOrderUpdateBanner
                    if (liveBannerOrder != null) {
                        item(span = { GridItemSpan(columns) }) {
                            val bannerStatus = OrderStatus.fromString(liveBannerOrder.orderStatus)
                            val isCancelledOrRejected = bannerStatus == OrderStatus.CANCELLED ||
                                bannerStatus == OrderStatus.REJECTED
                            val bannerBg = if (isCancelledOrRejected) AlertRedContainer else FreshGreenContainer
                            val bannerAccent = if (isCancelledOrRejected) AlertRed else FreshGreen
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = bannerBg,
                                border = BorderStroke(1.5.dp, bannerAccent.copy(alpha = 0.55f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("customer_live_order_update_banner")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = bannerAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Order Update: ${liveBannerOrder.orderId} • ${bannerStatus.displayLabel}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = DeepNavy
                                        )
                                    }
                                    if (!isCancelledOrRejected && liveBannerOrder.estimatedDelivery.isNotBlank()) {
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
                                                text = "Expected Delivery: ${liveBannerOrder.estimatedDelivery}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = FreshGreen
                                            )
                                        }
                                    }
                                    if (liveBannerOrder.adminResponseNote.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "\"${liveBannerOrder.adminResponseNote}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EspressoText
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                onTabChange(StorefrontTab.MY_ORDERS)
                                                onDismissOrderUpdateBanner()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DeepNavy,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("View My Orders", style = MaterialTheme.typography.labelLarge)
                                        }
                                        TextButton(onClick = onDismissOrderUpdateBanner) {
                                            Text("Dismiss", color = MutedBrownText)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.storefrontTab == StorefrontTab.MENU) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "Wholesale Dairy Menu",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = DeepNavy
                                    )
                                    Text(
                                        text = "Prepared daily for partner shops • Live cup stock shown below",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedBrownText
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, WarmOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_hinged_box),
                                            contentDescription = "7cm transparent hinged box container",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 64.dp, height = 44.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Sealed 7cm Hinged Box Packaging",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = DeepNavy
                                            )
                                            Text(
                                                text = "Hygienic tamper-evident box • J-77 Republic Venglai",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedBrownText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.products.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, WarmOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Catalog Preparing",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepNavy
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Waiting for K9 Dairy Delights Owner to publish wholesale stock & pricing.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedBrownText
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.products, key = { it.id }) { product ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (columns == 1) 16.dp else 8.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    ProductCard(
                                        product = product,
                                        customerType = uiState.customerType,
                                        quantity = uiState.cartQuantities[product.id] ?: 0,
                                        bulkThreshold = uiState.settings.bulkThreshold,
                                        isStoreOpen = uiState.settings.isStoreOpen,
                                        onIncrement = { onIncrement(product) },
                                        onDecrement = { onDecrement(product.id) },
                                        onAddDelta = { delta -> onAddDelta(product, delta) },
                                        onSetQuantity = { qty -> onSetQuantity(product, qty) },
                                        modifier = Modifier.widthIn(max = 560.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        item(span = { GridItemSpan(columns) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Your Shop Orders",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = DeepNavy
                                )
                                Text(
                                    text = "Track order updates from K9 Dairy Delights, payment status, or reorder in one tap",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedBrownText
                                )
                            }
                        }

                        if (uiState.customerOrders.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    EmptyOrdersCard(
                                        onGoToMenu = { onTabChange(StorefrontTab.MENU) },
                                        modifier = Modifier.widthIn(max = 560.dp)
                                    )
                                }
                            }
                        } else {
                            items(uiState.customerOrders, key = { it.orderId }) { order ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (columns == 1) 16.dp else 8.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    CustomerOrderHistoryCard(
                                        order = order,
                                        whatsappNumber = uiState.settings.whatsappNumber,
                                        isStoreOpen = uiState.settings.isStoreOpen,
                                        onReorder = onReorder,
                                        onCancelClick = { orderPendingCancel = it },
                                        modifier = Modifier.widthIn(max = 560.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(span = { GridItemSpan(columns) }) {
                        Text(
                            text = stringResource(id = R.string.footer_powered_by),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedBrownText.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("storefront_footer_text")
                        )
                    }
                }
            }

            StickyCartBar(
                totalItems = uiState.totalItemCount,
                subtotal = uiState.subtotal,
                grandTotal = uiState.grandTotal,
                totalSavings = uiState.totalSavings,
                minOrderValue = uiState.settings.minOrderValue,
                isStoreOpen = uiState.settings.isStoreOpen,
                onCheckoutClick = { showCheckoutSheet = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (uiState.showShopkeeperProfileSheet && uiState.loggedInShopkeeper != null) {
        ShopkeeperProfileSheet(
            shopkeeper = uiState.loggedInShopkeeper,
            signedInEmail = signedInEmail,
            onDismiss = onDismissShopProfile,
            onSave = onSaveShopProfile,
            onSignOutGoogle = onSignOutGoogle
        )
    }

    if (showCheckoutSheet) {
        CheckoutSheet(
            customerType = uiState.customerType,
            pricedItems = uiState.pricedItems,
            subtotal = uiState.subtotal,
            deliveryFee = uiState.deliveryFee,
            grandTotal = uiState.grandTotal,
            savedProfile = uiState.customerProfile,
            isStoreOpen = uiState.settings.isStoreOpen,
            minOrderValue = uiState.settings.minOrderValue,
            onDismiss = { showCheckoutSheet = false },
            onSaveProfile = onSaveProfile,
            onPlaceOrder = { name, phone, address, method, upiRef, upiConfirmed ->
                onPlaceOrder(name, phone, address, method, upiRef, upiConfirmed) {
                    showCheckoutSheet = false
                }
            }
        )
    }

    if (uiState.lastPlacedOrder != null) {
        OrderSuccessDialog(
            order = uiState.lastPlacedOrder,
            whatsappNumber = uiState.settings.whatsappNumber,
            onDismiss = onDismissOrderSuccess
        )
    }

    if (orderPendingCancel != null) {
        CancelOrderDialog(
            order = orderPendingCancel!!,
            onDismiss = { orderPendingCancel = null },
            onConfirmCancel = { reason ->
                val target = orderPendingCancel!!
                orderPendingCancel = null
                onCancelOrder(target, reason)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CancelOrderDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onConfirmCancel: (String) -> Unit
) {
    val quickReasons = listOf(
        "Ordered by mistake",
        "Want to change items",
        "Delivery time issue"
    )
    var selectedQuickReason by remember(order.orderId) { mutableStateOf("") }
    var customReason by remember(order.orderId) { mutableStateOf("") }
    val isUpiOrder = PaymentMethod.fromString(order.paymentMethod) == PaymentMethod.UPI

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmCardSurface,
        title = {
            Text(
                text = "Cancel Order ${order.orderId}?",
                style = MaterialTheme.typography.titleLarge,
                color = DeepNavy
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Order Total: ₹${order.totalAmount}. This will cancel the order immediately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EspressoText
                )
                if (isUpiOrder) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AlertRedContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Note: If you already transferred ₹${order.totalAmount} via UPI, contact K9 Dairy Delights on WhatsApp for refund/adjustment.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlertRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text(
                    text = "Reason (Optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepNavy
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    quickReasons.forEach { reason ->
                        FilterChip(
                            selected = selectedQuickReason == reason,
                            onClick = {
                                selectedQuickReason = if (selectedQuickReason == reason) "" else reason
                                if (selectedQuickReason.isNotBlank()) {
                                    customReason = selectedQuickReason
                                }
                            },
                            label = { Text(reason) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = {
                        customReason = it
                        if (it != selectedQuickReason) selectedQuickReason = ""
                    },
                    label = { Text("Cancellation note (optional)") },
                    placeholder = { Text("e.g., Need fewer cups today") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cancel_order_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCancel(customReason) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AlertRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_cancel_order_button")
            ) {
                Text("Yes, Cancel Order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Order", color = DeepNavy)
            }
        }
    )
}
