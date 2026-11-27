package com.example.util

import com.example.data.model.CustomerType
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.PricedLineItem
import com.example.data.model.ProductEntity

object PricingCalculator {

    fun unitPriceFor(
        product: ProductEntity,
        customerType: CustomerType,
        quantity: Int,
        bulkThreshold: Int
    ): Int {
        return when (customerType) {
            CustomerType.RETAIL -> product.retailPrice
            CustomerType.WHOLESALE -> {
                if (product.hasBulkDiscount && quantity >= bulkThreshold) {
                    product.bulkDiscountPrice
                } else {
                    product.wholesalePrice
                }
            }
        }
    }

    fun isBulkDiscountApplied(
        product: ProductEntity,
        customerType: CustomerType,
        quantity: Int,
        bulkThreshold: Int
    ): Boolean {
        return customerType == CustomerType.WHOLESALE &&
            product.hasBulkDiscount &&
            quantity >= bulkThreshold &&
            product.bulkDiscountPrice < product.wholesalePrice
    }

    fun calculateLineItem(
        product: ProductEntity,
        customerType: CustomerType,
        quantity: Int,
        bulkThreshold: Int
    ): PricedLineItem {
        val unitPrice = unitPriceFor(product, customerType, quantity, bulkThreshold)
        val bulkApplied = isBulkDiscountApplied(product, customerType, quantity, bulkThreshold)
        val basePrice = if (customerType == CustomerType.WHOLESALE) product.wholesalePrice else product.retailPrice
        val savings = ((basePrice - unitPrice).coerceAtLeast(0)) * quantity
        return PricedLineItem(
            productId = product.id,
            productName = product.name,
            quantity = quantity,
            unitPrice = unitPrice,
            lineTotal = unitPrice * quantity,
            isBulkDiscountApplied = bulkApplied,
            savingsAmount = savings
        )
    }

    fun buildOrderSnapshots(
        products: List<ProductEntity>,
        cartQuantities: Map<String, Int>,
        customerType: CustomerType,
        bulkThreshold: Int
    ): List<OrderItemSnapshot> {
        return products.mapNotNull { product ->
            val qty = cartQuantities[product.id] ?: 0
            if (qty <= 0) {
                null
            } else {
                val priced = calculateLineItem(product, customerType, qty, bulkThreshold)
                OrderItemSnapshot(
                    productId = priced.productId,
                    name = priced.productName,
                    quantity = priced.quantity,
                    unitPrice = priced.unitPrice,
                    lineTotal = priced.lineTotal,
                    bulkDiscountApplied = priced.isBulkDiscountApplied
                )
            }
        }
    }
}
