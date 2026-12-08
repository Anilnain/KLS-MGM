package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.InventoryItem
import com.example.model.LeadItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KlsOutlinedCard
import com.example.ui.components.KpiCard
import com.example.ui.components.LeadStagePill
import com.example.ui.components.StockStatusPill
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsForestGreen
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.KlsNavyTint
import com.example.ui.theme.KlsSolarOrange
import com.example.ui.theme.KlsSolarTint
import com.example.ui.theme.KlsSurfaceVariant
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.TabularMetricStyle
import com.example.ui.viewmodel.OperationsUiState
import com.example.util.formatInr
import com.example.util.formatInrCompact
import com.example.util.formatKw

@Composable
fun OverviewScreen(
    state: OperationsUiState,
    isAdmin: Boolean,
    onSeedCatalog: () -> Unit,
    onNavigateToLeads: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToAllocations: () -> Unit,
    onSelectLead: (LeadItem) -> Unit = {},
    onSelectInventory: (InventoryItem) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.errorMessage != null) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.WarningAmber,
                    title = "Sync Error",
                    subtitle = state.errorMessage
                )
            }
        } else if (!state.isLoading && state.isCatalogEmpty) {
            item {
                if (isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KlsNavyTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = KlsSolarOrange
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Starter Catalog",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KlsNavy
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Load sample solar SKUs and leads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KlsInk
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onSeedCatalog,
                                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                                modifier = Modifier.testTag("seed_starter_catalog_button")
                            ) {
                                Text("Load Catalog")
                            }
                        }
                    }
                } else {
                    EmptyStateCard(
                        icon = Icons.Default.Inventory2,
                        title = "No Data",
                        subtitle = "Ask an admin to add SKUs or leads."
                    )
                }
            }
        }

        // 2x2 KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Pipeline",
                        value = formatInrCompact(state.kpis.activePipelineValue),
                        subtitle = "${state.kpis.activeLeadCount} open",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = KlsNavy,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Won Deals",
                        value = formatInrCompact(state.kpis.contractedWonValue),
                        subtitle = "${state.kpis.contractedWonCount} won",
                        icon = Icons.Default.CheckCircle,
                        accentColor = KlsForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Stock Value",
                        value = formatInrCompact(state.kpis.warehouseValuation),
                        subtitle = "${state.kpis.totalSkus} SKUs",
                        icon = Icons.Default.Inventory2,
                        accentColor = KlsNavy,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Alerts & Reserves",
                        value = "${state.kpis.lowOrOutStockCount} / ${state.kpis.activeReservationsCount}",
                        subtitle = "Low · Reserved",
                        icon = Icons.Default.BookmarkAdded,
                        accentColor = if (state.kpis.lowOrOutStockCount > 0) KlsSolarOrange else KlsForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Stage Breakdown
        item {
            KlsOutlinedCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pipeline Stages",
                            style = MaterialTheme.typography.titleMedium,
                            color = KlsInk
                        )
                        TextButton(onClick = onNavigateToLeads) {
                            Text("Leads", color = KlsNavy)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val maxVal = state.stageBreakdown.maxOfOrNull { it.totalValue }?.coerceAtLeast(1.0) ?: 1.0
                    state.stageBreakdown.forEach { metric ->
                        val progress = (metric.totalValue / maxVal).toFloat().coerceIn(0f, 1f)
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${metric.stage.label} (${metric.count})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = KlsInk
                                )
                                Text(
                                    text = formatInr(metric.totalValue),
                                    style = TabularMetricStyle.copy(
                                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                                    ),
                                    color = KlsMuted
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = when {
                                    metric.stage.isWonOrContracted -> KlsForestGreen
                                    metric.stage.isActivePipeline -> KlsNavy
                                    else -> KlsCrimson
                                },
                                trackColor = KlsSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Low-Stock Reorder Queue
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = KlsSolarOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Low Stock",
                        style = MaterialTheme.typography.titleMedium,
                        color = KlsInk
                    )
                }
                TextButton(onClick = onNavigateToInventory) {
                    Text("Inventory", color = KlsNavy)
                }
            }
        }

        if (state.lowStockQueue.isEmpty()) {
            item {
                KlsOutlinedCard {
                    Text(
                        text = "All stock levels healthy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KlsMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.lowStockQueue, key = { it.id }) { item ->
                KlsOutlinedCard(onClick = { onSelectInventory(item) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.sku,
                                style = MonoCodeStyle,
                                color = KlsMuted
                            )
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = KlsInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Avail ${item.available} / Threshold ${item.reorderThreshold} ${item.unit.label} · ${item.warehouseLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KlsMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StockStatusPill(status = item.stockStatus)
                    }
                }
            }
        }

        // Recent Leads
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = KlsNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Recent Leads",
                        style = MaterialTheme.typography.titleMedium,
                        color = KlsInk
                    )
                }
                TextButton(onClick = onNavigateToAllocations) {
                    Text("Allocations", color = KlsNavy)
                }
            }
        }

        if (state.recentLeads.isEmpty()) {
            item {
                KlsOutlinedCard {
                    Text(
                        text = "No leads yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KlsMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.recentLeads, key = { it.id }) { lead ->
                KlsOutlinedCard(onClick = { onSelectLead(lead) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lead.customerName,
                                style = MaterialTheme.typography.titleSmall,
                                color = KlsInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatKw(lead.systemSizeKw)} · ${lead.propertyType.label} · ${formatInr(lead.estimatedValue)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KlsMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        LeadStagePill(stage = lead.stage)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
