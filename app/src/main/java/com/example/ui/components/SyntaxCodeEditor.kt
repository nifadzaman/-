package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SvgDimensions
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSuccessDark
import com.example.ui.theme.SyntaxAttrDark
import com.example.ui.theme.SyntaxAttrLight
import com.example.ui.theme.SyntaxBracketDark
import com.example.ui.theme.SyntaxBracketLight
import com.example.ui.theme.SyntaxTagDark
import com.example.ui.theme.SyntaxTagLight
import com.example.ui.theme.SyntaxValueDark
import com.example.ui.theme.SyntaxValueLight
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
@Composable
fun SvgCodeEditorPanel(
    svgCode: String,
    dimensions: SvgDimensions,
    textLayerCount: Int,
    parseError: String?,
    onCodeChange: (String) -> Unit,
    onFormat: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val isDark = isSystemInDarkTheme()
    val visualTransformation = remember(isDark) { SvgSyntaxHighlightTransformation(isDark) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Status & quick actions bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val statusColor = when {
                parseError != null -> MaterialTheme.colorScheme.error
                isDark -> StudioSuccessDark
                else -> StudioSuccess
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.12f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (parseError != null) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (parseError != null) {
                            "Invalid SVG"
                        } else {
                            "${dimensions.width.roundToInt()}×${dimensions.height.roundToInt()} • $textLayerCount text"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            TextButton(
                onClick = {
                    val pasted = clipboard.getText()?.text
                    if (!pasted.isNullOrBlank()) {
                        onCodeChange(pasted)
                        onNotify("Pasted SVG from clipboard")
                    } else {
                        onNotify("Clipboard is empty")
                    }
                },
                modifier = Modifier.testTag("paste_svg_button"),
            ) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_paste_svg))
            }

            TextButton(
                onClick = onFormat,
                modifier = Modifier.testTag("format_svg_button"),
            ) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_format_svg))
            }

            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(svgCode))
                    onNotify("Copied SVG code")
                },
                modifier = Modifier.testTag("copy_svg_button"),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_copy_svg))
            }
        }

        if (parseError != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = parseError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }

        // Syntax-highlighted code box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                )
                .border(
                    width = 1.dp,
                    color = if (parseError != null) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(14.dp),
        ) {
            BasicTextField(
                value = svgCode,
                onValueChange = onCodeChange,
                textStyle = TextStyle(
                    fontFamily = MonoFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = visualTransformation,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 212.dp)
                    .testTag("svg_code_input"),
            )
            if (svgCode.isEmpty()) {
                Text(
                    text = "<svg viewBox=\"0 0 600 600\">...</svg>",
                    style = TextStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    ),
                )
            }
        }

        Text(
            text = "${svgCode.lines().size} lines  •  ${svgCode.length} chars",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

private class SvgSyntaxHighlightTransformation(private val isDark: Boolean) : VisualTransformation {
    private val tagRegex = Regex("""</?[a-zA-Z][\w:\-]*""")
    private val attrRegex = Regex("""\s([a-zA-Z][\w:\-]*)(?==)""")
    private val valueRegex = Regex(""""[^"]*"""")
    private val bracketRegex = Regex("""/?>""")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val tagColor = if (isDark) SyntaxTagDark else SyntaxTagLight
        val attrColor = if (isDark) SyntaxAttrDark else SyntaxAttrLight
        val valueColor = if (isDark) SyntaxValueDark else SyntaxValueLight
        val bracketColor = if (isDark) SyntaxBracketDark else SyntaxBracketLight

        val highlighted = buildAnnotatedString {
            append(raw)
            if (raw.length <= 24_000) {
                tagRegex.findAll(raw).forEach { match ->
                    addStyle(SpanStyle(color = bracketColor), match.range.first, match.range.first + 1)
                    val nameStart = if (match.value.startsWith("</")) match.range.first + 2 else match.range.first + 1
                    if (nameStart < match.range.last + 1) {
                        addStyle(SpanStyle(color = tagColor), nameStart, match.range.last + 1)
                    }
                }
                attrRegex.findAll(raw).forEach { match ->
                    val group = match.groups[1] ?: return@forEach
                    addStyle(SpanStyle(color = attrColor), group.range.first, group.range.last + 1)
                }
                valueRegex.findAll(raw).forEach { match ->
                    addStyle(SpanStyle(color = valueColor), match.range.first, match.range.last + 1)
                }
                bracketRegex.findAll(raw).forEach { match ->
                    addStyle(SpanStyle(color = bracketColor), match.range.first, match.range.last + 1)
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
