package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.CustomerProfile
import com.example.data.model.CustomerType
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PricedLineItem
import com.example.data.model.ProductEntity
import com.example.data.model.ShopkeeperEntity
import com.example.data.model.StaffMemberEntity
import com.example.data.model.StaffRole
import com.example.data.model.StoreSettingsEntity
import com.example.data.repository.K9FirestoreRepository
import com.example.service.OrderAlertCoordinator
import com.example.service.OrderAlertPreferences
import com.example.service.OrderMonitorService
import com.example.service.OrderSyncReceiver
import com.example.util.NotificationHelper
import com.example.util.PricingCalculator
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StorefrontTab {
    MENU,
    MY_ORDERS
}

enum class AdminOrderFilter(val label: String) {
    ALL("All Orders"),
    PENDING("Pending"),
    PAID("Paid")
}

data class K9UiState(
    val products: List<ProductEntity> = emptyList(),
    val settings: StoreSettingsEntity = StoreSettingsEntity(),
    val customerType: CustomerType = CustomerType.WHOLESALE,
    val storefrontTab: StorefrontTab = StorefrontTab.MENU,
    val cartQuantities: Map<String, Int> = emptyMap(),
    val pricedItems: List<PricedLineItem> = emptyList(),
    val totalItemCount: Int = 0,
    val subtotal: Int = 0,
    val totalSavings: Int = 0,
    val deliveryFee: Int = 0,
    val grandTotal: Int = 0,
    val customerProfile: CustomerProfile = CustomerProfile(),
    val loggedInShopkeeper: ShopkeeperEntity? = null,
    val isSessionInitialized: Boolean = false,
    val showShopkeeperProfileSheet: Boolean = false,
    val orders: List<OrderEntity> = emptyList(),
    val customerOrders: List<OrderEntity> = emptyList(),
    val staffMembers: List<StaffMemberEntity> = emptyList(),
    val adminOrderFilter: AdminOrderFilter = AdminOrderFilter.ALL,
    val loggedInStaff: StaffMemberEntity? = null,
    val showPinDialog: Boolean = false,
    val pinError: String? = null,
    val showAdminDashboard: Boolean = false,
    val lastPlacedOrder: OrderEntity? = null,
    val latestOrderUpdateBanner: OrderEntity? = null,
    val backgroundAlertsEnabled: Boolean = true,
    val canUseQuickAdminPin: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class K9ViewModel(
    private val appContext: Context,
    private val repository: K9FirestoreRepository,
    private val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private val storefrontTabFlow = MutableStateFlow(StorefrontTab.MENU)
    private val cartQuantitiesFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val adminOrderFilterFlow = MutableStateFlow(AdminOrderFilter.ALL)
    private val loggedInStaffFlow = MutableStateFlow<StaffMemberEntity?>(null)
    private val showPinDialogFlow = MutableStateFlow(false)
    private val pinErrorFlow = MutableStateFlow<String?>(null)
    private val showAdminDashboardFlow = MutableStateFlow(false)
    private val showShopkeeperProfileSheetFlow = MutableStateFlow(false)
    private val lastPlacedOrderFlow = MutableStateFlow<OrderEntity?>(null)
    private val latestOrderUpdateBannerFlow = MutableStateFlow<OrderEntity?>(null)
    private val backgroundAlertsEnabledFlow = MutableStateFlow(
        OrderAlertPreferences.isBackgroundAlertsEnabled(appContext)
    )
    private val isPlacingOrderFlow = MutableStateFlow(false)
    private val snackbarMessageFlow = MutableStateFlow<String?>(null)
    private val isSessionInitializedFlow = MutableStateFlow(false)
    private val hasVerifiedTeamAccessFlow = MutableStateFlow(repository.isBootstrappedOwner())

    private val logoTapTimestamps = ArrayDeque<Long>()

    init {
        NotificationHelper.ensureChannels(appContext)
        OrderMonitorService.startOrUpdate(appContext)
        viewModelScope.launch {
            repository.ensureSeededIfOwner()
        }
    }

    private fun <T> Flow<T>.catchFirestoreErrors(
        fallback: T,
        onErrorMessage: (String) -> Unit = { snackbarMessageFlow.value = it }
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        onErrorMessage(rootError.localizedMessage ?: "Unable to sync data from server.")
        emit(fallback)
    }

    private val productsStream: Flow<List<ProductEntity>> =
        repository.observeProducts()
            .catchFirestoreErrors(emptyList())

    private val settingsStream: Flow<StoreSettingsEntity> =
        repository.observeSettings()
            .catchFirestoreErrors(StoreSettingsEntity())

    private val shopkeeperStream: Flow<ShopkeeperEntity?> =
        repository.observeShopkeeper(currentUserId)
            .onEach { isSessionInitializedFlow.value = true }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                isSessionInitializedFlow.value = true
                snackbarMessageFlow.value = (firestoreError ?: error).localizedMessage
                    ?: "Failed to load shop profile."
                emit(null)
            }

    private val customerOrdersStream: Flow<List<OrderEntity>> =
        repository.observeCustomerOrders(currentUserId)
            .onEach { incoming ->
                val updated = OrderAlertCoordinator.processCustomerOrders(
                    context = appContext,
                    uid = currentUserId,
                    incoming = incoming
                )
                if (updated.isNotEmpty()) {
                    latestOrderUpdateBannerFlow.value = updated.first()
                }
            }
            .catchFirestoreErrors(emptyList())

    private val teamOrdersStream: Flow<List<OrderEntity>> =
        loggedInStaffFlow.flatMapLatest { staff ->
            if (staff == null) {
                flowOf(emptyList())
            } else {
                repository.observeAllOrders()
                    .onEach { incoming ->
                        OrderAlertCoordinator.processTeamOrders(
                            context = appContext,
                            incoming = incoming
                        )
                    }
                    .catchFirestoreErrors(emptyList())
            }
        }

    private val staffMembersStream: Flow<List<StaffMemberEntity>> =
        loggedInStaffFlow.flatMapLatest { staff ->
            if (staff?.role == StaffRole.OWNER.name) {
                repository.observeStaffMembers()
                    .catchFirestoreErrors(emptyList())
            } else {
                flowOf(emptyList())
            }
        }

    private val hasTeamAccessStream: Flow<Boolean> =
        repository.observeHasTeamAccess(currentUserId)
            .onEach { hasAccess ->
                hasVerifiedTeamAccessFlow.value = hasAccess
                if (!hasAccess &&
                    !repository.isBootstrappedOwner() &&
                    OrderAlertPreferences.isTeamMonitorActive(appContext)
                ) {
                    OrderAlertPreferences.clearTeamMonitor(appContext)
                    OrderMonitorService.startOrUpdate(appContext)
                }
            }
            .catchFirestoreErrors(repository.isBootstrappedOwner())

    private data class CoreData(
        val products: List<ProductEntity>,
        val settings: StoreSettingsEntity,
        val shopkeeper: ShopkeeperEntity?,
        val customerOrders: List<OrderEntity>,
        val teamOrders: List<OrderEntity>,
        val staff: List<StaffMemberEntity>,
        val hasTeamAccess: Boolean
    )

    private data class SessionData(
        val storefrontTab: StorefrontTab,
        val cartQuantities: Map<String, Int>,
        val adminOrderFilter: AdminOrderFilter,
        val loggedInStaff: StaffMemberEntity?,
        val showPinDialog: Boolean,
        val pinError: String?,
        val showAdminDashboard: Boolean,
        val showShopkeeperProfileSheet: Boolean,
        val lastPlacedOrder: OrderEntity?,
        val latestOrderUpdateBanner: OrderEntity?,
        val backgroundAlertsEnabled: Boolean,
        val isPlacingOrder: Boolean,
        val snackbarMessage: String?,
        val isSessionInitialized: Boolean
    )

    private val coreDataFlow = combine(
        productsStream,
        settingsStream,
        shopkeeperStream,
        customerOrdersStream,
        teamOrdersStream,
        staffMembersStream,
        hasTeamAccessStream
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CoreData(
            products = values[0] as List<ProductEntity>,
            settings = values[1] as StoreSettingsEntity,
            shopkeeper = values[2] as ShopkeeperEntity?,
            customerOrders = values[3] as List<OrderEntity>,
            teamOrders = values[4] as List<OrderEntity>,
            staff = values[5] as List<StaffMemberEntity>,
            hasTeamAccess = values[6] as Boolean
        )
    }

    private val sessionDataFlow = combine(
        storefrontTabFlow,
        cartQuantitiesFlow,
        adminOrderFilterFlow,
        loggedInStaffFlow,
        showPinDialogFlow,
        pinErrorFlow,
        showAdminDashboardFlow,
        showShopkeeperProfileSheetFlow,
        lastPlacedOrderFlow,
        latestOrderUpdateBannerFlow,
        backgroundAlertsEnabledFlow,
        isPlacingOrderFlow,
        snackbarMessageFlow,
        isSessionInitializedFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SessionData(
            storefrontTab = values[0] as StorefrontTab,
            cartQuantities = values[1] as Map<String, Int>,
            adminOrderFilter = values[2] as AdminOrderFilter,
            loggedInStaff = values[3] as StaffMemberEntity?,
            showPinDialog = values[4] as Boolean,
            pinError = values[5] as String?,
            showAdminDashboard = values[6] as Boolean,
            showShopkeeperProfileSheet = values[7] as Boolean,
            lastPlacedOrder = values[8] as OrderEntity?,
            latestOrderUpdateBanner = values[9] as OrderEntity?,
            backgroundAlertsEnabled = values[10] as Boolean,
            isPlacingOrder = values[11] as Boolean,
            snackbarMessage = values[12] as String?,
            isSessionInitialized = values[13] as Boolean
        )
    }

    val uiState: StateFlow<K9UiState> = combine(coreDataFlow, sessionDataFlow) { core, session ->
        val pricedItems = core.products.mapNotNull { product ->
            val qty = session.cartQuantities[product.id] ?: 0
            if (qty > 0 && product.isOrderable) {
                PricingCalculator.calculateLineItem(
                    product = product,
                    customerType = CustomerType.WHOLESALE,
                    quantity = qty.coerceAtMost(product.stockQuantity),
                    bulkThreshold = core.settings.bulkThreshold
                )
            } else {
                null
            }
        }
        val totalItems = pricedItems.sumOf { it.quantity }
        val subtotal = pricedItems.sumOf { it.lineTotal }
        val totalSavings = pricedItems.sumOf { it.savingsAmount }
        val deliveryFee = if (totalItems > 0) core.settings.deliveryFee else 0
        val grandTotal = subtotal + deliveryFee

        val effectiveProfile = if (core.shopkeeper != null) {
            CustomerProfile(
                name = core.shopkeeper.shopName,
                phone = core.shopkeeper.phoneNumber,
                address = core.shopkeeper.fullAddress
            )
        } else {
            CustomerProfile()
        }

        K9UiState(
            products = core.products,
            settings = core.settings,
            customerType = CustomerType.WHOLESALE,
            storefrontTab = session.storefrontTab,
            cartQuantities = session.cartQuantities,
            pricedItems = pricedItems,
            totalItemCount = totalItems,
            subtotal = subtotal,
            totalSavings = totalSavings,
            deliveryFee = deliveryFee,
            grandTotal = grandTotal,
            customerProfile = effectiveProfile,
            loggedInShopkeeper = core.shopkeeper,
            isSessionInitialized = session.isSessionInitialized,
            showShopkeeperProfileSheet = session.showShopkeeperProfileSheet,
            orders = core.teamOrders,
            customerOrders = core.customerOrders,
            staffMembers = core.staff,
            adminOrderFilter = session.adminOrderFilter,
            loggedInStaff = session.loggedInStaff,
            showPinDialog = session.showPinDialog,
            pinError = session.pinError,
            showAdminDashboard = session.showAdminDashboard,
            lastPlacedOrder = session.lastPlacedOrder,
            latestOrderUpdateBanner = session.latestOrderUpdateBanner,
            backgroundAlertsEnabled = session.backgroundAlertsEnabled,
            canUseQuickAdminPin = repository.isBootstrappedOwner() || core.hasTeamAccess,
            isPlacingOrder = session.isPlacingOrder,
            snackbarMessage = session.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = K9UiState()
    )

    fun loginOrSaveShopkeeper(
        phoneNumber: String,
        shopName: String,
        contactName: String,
        deliveryAddress: String,
        locality: String,
        onComplete: () -> Unit = {}
    ) {
        val cleanPhone = K9FirestoreRepository.normalizePhoneForRule(phoneNumber)
        if (cleanPhone.length !in 10..15) {
            snackbarMessageFlow.value = "Please enter a valid 10-digit mobile number."
            return
        }
        if (shopName.isBlank() || deliveryAddress.isBlank()) {
            snackbarMessageFlow.value = "Please enter your Shop Name and Delivery Address."
            return
        }
        viewModelScope.launch {
            val result = repository.loginOrSaveShopkeeper(
                ShopkeeperEntity(
                    userId = currentUserId,
                    phoneNumber = cleanPhone,
                    shopName = shopName,
                    contactName = contactName,
                    deliveryAddress = deliveryAddress,
                    locality = locality
                )
            )
            result.fold(
                onSuccess = { saved ->
                    showShopkeeperProfileSheetFlow.value = false
                    snackbarMessageFlow.value = "Saved shop profile for ${saved.shopName}"
                    onComplete()
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Unable to save shop profile."
                }
            )
        }
    }

    fun openShopkeeperProfileSheet() {
        showShopkeeperProfileSheetFlow.value = true
    }

    fun dismissShopkeeperProfileSheet() {
        showShopkeeperProfileSheetFlow.value = false
    }

    fun setStorefrontTab(tab: StorefrontTab) {
        storefrontTabFlow.value = tab
    }

    fun incrementQuantity(product: ProductEntity) {
        val state = uiState.value
        if (!state.settings.isStoreOpen) {
            snackbarMessageFlow.value = "Store is currently closed."
            return
        }
        if (!product.isOrderable) {
            snackbarMessageFlow.value = "${product.name} is currently out of stock."
            return
        }
        val current = cartQuantitiesFlow.value[product.id] ?: 0
        if (current >= product.stockQuantity) {
            snackbarMessageFlow.value = "Only ${product.stockQuantity} cups of ${product.name} in stock."
            return
        }
        val updated = cartQuantitiesFlow.value.toMutableMap()
        updated[product.id] = current + 1
        cartQuantitiesFlow.value = updated
    }

    fun decrementQuantity(productId: String) {
        val current = cartQuantitiesFlow.value[productId] ?: 0
        if (current <= 0) return
        val updated = cartQuantitiesFlow.value.toMutableMap()
        if (current <= 1) {
            updated.remove(productId)
        } else {
            updated[productId] = current - 1
        }
        cartQuantitiesFlow.value = updated
    }

    fun addQuantity(product: ProductEntity, delta: Int) {
        val state = uiState.value
        if (!state.settings.isStoreOpen) {
            snackbarMessageFlow.value = "Store is currently closed."
            return
        }
        if (!product.isOrderable) {
            snackbarMessageFlow.value = "${product.name} is currently out of stock."
            return
        }
        val current = cartQuantitiesFlow.value[product.id] ?: 0
        setQuantity(product, current + delta)
    }

    fun setQuantity(product: ProductEntity, rawQuantity: Int) {
        val state = uiState.value
        if (!state.settings.isStoreOpen && rawQuantity > 0) {
            snackbarMessageFlow.value = "Store is currently closed."
            return
        }
        if (!product.isOrderable && rawQuantity > 0) {
            snackbarMessageFlow.value = "${product.name} is currently out of stock."
            return
        }
        val clamped = rawQuantity.coerceIn(0, product.stockQuantity)
        if (rawQuantity > product.stockQuantity) {
            snackbarMessageFlow.value = "Adjusted to max available stock (${product.stockQuantity} cups)."
        }
        val updated = cartQuantitiesFlow.value.toMutableMap()
        if (clamped == 0) {
            updated.remove(product.id)
        } else {
            updated[product.id] = clamped
        }
        cartQuantitiesFlow.value = updated
    }

    fun reorderFromOrder(order: OrderEntity) {
        val state = uiState.value
        if (!state.settings.isStoreOpen) {
            snackbarMessageFlow.value = "Store is currently closed."
            return
        }
        val snapshots = if (order.items.isNotEmpty()) {
            order.items
        } else {
            OrderItemSnapshot.fromJson(order.itemsJson)
        }
        val productMap = state.products.associateBy { it.id }
        val updatedCart = mutableMapOf<String, Int>()
        var adjustedForStock = false

        snapshots.forEach { item ->
            val product = productMap[item.productId]
            if (product != null && product.isOrderable) {
                val clamped = item.quantity.coerceIn(0, product.stockQuantity)
                if (clamped < item.quantity) adjustedForStock = true
                if (clamped > 0) updatedCart[product.id] = clamped
            } else {
                adjustedForStock = true
            }
        }

        if (updatedCart.isEmpty()) {
            snackbarMessageFlow.value = "Items from ${order.orderId} are currently out of stock."
            return
        }

        cartQuantitiesFlow.value = updatedCart
        storefrontTabFlow.value = StorefrontTab.MENU
        snackbarMessageFlow.value = if (adjustedForStock) {
            "Loaded available quantities from ${order.orderId} into cart."
        } else {
            "Loaded items from ${order.orderId} into cart."
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        upiRefNumber: String,
        upiConfirmedCheck: Boolean,
        onSuccess: () -> Unit
    ) {
        if (isPlacingOrderFlow.value) return
        val state = uiState.value
        if (!state.settings.isStoreOpen) {
            snackbarMessageFlow.value = "Store is currently closed. Unable to place order."
            return
        }
        if (state.pricedItems.isEmpty()) {
            snackbarMessageFlow.value = "Your cart is empty."
            return
        }
        if (state.subtotal < state.settings.minOrderValue) {
            snackbarMessageFlow.value = "Minimum order value is ₹${state.settings.minOrderValue}."
            return
        }
        if (customerName.isBlank() || customerPhone.isBlank() || deliveryAddress.isBlank()) {
            snackbarMessageFlow.value = "Please enter your shop name, phone number, and delivery address."
            return
        }
        if (paymentMethod == PaymentMethod.UPI && upiRefNumber.isBlank() && !upiConfirmedCheck) {
            snackbarMessageFlow.value = "Please enter your UPI Reference ID or confirm payment."
            return
        }

        val snapshots = PricingCalculator.buildOrderSnapshots(
            products = state.products,
            cartQuantities = state.cartQuantities,
            customerType = CustomerType.WHOLESALE,
            bulkThreshold = state.settings.bulkThreshold
        )
        val subtotal = snapshots.sumOf { it.lineTotal }
        val deliveryFee = state.settings.deliveryFee
        val total = subtotal + deliveryFee
        val dateCode = SimpleDateFormat("ddMM", Locale.US).format(Date())
        val randomCode = (1000..9999).random()
        val orderId = "K9-$dateCode-$randomCode"
        val initialStatus = if (paymentMethod == PaymentMethod.UPI) {
            PaymentStatus.UPI_VERIFY.name
        } else {
            PaymentStatus.COD_PENDING.name
        }

        val order = OrderEntity(
            orderId = orderId,
            userId = currentUserId,
            createdAtMillis = System.currentTimeMillis(),
            customerType = CustomerType.WHOLESALE.name,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            deliveryAddress = deliveryAddress.trim(),
            itemsJson = OrderItemSnapshot.toJson(snapshots),
            items = snapshots,
            subtotal = subtotal,
            deliveryFee = deliveryFee,
            totalAmount = total,
            paymentMethod = paymentMethod.name,
            upiRefNumber = upiRefNumber.trim(),
            upiConfirmedCheck = upiConfirmedCheck,
            paymentStatus = initialStatus,
            orderStatus = OrderStatus.NEW.name
        )

        isPlacingOrderFlow.value = true
        viewModelScope.launch {
            val result = repository.placeOrderTransaction(order, snapshots)
            isPlacingOrderFlow.value = false
            result.fold(
                onSuccess = { savedOrder ->
                    cartQuantitiesFlow.value = emptyMap()
                    lastPlacedOrderFlow.value = savedOrder
                    OrderAlertCoordinator.recordPlacedCustomerOrder(
                        context = appContext,
                        uid = currentUserId,
                        order = savedOrder
                    )
                    OrderAlertCoordinator.markTeamOrderKnown(
                        context = appContext,
                        orderId = savedOrder.orderId
                    )
                    NotificationHelper.notifyNewOrder(appContext, savedOrder)
                    if (paymentMethod == PaymentMethod.UPI) {
                        NotificationHelper.notifyUpiPaymentSubmitted(appContext, savedOrder)
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Unable to place order online. Please check connection."
                }
            )
        }
    }

    fun dismissOrderConfirmation() {
        lastPlacedOrderFlow.value = null
    }

    fun onLogoTapped() {
        if (!canOpenAdminEntry()) {
            logoTapTimestamps.clear()
            return
        }
        val now = System.currentTimeMillis()
        logoTapTimestamps.addLast(now)
        while (logoTapTimestamps.isNotEmpty() && now - logoTapTimestamps.first() > 2500L) {
            logoTapTimestamps.removeFirst()
        }
        if (logoTapTimestamps.size >= 5) {
            logoTapTimestamps.clear()
            openAdminEntry()
        }
    }

    fun openAdminFromDeepLink() {
        if (!canOpenAdminEntry()) {
            snackbarMessageFlow.value = "Admin access is restricted on customer phones."
            return
        }
        openAdminEntry()
    }

    fun openOrdersFromDeepLink() {
        showAdminDashboardFlow.value = false
        storefrontTabFlow.value = StorefrontTab.MY_ORDERS
        latestOrderUpdateBannerFlow.value = null
    }

    fun dismissOrderUpdateBanner() {
        latestOrderUpdateBannerFlow.value = null
    }

    private fun canOpenAdminEntry(): Boolean {
        if (repository.isBootstrappedOwner() || hasVerifiedTeamAccessFlow.value) {
            return true
        }
        return uiState.value.loggedInShopkeeper == null
    }

    private fun openAdminEntry() {
        if (loggedInStaffFlow.value != null) {
            showAdminDashboardFlow.value = true
        } else {
            pinErrorFlow.value = null
            showPinDialogFlow.value = true
        }
    }

    fun dismissPinDialog() {
        showPinDialogFlow.value = false
        pinErrorFlow.value = null
    }

    fun submitPin(pin: String) {
        if (!repository.isBootstrappedOwner() && !hasVerifiedTeamAccessFlow.value) {
            pinErrorFlow.value = "Admin PIN is disabled on customer accounts. Team members must use Mobile No. & PIN."
            return
        }
        viewModelScope.launch {
            val result = repository.authenticateByPin(pin)
            result.fold(
                onSuccess = { staff ->
                    if (staff != null) {
                        loggedInStaffFlow.value = staff
                        hasVerifiedTeamAccessFlow.value = true
                        showPinDialogFlow.value = false
                        pinErrorFlow.value = null
                        showAdminDashboardFlow.value = true
                        OrderAlertPreferences.setTeamMonitorActive(
                            context = appContext,
                            active = true,
                            uid = currentUserId,
                            staffName = staff.name,
                            role = staff.role
                        )
                        OrderMonitorService.startOrUpdate(appContext)
                    } else {
                        pinErrorFlow.value = "Invalid PIN. Please try again."
                    }
                },
                onFailure = { err ->
                    pinErrorFlow.value = err.message ?: "Unable to verify PIN right now."
                }
            )
        }
    }

    fun submitMobileLogin(phoneNumber: String, pin: String) {
        viewModelScope.launch {
            val result = repository.authenticateByPhoneAndPin(phoneNumber, pin)
            result.fold(
                onSuccess = { staff ->
                    if (staff != null) {
                        loggedInStaffFlow.value = staff
                        hasVerifiedTeamAccessFlow.value = true
                        showPinDialogFlow.value = false
                        pinErrorFlow.value = null
                        showAdminDashboardFlow.value = true
                        OrderAlertPreferences.setTeamMonitorActive(
                            context = appContext,
                            active = true,
                            uid = currentUserId,
                            staffName = staff.name,
                            role = staff.role
                        )
                        OrderMonitorService.startOrUpdate(appContext)
                    } else {
                        pinErrorFlow.value = "Invalid mobile number or PIN."
                    }
                },
                onFailure = { err ->
                    pinErrorFlow.value = err.message ?: "Unable to verify credentials right now."
                }
            )
        }
    }

    fun logoutAdmin() {
        loggedInStaffFlow.value = null
        showAdminDashboardFlow.value = false
        adminOrderFilterFlow.value = AdminOrderFilter.ALL
        OrderAlertPreferences.clearTeamMonitor(appContext)
        OrderMonitorService.startOrUpdate(appContext)
    }

    fun closeAdminDashboardKeepSession() {
        showAdminDashboardFlow.value = false
    }

    fun setAdminOrderFilter(filter: AdminOrderFilter) {
        adminOrderFilterFlow.value = filter
    }

    fun respondToOrder(
        order: OrderEntity,
        orderStatus: OrderStatus,
        responseNote: String,
        estimatedDelivery: String = order.estimatedDelivery
    ) {
        val staff = loggedInStaffFlow.value ?: return
        val roleLabel = StaffRole.fromString(staff.role).displayName
        val responder = "${staff.name} ($roleLabel)"
        viewModelScope.launch {
            val result = repository.respondToOrder(
                orderId = order.orderId,
                orderStatus = orderStatus,
                responseNote = responseNote,
                estimatedDelivery = estimatedDelivery,
                respondedBy = responder
            )
            result.fold(
                onSuccess = {
                    NotificationHelper.notifyOrderResponse(
                        context = appContext,
                        order = order,
                        status = orderStatus,
                        responseNote = responseNote,
                        estimatedDelivery = estimatedDelivery,
                        respondedBy = staff.name
                    )
                    snackbarMessageFlow.value = "Updated ${order.orderId} to ${orderStatus.displayLabel}."
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Failed to update order."
                }
            )
        }
    }

    fun cancelCustomerOrder(order: OrderEntity, reason: String) {
        if (!order.canCustomerCancel) {
            snackbarMessageFlow.value = "This order can no longer be cancelled."
            return
        }
        viewModelScope.launch {
            val result = repository.cancelCustomerOrder(order.orderId, reason)
            result.fold(
                onSuccess = { savedNote ->
                    val updatedLocal = order.copy(
                        orderStatus = OrderStatus.CANCELLED.name,
                        adminResponseNote = savedNote,
                        estimatedDelivery = "",
                        respondedBy = "Customer",
                        respondedAtMillis = System.currentTimeMillis()
                    )
                    OrderAlertCoordinator.recordPlacedCustomerOrder(
                        context = appContext,
                        uid = currentUserId,
                        order = updatedLocal
                    )
                    snackbarMessageFlow.value = "Order ${order.orderId} cancelled."
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Unable to cancel order."
                }
            )
        }
    }

    fun restoreCancelledOrderStock(order: OrderEntity) {
        val staff = loggedInStaffFlow.value ?: return
        if (StaffRole.fromString(staff.role) != StaffRole.OWNER) {
            snackbarMessageFlow.value = "Only Owner can restore inventory stock."
            return
        }
        viewModelScope.launch {
            val result = repository.restoreCancelledOrderStock(order)
            result.fold(
                onSuccess = {
                    snackbarMessageFlow.value = "Restored product stock from cancelled order ${order.orderId}."
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Unable to restore stock."
                }
            )
        }
    }

    fun markCashCollected(order: OrderEntity) {
        val staff = loggedInStaffFlow.value ?: return
        val roleLabel = StaffRole.fromString(staff.role).displayName
        val confirmer = "${staff.name} ($roleLabel)"
        viewModelScope.launch {
            val result = repository.markOrderPaid(
                orderId = order.orderId,
                status = PaymentStatus.PAID_CASH,
                confirmedBy = confirmer
            )
            result.fold(
                onSuccess = {
                    NotificationHelper.notifyPaymentConfirmed(
                        context = appContext,
                        order = order,
                        status = PaymentStatus.PAID_CASH,
                        confirmedBy = confirmer
                    )
                    snackbarMessageFlow.value = "Order ${order.orderId} marked Cash Collected by ${staff.name}."
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Failed to mark cash collected."
                }
            )
        }
    }

    fun verifyUpiPaid(order: OrderEntity) {
        val staff = loggedInStaffFlow.value ?: return
        val roleLabel = StaffRole.fromString(staff.role).displayName
        val confirmer = "${staff.name} ($roleLabel)"
        viewModelScope.launch {
            val result = repository.markOrderPaid(
                orderId = order.orderId,
                status = PaymentStatus.PAID_UPI,
                confirmedBy = confirmer
            )
            result.fold(
                onSuccess = {
                    NotificationHelper.notifyPaymentConfirmed(
                        context = appContext,
                        order = order,
                        status = PaymentStatus.PAID_UPI,
                        confirmedBy = confirmer
                    )
                    snackbarMessageFlow.value = "UPI payment verified for ${order.orderId}."
                },
                onFailure = { err ->
                    snackbarMessageFlow.value = err.message ?: "Failed to verify UPI payment."
                }
            )
        }
    }

    fun onNotificationPermissionGranted() {
        OrderMonitorService.startOrUpdate(appContext)
    }

    fun toggleBackgroundAlerts(enabled: Boolean) {
        OrderAlertPreferences.setBackgroundAlertsEnabled(appContext, enabled)
        backgroundAlertsEnabledFlow.value = enabled
        if (enabled) {
            OrderMonitorService.startOrUpdate(appContext)
            snackbarMessageFlow.value = "Sleep mode order alerts enabled."
        } else {
            OrderSyncReceiver.cancelScheduledChecks(appContext)
            OrderMonitorService.stop(appContext)
            snackbarMessageFlow.value = "Background order alerts paused."
        }
    }

    fun sendTestNotification() {
        val sent = NotificationHelper.sendTestAlert(appContext)
        snackbarMessageFlow.value = if (sent) {
            "Test notification sent!"
        } else {
            "Please allow notification permission to receive order & payment alerts."
        }
    }

    fun deleteOrder(orderId: String) {
        val staff = loggedInStaffFlow.value ?: return
        if (StaffRole.fromString(staff.role) != StaffRole.OWNER) {
            snackbarMessageFlow.value = "Only Owner can delete orders."
            return
        }
        viewModelScope.launch {
            val result = repository.deleteOrder(orderId)
            result.fold(
                onSuccess = { snackbarMessageFlow.value = "Order $orderId deleted." },
                onFailure = { err -> snackbarMessageFlow.value = err.message ?: "Failed to delete order." }
            )
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch {
            val result = repository.updateProduct(product)
            result.fold(
                onSuccess = { snackbarMessageFlow.value = "Saved changes for ${product.name}." },
                onFailure = { err -> snackbarMessageFlow.value = err.message ?: "Failed to save product." }
            )
        }
    }

    fun updateSettings(settings: StoreSettingsEntity) {
        viewModelScope.launch {
            val result = repository.updateSettings(settings)
            result.fold(
                onSuccess = { snackbarMessageFlow.value = "Store settings updated." },
                onFailure = { err -> snackbarMessageFlow.value = err.message ?: "Failed to update settings." }
            )
        }
    }

    fun saveStaffMember(staff: StaffMemberEntity, onResult: (Boolean, String?) -> Unit) {
        val currentRoster = uiState.value.staffMembers
        viewModelScope.launch {
            val result = repository.saveStaffMember(staff, currentRoster)
            result.fold(
                onSuccess = {
                    snackbarMessageFlow.value = "Staff PIN saved for ${staff.name}."
                    onResult(true, null)
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "Unable to save staff PIN.")
                }
            )
        }
    }

    fun deleteStaffMember(staff: StaffMemberEntity) {
        val current = loggedInStaffFlow.value
        if (current != null && current.id == staff.id) {
            snackbarMessageFlow.value = "You cannot delete your own active session."
            return
        }
        val currentRoster = uiState.value.staffMembers
        viewModelScope.launch {
            val result = repository.deleteStaffMember(staff, currentRoster)
            result.fold(
                onSuccess = { snackbarMessageFlow.value = "Removed ${staff.name}." },
                onFailure = { err -> snackbarMessageFlow.value = err.message ?: "Unable to remove staff." }
            )
        }
    }

    fun consumeSnackbar() {
        snackbarMessageFlow.value = null
    }

    companion object {
        fun factory(
            appContext: Context,
            repository: K9FirestoreRepository,
            currentUserId: String,
            currentUserEmail: String
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return K9ViewModel(
                    appContext = appContext.applicationContext,
                    repository = repository,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                ) as T
            }
        }
    }
}
