package com.example

import com.example.data.model.CustomerType
import com.example.data.model.OrderItemSnapshot
import com.example.data.repository.K9FirestoreRepository
import com.example.util.PricingCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class K9PricingAndOrderTest {

    private val products = K9FirestoreRepository.defaultProducts()
    private val sweetDhoi = products.first { it.id == "sweet_dhoi" }
    private val plainDhoi = products.first { it.id == "plain_dhoi" }
    private val rasmalai = products.first { it.id == "rasmalai" }

    @Test
    fun wholesalePricing_belowThreshold_uses18RupeesForSweetAndPlainDhoi() {
        val sweet = PricingCalculator.calculateLineItem(sweetDhoi, CustomerType.WHOLESALE, 19, 20)
        val plain = PricingCalculator.calculateLineItem(plainDhoi, CustomerType.WHOLESALE, 19, 20)
        val rasm = PricingCalculator.calculateLineItem(rasmalai, CustomerType.WHOLESALE, 19, 20)

        assertEquals(18, sweet.unitPrice)
        assertEquals(342, sweet.lineTotal)
        assertFalse(sweet.isBulkDiscountApplied)

        assertEquals(18, plain.unitPrice)
        assertEquals(342, plain.lineTotal)
        assertFalse(plain.isBulkDiscountApplied)

        assertEquals(40, rasm.unitPrice)
        assertEquals(760, rasm.lineTotal)
        assertFalse(rasm.isBulkDiscountApplied)
    }

    @Test
    fun wholesalePricing_atOrAboveThreshold_applies17RupeesOnDhoiOnly() {
        val sweet = PricingCalculator.calculateLineItem(sweetDhoi, CustomerType.WHOLESALE, 20, 20)
        val plain = PricingCalculator.calculateLineItem(plainDhoi, CustomerType.WHOLESALE, 20, 20)
        val rasm = PricingCalculator.calculateLineItem(rasmalai, CustomerType.WHOLESALE, 20, 20)

        assertEquals(17, sweet.unitPrice)
        assertEquals(340, sweet.lineTotal)
        assertTrue(sweet.isBulkDiscountApplied)
        assertEquals(20, sweet.savingsAmount)

        assertEquals(17, plain.unitPrice)
        assertEquals(340, plain.lineTotal)
        assertTrue(plain.isBulkDiscountApplied)
        assertEquals(20, plain.savingsAmount)

        assertEquals(40, rasm.unitPrice)
        assertEquals(800, rasm.lineTotal)
        assertFalse(rasm.isBulkDiscountApplied)
    }

    @Test
    fun defaultProducts_haveRequestedSlogansAndRates() {
        assertEquals("Perfect Sweet Indulgence", sweetDhoi.subtitle)
        assertEquals(18, sweetDhoi.wholesalePrice)
        assertEquals("100% Pure & Fresh Creamy Curd", plainDhoi.subtitle)
        assertEquals(18, plainDhoi.wholesalePrice)
        assertEquals("Pure Sweetness in Every Bite", rasmalai.subtitle)
        assertEquals(40, rasmalai.wholesalePrice)
    }

    @Test
    fun orderItemSnapshot_roundTripsMapAndJson() {
        val item = OrderItemSnapshot(
            productId = "sweet_dhoi",
            name = "Sweet Dhoi",
            quantity = 10,
            unitPrice = 18,
            lineTotal = 180,
            bulkDiscountApplied = false
        )
        val restored = OrderItemSnapshot.fromMap(
            mapOf(
                "productId" to "sweet_dhoi",
                "name" to "Sweet Dhoi",
                "quantity" to 10L,
                "unitPrice" to 18L,
                "lineTotal" to 180L,
                "bulkDiscountApplied" to false
            )
        )
        assertEquals(item, restored)
    }

    @Test
    fun teamInviteHashes_normalizePhoneAndDifferentiateKeys() {
        val pinKey = K9FirestoreRepository.pinAccessKey("2233")
        val phonePinKey1 = K9FirestoreRepository.phonePinAccessKey("+91 94361 02233", "2233")
        val phonePinKey2 = K9FirestoreRepository.phonePinAccessKey("9436102233", "2233")

        assertEquals(phonePinKey1, phonePinKey2)
        assertNotEquals(pinKey, phonePinKey1)
        assertTrue(pinKey.length == 64)
    }
}
