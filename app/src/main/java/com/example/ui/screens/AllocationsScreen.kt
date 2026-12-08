package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AllocationItem
import com.example.model.AllocationStatus
import com.example.model.CustomFieldEntity
import com.example.ui.components.AllocationStatusPill
import com.example.ui.components.DetailRow
import com.example.ui.components.DynamicCustomFieldsDisplay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KlsOutlinedCard
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsForestGreen
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.TabularMetricStyle
import com.example.ui.viewmodel.OperationsUiState
import com.example.util.formatShortDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllocationsScreen(
    state: OperationsUiState,
    isAdmin: Boolean,
    selectedStatus: AllocationStatus?,
    onStatusChange: (AllocationStatus?) -> Unit,
    onCreateAllocation: (String, String, Long, Map<String, String>, () -> Unit) -> Unit,
    onFulfillAllocation: (String) -> Unit,
    onReleaseAllocation: (String) -> Unit
) {
    val allocationCustomFields = remember(state.customFields) {
        state.customFieldsFor(CustomFieldEntity.ALLOCATIONS)
    }

    val filteredAllocations = remember(state.allocations, selectedStatus) {
        if (selectedStatus == null) state.allocations
        else state.allocations.filter { it.status == selectedStatus }
    }

    var activeDetailId by remember { mutableStateOf<String?>(null) }
    val activeDetail = state.allocations.firstOrNull { it.id == activeDetailId }
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { onStatusChange(null) },
                        label = { Text("All (${state.allocations.size})") }
                    )
                    AllocationStatus.entries.forEach { st ->
                        val count = state.allocations.count { it.status == st }
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { onStatusChange(if (selectedStatus == st) null else st) },
                            label = { Text("${st.label} ($count)") }
                        )
                    }
                }
            }

            if (filteredAllocations.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AssignmentTurnedIn,
                        title = "No allocations",
                        subtitle = "Reserve stock for a lead.",
                        actionLabel = if (isAdmin) "Reserve" else null,
                        onAction = if (isAdmin) { { showCreateDialog = true } } else null
                    )
                }
            } else {
                items(filteredAllocations, key = { it.id }) { alloc ->
                    KlsOutlinedCard(
                        onClick = { activeDetailId = alloc.id },
                        modifier = Modifier.testTag("allocation_card_${alloc.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = alloc.sku,
                                    style = MonoCodeStyle,
                                    color = KlsMuted
                                )
                                AllocationStatusPill(status = alloc.status)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = alloc.leadName,
                                style = MaterialTheme.typography.titleMedium,
                                color = KlsInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = alloc.itemName,
                                style = MaterialTheme.typography.bodySmall,
                                color = KlsMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Qty: ${alloc.quantity}",
                                    style = TabularMetricStyle.copy(
                                        fontSize = MaterialTheme.typography.titleSmall.fontSize
                                    ),
                                    color = KlsNavy
                                )
                                Text(
                                    text = formatShortDate(alloc.updatedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KlsMuted
                                )
                            }

                            if (isAdmin && alloc.status == AllocationStatus.RESERVED) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onFulfillAllocation(alloc.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = KlsForestGreen),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fulfill_allocation_${alloc.id}")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Fulfill")
                                    }
                                    OutlinedButton(
                                        onClick = { onReleaseAllocation(alloc.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("release_allocation_${alloc.id}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Release", color = KlsInk)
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
                onClick = { showCreateDialog = true },
                containerColor = KlsNavy,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_allocation_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Stock Allocation")
            }
        }
    }

    if (activeDetail != null) {
        ModalBottomSheet(onDismissRequest = { activeDetailId = null }) {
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
                        Text(activeDetail.sku, style = MonoCodeStyle, color = KlsMuted)
                        Text(activeDetail.leadName, style = MaterialTheme.typography.titleLarge, color = KlsInk)
                    }
                    AllocationStatusPill(status = activeDetail.status)
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = KlsBorder)
                Spacer(Modifier.height(10.dp))
                DetailRow("Hardware", activeDetail.itemName)
                DetailRow("Quantity", activeDetail.quantity.toString())
                DetailRow("Updated By", activeDetail.updatedBy)
                DetailRow("Last Updated", formatShortDate(activeDetail.updatedAt))

                DynamicCustomFieldsDisplay(
                    definitions = allocationCustomFields,
                    values = activeDetail.customValues
                )
            }
        }
    }

    if (showCreateDialog) {
        AllocateStockDialog(
            preselectedLead = null,
            leads = state.leads,
            inventory = state.inventory,
            customFieldDefinitions = allocationCustomFields,
            onDismiss = { showCreateDialog = false },
            onCreateAllocation = { leadId, itemId, qty, customVals ->
                onCreateAllocation(leadId, itemId, qty, customVals) {
                    showCreateDialog = false
                }
            }
        )
    }
}
