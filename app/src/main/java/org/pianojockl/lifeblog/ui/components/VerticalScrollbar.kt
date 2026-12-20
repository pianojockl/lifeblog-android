package org.pianojockl.lifeblog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class ScrollbarGeometry(
    val thumbHeight: Float,
    val maxThumbTop: Float,
    val scrollableItems: Int,
    val totalItems: Int,
)

private fun scrollbarGeometry(
    info: LazyListLayoutInfo,
    viewport: Float,
    minThumb: Float,
): ScrollbarGeometry? {
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo
    if (total <= 0 || visible.isEmpty() || total <= visible.size || viewport <= 0f) return null
    val avg = visible.map { it.size }.average().toFloat().coerceAtLeast(1f)
    val content = maxOf(viewport, total * avg)
    val thumbH = (viewport * viewport / content).coerceIn(minThumb.coerceAtMost(viewport), viewport)
    val maxTop = (viewport - thumbH).coerceAtLeast(1f)
    return ScrollbarGeometry(thumbH, maxTop, total - visible.size, total)
}

private fun thumbTopFor(info: LazyListLayoutInfo, geom: ScrollbarGeometry): Float {
    val first = info.visibleItemsInfo.firstOrNull() ?: return 0f
    val firstSize = first.size.coerceAtLeast(1)
    val frac = ((first.index - first.offset.toFloat() / firstSize) /
        geom.scrollableItems.coerceAtLeast(1)).coerceIn(0f, 1f)
    return frac * geom.maxThumbTop
}

/** Visible scrollbar thumb that can be tapped or dragged with touch in a LazyColumn. */
@Composable
fun VerticalScrollbar(listState: LazyListState, modifier: Modifier = Modifier) {
    val info = listState.layoutInfo
    val total = info.totalItemsCount
    val visibleCount = info.visibleItemsInfo.size
    if (total <= 0 || visibleCount == 0 || total <= visibleCount) return
    val density = LocalDensity.current
    val minThumb = with(density) { 36.dp.toPx() }
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableIntStateOf(0) }
    val viewport = if (heightPx > 0) heightPx.toFloat()
    else (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1).toFloat()
    val geom = scrollbarGeometry(info, viewport, minThumb) ?: return
    val thumbTop = thumbTopFor(info, geom)
    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .width(16.dp)
            .fillMaxHeight()
            .onSizeChanged { heightPx = it.height }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val curInfo = listState.layoutInfo
                    val curGeom = scrollbarGeometry(
                        curInfo, size.height.toFloat(), minThumb,
                    ) ?: return@detectTapGestures
                    val frac = ((pos.y - curGeom.thumbHeight / 2f) /
                        curGeom.maxThumbTop).coerceIn(0f, 1f)
                    val target = (frac * curGeom.scrollableItems).roundToInt()
                        .coerceIn(0, (curGeom.totalItems - 1).coerceAtLeast(0))
                    scope.launch { listState.scrollToItem(target) }
                }
            }
            .pointerInput(Unit) {
                var startTop = 0f
                var dragSum = 0f
                detectDragGestures(
                    onDragStart = {
                        val curInfo = listState.layoutInfo
                        val curGeom = scrollbarGeometry(
                            curInfo, size.height.toFloat(), minThumb,
                        )
                        startTop = if (curGeom != null) thumbTopFor(curInfo, curGeom) else 0f
                        dragSum = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val curInfo = listState.layoutInfo
                        val curGeom = scrollbarGeometry(
                            curInfo, size.height.toFloat(), minThumb,
                        ) ?: return@detectDragGestures
                        dragSum += dragAmount.y
                        val newTop = (startTop + dragSum).coerceIn(0f, curGeom.maxThumbTop)
                        val frac = newTop / curGeom.maxThumbTop
                        val target = (frac * curGeom.scrollableItems).roundToInt()
                            .coerceIn(0, (curGeom.totalItems - 1).coerceAtLeast(0))
                        scope.launch { listState.scrollToItem(target) }
                    },
                    onDragEnd = { dragSum = 0f },
                    onDragCancel = { dragSum = 0f },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val thumbWidth = 6.dp.toPx()
            val x = (size.width - thumbWidth - 2.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(x, 0f),
                size = Size(thumbWidth, size.height),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
            )
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(x, thumbTop),
                size = Size(thumbWidth, geom.thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
            )
        }
    }
}
