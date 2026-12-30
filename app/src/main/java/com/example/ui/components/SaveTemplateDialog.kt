package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackdropPalette
import com.example.data.TemplateCategory
import com.example.data.TemplateRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveTemplateSheet(
    svgCode: String,
    initialTitle: String,
    initialCategory: TemplateCategory,
    initialBgHex: String,
    hasActiveSavedTemplate: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (title: String, category: TemplateCategory, bgHex: String) -> Unit,
    onUpdateExisting: (title: String, category: TemplateCategory, bgHex: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var bgHex by remember(initialBgHex) { mutableStateOf(initialBgHex) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = if (hasActiveSavedTemplate) "Save Template Changes" else "Save Reusable Template",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Synced privately to your cloud library",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_save_sheet_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_dialog),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SvgThumbnail(
                    svgCode = svgCode,
                    backdropHex = bgHex,
                    modifier = Modifier
                        .size(84.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    thumbPx = 220,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(TemplateRepository.MAX_TITLE_LEN) },
                    label = { Text("Template name") },
                    singleLine = true,
                    supportingText = { Text("${title.trim().length}/${TemplateRepository.MAX_TITLE_LEN}") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("template_title_input"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TemplateCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.testTag("template_cat_${cat.name.lowercase()}"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Default export backdrop",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                BackdropSwatchRow(
                    selectedHex = bgHex,
                    onSelect = { bgHex = it },
                    allowTransparent = true,
                )
            }

            Spacer(Modifier.height(4.dp))

            val canSubmit = title.trim().isNotEmpty() && !isSaving
            if (hasActiveSavedTemplate) {
                Button(
                    onClick = { onUpdateExisting(title, category, bgHex) },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_update_template_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_update_template))
                    }
                }
                OutlinedButton(
                    onClick = { onSaveNew(title, category, bgHex) },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_save_new_copy_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save as New Copy")
                }
            } else {
                Button(
                    onClick = { onSaveNew(title, category, bgHex) },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_save_template_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_save_template))
                    }
                }
            }
        }
    }
}

@Composable
fun BackdropSwatchRow(
    selectedHex: String,
    onSelect: (String) -> Unit,
    allowTransparent: Boolean,
    modifier: Modifier = Modifier,
) {
    val swatches = if (allowTransparent) {
        BackdropPalette.swatches
    } else {
        BackdropPalette.swatches.filter { it != BackdropPalette.TRANSPARENT }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        swatches.forEach { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            val color = parseComposeColorOrNull(hex)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelect(hex) }
                    .testTag("bg_swatch_${hex.lowercase().removePrefix("#")}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(color ?: Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    if (color == null) {
                        CheckerboardBackdrop(
                            colorA = Color.White,
                            colorB = Color(0xFFCBC8C0),
                            squareSize = 6.dp,
                            modifier = Modifier.size(28.dp).clip(CircleShape),
                        )
                    }
                    if (selected) {
                        val iconTint = if (hex == "#141518" || hex == "#3D5A80" || hex == "#E84C3D" || hex == "#0F8B8D") {
                            Color.White
                        } else {
                            Color(0xFF141518)
                        }
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected backdrop",
                            tint = iconTint,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
