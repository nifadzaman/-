package com.example.ui

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackdropPalette
import com.example.data.ExportFormat
import com.example.data.ExportScalePreset
import com.example.data.ExportedPhotoInfo
import com.example.data.StarterTemplate
import com.example.data.StarterTemplates
import com.example.data.SvgDimensions
import com.example.data.SvgTemplate
import com.example.data.SvgTextNode
import com.example.data.TemplateCategory
import com.example.data.TemplateRepository
import com.example.data.StudioEditorTab
import com.example.data.UiState
import com.example.svg.ImageExporter
import com.example.svg.SvgEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StudioEditorState(
    val svgCode: String = "",
    val activeTemplateId: String? = null,
    val activeTemplateTitle: String = "Studio Launch",
    val activeTemplateCategory: TemplateCategory = TemplateCategory.POSTER,
    val isDirty: Boolean = false,
    val textNodes: List<SvgTextNode> = emptyList(),
    val selectedTextIndex: Int = 0,
    val dimensions: SvgDimensions = SvgDimensions(600f, 600f),
    val parseError: String? = null,
    val backdropHex: String = "#141518",
    val editorTab: StudioEditorTab = StudioEditorTab.TEXT,
    val exportFormat: ExportFormat = ExportFormat.PNG,
    val exportPreset: ExportScalePreset = ExportScalePreset.SCALE_2X,
    val exportQuality: Int = 92,
    val exportFileName: String = "studio_launch",
    val isExporting: Boolean = false,
    val lastExport: ExportedPhotoInfo? = null,
    val isSavingTemplate: Boolean = false,
    val snackbarMessage: String? = null,
) {
    val computedExportSize: Pair<Int, Int>
        get() = SvgEngine.computeExportSize(
            natural = dimensions,
            multiplier = exportPreset.multiplier,
            fixedWidth = exportPreset.fixedWidth,
            fixedHeight = exportPreset.fixedHeight,
        )
}

class StudioViewModel(
    private val repository: TemplateRepository,
    private val currentUserId: String,
) : ViewModel() {

    val templatesState: StateFlow<UiState<List<SvgTemplate>>> = repository.observeTemplates(currentUserId)
        .map<List<SvgTemplate>, UiState<List<SvgTemplate>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing templates", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync templates."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val starter = StarterTemplates.defaultStarter
    private val _editorState = MutableStateFlow(
        StudioEditorState(
            svgCode = starter.svgCode,
            activeTemplateTitle = starter.title,
            activeTemplateCategory = starter.category,
            backdropHex = starter.defaultBgHex,
            exportFileName = toFileSlug(starter.title),
        )
    )
    val editorState: StateFlow<StudioEditorState> = _editorState.asStateFlow()

    private var parseJob: Job? = null

    init {
        analyzeSvgAsync(starter.svgCode, debounceMs = 0L)
    }

    fun selectEditorTab(tab: StudioEditorTab) {
        _editorState.update { it.copy(editorTab = tab) }
    }

    fun selectBackdrop(hex: String) {
        if (!BackdropPalette.isValidHex(hex)) return
        _editorState.update { it.copy(backdropHex = hex) }
    }

    fun selectTextNode(index: Int) {
        _editorState.update { it.copy(selectedTextIndex = index) }
    }

    fun updateSvgCode(newCode: String) {
        _editorState.update { it.copy(svgCode = newCode, isDirty = true) }
        analyzeSvgAsync(newCode, debounceMs = 140L)
    }

    fun formatSvgCode() {
        val current = _editorState.value.svgCode
        viewModelScope.launch {
            val formatted = withContext(Dispatchers.Default) { SvgEngine.formatSvg(current) }
            if (formatted != current) {
                _editorState.update { it.copy(svgCode = formatted, isDirty = true, snackbarMessage = "SVG formatted") }
                analyzeSvgAsync(formatted, debounceMs = 0L)
            } else {
                showMessage("Already cleanly formatted")
            }
        }
    }

    fun updateTextNode(
        nodeIndex: Int,
        content: String? = null,
        fill: String? = null,
        fontSize: Float? = null,
        fontWeight: String? = null,
        fontFamily: String? = null,
        textAnchor: String? = null,
        x: Float? = null,
        y: Float? = null,
    ) {
        val current = _editorState.value.svgCode
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                SvgEngine.updateTextNode(
                    svgCode = current,
                    nodeIndex = nodeIndex,
                    content = content,
                    fill = fill,
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    fontFamily = fontFamily,
                    textAnchor = textAnchor,
                    x = x,
                    y = y,
                )
            }
            if (updated != current) {
                _editorState.update {
                    it.copy(
                        svgCode = updated,
                        isDirty = true,
                        selectedTextIndex = nodeIndex,
                    )
                }
                analyzeSvgAsync(updated, debounceMs = 0L)
            }
        }
    }

    fun addTextLayer() {
        val current = _editorState.value.svgCode
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                SvgEngine.addTextNode(current, text = "Custom Text", fill = "#E84C3D")
            }
            if (updated != current) {
                val nodes = withContext(Dispatchers.Default) { SvgEngine.extractTextNodes(updated) }
                _editorState.update {
                    it.copy(
                        svgCode = updated,
                        textNodes = nodes,
                        selectedTextIndex = (nodes.size - 1).coerceAtLeast(0),
                        isDirty = true,
                        snackbarMessage = "Text layer added",
                    )
                }
            } else {
                showMessage("Fix SVG markup before adding text")
            }
        }
    }

    fun deleteTextLayer(nodeIndex: Int) {
        val current = _editorState.value.svgCode
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                SvgEngine.deleteTextNode(current, nodeIndex)
            }
            if (updated != current) {
                val nodes = withContext(Dispatchers.Default) { SvgEngine.extractTextNodes(updated) }
                _editorState.update {
                    it.copy(
                        svgCode = updated,
                        textNodes = nodes,
                        selectedTextIndex = it.selectedTextIndex.coerceIn(0, (nodes.size - 1).coerceAtLeast(0)),
                        isDirty = true,
                        snackbarMessage = "Text layer removed",
                    )
                }
            }
        }
    }

    fun loadStarterTemplate(template: StarterTemplate) {
        _editorState.update {
            it.copy(
                svgCode = template.svgCode,
                activeTemplateId = null,
                activeTemplateTitle = template.title,
                activeTemplateCategory = template.category,
                backdropHex = template.defaultBgHex,
                exportFileName = toFileSlug(template.title),
                selectedTextIndex = 0,
                isDirty = false,
                snackbarMessage = "Loaded ${template.title}",
            )
        }
        analyzeSvgAsync(template.svgCode, debounceMs = 0L)
    }

    fun loadSavedTemplate(template: SvgTemplate) {
        _editorState.update {
            it.copy(
                svgCode = template.svgCode,
                activeTemplateId = template.id,
                activeTemplateTitle = template.title,
                activeTemplateCategory = template.categoryEnum,
                backdropHex = template.defaultBgHex,
                exportFileName = toFileSlug(template.title),
                selectedTextIndex = 0,
                isDirty = false,
                snackbarMessage = "Opened ${template.title}",
            )
        }
        analyzeSvgAsync(template.svgCode, debounceMs = 0L)
    }

    fun setExportFormat(format: ExportFormat) {
        _editorState.update { it.copy(exportFormat = format) }
    }

    fun setExportPreset(preset: ExportScalePreset) {
        _editorState.update { it.copy(exportPreset = preset) }
    }

    fun setExportQuality(quality: Int) {
        _editorState.update { it.copy(exportQuality = quality.coerceIn(50, 100)) }
    }

    fun setExportFileName(name: String) {
        _editorState.update { it.copy(exportFileName = name.take(40)) }
    }

    fun saveAsNewTemplate(
        title: String,
        category: TemplateCategory,
        defaultBgHex: String,
        onComplete: () -> Unit = {},
    ) {
        val state = _editorState.value
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            showMessage("Enter a template name.")
            return
        }
        if (state.parseError != null) {
            showMessage("Fix SVG errors before saving template.")
            return
        }
        viewModelScope.launch {
            _editorState.update { it.copy(isSavingTemplate = true) }
            val result = repository.createTemplate(
                title = trimmedTitle,
                category = category,
                svgCode = state.svgCode,
                defaultBgHex = defaultBgHex,
            )
            result.onSuccess { newId ->
                _editorState.update {
                    it.copy(
                        isSavingTemplate = false,
                        activeTemplateId = newId,
                        activeTemplateTitle = trimmedTitle,
                        activeTemplateCategory = category,
                        backdropHex = defaultBgHex,
                        isDirty = false,
                        snackbarMessage = "Saved \"$trimmedTitle\" to cloud",
                    )
                }
                onComplete()
            }.onFailure { err ->
                _editorState.update {
                    it.copy(
                        isSavingTemplate = false,
                        snackbarMessage = err.localizedMessage ?: "Failed to save template.",
                    )
                }
            }
        }
    }

    fun updateActiveTemplate(
        title: String,
        category: TemplateCategory,
        defaultBgHex: String,
        onComplete: () -> Unit = {},
    ) {
        val state = _editorState.value
        val templateId = state.activeTemplateId ?: run {
            saveAsNewTemplate(title, category, defaultBgHex, onComplete)
            return
        }
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            showMessage("Enter a template name.")
            return
        }
        if (state.parseError != null) {
            showMessage("Fix SVG errors before updating template.")
            return
        }
        viewModelScope.launch {
            _editorState.update { it.copy(isSavingTemplate = true) }
            val result = repository.updateTemplate(
                templateId = templateId,
                title = trimmedTitle,
                category = category,
                svgCode = state.svgCode,
                defaultBgHex = defaultBgHex,
            )
            result.onSuccess {
                _editorState.update {
                    it.copy(
                        isSavingTemplate = false,
                        activeTemplateTitle = trimmedTitle,
                        activeTemplateCategory = category,
                        backdropHex = defaultBgHex,
                        isDirty = false,
                        snackbarMessage = "Updated \"$trimmedTitle\"",
                    )
                }
                onComplete()
            }.onFailure { err ->
                _editorState.update {
                    it.copy(
                        isSavingTemplate = false,
                        snackbarMessage = err.localizedMessage ?: "Failed to update template.",
                    )
                }
            }
        }
    }

    fun toggleFavorite(template: SvgTemplate) {
        viewModelScope.launch {
            repository.setFavorite(template.id, !template.favorite)
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Could not update favorite.")
                }
        }
    }

    fun duplicateTemplate(template: SvgTemplate) {
        val copyTitle = "${template.title.take(73)} Copy"
        viewModelScope.launch {
            repository.createTemplate(
                title = copyTitle,
                category = template.categoryEnum,
                svgCode = template.svgCode,
                defaultBgHex = template.defaultBgHex,
            ).onSuccess {
                showMessage("Duplicated \"$copyTitle\"")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not duplicate template.")
            }
        }
    }

    fun deleteTemplate(template: SvgTemplate) {
        viewModelScope.launch {
            repository.deleteTemplate(template.id)
                .onSuccess {
                    _editorState.update { state ->
                        if (state.activeTemplateId == template.id) {
                            state.copy(
                                activeTemplateId = null,
                                snackbarMessage = "Deleted \"${template.title}\"",
                            )
                        } else {
                            state.copy(snackbarMessage = "Deleted \"${template.title}\"")
                        }
                    }
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Could not delete template.")
                }
        }
    }

    fun downloadPhoto(context: Context) {
        val state = _editorState.value
        if (state.parseError != null) {
            showMessage("Fix SVG markup before exporting.")
            return
        }
        val (w, h) = state.computedExportSize
        viewModelScope.launch {
            _editorState.update { it.copy(isExporting = true) }
            val result = ImageExporter.saveToGallery(
                context = context.applicationContext,
                svgCode = state.svgCode,
                fileBaseName = state.exportFileName.ifBlank { state.activeTemplateTitle },
                format = state.exportFormat,
                widthPx = w,
                heightPx = h,
                quality = state.exportQuality,
                backgroundHex = state.backdropHex,
            )
            result.onSuccess { info ->
                val dest = if (info.savedToGallery) "Pictures/VectorSnap" else "app Pictures folder"
                _editorState.update {
                    it.copy(
                        isExporting = false,
                        lastExport = info,
                        snackbarMessage = "Saved ${info.fileName} to $dest",
                    )
                }
            }.onFailure { err ->
                _editorState.update {
                    it.copy(
                        isExporting = false,
                        snackbarMessage = err.localizedMessage ?: "Export failed.",
                    )
                }
            }
        }
    }

    fun sharePhoto(context: Context, onIntentReady: (Intent) -> Unit) {
        val state = _editorState.value
        if (state.parseError != null) {
            showMessage("Fix SVG markup before sharing.")
            return
        }
        val (w, h) = state.computedExportSize
        viewModelScope.launch {
            _editorState.update { it.copy(isExporting = true) }
            val result = ImageExporter.createShareIntent(
                context = context.applicationContext,
                svgCode = state.svgCode,
                fileBaseName = state.exportFileName.ifBlank { state.activeTemplateTitle },
                format = state.exportFormat,
                widthPx = w,
                heightPx = h,
                quality = state.exportQuality,
                backgroundHex = state.backdropHex,
            )
            _editorState.update { it.copy(isExporting = false) }
            result.onSuccess(onIntentReady)
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Could not prepare photo for sharing.")
                }
        }
    }

    fun showMessage(message: String) {
        _editorState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _editorState.update { it.copy(snackbarMessage = null) }
    }

    private fun analyzeSvgAsync(code: String, debounceMs: Long) {
        parseJob?.cancel()
        parseJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val analysis = withContext(Dispatchers.Default) {
                val parsed = SvgEngine.parse(code)
                when (parsed) {
                    is SvgEngine.ParseResult.Valid -> Triple(parsed.dimensions, SvgEngine.extractTextNodes(code), null)
                    is SvgEngine.ParseResult.Invalid -> Triple(null, emptyList(), parsed.message)
                }
            }
            _editorState.update { state ->
                val newDims = analysis.first ?: state.dimensions
                val newNodes = if (analysis.third == null) analysis.second else state.textNodes
                state.copy(
                    dimensions = newDims,
                    textNodes = newNodes,
                    selectedTextIndex = state.selectedTextIndex.coerceIn(0, (newNodes.size - 1).coerceAtLeast(0)),
                    parseError = analysis.third,
                )
            }
        }
    }

    private fun toFileSlug(title: String): String =
        title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "vectorsnap" }

    private companion object {
        const val TAG = "StudioVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
