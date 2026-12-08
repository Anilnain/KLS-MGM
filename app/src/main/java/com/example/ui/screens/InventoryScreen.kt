package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CustomFieldDefinition
import com.example.model.CustomFieldEntity
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.StockStatus
import com.example.ui.components.DetailRow
import com.example.ui.components.DynamicCustomFieldsDisplay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KlsOutlinedCard
import com.example.ui.components.SearchInputBar
import com.example.ui.components.StockStatusPill
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.KlsSolarOrange
import com.example.ui.theme.KlsSurfaceVariant
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.TabularMetricStyle
import com.example.ui.viewmodel.OperationsUiState
import com.example.util.formatInr
import com.example.util.formatShortDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: OperationsUiState,
    isAdmin: Boolean,
    searchQuery: String,
    selectedCategory: InventoryCategory?,
    onlyLowOrOut: Boolean,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (InventoryCategory?) -> Unit,
    onToggleLowOrOut: (Boolean) -> Unit,
    onSaveItem: (InventoryItem, () -> Unit) -> Unit,
    onAdjustStock: (String, Long) -> Unit,
    onDeleteItem: (String, () -> Unit) -> Unit,
    onCreateCustomField: (CustomFieldDefinition) -> Unit,
    initialSelectedItem: InventoryItem? = null,
    onConsumeInitialSelection: () -> Unit = {}
) {
    val inventoryCustomFields = remember(state.customFields) {
        state.customFieldsFor(CustomFieldEntity.INVENTORY)
    }

    val filteredItems = remember(state.inventory, searchQuery, selectedCategory, onlyLowOrOut) {
        state.inventory.filter { item ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.sku.lowercase().contains(q) ||
                item.name.lowercase().contains(q) ||
                item.manufacturer.lowercase().contains(q) ||
                item.warehouseLocation.lowercase().contains(q)
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val matchesAlert = !onlyLowOrOut || item.stockStatus != StockStatus.IN_STOCK
            matchesQuery && matchesCat && matchesAlert
        }
    }

    var activeDetailItemId by remember(initialSelectedItem) {
        mutableStateOf(initialSelectedItem?.id)
    }
    if (initialSelectedItem != null) {
        onConsumeInitialSelection()
    }
    val activeDetailItem = state.inventory.firstOrNull { it.id == activeDetailItemId }

    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var deleteConfirmItem by remember { mutableStateOf<InventoryItem?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SearchInputBar(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Search SKUs...",
                    testTag = "inventory_search_input"
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onCategoryChange(null) },
                        label = { Text("All") }
                    )
                    InventoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onCategoryChange(if (selectedCategory == cat) null else cat) },
                            label = { Text(cat.label) }
                        )
                    }
                    FilterChip(
                        selected = onlyLowOrOut,
                        onClick = { onToggleLowOrOut(!onlyLowOrOut) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = if (onlyLowOrOut) KlsSolarOrange else KlsMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Low / Out") }
                    )
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Inventory2,
                        title = "No SKUs",
                        subtitle = if (state.inventory.isEmpty()) {
                            "Add a SKU to start."
                        } else {
                            "Clear filters to see more."
                        },
                        actionLabel = if (isAdmin) "Add SKU" else null,
                        onAction = if (isAdmin) {
                            {
                                editingItem = null
                                showEditor = true
                            }
                        } else null
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    KlsOutlinedCard(
                        onClick = { activeDetailItemId = item.id },
                        modifier = Modifier.testTag("inventory_card_${item.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.sku} · ${item.category.label}",
                                    style = MonoCodeStyle,
                                    color = KlsMuted
                                )
                                StockStatusPill(status = item.stockStatus)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = KlsInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.manufacturer} · ${item.wattageOrCapacity} · ${item.warehouseLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KlsMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Avail: ${item.available} ${item.unit.label}",
                                        style = TabularMetricStyle.copy(
                                            fontSize = MaterialTheme.typography.titleSmall.fontSize
                                        ),
                                        color = KlsNavy
                                    )
                                    Text(
                                        text = "On Hand ${item.onHand} · Reserved ${item.reserved} · ${formatInr(item.unitPrice)}/${item.unit.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KlsMuted
                                    )
                                }

                                if (isAdmin) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = KlsSurfaceVariant,
                                            border = BorderStroke(1.dp, KlsBorder)
                                        ) {
                                            IconButton(
                                                onClick = { onAdjustStock(item.id, -1L) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("stock_dec_${item.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Remove,
                                                    contentDescription = "Decrease stock",
                                                    tint = KlsInk,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = KlsSurfaceVariant,
                                            border = BorderStroke(1.dp, KlsBorder)
                                        ) {
                                            IconButton(
                                                onClick = { onAdjustStock(item.id, 1L) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("stock_inc_${item.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = "Increase stock",
                                                    tint = KlsNavy,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }

        if (isAdmin) {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showEditor = true
                },
                containerColor = KlsNavy,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_inventory_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Inventory SKU")
            }
        }
    }

    if (activeDetailItem != null) {
        ModalBottomSheet(onDismissRequest = { activeDetailItemId = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeDetailItem.sku,
                            style = MonoCodeStyle,
                            color = KlsMuted
                        )
                        Text(
                            text = activeDetailItem.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = KlsInk
                        )
                    }
                    StockStatusPill(status = activeDetailItem.stockStatus)
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = KlsBorder)
                Spacer(Modifier.height(10.dp))

                DetailRow("Category", activeDetailItem.category.label)
                DetailRow("Manufacturer", activeDetailItem.manufacturer)
                DetailRow("Rating / Capacity", activeDetailItem.wattageOrCapacity)
                DetailRow("Unit Price", "${formatInr(activeDetailItem.unitPrice)} / ${activeDetailItem.unit.label}")
                DetailRow("Available", "${activeDetailItem.available} ${activeDetailItem.unit.label}")
                DetailRow("On Hand", "${activeDetailItem.onHand} ${activeDetailItem.unit.label}")
                DetailRow("Reserved", "${activeDetailItem.reserved} ${activeDetailItem.unit.label}")
                DetailRow("Reorder Threshold", "${activeDetailItem.reorderThreshold} ${activeDetailItem.unit.label}")
                DetailRow("Warehouse Location", activeDetailItem.warehouseLocation)
                DetailRow("Last Updated", formatShortDate(activeDetailItem.updatedAt))

                DynamicCustomFieldsDisplay(
                    definitions = inventoryCustomFields,
                    values = activeDetailItem.customValues
                )

                if (isAdmin) {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAdjustStock(activeDetailItem.id, 5L) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+5 Stock", color = KlsNavy)
                        }
                        OutlinedButton(
                            onClick = {
                                editingItem = activeDetailItem
                                showEditor = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_inventory_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = { deleteConfirmItem = activeDetailItem },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KlsCrimson),
                            modifier = Modifier.testTag("delete_inventory_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete SKU", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        InventoryEditorDialog(
            existing = editingItem,
            customFieldDefinitions = inventoryCustomFields,
            onDismiss = { showEditor = false },
            onSave = { item ->
                onSaveItem(item) {
                    showEditor = false
                }
            },
            onCreateCustomField = onCreateCustomField
        )
    }

    if (deleteConfirmItem != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmItem = null },
            title = { Text("Delete SKU?") },
            text = { Text("Delete ${deleteConfirmItem?.sku}?") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = deleteConfirmItem?.id ?: return@Button
                        onDeleteItem(id) {
                            deleteConfirmItem = null
                            activeDetailItemId = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KlsCrimson)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmItem = null }) { Text("Cancel") }
            }
        )
    }
}
