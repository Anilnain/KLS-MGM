package com.example

import com.example.data.StarterCatalog
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.InventoryUnit
import com.example.model.StockStatus
import com.example.util.formatInr
import com.example.util.formatInrCompact
import com.example.util.formatKw
import com.example.util.slugifyFieldKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `indian rupee and kw formatting work accurately`() {
        assertEquals("₹12,45,000", formatInr(1245000.0))
        assertEquals("₹14,850", formatInr(14850.0))
        assertEquals("₹23.50 L", formatInrCompact(2350000.0))
        assertEquals("10 kW", formatKw(10.0))
        assertEquals("5.5 kW", formatKw(5.5))
        assertEquals("roof_type", slugifyFieldKey("Roof Type!"))
    }

    @Test
    fun `inventory available stock and status thresholds compute accurately`() {
        val inStock = InventoryItem(
            id = "1",
            sku = "SKU-1",
            name = "Panel",
            category = InventoryCategory.PANELS,
            manufacturer = "Waaree",
            wattageOrCapacity = "540 Wp",
            unit = InventoryUnit.PCS,
            unitPrice = 14850.0,
            onHand = 50L,
            reserved = 10L,
            reorderThreshold = 15L,
            warehouseLocation = "Bay A"
        )
        assertEquals(40L, inStock.available)
        assertEquals(StockStatus.IN_STOCK, inStock.stockStatus)

        val lowStock = inStock.copy(reserved = 38L)
        assertEquals(12L, lowStock.available)
        assertEquals(StockStatus.LOW_STOCK, lowStock.stockStatus)

        val outOfStock = inStock.copy(reserved = 50L)
        assertEquals(0L, outOfStock.available)
        assertEquals(StockStatus.OUT_OF_STOCK, outOfStock.stockStatus)
    }

    @Test
    fun `starter catalog items satisfy reserved less than or equal to onHand`() {
        val now = 1_700_000_000_000L
        val items = StarterCatalog.buildInventory("test@email.com", now)
        val leads = StarterCatalog.buildLeads("test@email.com", now)
        val allocations = StarterCatalog.buildAllocations("test@email.com", now)

        assertTrue(items.isNotEmpty())
        assertTrue(leads.isNotEmpty())
        assertTrue(allocations.isNotEmpty())
        items.forEach { item ->
            assertTrue("Reserved must not exceed onHand for ${item.sku}", item.reserved <= item.onHand)
        }
    }
}
