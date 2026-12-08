package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppUser
import com.example.model.CustomFieldDefinition
import com.example.model.CustomFieldEntity
import com.example.ui.components.CustomFieldCreatorDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KlsOutlinedCard
import com.example.ui.components.RoleBadge
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.viewmodel.OperationsUiState

@Composable
fun AdminScreen(
    state: OperationsUiState,
    currentUser: AppUser,
    onCreateCustomField: (CustomFieldDefinition) -> Unit,
    onDeleteCustomField: (String) -> Unit,
    onToggleUserRole: (String) -> Unit,
    onSeedCatalog: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedEntityFilter by remember { mutableStateOf<CustomFieldEntity?>(null) }
    var showCreateFieldDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Fields", "Team", "Catalog").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                    modifier = Modifier.testTag("admin_tab_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                val filteredFields = remember(state.customFields, selectedEntityFilter) {
                    if (selectedEntityFilter == null) state.customFields
                    else state.customFields.filter { it.targetEntity == selectedEntityFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom Fields",
                                style = MaterialTheme.typography.titleMedium,
                                color = KlsInk
                            )
                            Button(
                                onClick = { showCreateFieldDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                                modifier = Modifier.testTag("admin_add_custom_field_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Field")
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedEntityFilter == null,
                                onClick = { selectedEntityFilter = null },
                                label = { Text("All") }
                            )
                            CustomFieldEntity.entries.forEach { ent ->
                                FilterChip(
                                    selected = selectedEntityFilter == ent,
                                    onClick = { selectedEntityFilter = if (selectedEntityFilter == ent) null else ent },
                                    label = { Text(ent.label) }
                                )
                            }
                        }
                    }

                    if (filteredFields.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Tune,
                                title = "No custom fields",
                                subtitle = "Add fields for leads, inventory, or allocations.",
                                actionLabel = "Add Field",
                                onAction = { showCreateFieldDialog = true }
                            )
                        }
                    } else {
                        items(filteredFields, key = { it.id }) { field ->
                            KlsOutlinedCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${field.targetEntity.label} · ${field.fieldType.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KlsNavy
                                        )
                                        Text(
                                            text = field.label + if (field.required) " *" else "",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = KlsInk
                                        )
                                        Text(
                                            text = "key: ${field.fieldKey}" +
                                                if (field.options.isNotEmpty()) " · [${field.options.joinToString(", ")}]" else "",
                                            style = MonoCodeStyle,
                                            color = KlsMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCustomField(field.id) },
                                        modifier = Modifier.testTag("delete_custom_field_${field.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete custom field",
                                            tint = KlsCrimson
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Team (${state.users.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = KlsInk
                        )
                    }
                    items(state.users, key = { it.uid }) { user ->
                        KlsOutlinedCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName + if (user.uid == currentUser.uid) " (You)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KlsInk
                                    )
                                    Text(
                                        text = user.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KlsMuted
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    RoleBadge(role = user.role)
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onToggleUserRole(user.uid) },
                                    modifier = Modifier.testTag("toggle_role_${user.uid}")
                                ) {
                                    Icon(
                                        Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (user.isAdmin) "Set Worker" else "Make Admin")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KlsOutlinedCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WbSunny, contentDescription = null, tint = KlsNavy)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Starter Catalog",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KlsInk
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (state.isCatalogEmpty) {
                                    "Load sample solar SKUs and leads."
                                } else {
                                    "${state.inventory.size} SKUs · ${state.leads.size} leads · ${state.allocations.size} allocations"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = KlsMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onSeedCatalog,
                                enabled = state.isCatalogEmpty,
                                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                                modifier = Modifier.testTag("admin_seed_catalog_button")
                            ) {
                                Text(if (state.isCatalogEmpty) "Load Catalog" else "Loaded")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFieldDialog) {
        CustomFieldCreatorDialog(
            initialEntity = selectedEntityFilter ?: CustomFieldEntity.INVENTORY,
            lockEntity = false,
            onDismiss = { showCreateFieldDialog = false },
            onSave = {
                onCreateCustomField(it)
                showCreateFieldDialog = false
            }
        )
    }
}
