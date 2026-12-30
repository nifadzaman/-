package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackdropPalette
import com.example.data.SvgDimensions
import com.example.svg.SvgEngine
import com.example.ui.theme.CheckerDarkA
import com.example.ui.theme.CheckerDarkB
import com.example.ui.theme.CheckerLightA
import com.example.ui.theme.CheckerLightB
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

@Composable
fun SvgPreviewCanvas(
    svgCode: String,
    dimensions: SvgDimensions,
    backdropHex: String,
    parseError: String?,
    modifier: Modifier = Modifier,
    renderMaxPx: Int = 960,
    contentPadding: Dp = 14.dp,
    showCheckerWhenTransparent: Boolean = true,
) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderError by remember { mutableStateOf<String?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    val aspectRatio = remember(dimensions) {
        (dimensions.width / dimensions.height.coerceAtLeast(1f)).coerceIn(0.4f, 2.5f)
    }
    val targetSize = remember(dimensions, renderMaxPx) {
        if (aspectRatio >= 1f) {
            renderMaxPx to (renderMaxPx / aspectRatio).toInt().coerceAtLeast(64)
        } else {
            (renderMaxPx * aspectRatio).toInt().coerceAtLeast(64) to renderMaxPx
        }
    }

    LaunchedEffect(svgCode, targetSize, backdropHex, parseError) {
        if (parseError != null) {
            renderError = parseError
            return@LaunchedEffect
        }
        isRendering = true
        val result = withContext(Dispatchers.Default) {
            SvgEngine.renderToBitmap(
                svgCode = svgCode,
                targetWidth = targetSize.first,
                targetHeight = targetSize.second,
                backgroundHex = backdropHex,
            )
        }
        result.onSuccess {
            bitmap = it
            renderError = null
        }.onFailure {
            renderError = it.localizedMessage ?: "Unable to render SVG."
        }
        isRendering = false
    }

    val isDark = isSystemInDarkTheme()
    val solidBgColor = remember(backdropHex) { parseComposeColorOrNull(backdropHex) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (solidBgColor != null) {
                    Modifier.background(solidBgColor)
                } else {
                    Modifier.background(if (isDark) CheckerDarkA else CheckerLightA)
                }
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (solidBgColor == null && showCheckerWhenTransparent) {
            CheckerboardBackdrop(
                colorA = if (isDark) CheckerDarkA else CheckerLightA,
                colorB = if (isDark) CheckerDarkB else CheckerLightB,
                squareSize = 12.dp,
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedContent(
            targetState = Triple(bitmap, renderError, isRendering && bitmap == null),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "svg_preview_content",
        ) { (bmp, error, initialLoading) ->
            when {
                initialLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                error != null && bmp == null -> {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BrokenImage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                bmp != null -> {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_svg_preview),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding),
                    )
                }
            }
        }

        if (renderError != null && bitmap != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp),
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = renderError ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SvgThumbnail(
    svgCode: String,
    backdropHex: String,
    modifier: Modifier = Modifier,
    thumbPx: Int = 320,
) {
    var bitmap by remember(svgCode, backdropHex) { mutableStateOf<Bitmap?>(null) }
    val isDark = isSystemInDarkTheme()
    val solidBg = remember(backdropHex) { parseComposeColorOrNull(backdropHex) }

    LaunchedEffect(svgCode, backdropHex, thumbPx) {
        val rendered = withContext(Dispatchers.Default) {
            SvgEngine.renderToBitmap(
                svgCode = svgCode,
                targetWidth = thumbPx,
                targetHeight = thumbPx,
                backgroundHex = backdropHex,
            ).getOrNull()
        }
        bitmap = rendered
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(solidBg ?: if (isDark) CheckerDarkA else CheckerLightA),
        contentAlignment = Alignment.Center,
    ) {
        if (solidBg == null) {
            CheckerboardBackdrop(
                colorA = if (isDark) CheckerDarkA else CheckerLightA,
                colorB = if (isDark) CheckerDarkB else CheckerLightB,
                squareSize = 8.dp,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_svg_preview),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
fun CheckerboardBackdrop(
    colorA: Color,
    colorB: Color,
    squareSize: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val step = squareSize.toPx().coerceAtLeast(4f)
        val cols = ceil(size.width / step).toInt()
        val rows = ceil(size.height / step).toInt()
        drawRect(color = colorA)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if ((r + c) % 2 == 1) {
                    drawRect(
                        color = colorB,
                        topLeft = Offset(c * step, r * step),
                        size = Size(step, step),
                    )
                }
            }
        }
    }
}

fun parseComposeColorOrNull(hex: String): Color? {
    if (hex == BackdropPalette.TRANSPARENT) return null
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        null
    }
}
