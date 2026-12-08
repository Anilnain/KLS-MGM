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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CustomFieldDefinition
import com.example.model.CustomFieldEntity
import com.example.model.InventoryItem
import com.example.model.LeadItem
import com.example.model.LeadStage
import com.example.model.PropertyType
import com.example.ui.components.DetailRow
import com.example.ui.components.DynamicCustomFieldsDisplay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KlsOutlinedCard
import com.example.ui.components.LeadStagePill
import com.example.ui.components.SearchInputBar
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.KlsSolarOrange
import com.example.ui.theme.TabularMetricStyle
import com.example.ui.viewmodel.OperationsUiState
import com.example.util.formatInr
import com.example.util.formatKw
import com.example.util.formatShortDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadsScreen(
    state: OperationsUiState,
    isAdmin: Boolean,
    searchQuery: String,
    selectedStage: LeadStage?,
    selectedPropertyType: PropertyType?,
    onSearchChange: (String) -> Unit,
    onStageChange: (LeadStage?) -> Unit,
    onPropertyTypeChange: (PropertyType?) -> Unit,
    onSaveLead: (LeadItem, () -> Unit) -> Unit,
    onUpdateStage: (String, LeadStage) -> Unit,
    onDeleteLead: (String, () -> Unit) -> Unit,
    onCreateAllocation: (String, String, Long, Map<String, String>, () -> Unit) -> Unit,
    onCreateCustomField: (CustomFieldDefinition) -> Unit,
    initialSelectedLead: LeadItem? = null,
    onConsumeInitialSelection: () -> Unit = {}
) {
    val leadCustomFields = remember(state.customFields) {
        state.customFieldsFor(CustomFieldEntity.LEADS)
    }
    val allocationCustomFields = remember(state.customFields) {
        state.customFieldsFor(CustomFieldEntity.ALLOCATIONS)
    }

    val filteredLeads = remember(state.leads, searchQuery, selectedStage, selectedPropertyType) {
        state.leads.filter { lead ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                lead.customerName.lowercase().contains(q) ||
                lead.address.lowercase().contains(q) ||
                lead.assignedTo.lowercase().contains(q) ||
                lead.phone.lowercase().contains(q)
            val matchesStage = selectedStage == null || lead.stage == selectedStage
            val matchesProp = selectedPropertyType == null || lead.propertyType == selectedPropertyType
            matchesQuery && matchesStage && matchesProp
        }
    }

    var activeDetailLeadId by remember(initialSelectedLead) {
        mutableStateOf(initialSelectedLead?.id)
    }
    if (initialSelectedLead != null) {
        onConsumeInitialSelection()
    }
    val activeDetailLead = state.leads.firstOrNull { it.id == activeDetailLeadId }

    var showEditor by remember { mutableStateOf(false) }
    var editingLead by remember { mutableStateOf<LeadItem?>(null) }
    var deleteConfirmLead by remember { mutableStateOf<LeadItem?>(null) }
    var allocateTargetLead by remember { mutableStateOf<LeadItem?>(null) }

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
                    placeholder = "Search leads...",
                    testTag = "leads_search_input"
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
                        selected = selectedStage == null,
                        onClick = { onStageChange(null) },
                        label = { Text("All Stages") }
                    )
                    LeadStage.entries.forEach { stage ->
                        FilterChip(
                            selected = selectedStage == stage,
                            onClick = { onStageChange(if (selectedStage == stage) null else stage) },
                            label = { Text(stage.label) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPropertyType == null,
                        onClick = { onPropertyTypeChange(null) },
                        label = { Text("All Properties") }
                    )
                    PropertyType.entries.forEach { prop ->
                        FilterChip(
                            selected = selectedPropertyType == prop,
                            onClick = { onPropertyTypeChange(if (selectedPropertyType == prop) null else prop) },
                            label = { Text(prop.label) }
                        )
                    }
                }
            }

            if (filteredLeads.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Leaderboard,
                        title = "No leads",
                        subtitle = if (state.leads.isEmpty()) {
                            "Add a lead to start."
                        } else {
                            "Clear filters to see more."
                        },
                        actionLabel = if (isAdmin) "Add Lead" else null,
                        onAction = if (isAdmin) {
                            {
                                editingLead = null
                                showEditor = true
                            }
                        } else null
                    )
                }
            } else {
                items(filteredLeads, key = { it.id }) { lead ->
                    KlsOutlinedCard(
                        onClick = { activeDetailLeadId = lead.id },
                        modifier = Modifier.testTag("lead_card_${lead.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lead.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KlsInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                LeadStagePill(stage = lead.stage)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${formatKw(lead.systemSizeKw)} · ${lead.propertyType.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KlsMuted
                                )
                                Text(
                                    text = formatInr(lead.estimatedValue),
                                    style = TabularMetricStyle.copy(
                                        fontSize = MaterialTheme.typography.titleSmall.fontSize
                                    ),
                                    color = KlsNavy
                                )
                            }
                            if (lead.assignedTo.isNotBlank() || lead.address.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = listOfNotNull(
                                        lead.assignedTo.takeIf { it.isNotBlank() }?.let { "Rep: $it" },
                                        lead.address.takeIf { it.isNotBlank() }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KlsMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                    editingLead = null
                    showEditor = true
                },
                containerColor = KlsNavy,
                contentColor = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_lead_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Lead")
            }
        }
    }

    // Lead Detail Sheet
    if (activeDetailLead != null) {
        ModalBottomSheet(onDismissRequest = { activeDetailLeadId = null }) {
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
                            text = activeDetailLead.customerName,
                            style = MaterialTheme.typography.titleLarge,
                            color = KlsInk
                        )
                        Text(
                            text = "${activeDetailLead.propertyType.label} · ${formatKw(activeDetailLead.systemSizeKw)} · ${formatInr(activeDetailLead.estimatedValue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KlsMuted
                        )
                    }
                    LeadStagePill(stage = activeDetailLead.stage)
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = KlsBorder)
                Spacer(Modifier.height(10.dp))

                DetailRow("Phone", activeDetailLead.phone)
                DetailRow("Email", activeDetailLead.email)
                DetailRow("Site Address", activeDetailLead.address)
                DetailRow("Lead Source", activeDetailLead.source.label)
                DetailRow("Assigned Worker", activeDetailLead.assignedTo)
                DetailRow("Updated", formatShortDate(activeDetailLead.updatedAt))
                if (activeDetailLead.notes.isNotBlank()) {
                    DetailRow("Notes", activeDetailLead.notes)
                }

                DynamicCustomFieldsDisplay(
                    definitions = leadCustomFields,
                    values = activeDetailLead.customValues
                )

                if (isAdmin) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = KlsBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "QUICK STAGE UPDATE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = KlsMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LeadStage.entries.forEach { st ->
                            FilterChip(
                                selected = activeDetailLead.stage == st,
                                onClick = { onUpdateStage(activeDetailLead.id, st) },
                                label = { Text(st.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { allocateTargetLead = activeDetailLead },
                            colors = ButtonDefaults.buttonColors(containerColor = KlsSolarOrange),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lead_allocate_stock_button")
                        ) {
                            Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Allocate")
                        }
                        OutlinedButton(
                            onClick = {
                                editingLead = activeDetailLead
                                showEditor = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_lead_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = { deleteConfirmLead = activeDetailLead },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KlsCrimson),
                            modifier = Modifier.testTag("delete_lead_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Lead", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        LeadEditorDialog(
            existing = editingLead,
            customFieldDefinitions = leadCustomFields,
            onDismiss = { showEditor = false },
            onSave = { lead ->
                onSaveLead(lead) {
                    showEditor = false
                }
            },
            onCreateCustomField = onCreateCustomField
        )
    }

    if (allocateTargetLead != null) {
        AllocateStockDialog(
            preselectedLead = allocateTargetLead,
            leads = state.leads,
            inventory = state.inventory,
            customFieldDefinitions = allocationCustomFields,
            onDismiss = { allocateTargetLead = null },
            onCreateAllocation = { leadId, itemId, qty, customVals ->
                onCreateAllocation(leadId, itemId, qty, customVals) {
                    allocateTargetLead = null
                }
            }
        )
    }

    if (deleteConfirmLead != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmLead = null },
            title = { Text("Delete Lead?") },
            text = { Text("Delete ${deleteConfirmLead?.customerName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = deleteConfirmLead?.id ?: return@Button
                        onDeleteLead(id) {
                            deleteConfirmLead = null
                            activeDetailLeadId = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KlsCrimson)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmLead = null }) { Text("Cancel") }
            }
        )
    }
}
