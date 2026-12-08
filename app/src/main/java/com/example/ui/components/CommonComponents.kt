package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AllocationStatus
import com.example.model.CustomFieldDefinition
import com.example.model.CustomFieldEntity
import com.example.model.CustomFieldType
import com.example.model.LeadStage
import com.example.model.StockStatus
import com.example.model.UserRole
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsCardWhite
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsCrimsonTint
import com.example.ui.theme.KlsForestGreen
import com.example.ui.theme.KlsForestTint
import com.example.ui.theme.KlsInk
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.KlsNavyTint
import com.example.ui.theme.KlsSolarOrange
import com.example.ui.theme.KlsSolarTint
import com.example.ui.theme.KlsSurfaceVariant
import com.example.ui.theme.TabularMetricStyle
import com.example.util.slugifyFieldKey

@Composable
fun rememberKlsLogoPainter(): Painter {
    val context = LocalContext.current
    val assetBitmap = remember(context) {
        runCatching {
            context.assets.open("raw/kls.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
    return if (assetBitmap != null) {
        remember(assetBitmap) { BitmapPainter(assetBitmap) }
    } else {
        painterResource(id = R.drawable.kls_logo)
    }
}

@Composable
fun KlsLogoImage(
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    Surface(
        modifier = modifier.height(height),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, KlsBorder)
    ) {
        Image(
            painter = rememberKlsLogoPainter(),
            contentDescription = stringResource(id = R.string.cd_kls_logo),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
    val isAdmin = role == UserRole.ADMIN
    StatusPill(
        text = role.label,
        containerColor = if (isAdmin) KlsNavyTint else KlsSurfaceVariant,
        contentColor = if (isAdmin) KlsNavy else KlsMuted,
        modifier = modifier
    )
}

@Composable
fun StockStatusPill(status: StockStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        StockStatus.IN_STOCK -> KlsForestTint to KlsForestGreen
        StockStatus.LOW_STOCK -> KlsSolarTint to KlsSolarOrange
        StockStatus.OUT_OF_STOCK -> KlsCrimsonTint to KlsCrimson
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun LeadStagePill(stage: LeadStage, modifier: Modifier = Modifier) {
    val (bg, fg) = when (stage) {
        LeadStage.NEW -> KlsSurfaceVariant to KlsInk
        LeadStage.SITE_SURVEY -> KlsNavyTint to KlsNavy
        LeadStage.PROPOSAL_SENT -> KlsSolarTint to KlsSolarOrange
        LeadStage.CONTRACT_SIGNED -> KlsForestTint to KlsForestGreen
        LeadStage.INSTALLATION_SCHEDULED -> KlsNavyTint to KlsNavy
        LeadStage.COMPLETED -> KlsForestTint to KlsForestGreen
        LeadStage.LOST -> KlsCrimsonTint to KlsCrimson
    }
    StatusPill(text = stage.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun AllocationStatusPill(status: AllocationStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        AllocationStatus.RESERVED -> KlsSolarTint to KlsSolarOrange
        AllocationStatus.FULFILLED -> KlsForestTint to KlsForestGreen
        AllocationStatus.RELEASED -> KlsSurfaceVariant to KlsMuted
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun KlsOutlinedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = KlsCardWhite,
            border = BorderStroke(1.dp, KlsBorder)
        ) {
            content()
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = KlsCardWhite,
            border = BorderStroke(1.dp, KlsBorder)
        ) {
            content()
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    KlsOutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = KlsMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = TabularMetricStyle.copy(
                    fontSize = MaterialTheme.typography.titleLarge.fontSize,
                    lineHeight = MaterialTheme.typography.titleLarge.lineHeight
                ),
                color = KlsInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KlsMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SearchInputBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = KlsMuted) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = KlsMuted
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(id = R.string.cd_clear_search),
                        tint = KlsMuted
                    )
                }
            }
        },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    KlsOutlinedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KlsSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KlsNavy,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KlsInk
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KlsMuted
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = KlsNavy)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = KlsMuted,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = KlsInk,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
fun DynamicCustomFieldsDisplay(
    definitions: List<CustomFieldDefinition>,
    values: Map<String, String>
) {
    if (definitions.isEmpty() && values.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = KlsBorder)
    Spacer(Modifier.height(12.dp))
    Text(
        text = "CUSTOM FIELDS",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = KlsMuted
    )
    Spacer(Modifier.height(6.dp))
    if (definitions.isNotEmpty()) {
        definitions.forEach { def ->
            val raw = values[def.fieldKey].orEmpty()
            val formatted = when (def.fieldType) {
                CustomFieldType.BOOLEAN -> if (raw.equals("true", ignoreCase = true)) "Yes" else if (raw.equals("false", ignoreCase = true)) "No" else "—"
                else -> raw.ifBlank { "—" }
            }
            DetailRow(label = def.label, value = formatted)
        }
    } else {
        values.forEach { (k, v) ->
            DetailRow(label = k.replace('_', ' '), value = v)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicCustomFieldsEditor(
    definitions: List<CustomFieldDefinition>,
    values: Map<String, String>,
    onValueChange: (key: String, value: String) -> Unit,
    onAddCustomFieldClick: (() -> Unit)? = null
) {
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = KlsBorder)
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Custom Fields",
            style = MaterialTheme.typography.titleSmall,
            color = KlsInk
        )
        if (onAddCustomFieldClick != null) {
            TextButton(
                onClick = onAddCustomFieldClick,
                modifier = Modifier.testTag("inline_add_custom_field_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Field")
            }
        }
    }
    if (definitions.isEmpty()) {
        Text(
            text = "No custom fields.",
            style = MaterialTheme.typography.bodySmall,
            color = KlsMuted
        )
    } else {
        Spacer(Modifier.height(8.dp))
        definitions.forEach { def ->
            val currentVal = values[def.fieldKey].orEmpty()
            val labelText = if (def.required) "${def.label} *" else def.label
            when (def.fieldType) {
                CustomFieldType.TEXT -> {
                    OutlinedTextField(
                        value = currentVal,
                        onValueChange = { onValueChange(def.fieldKey, it) },
                        label = { Text(labelText) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }
                CustomFieldType.NUMBER -> {
                    OutlinedTextField(
                        value = currentVal,
                        onValueChange = { onValueChange(def.fieldKey, it) },
                        label = { Text(labelText) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }
                CustomFieldType.BOOLEAN -> {
                    val checked = currentVal.equals("true", ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KlsInk
                        )
                        Switch(
                            checked = checked,
                            onCheckedChange = { onValueChange(def.fieldKey, it.toString()) }
                        )
                    }
                }
                CustomFieldType.DROPDOWN -> {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = currentVal.ifBlank { "Select ${def.label}" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(labelText) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            def.options.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        onValueChange(def.fieldKey, option)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFieldCreatorDialog(
    initialEntity: CustomFieldEntity,
    lockEntity: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (CustomFieldDefinition) -> Unit
) {
    var entity by remember { mutableStateOf(initialEntity) }
    var label by remember { mutableStateOf("") }
    var fieldType by remember { mutableStateOf(CustomFieldType.TEXT) }
    var optionsRaw by remember { mutableStateOf("") }
    var required by remember { mutableStateOf(false) }
    var entityExpanded by remember { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Field") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!lockEntity) {
                    ExposedDropdownMenuBox(
                        expanded = entityExpanded,
                        onExpandedChange = { entityExpanded = !entityExpanded }
                    ) {
                        OutlinedTextField(
                            value = entity.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Section") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = entityExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = entityExpanded,
                            onDismissRequest = { entityExpanded = false }
                        ) {
                            CustomFieldEntity.entries.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.label) },
                                    onClick = {
                                        entity = item
                                        entityExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_field_label_input")
                )
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = fieldType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        CustomFieldType.entries.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.label) },
                                onClick = {
                                    fieldType = item
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }
                if (fieldType == CustomFieldType.DROPDOWN) {
                    OutlinedTextField(
                        value = optionsRaw,
                        onValueChange = { optionsRaw = it },
                        label = { Text("Options (comma-separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Required", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = required, onCheckedChange = { required = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = label.trim()
                    if (cleanLabel.isNotEmpty()) {
                        val parsedOptions = if (fieldType == CustomFieldType.DROPDOWN) {
                            optionsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        } else emptyList()
                        onSave(
                            CustomFieldDefinition(
                                id = "",
                                targetEntity = entity,
                                fieldKey = slugifyFieldKey(cleanLabel),
                                label = cleanLabel,
                                fieldType = fieldType,
                                options = parsedOptions,
                                required = required
                            )
                        )
                    }
                },
                enabled = label.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                modifier = Modifier.testTag("save_custom_field_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
