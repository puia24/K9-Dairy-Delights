package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOutGoogleAccount
import com.example.data.repository.K9FirestoreRepository
import com.example.service.OrderAlertPreferences
import com.example.service.OrderMonitorService
import com.example.service.OrderSyncReceiver
import com.example.ui.K9ViewModel
import com.example.ui.components.AdminPinDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ShopkeeperPortalScreen
import com.example.ui.screens.StorefrontScreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    private var pendingAdminDeepLink by mutableStateOf(false)
    private var pendingOrdersDeepLink by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkDeepLink(intent)

        setContent {
            MyApplicationTheme {
                K9AppRoot(
                    pendingAdminDeepLink = pendingAdminDeepLink,
                    onConsumeAdminDeepLink = { pendingAdminDeepLink = false },
                    pendingOrdersDeepLink = pendingOrdersDeepLink,
                    onConsumeOrdersDeepLink = { pendingOrdersDeepLink = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        checkDeepLink(intent)
    }

    private fun checkDeepLink(intent: Intent?) {
        val adminParam = intent?.data?.getQueryParameter("admin")
        if (adminParam == "k9") {
            pendingAdminDeepLink = true
        }
        val tabParam = intent?.data?.getQueryParameter("tab")
        if (tabParam == "orders") {
            pendingOrdersDeepLink = true
        }
    }
}

@Composable
private fun K9AppRoot(
    pendingAdminDeepLink: Boolean,
    onConsumeAdminDeepLink: () -> Unit,
    pendingOrdersDeepLink: Boolean,
    onConsumeOrdersDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    val currentUser by remember { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var autoSignInChecking by remember { mutableStateOf(currentUser == null) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecking = false },
                onUnauthenticated = { autoSignInChecking = false },
                scope = scope
            )
        } else {
            autoSignInChecking = false
        }
    }

    if (currentUser == null) {
        if (autoSignInChecking) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DeepNavy)
            }
        } else {
            AuthScreen(
                onAuthSuccess = { autoSignInChecking = false }
            )
        }
    } else {
        val user = currentUser!!
        val uid = user.uid
        val email = user.email.orEmpty()

        key(uid) {
            val appContext = context.applicationContext
            val repository = remember(uid) { K9FirestoreRepository(appContext) }
            val k9ViewModel: K9ViewModel = viewModel(
                key = uid,
                factory = K9ViewModel.factory(
                    appContext = appContext,
                    repository = repository,
                    currentUserId = uid,
                    currentUserEmail = email
                )
            )
            val uiState by k9ViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(pendingAdminDeepLink) {
                if (pendingAdminDeepLink) {
                    k9ViewModel.openAdminFromDeepLink()
                    onConsumeAdminDeepLink()
                }
            }

            LaunchedEffect(pendingOrdersDeepLink) {
                if (pendingOrdersDeepLink) {
                    k9ViewModel.openOrdersFromDeepLink()
                    onConsumeOrdersDeepLink()
                }
            }

            val onSignOut: () -> Unit = {
                OrderAlertPreferences.clearTeamMonitor(appContext)
                OrderSyncReceiver.cancelScheduledChecks(appContext)
                OrderMonitorService.stop(appContext)
                signOutGoogleAccount(context = context, scope = scope)
            }

            if (uiState.showAdminDashboard && uiState.loggedInStaff != null) {
                AdminDashboardScreen(
                    loggedInStaff = uiState.loggedInStaff!!,
                    orders = uiState.orders,
                    products = uiState.products,
                    settings = uiState.settings,
                    staffMembers = uiState.staffMembers,
                    adminOrderFilter = uiState.adminOrderFilter,
                    onSetOrderFilter = k9ViewModel::setAdminOrderFilter,
                    onMarkCashCollected = k9ViewModel::markCashCollected,
                    onVerifyUpiPaid = k9ViewModel::verifyUpiPaid,
                    onRespondToOrder = k9ViewModel::respondToOrder,
                    onRestoreOrderStock = k9ViewModel::restoreCancelledOrderStock,
                    onDeleteOrder = k9ViewModel::deleteOrder,
                    onSaveSettings = k9ViewModel::updateSettings,
                    onSaveProduct = k9ViewModel::updateProduct,
                    onSaveStaff = k9ViewModel::saveStaffMember,
                    onDeleteStaff = k9ViewModel::deleteStaffMember,
                    onBackToStore = k9ViewModel::closeAdminDashboardKeepSession,
                    onLogout = k9ViewModel::logoutAdmin,
                    backgroundAlertsEnabled = uiState.backgroundAlertsEnabled,
                    onToggleBackgroundAlerts = k9ViewModel::toggleBackgroundAlerts,
                    onNotificationPermissionGranted = k9ViewModel::onNotificationPermissionGranted,
                    onSendTestNotification = k9ViewModel::sendTestNotification,
                    snackbarMessage = uiState.snackbarMessage,
                    onConsumeSnackbar = k9ViewModel::consumeSnackbar
                )
            } else if (!uiState.isSessionInitialized) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CreamBackground),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeepNavy)
                }
            } else if (uiState.loggedInShopkeeper == null) {
                ShopkeeperPortalScreen(
                    signedInEmail = email,
                    snackbarMessage = uiState.snackbarMessage,
                    onConsumeSnackbar = k9ViewModel::consumeSnackbar,
                    onLogoTap = k9ViewModel::onLogoTapped,
                    onSignOutGoogle = onSignOut,
                    onLoginOrSave = { phone, shopName, contactName, address, locality ->
                        k9ViewModel.loginOrSaveShopkeeper(
                            phoneNumber = phone,
                            shopName = shopName,
                            contactName = contactName,
                            deliveryAddress = address,
                            locality = locality
                        )
                    }
                )
            } else {
                StorefrontScreen(
                    uiState = uiState,
                    onTabChange = k9ViewModel::setStorefrontTab,
                    onOpenShopProfile = k9ViewModel::openShopkeeperProfileSheet,
                    onDismissShopProfile = k9ViewModel::dismissShopkeeperProfileSheet,
                    signedInEmail = email,
                    onSaveShopProfile = { phone, shopName, contactName, address, locality ->
                        k9ViewModel.loginOrSaveShopkeeper(
                            phoneNumber = phone,
                            shopName = shopName,
                            contactName = contactName,
                            deliveryAddress = address,
                            locality = locality
                        )
                    },
                    onSignOutGoogle = onSignOut,
                    onLogoTap = k9ViewModel::onLogoTapped,
                    onIncrement = k9ViewModel::incrementQuantity,
                    onDecrement = k9ViewModel::decrementQuantity,
                    onAddDelta = k9ViewModel::addQuantity,
                    onSetQuantity = k9ViewModel::setQuantity,
                    onReorder = k9ViewModel::reorderFromOrder,
                    onCancelOrder = k9ViewModel::cancelCustomerOrder,
                    onSaveProfile = { _, _, _ -> },
                    onPlaceOrder = k9ViewModel::placeOrder,
                    onDismissOrderSuccess = k9ViewModel::dismissOrderConfirmation,
                    onDismissOrderUpdateBanner = k9ViewModel::dismissOrderUpdateBanner,
                    onNotificationPermissionGranted = k9ViewModel::onNotificationPermissionGranted,
                    onConsumeSnackbar = k9ViewModel::consumeSnackbar
                )
            }

            if (uiState.showPinDialog) {
                AdminPinDialog(
                    errorMessage = uiState.pinError,
                    onDismiss = k9ViewModel::dismissPinDialog,
                    onSubmitPin = k9ViewModel::submitPin,
                    onSubmitMobileLogin = k9ViewModel::submitMobileLogin,
                    signedInEmail = email,
                    allowQuickPin = uiState.canUseQuickAdminPin
                )
            }
        }
    }
}
