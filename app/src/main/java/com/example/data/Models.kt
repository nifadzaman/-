package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TemplateCategory(val displayName: String) {
    BADGE("Badge"),
    POSTER("Poster"),
    CARD("Card"),
    ICON("Icon"),
    SOCIAL("Social"),
    CUSTOM("Custom");

    companion object {
        fun fromRaw(raw: String?): TemplateCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

@Keep
@IgnoreExtraProperties
data class SvgTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = TemplateCategory.CUSTOM.name,
    val svgCode: String = "",
    val defaultBgHex: String = "TRANSPARENT",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: TemplateCategory
        get() = TemplateCategory.fromRaw(category)
}

data class StarterTemplate(
    val id: String,
    val title: String,
    val description: String,
    val category: TemplateCategory,
    val defaultBgHex: String,
    val svgCode: String,
)

data class SvgTextNode(
    val index: Int,
    val label: String,
    val elementTag: String,
    val content: String,
    val fill: String,
    val fontSize: Float,
    val fontWeight: String,
    val fontFamily: String,
    val textAnchor: String,
    val x: Float?,
    val y: Float?,
)

data class SvgDimensions(
    val width: Float,
    val height: Float,
)

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val supportsAlpha: Boolean,
) {
    PNG("PNG", "png", "image/png", true),
    JPEG("JPEG", "jpg", "image/jpeg", false),
    WEBP("WEBP", "webp", "image/webp", true),
}

enum class ExportScalePreset(val label: String, val multiplier: Float, val fixedWidth: Int? = null, val fixedHeight: Int? = null) {
    SCALE_1X("1× Native", 1f),
    SCALE_2X("2× Crisp", 2f),
    SCALE_3X("3× Ultra", 3f),
    SCALE_4X("4× Print", 4f),
    SQUARE_1080("1080²", 1f, 1080, 1080),
    STORY_1080("Story", 1f, 1080, 1920),
    BANNER_1200("Banner", 1f, 1200, 630),
}

data class ExportedPhotoInfo(
    val uriString: String,
    val fileName: String,
    val format: ExportFormat,
    val widthPx: Int,
    val heightPx: Int,
    val sizeBytes: Long,
    val savedToGallery: Boolean,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StudioDestination {
    STUDIO,
    TEMPLATES,
    EXPORT,
}

enum class StudioEditorTab {
    TEXT,
    CODE,
}

object BackdropPalette {
    const val TRANSPARENT = "TRANSPARENT"
    val swatches = listOf(
        TRANSPARENT,
        "#FFFFFF",
        "#F6F5F0",
        "#141518",
        "#E84C3D",
        "#0F8B8D",
        "#3D5A80",
        "#FFE66D",
    )

    fun isValidHex(value: String): Boolean {
        if (value == TRANSPARENT) return true
        return Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$").matches(value)
    }
}
