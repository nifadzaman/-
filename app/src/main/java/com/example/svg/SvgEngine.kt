package com.example.svg

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import com.caverock.androidsvg.PreserveAspectRatio
import com.caverock.androidsvg.SVG
import com.example.data.BackdropPalette
import com.example.data.SvgDimensions
import com.example.data.SvgTextNode
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.StringWriter
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object SvgEngine {
    const val MAX_RENDER_PX = 4096

    sealed interface ParseResult {
        data class Valid(val svg: SVG, val dimensions: SvgDimensions) : ParseResult
        data class Invalid(val message: String) : ParseResult
    }

    fun parse(svgCode: String): ParseResult {
        val trimmed = svgCode.trim()
        if (trimmed.isEmpty()) {
            return ParseResult.Invalid("Paste SVG code starting with <svg> to preview.")
        }
        if (!trimmed.contains("<svg", ignoreCase = true)) {
            return ParseResult.Invalid("Missing <svg> root element.")
        }
        return try {
            val svg = SVG.getFromString(trimmed)
            val dims = extractDimensions(svg)
            ParseResult.Valid(svg, dims)
        } catch (e: Exception) {
            ParseResult.Invalid(e.localizedMessage ?: "Invalid SVG markup.")
        }
    }

    fun extractDimensions(svg: SVG): SvgDimensions {
        val viewBox: RectF? = svg.documentViewBox
        val rawW = svg.documentWidth
        val rawH = svg.documentHeight

        val width = when {
            rawW > 0f -> rawW
            viewBox != null && viewBox.width() > 0f -> viewBox.width()
            else -> 600f
        }
        val height = when {
            rawH > 0f -> rawH
            viewBox != null && viewBox.height() > 0f -> viewBox.height()
            else -> 600f
        }
        return SvgDimensions(width = width, height = height)
    }

    fun renderToBitmap(
        svgCode: String,
        targetWidth: Int,
        targetHeight: Int,
        backgroundHex: String = BackdropPalette.TRANSPARENT,
        forceOpaqueFallbackHex: String = "#FFFFFF",
    ): Result<Bitmap> = runCatching {
        val parsed = parse(svgCode)
        val valid = when (parsed) {
            is ParseResult.Valid -> parsed
            is ParseResult.Invalid -> error(parsed.message)
        }
        val safeW = targetWidth.coerceIn(16, MAX_RENDER_PX)
        val safeH = targetHeight.coerceIn(16, MAX_RENDER_PX)

        val svg = valid.svg
        if (svg.documentViewBox == null) {
            svg.setDocumentViewBox(0f, 0f, valid.dimensions.width, valid.dimensions.height)
        }
        svg.documentWidth = safeW.toFloat()
        svg.documentHeight = safeH.toFloat()
        svg.documentPreserveAspectRatio = PreserveAspectRatio.LETTERBOX

        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = parseBgColor(backgroundHex, forceOpaqueFallbackHex)
        if (bgColor != null) {
            canvas.drawColor(bgColor)
        }

        svg.renderToCanvas(canvas, RectF(0f, 0f, safeW.toFloat(), safeH.toFloat()))
        bitmap
    }

    fun computeExportSize(
        natural: SvgDimensions,
        multiplier: Float,
        fixedWidth: Int?,
        fixedHeight: Int?,
    ): Pair<Int, Int> {
        val rawW = fixedWidth?.toFloat() ?: (natural.width * multiplier)
        val rawH = fixedHeight?.toFloat() ?: (natural.height * multiplier)
        val maxDim = max(rawW, rawH)
        val scaleDown = if (maxDim > MAX_RENDER_PX) MAX_RENDER_PX / maxDim else 1f
        val w = (rawW * scaleDown).roundToInt().coerceIn(16, MAX_RENDER_PX)
        val h = (rawH * scaleDown).roundToInt().coerceIn(16, MAX_RENDER_PX)
        return w to h
    }

    private fun parseBgColor(bgHex: String, fallbackHex: String?): Int? {
        if (bgHex == BackdropPalette.TRANSPARENT) {
            return null
        }
        return try {
            Color.parseColor(bgHex)
        } catch (_: Exception) {
            fallbackHex?.let {
                try {
                    Color.parseColor(it)
                } catch (_: Exception) {
                    Color.WHITE
                }
            }
        }
    }

    fun extractTextNodes(svgCode: String): List<SvgTextNode> {
        val doc = parseXmlDocument(svgCode) ?: return emptyList()
        val elements = collectEditableTextElements(doc)
        return elements.mapIndexed { idx, element ->
            val parent = element.parentNode as? Element
            val id = element.getAttribute("id").trim()
            val label = when {
                id.isNotEmpty() -> id.replace('_', ' ').replace('-', ' ')
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
                else -> "Text ${idx + 1}"
            }
            val fill = readStyleOrAttr(element, "fill")
                ?: parent?.let { readStyleOrAttr(it, "fill") }
                ?: "#141518"
            val fontSizeStr = readStyleOrAttr(element, "font-size")
                ?: parent?.let { readStyleOrAttr(it, "font-size") }
                ?: "24"
            val fontSize = parseNumericAttr(fontSizeStr) ?: 24f
            val fontWeight = readStyleOrAttr(element, "font-weight")
                ?: parent?.let { readStyleOrAttr(it, "font-weight") }
                ?: "normal"
            val fontFamily = readStyleOrAttr(element, "font-family")
                ?: parent?.let { readStyleOrAttr(it, "font-family") }
                ?: "sans-serif"
            val textAnchor = readStyleOrAttr(element, "text-anchor")
                ?: parent?.let { readStyleOrAttr(it, "text-anchor") }
                ?: "start"
            val x = parseNumericAttr(element.getAttribute("x"))
            val y = parseNumericAttr(element.getAttribute("y"))

            SvgTextNode(
                index = idx,
                label = label,
                elementTag = element.tagName,
                content = element.textContent ?: "",
                fill = normalizeHexColor(fill),
                fontSize = fontSize.coerceIn(6f, 300f),
                fontWeight = normalizeFontWeight(fontWeight),
                fontFamily = normalizeFontFamily(fontFamily),
                textAnchor = textAnchor.lowercase().takeIf { it in listOf("start", "middle", "end") } ?: "start",
                x = x,
                y = y,
            )
        }
    }

    fun updateTextNode(
        svgCode: String,
        nodeIndex: Int,
        content: String? = null,
        fill: String? = null,
        fontSize: Float? = null,
        fontWeight: String? = null,
        fontFamily: String? = null,
        textAnchor: String? = null,
        x: Float? = null,
        y: Float? = null,
    ): String {
        val doc = parseXmlDocument(svgCode) ?: return svgCode
        val elements = collectEditableTextElements(doc)
        val el = elements.getOrNull(nodeIndex) ?: return svgCode

        content?.let { el.textContent = it }
        fill?.let { setStyleOrAttr(el, "fill", normalizeHexColor(it)) }
        fontSize?.let {
            val formatted = formatNumber(it.coerceIn(6f, 300f))
            setStyleOrAttr(el, "font-size", formatted)
        }
        fontWeight?.let { setStyleOrAttr(el, "font-weight", it) }
        fontFamily?.let { setStyleOrAttr(el, "font-family", it) }
        textAnchor?.let { setStyleOrAttr(el, "text-anchor", it) }
        x?.let { el.setAttribute("x", formatNumber(it)) }
        y?.let { el.setAttribute("y", formatNumber(it)) }

        return serializeXmlDocument(doc) ?: svgCode
    }

    fun addTextNode(
        svgCode: String,
        text: String = "New Text",
        fill: String = "#E84C3D",
    ): String {
        val doc = parseXmlDocument(svgCode) ?: return svgCode
        val root = doc.documentElement ?: return svgCode
        val dims = when (val parsed = parse(svgCode)) {
            is ParseResult.Valid -> parsed.dimensions
            is ParseResult.Invalid -> SvgDimensions(600f, 600f)
        }
        val existingCount = collectEditableTextElements(doc).size
        val el = doc.createElement("text")
        el.setAttribute("id", "label_${existingCount + 1}")
        el.setAttribute("x", formatNumber(dims.width / 2f))
        el.setAttribute("y", formatNumber((dims.height / 2f) + ((existingCount % 3) - 1) * 36f))
        el.setAttribute("font-family", "sans-serif")
        el.setAttribute("font-size", formatNumber(min(dims.width, dims.height) * 0.08f))
        el.setAttribute("font-weight", "bold")
        el.setAttribute("fill", normalizeHexColor(fill))
        el.setAttribute("text-anchor", "middle")
        el.textContent = text
        root.appendChild(el)
        return serializeXmlDocument(doc) ?: svgCode
    }

    fun deleteTextNode(svgCode: String, nodeIndex: Int): String {
        val doc = parseXmlDocument(svgCode) ?: return svgCode
        val elements = collectEditableTextElements(doc)
        val el = elements.getOrNull(nodeIndex) ?: return svgCode
        el.parentNode?.removeChild(el)
        return serializeXmlDocument(doc) ?: svgCode
    }

    fun formatSvg(svgCode: String): String {
        val doc = parseXmlDocument(svgCode) ?: return svgCode
        return serializeXmlDocument(doc, prettyPrint = true) ?: svgCode
    }

    private fun collectEditableTextElements(doc: Document): List<Element> {
        val result = mutableListOf<Element>()
        val textNodes = doc.getElementsByTagName("text")
        for (i in 0 until textNodes.length) {
            val el = textNodes.item(i) as? Element ?: continue
            val tspans = el.getElementsByTagName("tspan")
            if (tspans.length > 0) {
                for (j in 0 until tspans.length) {
                    val span = tspans.item(j) as? Element ?: continue
                    result.add(span)
                }
            } else {
                result.add(el)
            }
        }
        return result
    }

    private fun parseXmlDocument(svgCode: String): Document? {
        return try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                isValidating = false
                runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
                isExpandEntityReferences = false
            }
            factory.newDocumentBuilder().parse(InputSource(StringReader(svgCode.trim())))
        } catch (_: Exception) {
            null
        }
    }

    private fun serializeXmlDocument(doc: Document, prettyPrint: Boolean = true): String? {
        return try {
            val transformer = TransformerFactory.newInstance().newTransformer().apply {
                setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes")
                setOutputProperty(OutputKeys.ENCODING, "UTF-8")
                setOutputProperty(OutputKeys.INDENT, if (prettyPrint) "yes" else "no")
                runCatching { setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2") }
            }
            val writer = StringWriter()
            transformer.transform(DOMSource(doc), StreamResult(writer))
            writer.toString()
                .lines()
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .trim()
        } catch (_: Exception) {
            null
        }
    }

    private fun readStyleOrAttr(element: Element, prop: String): String? {
        val style = element.getAttribute("style")
        if (style.isNotBlank()) {
            val match = style.split(";")
                .map { it.trim() }
                .firstOrNull { it.startsWith("$prop:", ignoreCase = true) }
            if (match != null) {
                return match.substringAfter(":").trim().ifBlank { null }
            }
        }
        return element.getAttribute(prop).trim().ifBlank { null }
    }

    private fun setStyleOrAttr(element: Element, prop: String, value: String) {
        val style = element.getAttribute("style")
        if (style.isNotBlank() && style.contains("$prop:", ignoreCase = true)) {
            val updated = style.split(";")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .map { entry ->
                    if (entry.startsWith("$prop:", ignoreCase = true)) "$prop:$value" else entry
                }
                .joinToString("; ")
            element.setAttribute("style", updated)
        } else {
            element.setAttribute(prop, value)
        }
    }

    private fun parseNumericAttr(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace(Regex("[^0-9.\\-]"), "")
        return cleaned.toFloatOrNull()
    }

    private fun normalizeFontWeight(raw: String): String {
        val lower = raw.lowercase().trim()
        return when {
            lower == "bold" || lower == "bolder" || (lower.toIntOrNull() ?: 0) >= 600 -> "bold"
            else -> "normal"
        }
    }

    private fun normalizeFontFamily(raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("mono") || lower.contains("courier") || lower.contains("code") -> "monospace"
            lower.contains("serif") && !lower.contains("sans") -> "serif"
            else -> "sans-serif"
        }
    }

    private fun normalizeHexColor(raw: String): String {
        val clean = raw.trim()
        if (Regex("^#[0-9A-Fa-f]{6}$").matches(clean)) return clean.uppercase()
        if (Regex("^#[0-9A-Fa-f]{3}$").matches(clean)) {
            val r = clean[1]
            val g = clean[2]
            val b = clean[3]
            return "#$r$r$g$g$b$b".uppercase()
        }
        return when (clean.lowercase()) {
            "white" -> "#FFFFFF"
            "black" -> "#000000"
            "red" -> "#E84C3D"
            "teal" -> "#0F8B8D"
            "blue" -> "#3D5A80"
            "gray", "grey" -> "#6B7080"
            else -> "#141518"
        }
    }

    private fun formatNumber(value: Float): String {
        val rounded = value.roundToInt()
        return if (kotlin.math.abs(value - rounded) < 0.05f) {
            rounded.toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", value)
        }
    }
}
