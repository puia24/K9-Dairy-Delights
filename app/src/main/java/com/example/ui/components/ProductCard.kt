package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerType
import com.example.data.model.ProductEntity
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
import com.example.ui.theme.SoftButterYellow
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmButterTint
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.util.PricingCalculator

@Composable
fun ProductCard(
    product: ProductEntity,
    customerType: CustomerType,
    quantity: Int,
    bulkThreshold: Int,
    isStoreOpen: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onAddDelta: (Int) -> Unit,
    onSetQuantity: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineItem = PricingCalculator.calculateLineItem(
        product = product,
        customerType = customerType,
        quantity = quantity,
        bulkThreshold = bulkThreshold
    )
    val basePrice = if (customerType == CustomerType.WHOLESALE) product.wholesalePrice else product.retailPrice
    val displayUnitPrice = if (quantity > 0) lineItem.unitPrice else basePrice
    val canOrder = isStoreOpen && product.isOrderable
    var showQuantityDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (product.isOrderable) 1f else 0.82f)
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = WarmCardSurface),
        border = BorderStroke(
            width = if (lineItem.isBulkDiscountApplied) 1.5.dp else 1.dp,
            color = if (lineItem.isBulkDiscountApplied) FreshGreen.copy(alpha = 0.55f) else WarmOutline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Full unobstructed 5:3 label thumbnail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(5f / 3f)
                    .background(Color.White)
            ) {
                Image(
                    painter = painterResource(id = productDrawableRes(product.imageKey)),
                    contentDescription = product.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(5f / 3f)
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {
                // Stock Availability & Active Cart Subtotal Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StockAvailabilityBadge(
                        inStock = product.inStock,
                        stockQuantity = product.stockQuantity
                    )

                    if (quantity > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepNavy
                        ) {
                            Text(
                                text = "Subtotal: ₹${lineItem.lineTotal}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftButterYellow,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = EspressoText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = product.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedBrownText
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (lineItem.isBulkDiscountApplied) {
                                Text(
                                    text = "₹$basePrice",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = MutedBrownText,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            Text(
                                text = "₹$displayUnitPrice",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (lineItem.isBulkDiscountApplied) FreshGreen else DeepNavy
                            )
                        }
                        Text(
                            text = "per cup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedBrownText
                        )
                    }
                }

                // Wholesale tier hint before reaching threshold
                if (customerType == CustomerType.WHOLESALE && product.hasBulkDiscount && !lineItem.isBulkDiscountApplied) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmButterTint.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "Add ${bulkThreshold}+ cups to unlock ₹${product.bulkDiscountPrice}/cup bulk rate",
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmBrown,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Green Badge when Bulk Discount is Applied
                AnimatedVisibility(visible = lineItem.isBulkDiscountApplied) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("bulk_badge_${product.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = FreshGreenContainer,
                        border = BorderStroke(1.dp, FreshGreen.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = FreshGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    id = R.string.bulk_discount_applied,
                                    product.bulkDiscountPrice
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = FreshGreen
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quantity Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (customerType == CustomerType.WHOLESALE && product.hasBulkDiscount && canOrder) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QuickAddChip(
                                label = "+10",
                                enabled = quantity < product.stockQuantity,
                                onClick = { onAddDelta(10) }
                            )
                            QuickAddChip(
                                label = "+$bulkThreshold",
                                enabled = quantity < product.stockQuantity,
                                onClick = { onAddDelta(bulkThreshold) }
                            )
                        }
                    } else {
                        Text(
                            text = if (product.isOrderable) {
                                "${product.stockQuantity} cups in stock"
                            } else {
                                "Currently unavailable"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (product.isOrderable) MutedBrownText else AlertRed
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledIconButton(
                            onClick = onDecrement,
                            enabled = canOrder && quantity > 0,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = CreamSurface,
                                contentColor = DeepNavy,
                                disabledContainerColor = CreamSurface.copy(alpha = 0.5f),
                                disabledContentColor = MutedBrownText.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("decrement_${product.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease ${product.name} quantity"
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamSurface,
                            border = BorderStroke(1.dp, WarmOutline),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = canOrder) { showQuantityDialog = true }
                                .testTag("qty_badge_${product.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = quantity.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EspressoText
                                )
                            }
                        }

                        FilledIconButton(
                            onClick = onIncrement,
                            enabled = canOrder && quantity < product.stockQuantity,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = DeepNavy,
                                contentColor = Color.White,
                                disabledContainerColor = DeepNavy.copy(alpha = 0.3f),
                                disabledContentColor = Color.White.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("increment_${product.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase ${product.name} quantity"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuantityDialog) {
        QuantityInputDialog(
            productName = product.name,
            currentQuantity = quantity,
            maxStock = product.stockQuantity,
            onDismiss = { showQuantityDialog = false },
            onConfirm = { newQty ->
                onSetQuantity(newQty)
                showQuantityDialog = false
            }
        )
    }
}

@Composable
private fun StockAvailabilityBadge(
    inStock: Boolean,
    stockQuantity: Int,
    modifier: Modifier = Modifier
) {
    val isOut = !inStock || stockQuantity <= 0
    val isLow = !isOut && stockQuantity <= 10
    val bgColor = when {
        isOut -> AlertRedContainer
        isLow -> AlertAmberContainer
        else -> Color.White.copy(alpha = 0.94f)
    }
    val textColor = when {
        isOut -> AlertRed
        isLow -> AlertAmber
        else -> FreshGreen
    }
    val label = when {
        isOut -> "Out of Stock"
        isLow -> "Only $stockQuantity cups left"
        else -> "In Stock • $stockQuantity cups"
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOut || isLow) Icons.Default.Warning else Icons.Default.Inventory2,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
        }
    }
}

@Composable
private fun QuickAddChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, WarmBrown.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmBrown),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = Modifier.height(40.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun QuantityInputDialog(
    productName: String,
    currentQuantity: Int,
    maxStock: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var text by remember { mutableStateOf(if (currentQuantity > 0) currentQuantity.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmCardSurface,
        title = {
            Text(text = "Set Quantity — $productName", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column {
                Text(
                    text = "Available stock: $maxStock cups",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedBrownText
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input -> text = input.filter { it.isDigit() } },
                    label = { Text("Cups") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.toIntOrNull() ?: 0) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun productDrawableRes(imageKey: String): Int = when (imageKey) {
    "sweet_dhoi" -> R.drawable.img_sweet_dhoi
    "plain_dhoi" -> R.drawable.img_plain_dhoi
    "rasmalai" -> R.drawable.img_rasmalai
    else -> R.drawable.img_sweet_dhoi
}
