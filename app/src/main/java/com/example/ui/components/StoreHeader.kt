package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ShopkeeperEntity
import com.example.ui.StorefrontTab
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.SoftButterYellow
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmButterTint
import com.example.ui.theme.WarmOutline

@Composable
fun StoreHeader(
    selectedTab: StorefrontTab,
    orderCount: Int,
    isStoreOpen: Boolean,
    bulkThreshold: Int,
    loggedInShopkeeper: ShopkeeperEntity?,
    onOpenShopProfile: () -> Unit,
    onTabChange: (StorefrontTab) -> Unit,
    onLogoTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(WarmButterTint.copy(alpha = 0.72f), CreamBackground)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Tapping the store logo 5 times quickly opens the hidden Admin PIN screen
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onLogoTap
                    )
                    .padding(vertical = 4.dp)
                    .testTag("store_logo_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .border(1.dp, WarmOutline, RoundedCornerShape(14.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_k9_logo),
                        contentDescription = "K9 Dairy Delights logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(6.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepNavy
                    )
                    Text(
                        text = stringResource(id = R.string.store_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedBrownText
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Open / Closed status badge
            Surface(
                shape = CircleShape,
                color = if (isStoreOpen) FreshGreenContainer else AlertRedContainer,
                border = BorderStroke(
                    1.dp,
                    if (isStoreOpen) FreshGreen.copy(alpha = 0.35f) else AlertRed.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isStoreOpen) FreshGreen else AlertRed)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isStoreOpen) "Open" else "Closed",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isStoreOpen) FreshGreen else AlertRed
                    )
                }
            }
        }

        AnimatedVisibility(visible = !isStoreOpen) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(14.dp),
                color = AlertRedContainer,
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AlertRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(id = R.string.store_closed_banner),
                        style = MaterialTheme.typography.titleSmall,
                        color = AlertRed
                    )
                }
            }
        }

        if (loggedInShopkeeper != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenShopProfile)
                    .testTag("shopkeeper_profile_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Store,
                            contentDescription = null,
                            tint = DeepNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${loggedInShopkeeper.shopName} • ${loggedInShopkeeper.phoneNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepNavy,
                                maxLines = 1
                            )
                            Text(
                                text = loggedInShopkeeper.fullAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedBrownText,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit shop profile",
                            tint = WarmBrown,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Profile",
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmBrown
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Shopkeeper Navigation Switcher: Order Menu vs My Orders
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CreamSurface,
            border = BorderStroke(1.dp, WarmOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HeaderTabPill(
                    selected = selectedTab == StorefrontTab.MENU,
                    label = "Order Menu",
                    icon = Icons.Outlined.Storefront,
                    onClick = { onTabChange(StorefrontTab.MENU) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_order_menu")
                )
                HeaderTabPill(
                    selected = selectedTab == StorefrontTab.MY_ORDERS,
                    label = if (orderCount > 0) "My Orders ($orderCount)" else "My Orders",
                    icon = Icons.Outlined.ReceiptLong,
                    onClick = { onTabChange(StorefrontTab.MY_ORDERS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_my_orders")
                )
            }
        }

        AnimatedVisibility(visible = selectedTab == StorefrontTab.MENU) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(12.dp),
                color = SoftButterYellow.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, WarmBrown.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = WarmBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Wholesale Rates: Order $bulkThreshold+ cups of Sweet or Plain Dhoi for bulk discount pricing!",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmBrown
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderTabPill(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DeepNavy else Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) SoftButterYellow else MutedBrownText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (selected) Color.White else MutedBrownText,
                maxLines = 1
            )
        }
    }
}
