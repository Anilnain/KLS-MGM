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
import androidx.compose.material3.MaterialTheme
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
import com.example.model.InventoryItem
import com.example.model.LeadItem
import com.example.model.LeadSource
import com.example.model.LeadStage
import com.example.model.PropertyType
import com.example.ui.components.CustomFieldCreatorDialog
import com.example.ui.components.DynamicCustomFieldsEditor
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadEditorDialog(
    existing: LeadItem?,
    customFieldDefinitions: List<CustomFieldDefinition>,
    onDismiss: () -> Unit,
    onSave: (LeadItem) -> Unit,
    onCreateCustomField: (CustomFieldDefinition) -> Unit
) {
    var customerName by remember { mutableStateOf(existing?.customerName ?: "") }
    var propertyType by remember { mutableStateOf(existing?.propertyType ?: PropertyType.RESIDENTIAL) }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var systemSizeKw by remember { mutableStateOf(existing?.systemSizeKw?.toString() ?: "") }
    var estimatedValue by remember { mutableStateOf(existing?.estimatedValue?.toLong()?.toString() ?: "") }
    var stage by remember { mutableStateOf(existing?.stage ?: LeadStage.NEW) }
    var source by remember { mutableStateOf(existing?.source ?: LeadSource.INBOUND_WEB) }
    var assignedTo by remember { mutableStateOf(existing?.assignedTo ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    val customValues = remember {
        mutableStateMapOf<String, String>().apply {
            existing?.customValues?.let { putAll(it) }
        }
    }

    var propertyExpanded by remember { mutableStateOf(false) }
    var stageExpanded by remember { mutableStateOf(false) }
    var sourceExpanded by remember { mutableStateOf(false) }
    var showCustomFieldCreator by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Lead" else "Edit Lead") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lead_customer_name_input")
                )
                ExposedDropdownMenuBox(
                    expanded = propertyExpanded,
                    onExpandedChange = { propertyExpanded = !propertyExpanded }
                ) {
                    OutlinedTextField(
                        value = propertyType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Property") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = propertyExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = propertyExpanded,
                        onDismissRequest = { propertyExpanded = false }
                    ) {
                        PropertyType.entries.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.label) },
                                onClick = {
                                    propertyType = item
                                    propertyExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = systemSizeKw,
                        onValueChange = { systemSizeKw = it },
                        label = { Text("Size (kW)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = estimatedValue,
                        onValueChange = { estimatedValue = it },
                        label = { Text("Value (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = stageExpanded,
                    onExpandedChange = { stageExpanded = !stageExpanded }
                ) {
                    OutlinedTextField(
                        value = stage.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Stage") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stageExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = stageExpanded,
                        onDismissRequest = { stageExpanded = false }
                    ) {
                        LeadStage.entries.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.label) },
                                onClick = {
                                    stage = item
                                    stageExpanded = false
                                }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = sourceExpanded,
                    onExpandedChange = { sourceExpanded = !sourceExpanded }
                ) {
                    OutlinedTextField(
                        value = source.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Source") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = sourceExpanded,
                        onDismissRequest = { sourceExpanded = false }
                    ) {
                        LeadSource.entries.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.label) },
                                onClick = {
                                    source = item
                                    sourceExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assignedTo,
                    onValueChange = { assignedTo = it },
                    label = { Text("Assigned To") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 2,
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
                    val kw = systemSizeKw.toDoubleOrNull() ?: 0.0
                    val value = estimatedValue.toDoubleOrNull() ?: 0.0
                    onSave(
                        LeadItem(
                            id = existing?.id ?: "",
                            customerName = customerName.trim(),
                            propertyType = propertyType,
                            email = email.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            systemSizeKw = kw,
                            estimatedValue = value,
                            stage = stage,
                            source = source,
                            assignedTo = assignedTo.trim(),
                            notes = notes.trim(),
                            customValues = customValues.toMap(),
                            createdAt = existing?.createdAt ?: 0L
                        )
                    )
                },
                enabled = customerName.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                modifier = Modifier.testTag("save_lead_button")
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
            initialEntity = CustomFieldEntity.LEADS,
            lockEntity = true,
            onDismiss = { showCustomFieldCreator = false },
            onSave = {
                onCreateCustomField(it)
                showCustomFieldCreator = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllocateStockDialog(
    preselectedLead: LeadItem?,
    leads: List<LeadItem>,
    inventory: List<InventoryItem>,
    customFieldDefinitions: List<CustomFieldDefinition>,
    onDismiss: () -> Unit,
    onCreateAllocation: (leadId: String, itemId: String, qty: Long, customValues: Map<String, String>) -> Unit
) {
    val availableItems = remember(inventory) { inventory.filter { it.available > 0L } }
    var selectedLead by remember { mutableStateOf(preselectedLead ?: leads.firstOrNull()) }
    var selectedItem by remember { mutableStateOf(availableItems.firstOrNull()) }
    var quantityText by remember { mutableStateOf("") }
    var leadExpanded by remember { mutableStateOf(false) }
    var itemExpanded by remember { mutableStateOf(false) }
    val customValues = remember { mutableStateMapOf<String, String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Allocate Stock") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (leads.isEmpty() || availableItems.isEmpty()) {
                    Text(
                        text = if (leads.isEmpty()) "Add a lead first." else "No available stock to reserve.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KlsMuted
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = leadExpanded,
                        onExpandedChange = { leadExpanded = !leadExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedLead?.customerName ?: "Select Lead",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Lead") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = leadExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = leadExpanded,
                            onDismissRequest = { leadExpanded = false }
                        ) {
                            leads.forEach { lead ->
                                DropdownMenuItem(
                                    text = { Text(lead.customerName) },
                                    onClick = {
                                        selectedLead = lead
                                        leadExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = itemExpanded,
                        onExpandedChange = { itemExpanded = !itemExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedItem?.let { "${it.sku} (${it.available} ${it.unit.label})" } ?: "Select SKU",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("SKU") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = itemExpanded,
                            onDismissRequest = { itemExpanded = false }
                        ) {
                            availableItems.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.sku} · ${item.name} (${item.available})") },
                                    onClick = {
                                        selectedItem = item
                                        itemExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = {
                            val maxAvail = selectedItem?.available ?: 0L
                            Text("Qty (Max $maxAvail)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("allocation_qty_input")
                    )

                    if (customFieldDefinitions.isNotEmpty()) {
                        DynamicCustomFieldsEditor(
                            definitions = customFieldDefinitions,
                            values = customValues,
                            onValueChange = { k, v -> customValues[k] = v }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val qty = quantityText.toLongOrNull() ?: 0L
            val maxAvail = selectedItem?.available ?: 0L
            Button(
                onClick = {
                    val l = selectedLead
                    val i = selectedItem
                    if (l != null && i != null && qty in 1..maxAvail) {
                        onCreateAllocation(l.id, i.id, qty, customValues.toMap())
                    }
                },
                enabled = selectedLead != null && selectedItem != null && qty in 1..maxAvail,
                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                modifier = Modifier.testTag("confirm_allocate_button")
            ) {
                Text("Reserve")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
