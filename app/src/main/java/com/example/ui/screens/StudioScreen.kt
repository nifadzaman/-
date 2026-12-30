package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StudioEditorTab
import com.example.ui.StudioEditorState
import com.example.ui.components.BackdropSwatchRow
import com.example.ui.components.SvgCodeEditorPanel
import com.example.ui.components.SvgPreviewCanvas
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    state: StudioEditorState,
    onSelectTab: (StudioEditorTab) -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onFormatCode: () -> Unit,
    onSelectTextNode: (Int) -> Unit,
    onUpdateTextNode: (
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
    onOpenSaveSheet: () -> Unit,
    onGoToExport: () -> Unit,
    onExpandPreview: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PreviewCard(
                        state = state,
                        onSelectBackdrop = onSelectBackdrop,
                        onExpandPreview = onExpandPreview,
                        onOpenSaveSheet = onOpenSaveSheet,
                        onGoToExport = onGoToExport,
                        modifier = Modifier.weight(1f),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    EditorPane(
                        state = state,
                        onSelectTab = onSelectTab,
                        onCodeChange = onCodeChange,
                        onFormatCode = onFormatCode,
                        onSelectTextNode = onSelectTextNode,
                        onUpdateTextNode = onUpdateTextNode,
                        onAddTextLayer = onAddTextLayer,
                        onDeleteTextLayer = onDeleteTextLayer,
                        onNotify = onNotify,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PreviewCard(
                    state = state,
                    onSelectBackdrop = onSelectBackdrop,
                    onExpandPreview = onExpandPreview,
                    onOpenSaveSheet = onOpenSaveSheet,
                    onGoToExport = onGoToExport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                )

                EditorPane(
                    state = state,
                    onSelectTab = onSelectTab,
                    onCodeChange = onCodeChange,
                    onFormatCode = onFormatCode,
                    onSelectTextNode = onSelectTextNode,
                    onUpdateTextNode = onUpdateTextNode,
                    onAddTextLayer = onAddTextLayer,
                    onDeleteTextLayer = onDeleteTextLayer,
                    onNotify = onNotify,
                )

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PreviewCard(
    state: StudioEditorState,
    onSelectBackdrop: (String) -> Unit,
    onExpandPreview: () -> Unit,
    onOpenSaveSheet: () -> Unit,
    onGoToExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            SvgPreviewCanvas(
                svgCode = state.svgCode,
                dimensions = state.dimensions,
                backdropHex = state.backdropHex,
                parseError = state.parseError,
                modifier = Modifier.fillMaxSize(),
            )

            // Floating dimension readout badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
            ) {
                Text(
                    text = "${state.dimensions.width.roundToInt()}×${state.dimensions.height.roundToInt()} px",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }

            // Expand fullscreen preview action
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            ) {
                IconButton(
                    onClick = onExpandPreview,
                    modifier = Modifier.testTag("expand_preview_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInFull,
                        contentDescription = stringResource(R.string.cd_zoom_toggle),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Compact backdrop swatch bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackdropSwatchRow(
                selectedHex = state.backdropHex,
                onSelect = onSelectBackdrop,
                allowTransparent = true,
                modifier = Modifier.weight(1f),
            )
        }

        // Quick action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalButton(
                onClick = onOpenSaveSheet,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("studio_save_template_button"),
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.activeTemplateId != null && state.isDirty) "Update" else "Save",
                    maxLines = 1,
                )
            }
            Button(
                onClick = onGoToExport,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("studio_export_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Photo", maxLines = 1)
            }
        }
    }
}

@Composable
private fun EditorPane(
    state: StudioEditorState,
    onSelectTab: (StudioEditorTab) -> Unit,
    onCodeChange: (String) -> Unit,
    onFormatCode: () -> Unit,
    onSelectTextNode: (Int) -> Unit,
    onUpdateTextNode: (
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
    onNotify: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.editorTab == StudioEditorTab.TEXT,
                onClick = { onSelectTab(StudioEditorTab.TEXT) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("${stringResource(R.string.tab_text)} (${state.textNodes.size})") },
                modifier = Modifier.testTag("editor_tab_text"),
            )
            SegmentedButton(
                selected = state.editorTab == StudioEditorTab.CODE,
                onClick = { onSelectTab(StudioEditorTab.CODE) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.tab_code)) },
                modifier = Modifier.testTag("editor_tab_code"),
            )
        }

        AnimatedContent(
            targetState = state.editorTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "editor_tab_content",
        ) { tab ->
            when (tab) {
                StudioEditorTab.TEXT -> {
                    TextLayerEditorPanel(
                        textNodes = state.textNodes,
                        selectedIndex = state.selectedTextIndex,
                        dimensions = state.dimensions,
                        onSelectNode = onSelectTextNode,
                        onUpdateNode = onUpdateTextNode,
                        onAddTextLayer = onAddTextLayer,
                        onDeleteTextLayer = onDeleteTextLayer,
                    )
                }
                StudioEditorTab.CODE -> {
                    SvgCodeEditorPanel(
                        svgCode = state.svgCode,
                        dimensions = state.dimensions,
                        textLayerCount = state.textNodes.size,
                        parseError = state.parseError,
                        onCodeChange = onCodeChange,
                        onFormat = onFormatCode,
                        onNotify = onNotify,
                    )
                }
            }
        }
    }
}
