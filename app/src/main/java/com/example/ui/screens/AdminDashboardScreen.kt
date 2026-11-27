package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.model.StaffMemberEntity
import com.example.data.model.StaffRole
import com.example.data.model.StoreSettingsEntity
import com.example.ui.AdminOrderFilter
import com.example.ui.components.StoreUpiQrDialog
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EspressoText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.SoftButterYellow
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.util.NotificationHelper
import com.example.util.WhatsAppFormatter

@Composable
fun AdminDashboardScreen(
    loggedInStaff: StaffMemberEntity,
    orders: List<OrderEntity>,
    products: List<ProductEntity>,
    settings: StoreSettingsEntity,
    staffMembers: List<StaffMemberEntity>,
    adminOrderFilter: AdminOrderFilter,
    onSetOrderFilter: (AdminOrderFilter) -> Unit,
    onMarkCashCollected: (OrderEntity) -> Unit,
    onVerifyUpiPaid: (OrderEntity) -> Unit,
    onRespondToOrder: (OrderEntity, OrderStatus, String, String) -> Unit,
    onRestoreOrderStock: (OrderEntity) -> Unit = {},
    onDeleteOrder: (String) -> Unit,
    onSaveSettings: (StoreSettingsEntity) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onSaveStaff: (StaffMemberEntity, (Boolean, String?) -> Unit) -> Unit,
    onDeleteStaff: (StaffMemberEntity) -> Unit,
    onBackToStore: () -> Unit,
    onLogout: () -> Unit,
    backgroundAlertsEnabled: Boolean = true,
    onToggleBackgroundAlerts: (Boolean) -> Unit = {},
    onNotificationPermissionGranted: () -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    snackbarMessage: String? = null,
    onConsumeSnackbar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val role = StaffRole.fromString(loggedInStaff.role)
    val isOwner = role == StaffRole.OWNER
    var selectedTab by remember { mutableIntStateOf(0) }
    var orderPendingDelete by remember { mutableStateOf<OrderEntity?>(null) }
    var orderPendingRespond by remember { mutableStateOf<Pair<OrderEntity, OrderStatus?>?>(null) }
    var showStoreQrDialog by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val isBatteryUnrestricted = NotificationHelper.isIgnoringBatteryOptimizations(context)
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onNotificationPermissionGranted()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (hasNotificationPermission) {
            onNotificationPermissionGranted()
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onConsumeSnackbar()
        }
    }

    BackHandler(onBack = onBackToStore)

    // Staff can view active orders (unpaid OR not yet delivered/rejected); Owner can view & filter all
    val visibleOrders = remember(orders, isOwner, adminOrderFilter) {
        orders.filter { order ->
            val paymentStatus = PaymentStatus.fromString(order.paymentStatus)
            val orderStatus = OrderStatus.fromString(order.orderStatus)
            if (!isOwner) {
                orderStatus != OrderStatus.CANCELLED &&
                    orderStatus != OrderStatus.REJECTED &&
                    (!paymentStatus.isPaid || orderStatus != OrderStatus.DELIVERED)
            } else {
                when (adminOrderFilter) {
                    AdminOrderFilter.ALL -> true
                    AdminOrderFilter.PENDING -> !paymentStatus.isPaid
                    AdminOrderFilter.PAID -> paymentStatus.isPaid
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CreamBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBackground)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
        // Admin Top Bar
        Surface(
            color = DeepNavy,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBackToStore) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Store",
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "K9 Admin Console",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${loggedInStaff.name} • ${role.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftButterYellow
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showStoreQrDialog = true },
                            modifier = Modifier.testTag("admin_show_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "Show Store UPI QR Code",
                                tint = SoftButterYellow
                            )
                        }

                        IconButton(
                            onClick = {
                                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestNotification()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (hasNotificationPermission) {
                                    Icons.Default.NotificationsActive
                                } else {
                                    Icons.Default.NotificationsOff
                                },
                                contentDescription = if (hasNotificationPermission) {
                                    "Order & Payment alerts active — tap to test"
                                } else {
                                    "Enable order & payment alerts"
                                },
                                tint = if (hasNotificationPermission) SoftButterYellow else Color.White.copy(alpha = 0.65f)
                            )
                        }

                        TextButton(
                            onClick = onLogout,
                            colors = ButtonDefaults.textButtonColors(contentColor = SoftButterYellow),
                            modifier = Modifier.testTag("admin_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Logout")
                        }
                    }
                }
            }
        }

        // Only Owner sees the Settings tab
        if (isOwner) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = WarmCardSurface,
                contentColor = DeepNavy
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Orders (${orders.size})") },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_orders")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Settings") },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_settings")
                )
            }
        }

        if (!isOwner || selectedTab == 0) {
            OrdersManagementSection(
                orders = visibleOrders,
                allOrdersForStats = orders,
                upiId = settings.upiId,
                isOwner = isOwner,
                hasNotificationPermission = hasNotificationPermission,
                backgroundAlertsEnabled = backgroundAlertsEnabled,
                isBatteryUnrestricted = isBatteryUnrestricted,
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onToggleBackgroundAlerts = onToggleBackgroundAlerts,
                onOpenBatterySettings = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        )
                    }
                },
                onOpenStoreQr = { showStoreQrDialog = true },
                adminOrderFilter = adminOrderFilter,
                onSetOrderFilter = onSetOrderFilter,
                onMarkCashCollected = onMarkCashCollected,
                onVerifyUpiPaid = onVerifyUpiPaid,
                onQuickRespond = { order, newStatus ->
                    if (newStatus == OrderStatus.ACCEPTED || newStatus == OrderStatus.OUT_FOR_DELIVERY) {
                        orderPendingRespond = order to newStatus
                    } else {
                        onRespondToOrder(order, newStatus, order.adminResponseNote, order.estimatedDelivery)
                    }
                },
                onOpenRespondDialog = { order -> orderPendingRespond = order to null },
                onRestoreOrderStock = onRestoreOrderStock,
                onRequestDelete = { orderPendingDelete = it },
                modifier = Modifier.weight(1f)
            )
        } else {
            OwnerSettingsSection(
                settings = settings,
                products = products,
                staffMembers = staffMembers,
                currentStaffId = loggedInStaff.id,
                hasNotificationPermission = hasNotificationPermission,
                backgroundAlertsEnabled = backgroundAlertsEnabled,
                onToggleBackgroundAlerts = onToggleBackgroundAlerts,
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onSendTestNotification = onSendTestNotification,
                onSaveSettings = onSaveSettings,
                onSaveProduct = onSaveProduct,
                onSaveStaff = onSaveStaff,
                onDeleteStaff = onDeleteStaff,
                modifier = Modifier.weight(1f)
            )
        }
        }
    }

    if (orderPendingRespond != null) {
        val (targetOrder, preselectedStatus) = orderPendingRespond!!
        OrderResponseDialog(
            order = targetOrder,
            initialStatus = preselectedStatus,
            onDismiss = { orderPendingRespond = null },
            onSubmit = { status, note, eta ->
                onRespondToOrder(targetOrder, status, note, eta)
                orderPendingRespond = null
            }
        )
    }

    if (orderPendingDelete != null) {
        val target = orderPendingDelete!!
        AlertDialog(
            onDismissRequest = { orderPendingDelete = null },
            containerColor = WarmCardSurface,
            title = { Text("Delete Order ${target.orderId}?") },
            text = {
                Text("This permanently removes the order record for ${target.customerName}.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOrder(target.orderId)
                        orderPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
    if (showStoreQrDialog) {
        StoreUpiQrDialog(
            upiId = settings.upiId,
            onDismiss = { showStoreQrDialog = false }
        )
    }
}

@Composable
private fun OrdersManagementSection(
    orders: List<OrderEntity>,
    allOrdersForStats: List<OrderEntity>,
    upiId: String,
    isOwner: Boolean,
    hasNotificationPermission: Boolean,
    backgroundAlertsEnabled: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onToggleBackgroundAlerts: (Boolean) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenStoreQr: () -> Unit,
    adminOrderFilter: AdminOrderFilter,
    onSetOrderFilter: (AdminOrderFilter) -> Unit,
    onMarkCashCollected: (OrderEntity) -> Unit,
    onVerifyUpiPaid: (OrderEntity) -> Unit,
    onQuickRespond: (OrderEntity, OrderStatus) -> Unit,
    onOpenRespondDialog: (OrderEntity) -> Unit,
    onRestoreOrderStock: (OrderEntity) -> Unit,
    onRequestDelete: (OrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingCodTotal = remember(allOrdersForStats) {
        allOrdersForStats
            .filter {
                val st = OrderStatus.fromString(it.orderStatus)
                st != OrderStatus.CANCELLED &&
                    st != OrderStatus.REJECTED &&
                    PaymentStatus.fromString(it.paymentStatus) == PaymentStatus.COD_PENDING
            }
            .sumOf { it.totalAmount }
    }
    val collectedTotal = remember(allOrdersForStats) {
        allOrdersForStats
            .filter { PaymentStatus.fromString(it.paymentStatus).isPaid }
            .sumOf { it.totalAmount }
    }
    val activeCount = remember(allOrdersForStats) {
        allOrdersForStats.count {
            val st = OrderStatus.fromString(it.orderStatus)
            st != OrderStatus.CANCELLED &&
                st != OrderStatus.REJECTED &&
                !PaymentStatus.fromString(it.paymentStatus).isPaid
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasNotificationPermission || !backgroundAlertsEnabled || !isBatteryUnrestricted) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AlertAmberContainer,
                    border = BorderStroke(1.dp, AlertAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_alerts_setup_banner")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = when {
                                !hasNotificationPermission -> "Notification permission is off"
                                !backgroundAlertsEnabled -> "Sleep-mode background alerts are paused"
                                else -> "Set Battery to Unrestricted for Sleep Mode"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                !hasNotificationPermission ->
                                    "Allow notifications so incoming customer orders ring even when the app is closed."
                                !backgroundAlertsEnabled ->
                                    "Turn on background listener to get instant order alerts while the screen is asleep."
                                else ->
                                    "To ensure order alerts wake your phone in deep sleep mode, set K9 Dairy Delights battery usage to Unrestricted."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = EspressoText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when {
                            !hasNotificationPermission -> {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Allow Notifications")
                                }
                            }
                            !backgroundAlertsEnabled -> {
                                Button(
                                    onClick = { onToggleBackgroundAlerts(true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Turn On Sleep Alerts")
                                }
                            }
                            else -> {
                                OutlinedButton(
                                    onClick = onOpenBatterySettings,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Open Battery Optimization")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    label = "Active",
                    value = activeCount.toString(),
                    bgColor = SoftButterYellow.copy(alpha = 0.6f),
                    textColor = DeepNavy,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "COD Pending",
                    value = "₹$pendingCodTotal",
                    bgColor = AlertAmberContainer,
                    textColor = AlertAmber,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Collected",
                    value = "₹$collectedTotal",
                    bgColor = FreshGreenContainer,
                    textColor = FreshGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val displayUpi = upiId.trim().ifBlank { "apuiifanai187@oksbi" }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmCardSurface,
                border = BorderStroke(1.dp, DeepNavy.copy(alpha = 0.2f)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_quick_qr_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftButterYellow,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = DeepNavy,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Store UPI QR Code",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepNavy
                            )
                            Text(
                                text = displayUpi,
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedBrownText
                            )
                        }
                    }
                    Button(
                        onClick = onOpenStoreQr,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepNavy,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("admin_open_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = SoftButterYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show QR", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (isOwner) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdminOrderFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = adminOrderFilter == filter,
                            onClick = { onSetOrderFilter(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }
        }

        if (orders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WarmCardSurface,
                    border = BorderStroke(1.dp, WarmOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MutedBrownText,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isOwner) "No orders found" else "No active pending orders",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy
                        )
                        Text(
                            text = "New customer orders will appear here immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedBrownText
                        )
                    }
                }
            }
        } else {
            items(orders, key = { it.orderId }) { order ->
                AdminOrderCard(
                    order = order,
                    isOwner = isOwner,
                    onMarkCashCollected = { onMarkCashCollected(order) },
                    onVerifyUpiPaid = { onVerifyUpiPaid(order) },
                    onQuickRespond = { status -> onQuickRespond(order, status) },
                    onOpenRespondDialog = { onOpenRespondDialog(order) },
                    onRestoreStockClick = { onRestoreOrderStock(order) },
                    onDeleteClick = { onRequestDelete(order) }
                )
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = textColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: OrderEntity,
    isOwner: Boolean,
    onMarkCashCollected: () -> Unit,
    onVerifyUpiPaid: () -> Unit,
    onQuickRespond: (OrderStatus) -> Unit,
    onOpenRespondDialog: () -> Unit,
    onRestoreStockClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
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
        shape = RoundedCornerShape(20.dp),
        color = WarmCardSurface,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_${order.orderId}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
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

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoftButterYellow
                ) {
                    Text(
                        text = "Wholesale",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = order.customerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = EspressoText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phone: ${order.customerPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedBrownText
                    )
                    Text(
                        text = "Address: ${order.deliveryAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedBrownText
                    )
                }
                IconButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.customerPhone}"))
                        runCatching { context.startActivity(dialIntent) }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Call ${order.customerName}",
                        tint = DeepNavy
                    )
                }
            }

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
                        color = EspressoText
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
                horizontalArrangement = Arrangement.SpaceBetween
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

            // Order Status & Response Audit
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = orderStatusBg,
                border = BorderStroke(1.dp, orderStatusColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                    }
                    if (order.estimatedDelivery.isNotBlank() &&
                        orderStatus != OrderStatus.CANCELLED &&
                        orderStatus != OrderStatus.REJECTED
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = FreshGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Delivery ETA: ${order.estimatedDelivery}",
                                style = MaterialTheme.typography.labelMedium,
                                color = FreshGreen
                            )
                        }
                    }
                    if (order.adminResponseNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Response: ${order.adminResponseNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EspressoText
                        )
                    }
                    if (order.respondedBy != null && order.respondedAtMillis != null) {
                        Text(
                            text = "By ${order.respondedBy} • ${
                                WhatsAppFormatter.formatTimestamp(order.respondedAtMillis)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedBrownText
                        )
                    }
                }
            }

            if (orderStatus == OrderStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (order.stockRestored) {
                        "Order cancelled by customer • Product stock restored to inventory."
                    } else {
                        "Order cancelled by customer."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = AlertRed
                )
            } else {
                // Quick Order Response Bar (Available to both Owner and Staff)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (orderStatus == OrderStatus.NEW) {
                        OutlinedButton(
                            onClick = { onQuickRespond(OrderStatus.ACCEPTED) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("accept_order_${order.orderId}")
                        ) {
                            Text("Accept", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (orderStatus == OrderStatus.ACCEPTED) {
                        OutlinedButton(
                            onClick = { onQuickRespond(OrderStatus.OUT_FOR_DELIVERY) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text("Dispatch", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (orderStatus == OrderStatus.OUT_FOR_DELIVERY) {
                        OutlinedButton(
                            onClick = { onQuickRespond(OrderStatus.DELIVERED) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text("Delivered", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenRespondDialog,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("respond_order_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Respond", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = {
                            val url = WhatsAppFormatter.buildShopkeeperReplyUrl(
                                order = order,
                                statusLabel = orderStatus.displayLabel,
                                responseNote = order.adminResponseNote
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppGreen),
                        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Reply on WhatsApp",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Confirmation Audit Trail
            if (status.isPaid && order.confirmedBy != null && order.confirmedAtMillis != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FreshGreenContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                            text = "Confirmed by ${order.confirmedBy} on ${
                                WhatsAppFormatter.formatTimestamp(order.confirmedAtMillis)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshGreen
                        )
                    }
                }
            }

            // Payment Action Buttons
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (orderStatus == OrderStatus.CANCELLED) {
                    if (isOwner && !order.stockRestored) {
                        OutlinedButton(
                            onClick = onRestoreStockClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepNavy),
                            border = BorderStroke(1.dp, DeepNavy.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("restore_stock_${order.orderId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Stock", style = MaterialTheme.typography.labelLarge)
                        }
                    } else if (isOwner) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                } else if (status == PaymentStatus.COD_PENDING) {
                    Button(
                        onClick = onMarkCashCollected,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreshGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mark_cash_collected_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.mark_cash_collected),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else if (status == PaymentStatus.UPI_VERIFY && isOwner) {
                    Button(
                        onClick = onVerifyUpiPaid,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepNavy,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("verify_upi_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify UPI Paid", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (isOwner) {
                    OutlinedButton(
                        onClick = onDeleteClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("delete_order_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete order",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderResponseDialog(
    order: OrderEntity,
    initialStatus: OrderStatus? = null,
    onDismiss: () -> Unit,
    onSubmit: (OrderStatus, String, String) -> Unit
) {
    val defaultStatus = initialStatus ?: OrderStatus.fromString(order.orderStatus).let {
        if (it == OrderStatus.NEW) OrderStatus.ACCEPTED else it
    }
    var selectedStatus by remember(order.orderId, initialStatus) {
        mutableStateOf(defaultStatus)
    }
    val timeFormatter = remember {
        java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
    }
    val baseTimeMillis = maxOf(order.createdAtMillis, System.currentTimeMillis())
    val etaOptions = remember(baseTimeMillis) {
        listOf(
            "In 30 mins (by ${timeFormatter.format(java.util.Date(baseTimeMillis + 30 * 60_000L))})",
            "In 1 hr (by ${timeFormatter.format(java.util.Date(baseTimeMillis + 60 * 60_000L))})",
            "In 2 hrs (by ${timeFormatter.format(java.util.Date(baseTimeMillis + 120 * 60_000L))})",
            "Today Evening",
            "Tomorrow Morning"
        )
    }
    var estimatedDelivery by remember(order.estimatedDelivery, initialStatus) {
        mutableStateOf(
            order.estimatedDelivery.ifBlank {
                if (defaultStatus == OrderStatus.ACCEPTED) etaOptions[1]
                else if (defaultStatus == OrderStatus.OUT_FOR_DELIVERY) etaOptions[0]
                else ""
            }
        )
    }
    var note by remember(order.adminResponseNote) {
        mutableStateOf(order.adminResponseNote)
    }

    val todayUtcMillis = remember {
        val localNow = java.util.Calendar.getInstance()
        java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localNow.get(java.util.Calendar.YEAR),
                localNow.get(java.util.Calendar.MONTH),
                localNow.get(java.util.Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }
    val tomorrowUtcMillis = remember(todayUtcMillis) { todayUtcMillis + 24 * 60 * 60_000L }
    val utcDateFormatter = remember {
        java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
    }
    val formatDateLabel: (Long) -> String = { millis ->
        val dayStr = utcDateFormatter.format(java.util.Date(millis))
        when (millis) {
            todayUtcMillis -> "Today ($dayStr)"
            tomorrowUtcMillis -> "Tomorrow ($dayStr)"
            else -> dayStr
        }
    }
    val formatHourMin: (Int, Int) -> String = { hour24, minute ->
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour24)
            set(java.util.Calendar.MINUTE, minute)
        }
        timeFormatter.format(cal.time)
    }
    val timeSlotOptions = remember {
        buildList {
            for (h in 6..21) {
                add(formatHourMin(h, 0))
                add(formatHourMin(h, 30))
            }
        }
    }

    var selectedDateUtcMillis by remember(order.orderId) { mutableStateOf(todayUtcMillis) }
    var selectedTimeLabel by remember(order.orderId) {
        mutableStateOf(timeFormatter.format(java.util.Date(baseTimeMillis + 60 * 60_000L)))
    }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showTimeDropdown by remember { mutableStateOf(false) }
    var showExactTimePickerDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmCardSurface,
        title = {
            Text(
                text = "Respond to ${order.orderId}",
                style = MaterialTheme.typography.titleLarge,
                color = DeepNavy
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Shop: ${order.customerName}\nOrdered: ${WhatsAppFormatter.formatTimestamp(order.createdAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedBrownText
                )

                Text(
                    text = "Update Order Status",
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepNavy
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        listOf(OrderStatus.ACCEPTED, OrderStatus.OUT_FOR_DELIVERY),
                        listOf(OrderStatus.DELIVERED, OrderStatus.REJECTED)
                    ).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { st ->
                                FilterChip(
                                    selected = selectedStatus == st,
                                    onClick = {
                                        selectedStatus = st
                                        if (st == OrderStatus.REJECTED || st == OrderStatus.DELIVERED) {
                                            if (st == OrderStatus.REJECTED) estimatedDelivery = ""
                                        } else if (estimatedDelivery.isBlank()) {
                                            estimatedDelivery = if (st == OrderStatus.OUT_FOR_DELIVERY) {
                                                etaOptions[0]
                                            } else {
                                                etaOptions[1]
                                            }
                                        }
                                    },
                                    label = { Text(st.displayLabel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (selectedStatus == OrderStatus.ACCEPTED || selectedStatus == OrderStatus.OUT_FOR_DELIVERY) {
                    Text(
                        text = "Expected Delivery Time (from order arrival)",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepNavy
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        etaOptions.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { option ->
                                    val shortLabel = when {
                                        option.startsWith("In 30 mins") -> "30 mins"
                                        option.startsWith("In 1 hr") -> "1 hour"
                                        option.startsWith("In 2 hrs") -> "2 hours"
                                        else -> option
                                    }
                                    FilterChip(
                                        selected = estimatedDelivery == option,
                                        onClick = { estimatedDelivery = option },
                                        label = { Text(shortLabel) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Text(
                        text = "Or Pick Exact Date & Time",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedBrownText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePickerDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("delivery_calendar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick delivery date",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = formatDateLabel(selectedDateUtcMillis),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showTimeDropdown = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("delivery_time_dropdown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = "Pick delivery time",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = selectedTimeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showTimeDropdown,
                                onDismissRequest = { showTimeDropdown = false },
                                modifier = Modifier.heightIn(max = 280.dp)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Pick Exact Time...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = DeepNavy
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = DeepNavy
                                        )
                                    },
                                    onClick = {
                                        showTimeDropdown = false
                                        showExactTimePickerDialog = true
                                    }
                                )
                                HorizontalDivider(color = WarmOutline)
                                timeSlotOptions.forEach { slot ->
                                    DropdownMenuItem(
                                        text = { Text(slot) },
                                        onClick = {
                                            selectedTimeLabel = slot
                                            estimatedDelivery = "${formatDateLabel(selectedDateUtcMillis)} • $slot"
                                            showTimeDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = estimatedDelivery,
                        onValueChange = { estimatedDelivery = it },
                        label = { Text("Delivery Time Sent to Customer") },
                        placeholder = { Text("e.g., In 45 mins / Today 4:30 PM") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Schedule, contentDescription = null)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_delivery_eta_input")
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Response Note to Shopkeeper") },
                    placeholder = { Text("e.g., Fresh batch packed, dispatching via van") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_response_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedStatus, note, estimatedDelivery) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                modifier = Modifier.testTag("submit_order_response_button")
            ) {
                Text("Send Response")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDateUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis >= todayUtcMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis ?: selectedDateUtcMillis
                        selectedDateUtcMillis = picked
                        estimatedDelivery = "${formatDateLabel(picked)} • $selectedTimeLabel"
                        showDatePickerDialog = false
                    }
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showExactTimePickerDialog) {
        val defaultCal = java.util.Calendar.getInstance().apply {
            timeInMillis = baseTimeMillis + 60 * 60_000L
        }
        val timePickerState = rememberTimePickerState(
            initialHour = defaultCal.get(java.util.Calendar.HOUR_OF_DAY),
            initialMinute = defaultCal.get(java.util.Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showExactTimePickerDialog = false },
            containerColor = WarmCardSurface,
            title = { Text("Select Delivery Time", color = DeepNavy) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pickedTime = formatHourMin(timePickerState.hour, timePickerState.minute)
                        selectedTimeLabel = pickedTime
                        estimatedDelivery = "${formatDateLabel(selectedDateUtcMillis)} • $pickedTime"
                        showExactTimePickerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExactTimePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
