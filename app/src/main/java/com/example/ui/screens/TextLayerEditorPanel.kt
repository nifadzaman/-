package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SvgDimensions
import com.example.data.SvgTextNode
import com.example.ui.components.parseComposeColorOrNull
import kotlin.math.roundToInt

private val TextColorPresets = listOf(
    "#FFFFFF",
    "#F6F5F0",
    "#141518",
    "#5A5E68",
    "#E84C3D",
    "#FF6E5E",
    "#0F8B8D",
    "#2EC4B6",
    "#3D5A80",
    "#FFE66D",
)

@Composable
fun TextLayerEditorPanel(
    textNodes: List<SvgTextNode>,
    selectedIndex: Int,
    dimensions: SvgDimensions,
    onSelectNode: (Int) -> Unit,
    onUpdateNode: (
        index: Int,
        content: String?,
        fill: String?,
        fontSize: Float?,
        fontWeight: String?,
        fontFamily: String?,
        textAnchor: String?,
        x: Float?,
        y: Float?,
    ) -> Unit,
    onAddTextLayer: () -> Unit,
    onDeleteTextLayer: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (textNodes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TextFields,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = stringResource(R.string.empty_text_layers_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.empty_text_layers_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    FilledTonalButton(
                        onClick = onAddTextLayer,
                        modifier = Modifier.testTag("add_first_text_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_add_text))
                    }
                }
            }
            return
        }

        // Layer selector strip + Add button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            textNodes.forEachIndexed { idx, node ->
                val chipText = node.content.trim().take(14).ifBlank { node.label }
                FilterChip(
                    selected = idx == selectedIndex,
                    onClick = { onSelectNode(idx) },
                    label = {
                        Text(
                            text = chipText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag("text_layer_chip_$idx"),
                )
            }
            OutlinedButton(
                onClick = onAddTextLayer,
                shape = RoundedCornerShape(10.dp),
                contentPadding = ButtonDefaults.TextButtonContentPadding,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_text_layer_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_add_text))
            }
        }

        val activeNode = textNodes.getOrNull(selectedIndex) ?: textNodes.first()
        var textInput by remember(activeNode.index, activeNode.content) { mutableStateOf(activeNode.content) }
        var hexInput by remember(activeNode.index, activeNode.fill) { mutableStateOf(activeNode.fill) }
        var sliderFontSize by remember(activeNode.index, activeNode.fontSize) { mutableFloatStateOf(activeNode.fontSize) }
        var showPosition by remember { mutableStateOf(false) }

        LaunchedEffect(activeNode.index, activeNode.content) {
            if (textInput != activeNode.content) textInput = activeNode.content
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header with layer label and delete action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeNode.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "<${activeNode.elementTag}> • layer ${activeNode.index + 1} of ${textNodes.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { onDeleteTextLayer(activeNode.index) },
                        modifier = Modifier.testTag("delete_text_layer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_text_node),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                // Live text value input
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { newVal ->
                        textInput = newVal
                        onUpdateNode(activeNode.index, newVal, null, null, null, null, null, null, null)
                    },
                    label = { Text("Text content") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_node_content_input"),
                )

                // Font size slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Size",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${sliderFontSize.roundToInt()} px",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = sliderFontSize.coerceIn(8f, 160f),
                        onValueChange = { sliderFontSize = it },
                        onValueChangeFinished = {
                            onUpdateNode(activeNode.index, null, null, sliderFontSize, null, null, null, null, null)
                        },
                        valueRange = 8f..160f,
                        modifier = Modifier.testTag("text_size_slider"),
                    )
                }

                // Font style, family & alignment controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isBold = activeNode.fontWeight == "bold"
                    FilterChip(
                        selected = isBold,
                        onClick = {
                            val nextWeight = if (isBold) "normal" else "bold"
                            onUpdateNode(activeNode.index, null, null, null, nextWeight, null, null, null, null)
                        },
                        label = { Text("Bold") },
                        leadingIcon = {
                            Icon(Icons.Outlined.FormatBold, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("text_bold_chip"),
                    )

                    listOf("sans-serif" to "Sans", "serif" to "Serif", "monospace" to "Mono").forEach { (family, label) ->
                        FilterChip(
                            selected = activeNode.fontFamily == family,
                            onClick = {
                                onUpdateNode(activeNode.index, null, null, null, null, family, null, null, null)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("text_font_${label.lowercase()}"),
                        )
                    }
                }

                // Alignment row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Align",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    listOf(
                        Triple("start", Icons.AutoMirrored.Outlined.FormatAlignLeft, "Left"),
                        Triple("middle", Icons.Outlined.FormatAlignCenter, "Center"),
                        Triple("end", Icons.AutoMirrored.Outlined.FormatAlignRight, "Right"),
                    ).forEach { (anchor, icon, desc) ->
                        val selected = activeNode.textAnchor == anchor
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateNode(activeNode.index, null, null, null, null, null, anchor, null, null)
                                }
                                .testTag("text_align_$anchor"),
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "Align $desc",
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Text color swatches + hex input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Color",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                val sanitized = raw.take(7)
                                hexInput = sanitized
                                if (Regex("^#[0-9A-Fa-f]{6}$").matches(sanitized)) {
                                    onUpdateNode(activeNode.index, null, sanitized, null, null, null, null, null, null)
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelSmall,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .width(104.dp)
                                .testTag("text_color_hex_input"),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        TextColorPresets.forEach { hex ->
                            val selected = activeNode.fill.equals(hex, ignoreCase = true)
                            val color = parseComposeColorOrNull(hex) ?: Color.Black
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        hexInput = hex
                                        onUpdateNode(activeNode.index, null, hex, null, null, null, null, null, null)
                                    }
                                    .testTag("text_color_${hex.removePrefix("#").lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        val tint = if (hex in listOf("#FFFFFF", "#F6F5F0", "#FFE66D")) Color(0xFF141518) else Color.White
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Expandable position X/Y sliders
                val posX = activeNode.x
                val posY = activeNode.y
                if (posX != null || posY != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPosition = !showPosition }
                            .testTag("toggle_position_section"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Position (X: ${posX?.roundToInt() ?: "auto"}, Y: ${posY?.roundToInt() ?: "auto"})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = if (showPosition) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = "Toggle position controls",
                            )
                        }
                    }
                    AnimatedVisibility(visible = showPosition) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (posX != null) {
                                var sliderX by remember(activeNode.index, posX) { mutableFloatStateOf(posX) }
                                Text("Horizontal X (${sliderX.roundToInt()})", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = sliderX.coerceIn(0f, dimensions.width.coerceAtLeast(100f)),
                                    onValueChange = { sliderX = it },
                                    onValueChangeFinished = {
                                        onUpdateNode(activeNode.index, null, null, null, null, null, null, sliderX, null)
                                    },
                                    valueRange = 0f..dimensions.width.coerceAtLeast(100f),
                                )
                            }
                            if (posY != null) {
                                var sliderY by remember(activeNode.index, posY) { mutableFloatStateOf(posY) }
                                Text("Vertical Y (${sliderY.roundToInt()})", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = sliderY.coerceIn(0f, dimensions.height.coerceAtLeast(100f)),
                                    onValueChange = { sliderY = it },
                                    onValueChangeFinished = {
                                        onUpdateNode(activeNode.index, null, null, null, null, null, null, null, sliderY)
                                    },
                                    valueRange = 0f..dimensions.height.coerceAtLeast(100f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
