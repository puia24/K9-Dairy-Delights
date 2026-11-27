package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ShopkeeperEntity
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.SoftButterYellow
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmButterTint
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline

@Composable
fun ShopkeeperPortalScreen(
    signedInEmail: String,
    snackbarMessage: String?,
    onConsumeSnackbar: () -> Unit,
    onLogoTap: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onLoginOrSave: (
        phone: String,
        shopName: String,
        contactName: String,
        address: String,
        locality: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var phone by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var locality by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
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
                .background(
                    Brush.verticalGradient(
                        colors = listOf(WarmButterTint.copy(alpha = 0.72f), CreamBackground)
                    )
                )
                .padding(bottom = innerPadding.calculateBottomPadding())
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Clickable K9 Logo Header (5 quick taps also opens Admin Console)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onLogoTap
                        )
                        .padding(vertical = 4.dp)
                        .testTag("portal_logo_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(64.dp)
                            .border(1.dp, WarmOutline, RoundedCornerShape(16.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_k9_logo),
                            contentDescription = "K9 Dairy Delights logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = DeepNavy
                        )
                        Text(
                            text = stringResource(id = R.string.store_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedBrownText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = WarmCardSurface,
                    border = BorderStroke(1.dp, WarmOutline),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftButterYellow.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "Shopkeeper Login & Profile",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Text(
                            text = "Complete Your Shop Profile",
                            style = MaterialTheme.typography.headlineSmall,
                            color = DeepNavy
                        )
                        Text(
                            text = "Enter your mobile number and shop details once. Your profile syncs online whenever you sign in.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedBrownText
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { input ->
                                phone = input.filter { it.isDigit() }.take(10)
                                formError = null
                            },
                            label = { Text("Mobile Number (10 digits)") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_phone_input")
                        )

                        OutlinedTextField(
                            value = shopName,
                            onValueChange = {
                                shopName = it
                                formError = null
                            },
                            label = { Text("Shop / Store Name *") },
                            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_shop_name_input")
                        )

                        OutlinedTextField(
                            value = contactName,
                            onValueChange = { contactName = it },
                            label = { Text("Owner / Contact Name (Optional)") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_contact_name_input")
                        )

                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = {
                                deliveryAddress = it
                                formError = null
                            },
                            label = { Text("Shop Address / Street *") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_address_input")
                        )

                        OutlinedTextField(
                            value = locality,
                            onValueChange = { locality = it },
                            label = { Text("Locality / Area (e.g., Republic Venglai, Aizawl)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_locality_input")
                        )

                        if (formError != null) {
                            Text(
                                text = formError!!,
                                style = MaterialTheme.typography.labelLarge,
                                color = AlertRed
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                when {
                                    phone.length < 10 -> formError = "Please enter a valid 10-digit mobile number."
                                    shopName.isBlank() -> formError = "Please enter your Shop / Store Name."
                                    deliveryAddress.isBlank() -> formError = "Please enter your Shop Address."
                                    else -> {
                                        onLoginOrSave(
                                            phone,
                                            shopName,
                                            contactName,
                                            deliveryAddress,
                                            locality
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
                                .testTag("portal_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save Shop & Enter Wholesale Store",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (signedInEmail.isNotBlank()) {
                            TextButton(
                                onClick = onSignOutGoogle,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = "Signed in as $signedInEmail • Switch Account",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedBrownText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopkeeperProfileSheet(
    shopkeeper: ShopkeeperEntity,
    signedInEmail: String,
    onDismiss: () -> Unit,
    onSave: (
        phone: String,
        shopName: String,
        contactName: String,
        address: String,
        locality: String
    ) -> Unit,
    onSignOutGoogle: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var phone by remember(shopkeeper.phoneNumber) { mutableStateOf(shopkeeper.phoneNumber) }
    var shopName by remember(shopkeeper.shopName) { mutableStateOf(shopkeeper.shopName) }
    var contactName by remember(shopkeeper.contactName) { mutableStateOf(shopkeeper.contactName) }
    var address by remember(shopkeeper.deliveryAddress) { mutableStateOf(shopkeeper.deliveryAddress) }
    var locality by remember(shopkeeper.locality) { mutableStateOf(shopkeeper.locality) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreamBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Shop Profile & Account",
                style = MaterialTheme.typography.headlineSmall,
                color = DeepNavy
            )
            if (signedInEmail.isNotBlank()) {
                Text(
                    text = "Google Account: $signedInEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedBrownText
                )
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { input ->
                    phone = input.filter { it.isDigit() }.take(10)
                    error = null
                },
                label = { Text("Mobile Number (10 digits)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = shopName,
                onValueChange = {
                    shopName = it
                    error = null
                },
                label = { Text("Shop / Store Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it },
                label = { Text("Owner / Contact Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    error = null
                },
                label = { Text("Shop Address") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = locality,
                onValueChange = { locality = it },
                label = { Text("Locality / Area") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(text = error!!, style = MaterialTheme.typography.labelLarge, color = AlertRed)
            }

            Button(
                onClick = {
                    when {
                        phone.length < 10 -> error = "Valid 10-digit mobile number is required."
                        shopName.isBlank() -> error = "Shop name is required."
                        address.isBlank() -> error = "Shop address is required."
                        else -> onSave(
                            phone,
                            shopName,
                            contactName,
                            address,
                            locality
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Shop Details", style = MaterialTheme.typography.titleSmall)
            }

            OutlinedButton(
                onClick = onSignOutGoogle,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("shopkeeper_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign Out / Switch Google Account")
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
