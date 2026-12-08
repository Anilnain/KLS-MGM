package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CustomFieldDefinition
import com.example.model.CustomFieldEntity
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.InventoryUnit
import com.example.ui.components.CustomFieldCreatorDialog
import com.example.ui.components.DynamicCustomFieldsEditor
import com.example.ui.theme.KlsNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryEditorDialog(
    existing: InventoryItem?,
    customFieldDefinitions: List<CustomFieldDefinition>,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit,
    onCreateCustomField: (CustomFieldDefinition) -> Unit
) {
    var sku by remember { mutableStateOf(existing?.sku ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: InventoryCategory.PANELS) }
    var manufacturer by remember { mutableStateOf(existing?.manufacturer ?: "") }
    var wattageOrCapacity by remember { mutableStateOf(existing?.wattageOrCapacity ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: InventoryUnit.PCS) }
    var unitPrice by remember { mutableStateOf(existing?.unitPrice?.toLong()?.toString() ?: "") }
    var onHand by remember { mutableStateOf(existing?.onHand?.toString() ?: "") }
    var reorderThreshold by remember { mutableStateOf(existing?.reorderThreshold?.toString() ?: "") }
    var warehouseLocation by remember { mutableStateOf(existing?.warehouseLocation ?: "") }

    val customValues = remember {
        mutableStateMapOf<String, String>().apply {
            existing?.customValues?.let { putAll(it) }
        }
    }

    var categoryExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }
    var showCustomFieldCreator by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add SKU" else "Edit ${existing.sku}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it.uppercase() },
                    label = { Text("SKU *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_sku_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_name_input")
                )
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = category.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        InventoryCategory.entries.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.label) },
                                onClick = {
                                    category = item
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manufacturer,
                        onValueChange = { manufacturer = it },
                        label = { Text("Brand") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wattageOrCapacity,
                        onValueChange = { wattageOrCapacity = it },
                        label = { Text("Capacity") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitPrice,
                        onValueChange = { unitPrice = it },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    ExposedDropdownMenuBox(
                        expanded = unitExpanded,
                        onExpandedChange = { unitExpanded = !unitExpanded },
                        modifier = Modifier.weight(0.9f)
                    ) {
                        OutlinedTextField(
                            value = unit.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Unit") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = unitExpanded,
                            onDismissRequest = { unitExpanded = false }
                        ) {
                            InventoryUnit.entries.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u.label) },
                                    onClick = {
                                        unit = u
                                        unitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = onHand,
                        onValueChange = { onHand = it },
                        label = { Text("On Hand") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reorderThreshold,
                        onValueChange = { reorderThreshold = it },
                        label = { Text("Reorder At") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = warehouseLocation,
                    onValueChange = { warehouseLocation = it },
                    label = { Text("Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DynamicCustomFieldsEditor(
                    definitions = customFieldDefinitions,
                    values = customValues,
                    onValueChange = { k, v -> customValues[k] = v },
                    onAddCustomFieldClick = { showCustomFieldCreator = true }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceVal = unitPrice.toDoubleOrNull() ?: 0.0
                    val onHandVal = onHand.toLongOrNull() ?: 0L
                    val thresholdVal = reorderThreshold.toLongOrNull() ?: 0L
                    onSave(
                        InventoryItem(
                            id = existing?.id ?: "",
                            sku = sku.trim(),
                            name = name.trim(),
                            category = category,
                            manufacturer = manufacturer.trim(),
                            wattageOrCapacity = wattageOrCapacity.trim(),
                            unit = unit,
                            unitPrice = priceVal,
                            onHand = onHandVal,
                            reserved = existing?.reserved ?: 0L,
                            reorderThreshold = thresholdVal,
                            warehouseLocation = warehouseLocation.trim(),
                            customValues = customValues.toMap(),
                            createdAt = existing?.createdAt ?: 0L
                        )
                    )
                },
                enabled = sku.trim().isNotEmpty() && name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                modifier = Modifier.testTag("save_inventory_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showCustomFieldCreator) {
        CustomFieldCreatorDialog(
            initialEntity = CustomFieldEntity.INVENTORY,
            lockEntity = true,
            onDismiss = { showCustomFieldCreator = false },
            onSave = {
                onCreateCustomField(it)
                showCustomFieldCreator = false
            }
        )
    }
}
