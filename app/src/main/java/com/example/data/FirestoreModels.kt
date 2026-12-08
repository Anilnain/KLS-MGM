package com.example.data

import androidx.annotation.Keep
import com.example.model.AllocationItem
import com.example.model.AllocationStatus
import com.example.model.AppUser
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
import com.example.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.WORKER.storageKey,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(forceAdmin: Boolean = false): AppUser = AppUser(
        uid = uid.ifBlank { id },
        email = email,
        displayName = displayName.ifBlank { email.substringBefore("@") },
        role = if (forceAdmin) UserRole.ADMIN else UserRole.fromStorage(role),
        createdAt = createdAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreInventoryDoc(
    @DocumentId val id: String = "",
    val sku: String = "",
    val name: String = "",
    val category: String = InventoryCategory.PANELS.label,
    val manufacturer: String = "",
    val wattageOrCapacity: String = "",
    val unit: String = InventoryUnit.PCS.label,
    val unitPrice: Double = 0.0,
    val onHand: Long = 0L,
    val reserved: Long = 0L,
    val reorderThreshold: Long = 0L,
    val warehouseLocation: String = "",
    val customValues: Map<String, Any> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): InventoryItem = InventoryItem(
        id = id,
        sku = sku,
        name = name,
        category = InventoryCategory.fromLabel(category),
        manufacturer = manufacturer,
        wattageOrCapacity = wattageOrCapacity,
        unit = InventoryUnit.fromLabel(unit),
        unitPrice = unitPrice,
        onHand = onHand,
        reserved = reserved,
        reorderThreshold = reorderThreshold,
        warehouseLocation = warehouseLocation,
        customValues = customValues.mapValues { (_, v) -> v.toString() },
        updatedBy = updatedBy,
        createdAt = createdAt?.toDate()?.time ?: 0L,
        updatedAt = updatedAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreLeadDoc(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val propertyType: String = PropertyType.RESIDENTIAL.label,
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val systemSizeKw: Double = 0.0,
    val estimatedValue: Double = 0.0,
    val stage: String = LeadStage.NEW.label,
    val source: String = LeadSource.INBOUND_WEB.label,
    val assignedTo: String = "",
    val notes: String = "",
    val customValues: Map<String, Any> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): LeadItem = LeadItem(
        id = id,
        customerName = customerName,
        propertyType = PropertyType.fromLabel(propertyType),
        email = email,
        phone = phone,
        address = address,
        systemSizeKw = systemSizeKw,
        estimatedValue = estimatedValue,
        stage = LeadStage.fromLabel(stage),
        source = LeadSource.fromLabel(source),
        assignedTo = assignedTo,
        notes = notes,
        customValues = customValues.mapValues { (_, v) -> v.toString() },
        updatedBy = updatedBy,
        createdAt = createdAt?.toDate()?.time ?: 0L,
        updatedAt = updatedAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreAllocationDoc(
    @DocumentId val id: String = "",
    val leadId: String = "",
    val leadName: String = "",
    val inventoryItemId: String = "",
    val itemName: String = "",
    val sku: String = "",
    val quantity: Long = 0L,
    val status: String = AllocationStatus.RESERVED.label,
    val customValues: Map<String, Any> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AllocationItem = AllocationItem(
        id = id,
        leadId = leadId,
        leadName = leadName,
        inventoryItemId = inventoryItemId,
        itemName = itemName,
        sku = sku,
        quantity = quantity,
        status = AllocationStatus.fromLabel(status),
        customValues = customValues.mapValues { (_, v) -> v.toString() },
        updatedBy = updatedBy,
        createdAt = createdAt?.toDate()?.time ?: 0L,
        updatedAt = updatedAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreCustomFieldDoc(
    @DocumentId val id: String = "",
    val targetEntity: String = CustomFieldEntity.INVENTORY.storageKey,
    val fieldKey: String = "",
    val label: String = "",
    val fieldType: String = CustomFieldType.TEXT.storageKey,
    val options: List<String> = emptyList(),
    val required: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): CustomFieldDefinition = CustomFieldDefinition(
        id = id,
        targetEntity = CustomFieldEntity.fromStorage(targetEntity),
        fieldKey = fieldKey,
        label = label,
        fieldType = CustomFieldType.fromStorage(fieldType),
        options = options,
        required = required,
        createdAt = createdAt?.toDate()?.time ?: 0L,
        createdBy = createdBy
    )
}

fun DocumentSnapshot.safeLong(field: String): Long =
    (get(field) as? Number)?.toLong() ?: 0L

fun DocumentSnapshot.safeDouble(field: String): Double =
    (get(field) as? Number)?.toDouble() ?: 0.0
