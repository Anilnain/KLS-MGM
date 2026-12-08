package com.example.model

enum class UserRole(val storageKey: String, val label: String) {
    ADMIN("admin", "Admin"),
    WORKER("worker", "Worker (View Only)");

    companion object {
        fun fromStorage(raw: String): UserRole =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: WORKER
    }
}

enum class InventoryCategory(val label: String) {
    PANELS("Panels"),
    INVERTERS("Inverters"),
    BATTERIES("Batteries"),
    MOUNTING_BOS("Mounting & BOS");

    companion object {
        fun fromLabel(raw: String): InventoryCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: PANELS
    }
}

enum class InventoryUnit(val label: String) {
    PCS("pcs"),
    KWH("kWh"),
    KITS("kits"),
    METERS("meters");

    companion object {
        fun fromLabel(raw: String): InventoryUnit =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: PCS
    }
}

enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock")
}

enum class PropertyType(val label: String) {
    RESIDENTIAL("Residential"),
    COMMERCIAL("Commercial"),
    INDUSTRIAL("Industrial");

    companion object {
        fun fromLabel(raw: String): PropertyType =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: RESIDENTIAL
    }
}

enum class LeadStage(val label: String) {
    NEW("New"),
    SITE_SURVEY("Site Survey"),
    PROPOSAL_SENT("Proposal Sent"),
    CONTRACT_SIGNED("Contract Signed"),
    INSTALLATION_SCHEDULED("Installation Scheduled"),
    COMPLETED("Completed"),
    LOST("Lost");

    val isActivePipeline: Boolean
        get() = this != COMPLETED && this != LOST

    val isWonOrContracted: Boolean
        get() = this == CONTRACT_SIGNED || this == INSTALLATION_SCHEDULED || this == COMPLETED

    companion object {
        fun fromLabel(raw: String): LeadStage =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: NEW
    }
}

enum class LeadSource(val label: String) {
    INBOUND_WEB("Inbound Web"),
    REFERRAL("Referral"),
    PARTNER_CHANNEL("Partner Channel"),
    OUTBOUND("Outbound"),
    TRADE_SHOW("Trade Show");

    companion object {
        fun fromLabel(raw: String): LeadSource =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: INBOUND_WEB
    }
}

enum class AllocationStatus(val label: String) {
    RESERVED("Reserved"),
    FULFILLED("Fulfilled"),
    RELEASED("Released");

    companion object {
        fun fromLabel(raw: String): AllocationStatus =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: RESERVED
    }
}

enum class CustomFieldEntity(val storageKey: String, val label: String) {
    INVENTORY("inventory", "Inventory"),
    LEADS("leads", "Leads"),
    ALLOCATIONS("allocations", "Allocations");

    companion object {
        fun fromStorage(raw: String): CustomFieldEntity =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: INVENTORY
    }
}

enum class CustomFieldType(val storageKey: String, val label: String) {
    TEXT("text", "Text"),
    NUMBER("number", "Number"),
    BOOLEAN("boolean", "Yes / No Toggle"),
    DROPDOWN("dropdown", "Dropdown");

    companion object {
        fun fromStorage(raw: String): CustomFieldType =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: TEXT
    }
}

data class AppUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
    val createdAt: Long
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
}

data class InventoryItem(
    val id: String,
    val sku: String,
    val name: String,
    val category: InventoryCategory,
    val manufacturer: String,
    val wattageOrCapacity: String,
    val unit: InventoryUnit,
    val unitPrice: Double,
    val onHand: Long,
    val reserved: Long,
    val reorderThreshold: Long,
    val warehouseLocation: String,
    val customValues: Map<String, String> = emptyMap(),
    val updatedBy: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val available: Long
        get() = (onHand - reserved).coerceAtLeast(0L)

    val stockStatus: StockStatus
        get() = when {
            available <= 0L -> StockStatus.OUT_OF_STOCK
            available <= reorderThreshold -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }

    val valuation: Double
        get() = onHand * unitPrice
}

data class LeadItem(
    val id: String,
    val customerName: String,
    val propertyType: PropertyType,
    val email: String,
    val phone: String,
    val address: String,
    val systemSizeKw: Double,
    val estimatedValue: Double,
    val stage: LeadStage,
    val source: LeadSource,
    val assignedTo: String,
    val notes: String,
    val customValues: Map<String, String> = emptyMap(),
    val updatedBy: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class AllocationItem(
    val id: String,
    val leadId: String,
    val leadName: String,
    val inventoryItemId: String,
    val itemName: String,
    val sku: String,
    val quantity: Long,
    val status: AllocationStatus,
    val customValues: Map<String, String> = emptyMap(),
    val updatedBy: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class CustomFieldDefinition(
    val id: String,
    val targetEntity: CustomFieldEntity,
    val fieldKey: String,
    val label: String,
    val fieldType: CustomFieldType,
    val options: List<String> = emptyList(),
    val required: Boolean = false,
    val createdAt: Long = 0L,
    val createdBy: String = ""
)

data class StageMetric(
    val stage: LeadStage,
    val count: Int,
    val totalValue: Double
)

data class KpiMetrics(
    val activePipelineValue: Double = 0.0,
    val activeLeadCount: Int = 0,
    val contractedWonValue: Double = 0.0,
    val contractedWonCount: Int = 0,
    val warehouseValuation: Double = 0.0,
    val totalSkus: Int = 0,
    val lowOrOutStockCount: Int = 0,
    val activeReservationsCount: Int = 0
)
