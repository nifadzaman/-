package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackdropPalette
import com.example.data.ExportFormat
import com.example.data.ExportScalePreset
import com.example.data.SvgDimensions
import com.example.svg.ImageExporter
import com.example.ui.StudioEditorState
import com.example.ui.components.BackdropSwatchRow
import com.example.ui.components.SvgPreviewCanvas

@Composable
fun ExportScreen(
    state: StudioEditorState,
    onFormatChange: (ExportFormat) -> Unit,
    onPresetChange: (ExportScalePreset) -> Unit,
    onQualityChange: (Int) -> Unit,
    onFileNameChange: (String) -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (outW, outH) = state.computedExportSize
    val effectiveBackdrop = if (!state.exportFormat.supportsAlpha && state.backdropHex == BackdropPalette.TRANSPARENT) {
        "#FFFFFF"
    } else {
        state.backdropHex
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Live framed output preview
            SvgPreviewCanvas(
                svgCode = state.svgCode,
                dimensions = SvgDimensions(outW.toFloat(), outH.toFloat()),
                backdropHex = effectiveBackdrop,
                parseError = state.parseError,
                renderMaxPx = 920,
                contentPadding = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            )

            // Output dimension summary strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Output: $outW × $outH px",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "${state.exportFormat.label} • ${if (state.exportFormat.supportsAlpha && state.backdropHex == BackdropPalette.TRANSPARENT) "Alpha" else "Opaque"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Filename input
            OutlinedTextField(
                value = state.exportFileName,
                onValueChange = onFileNameChange,
                label = { Text("File name") },
                suffix = {
                    Text(
                        text = ".${state.exportFormat.extension}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_filename_input"),
            )

            // Format selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Photo Format",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExportFormat.entries.forEachIndexed { idx, fmt ->
                        SegmentedButton(
                            selected = state.exportFormat == fmt,
                            onClick = { onFormatChange(fmt) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ExportFormat.entries.size),
                            label = { Text(fmt.label) },
                            modifier = Modifier.testTag("export_format_${fmt.name.lowercase()}"),
                        )
                    }
                }
            }

            // Scale & social dimension presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Resolution & Size",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExportScalePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = state.exportPreset == preset,
                            onClick = { onPresetChange(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("export_preset_${preset.name.lowercase()}"),
                        )
                    }
                }
            }

            // Quality slider for lossy formats
            if (state.exportFormat != ExportFormat.PNG) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Compression Quality",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${state.exportQuality}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = state.exportQuality.toFloat(),
                        onValueChange = { onQualityChange(it.toInt()) },
                        valueRange = 50f..100f,
                        modifier = Modifier.testTag("export_quality_slider"),
                    )
                }
            }

            // Background selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Background Fill",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!state.exportFormat.supportsAlpha) {
                    Text(
                        text = "JPEG does not support transparency; white is used automatically if transparent is selected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BackdropSwatchRow(
                    selectedHex = effectiveBackdrop,
                    onSelect = onSelectBackdrop,
                    allowTransparent = state.exportFormat.supportsAlpha,
                )
            }

            // Download & Share CTAs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onDownloadClick,
                    enabled = !state.isExporting && state.parseError == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(54.dp)
                        .testTag("download_photo_button"),
                ) {
                    if (state.isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Rendering…")
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_download))
                    }
                }
                FilledTonalButton(
                    onClick = onShareClick,
                    enabled = !state.isExporting && state.parseError == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.75f)
                        .height(54.dp)
                        .testTag("share_photo_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }

            // Last export confirmation card
            val last = state.lastExport
            if (last != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = last.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "${last.widthPx}×${last.heightPx} px  •  ${ImageExporter.formatByteSize(last.sizeBytes)}  •  ${if (last.savedToGallery) "Gallery" else "App storage"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
