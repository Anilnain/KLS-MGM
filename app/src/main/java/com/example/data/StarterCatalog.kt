package com.example.data

import com.example.model.AllocationItem
import com.example.model.AllocationStatus
import com.example.model.CustomFieldDefinition
import com.example.model.CustomFieldEntity
import com.example.model.CustomFieldType
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.InventoryUnit
import com.example.model.LeadItem
import com.example.model.LeadSource
import com.example.model.LeadStage
import com.example.model.PropertyType

object StarterCatalog {
    fun buildCustomFields(adminEmail: String, now: Long): List<CustomFieldDefinition> = listOf(
        CustomFieldDefinition(
            id = "cf_roof_type",
            targetEntity = CustomFieldEntity.LEADS,
            fieldKey = "roof_type",
            label = "Roof Type",
            fieldType = CustomFieldType.DROPDOWN,
            options = listOf("RCC Flat Roof", "Tin Shed", "Elevated Pergola", "Ground Mount"),
            required = false,
            createdAt = now,
            createdBy = adminEmail
        ),
        CustomFieldDefinition(
            id = "cf_dcr_compliant",
            targetEntity = CustomFieldEntity.INVENTORY,
            fieldKey = "dcr_compliant",
            label = "MNRE DCR Compliant",
            fieldType = CustomFieldType.BOOLEAN,
            options = emptyList(),
            required = false,
            createdAt = now + 1,
            createdBy = adminEmail
        )
    )

    fun buildInventory(adminEmail: String, now: Long): List<InventoryItem> = listOf(
        InventoryItem(
            id = "inv_waaree_540",
            sku = "KLS-PNL-W540",
            name = "Waaree Bi-33 Bifacial Mono PERC",
            category = InventoryCategory.PANELS,
            manufacturer = "Waaree Energies",
            wattageOrCapacity = "540 Wp",
            unit = InventoryUnit.PCS,
            unitPrice = 14850.0,
            onHand = 120L,
            reserved = 20L,
            reorderThreshold = 30L,
            warehouseLocation = "Bay A1 · Rack 02",
            customValues = mapOf("dcr_compliant" to "true"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 5,
            updatedAt = now - 3_600_000L
        ),
        InventoryItem(
            id = "inv_adani_550",
            sku = "KLS-PNL-A550",
            name = "Adani Elan Shine Mono PERC",
            category = InventoryCategory.PANELS,
            manufacturer = "Adani Solar",
            wattageOrCapacity = "550 Wp",
            unit = InventoryUnit.PCS,
            unitPrice = 15600.0,
            onHand = 42L,
            reserved = 24L,
            reorderThreshold = 25L,
            warehouseLocation = "Bay A2 · Rack 04",
            customValues = mapOf("dcr_compliant" to "true"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 4,
            updatedAt = now - 7_200_000L
        ),
        InventoryItem(
            id = "inv_vikram_545",
            sku = "KLS-PNL-V545",
            name = "Vikram Eldora Ultima Half-Cut",
            category = InventoryCategory.PANELS,
            manufacturer = "Vikram Solar",
            wattageOrCapacity = "545 Wp",
            unit = InventoryUnit.PCS,
            unitPrice = 15100.0,
            onHand = 18L,
            reserved = 18L,
            reorderThreshold = 15L,
            warehouseLocation = "Bay A3 · Rack 01",
            customValues = mapOf("dcr_compliant" to "false"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 6,
            updatedAt = now - 10_800_000L
        ),
        InventoryItem(
            id = "inv_growatt_10k",
            sku = "KLS-INV-G10K",
            name = "Growatt MID 10KTL3-X On-Grid",
            category = InventoryCategory.INVERTERS,
            manufacturer = "Growatt",
            wattageOrCapacity = "10 kW 3-Ph",
            unit = InventoryUnit.PCS,
            unitPrice = 64500.0,
            onHand = 9L,
            reserved = 2L,
            reorderThreshold = 3L,
            warehouseLocation = "Bay B1 · Cage 01",
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 4,
            updatedAt = now - 5_400_000L
        ),
        InventoryItem(
            id = "inv_sungrow_15k",
            sku = "KLS-INV-SG15",
            name = "Sungrow SG15RT String Inverter",
            category = InventoryCategory.INVERTERS,
            manufacturer = "Sungrow",
            wattageOrCapacity = "15 kW 3-Ph",
            unit = InventoryUnit.PCS,
            unitPrice = 89000.0,
            onHand = 4L,
            reserved = 2L,
            reorderThreshold = 3L,
            warehouseLocation = "Bay B1 · Cage 02",
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 3,
            updatedAt = now - 9_000_000L
        ),
        InventoryItem(
            id = "inv_luminous_5k",
            sku = "KLS-BAT-L512",
            name = "Luminous LiFePO4 Smart Wall",
            category = InventoryCategory.BATTERIES,
            manufacturer = "Luminous",
            wattageOrCapacity = "5.12 kWh",
            unit = InventoryUnit.KWH,
            unitPrice = 112000.0,
            onHand = 8L,
            reserved = 1L,
            reorderThreshold = 2L,
            warehouseLocation = "Bay C2 · Climate Zone",
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 2,
            updatedAt = now - 4_500_000L
        ),
        InventoryItem(
            id = "inv_exide_150ah",
            sku = "KLS-BAT-EX150",
            name = "Exide Solar Tubular C10",
            category = InventoryCategory.BATTERIES,
            manufacturer = "Exide",
            wattageOrCapacity = "150 Ah / 12V",
            unit = InventoryUnit.PCS,
            unitPrice = 16800.0,
            onHand = 28L,
            reserved = 4L,
            reorderThreshold = 8L,
            warehouseLocation = "Bay C1 · Pallet 03",
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 5,
            updatedAt = now - 6_200_000L
        ),
        InventoryItem(
            id = "inv_bos_kit",
            sku = "KLS-BOS-HDG10",
            name = "Hot-Dip GI Elevated Structure & DCDB Kit",
            category = InventoryCategory.MOUNTING_BOS,
            manufacturer = "KLS Structural",
            wattageOrCapacity = "10 kW Kit",
            unit = InventoryUnit.KITS,
            unitPrice = 34000.0,
            onHand = 14L,
            reserved = 2L,
            reorderThreshold = 4L,
            warehouseLocation = "Bay D1 · Yard",
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 3,
            updatedAt = now - 2_800_000L
        )
    )

    fun buildLeads(adminEmail: String, now: Long): List<LeadItem> = listOf(
        LeadItem(
            id = "lead_sharma_textiles",
            customerName = "Sharma Textile Mills Pvt Ltd",
            propertyType = PropertyType.INDUSTRIAL,
            email = "ops@sharmatextiles.in",
            phone = "+91 98204 51290",
            address = "Plot 18, MIDC Bhosari, Pune, MH",
            systemSizeKw = 50.0,
            estimatedValue = 2350000.0,
            stage = LeadStage.CONTRACT_SIGNED,
            source = LeadSource.PARTNER_CHANNEL,
            assignedTo = "Rajesh Kulkarni",
            notes = "Net-metering approval submitted to MSEDCL.",
            customValues = mapOf("roof_type" to "Tin Shed"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 8,
            updatedAt = now - 1_800_000L
        ),
        LeadItem(
            id = "lead_patel_residency",
            customerName = "Ananya & Vikram Patel",
            propertyType = PropertyType.RESIDENTIAL,
            email = "vikram.patel@gmail.com",
            phone = "+91 98981 34720",
            address = "B-14 Satellite Park, Ahmedabad, GJ",
            systemSizeKw = 10.0,
            estimatedValue = 540000.0,
            stage = LeadStage.INSTALLATION_SCHEDULED,
            source = LeadSource.REFERRAL,
            assignedTo = "Sneha Joshi",
            notes = "PM Surya Ghar DCR panel allocation locked.",
            customValues = mapOf("roof_type" to "RCC Flat Roof"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 6,
            updatedAt = now - 3_600_000L
        ),
        LeadItem(
            id = "lead_apex_cold_storage",
            customerName = "Apex Agro Cold Storage",
            propertyType = PropertyType.COMMERCIAL,
            email = "procurement@apexagro.co.in",
            phone = "+91 97650 88214",
            address = "NH-48 Logistics Park, Nashik, MH",
            systemSizeKw = 30.0,
            estimatedValue = 1480000.0,
            stage = LeadStage.PROPOSAL_SENT,
            source = LeadSource.INBOUND_WEB,
            assignedTo = "Rajesh Kulkarni",
            notes = "Comparing 30 kW Sungrow dual-inverter architecture.",
            customValues = mapOf("roof_type" to "Tin Shed"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 3,
            updatedAt = now - 5_000_000L
        ),
        LeadItem(
            id = "lead_greenfield_school",
            customerName = "Greenfield Public Academy",
            propertyType = PropertyType.COMMERCIAL,
            email = "trust@greenfieldacademy.edu.in",
            phone = "+91 94220 71903",
            address = "Kothrud Ring Road, Pune, MH",
            systemSizeKw = 20.0,
            estimatedValue = 1020000.0,
            stage = LeadStage.SITE_SURVEY,
            source = LeadSource.TRADE_SHOW,
            assignedTo = "Amit Deshmukh",
            notes = "Shadow analysis scheduled.",
            customValues = mapOf("roof_type" to "Elevated Pergola"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 2,
            updatedAt = now - 9_000_000L
        ),
        LeadItem(
            id = "lead_mehta_villa",
            customerName = "Dr. Rohan Mehta",
            propertyType = PropertyType.RESIDENTIAL,
            email = "dr.rohan.mehta@outlook.com",
            phone = "+91 98112 66401",
            address = "12 Oakwood Enclave, Gurugram, HR",
            systemSizeKw = 6.0,
            estimatedValue = 365000.0,
            stage = LeadStage.COMPLETED,
            source = LeadSource.REFERRAL,
            assignedTo = "Sneha Joshi",
            notes = "Commissioned and handed over.",
            customValues = mapOf("roof_type" to "RCC Flat Roof"),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 14,
            updatedAt = now - 86_400_000L * 2
        )
    )

    fun buildAllocations(adminEmail: String, now: Long): List<AllocationItem> = listOf(
        AllocationItem(
            id = "alloc_patel_panels",
            leadId = "lead_patel_residency",
            leadName = "Ananya & Vikram Patel",
            inventoryItemId = "inv_waaree_540",
            itemName = "Waaree Bi-33 Bifacial Mono PERC",
            sku = "KLS-PNL-W540",
            quantity = 20L,
            status = AllocationStatus.RESERVED,
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 2,
            updatedAt = now - 3_600_000L
        ),
        AllocationItem(
            id = "alloc_patel_inv",
            leadId = "lead_patel_residency",
            leadName = "Ananya & Vikram Patel",
            inventoryItemId = "inv_growatt_10k",
            itemName = "Growatt MID 10KTL3-X On-Grid",
            sku = "KLS-INV-G10K",
            quantity = 1L,
            status = AllocationStatus.RESERVED,
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L * 2,
            updatedAt = now - 3_600_000L
        ),
        AllocationItem(
            id = "alloc_sharma_panels",
            leadId = "lead_sharma_textiles",
            leadName = "Sharma Textile Mills Pvt Ltd",
            inventoryItemId = "inv_adani_550",
            itemName = "Adani Elan Shine Mono PERC",
            sku = "KLS-PNL-A550",
            quantity = 24L,
            status = AllocationStatus.RESERVED,
            customValues = emptyMap(),
            updatedBy = adminEmail,
            createdAt = now - 86_400_000L,
            updatedAt = now - 1_800_000L
        )
    )
}
